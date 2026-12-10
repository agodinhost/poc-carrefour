#!/usr/bin/env bash
#
# Creates the Azure resources needed by this demo, idempotently, for one environment:
#   resource group -> Log Analytics workspace -> workspace-based Application Insights
# and applies that environment's telemetry retention window.
#
# Usage:
#   ./scripts/create-azure-resources.sh [dev|hml|prd]     # default: dev
#
# Retention (interactive retention of the workspace and of the Application Insights tables):
#   dev -> 7 days    hml -> 30 days    prd -> 90 days
# Override with RETENTION_DAYS=<n>.
#
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
#
set -euo pipefail

# Git Bash / MSYS rewrites arguments that look like Unix paths, which corrupts Azure
# resource IDs such as /subscriptions/<id>/resourceGroups/<rg>/... Pass them through verbatim.
export MSYS_NO_PATHCONV=1

ENVIRONMENT="${1:-${AZURE_ENVIRONMENT:-dev}}"

case "$ENVIRONMENT" in
  dev) DEFAULT_RETENTION_DAYS=7 ;;
  hml) DEFAULT_RETENTION_DAYS=30 ;;
  prd) DEFAULT_RETENTION_DAYS=90 ;;
  *)
    echo "Unknown environment '$ENVIRONMENT'. Use one of: dev, hml, prd." >&2
    exit 1
    ;;
esac

RETENTION_DAYS="${RETENTION_DAYS:-$DEFAULT_RETENTION_DAYS}"
LOCATION="${AZURE_LOCATION:-brazilsouth}"

# APP_NAME + resource-type + ENVIRONMENT
APP_NAME="${APP_NAME:-poc-carrefour}"
RESOURCE_GROUP="${RESOURCE_GROUP:-$APP_NAME-rg-$ENVIRONMENT}"
LOG_WORKSPACE_NAME="${LOG_WORKSPACE_NAME:-$APP_NAME-log-$ENVIRONMENT}"
APP_INSIGHTS_NAME="${APP_INSIGHTS_NAME:-$APP_NAME-appi-$ENVIRONMENT}"
CONNECTION_STRING_VAR="APPLICATIONINSIGHTS_CONNECTION_STRING_$(printf '%s' "$ENVIRONMENT" | tr '[:lower:]' '[:upper:]')"

log() { printf '\n==> %s\n' "$*"; }
warn() { printf '\nWARNING: %s\n' "$*" >&2; }

if ! command -v az >/dev/null 2>&1; then
  echo "Azure CLI ('az') was not found. Install it from https://aka.ms/azure-cli" >&2
  exit 1
fi

if ! az account show >/dev/null 2>&1; then
  echo "Not signed in. Run 'az login' first." >&2
  exit 1
fi

if ! az extension show --name application-insights >/dev/null 2>&1; then
  log "Installing the 'application-insights' CLI extension"
  az extension add --name application-insights --yes --output none
fi

log "Environment: $ENVIRONMENT (retention ${RETENTION_DAYS} days)"
log "Resource group: $RESOURCE_GROUP ($LOCATION)"
az group create --name "$RESOURCE_GROUP" --location "$LOCATION" --output none

log "Log Analytics workspace: $LOG_WORKSPACE_NAME"
az monitor log-analytics workspace create \
  --resource-group "$RESOURCE_GROUP" \
  --workspace-name "$LOG_WORKSPACE_NAME" \
  --location "$LOCATION" \
  --output none

WORKSPACE_ID="$(az monitor log-analytics workspace show \
  --resource-group "$RESOURCE_GROUP" \
  --workspace-name "$LOG_WORKSPACE_NAME" \
  --query id --output tsv)"

log "Application Insights (workspace-based): $APP_INSIGHTS_NAME"
az monitor app-insights component create \
  --resource-group "$RESOURCE_GROUP" \
  --app "$APP_INSIGHTS_NAME" \
  --location "$LOCATION" \
  --workspace "$WORKSPACE_ID" \
  --application-type web \
  --output none

# --- Retention ------------------------------------------------------------------------------
# Retention is a property of the Azure Monitor resources, never of the application.

log "Workspace retention: ${RETENTION_DAYS} days"
if ! az monitor log-analytics workspace update \
  --resource-group "$RESOURCE_GROUP" \
  --workspace-name "$LOG_WORKSPACE_NAME" \
  --retention-time "$RETENTION_DAYS" \
  --output none; then
  warn "Could not set the workspace retention to ${RETENTION_DAYS} days. Set it manually under"
  warn "Log Analytics workspace > Usage and estimated costs > Data Retention."
fi

# The App* tables created by Application Insights keep data for 90 days by default and do NOT
# follow the workspace default, so lower them explicitly. The tables only exist after the first
# telemetry arrived; re-run this script once the app has sent some.
log "Application Insights table retention: ${RETENTION_DAYS} days"
APP_TABLES="$(az monitor log-analytics workspace table list \
  --resource-group "$RESOURCE_GROUP" \
  --workspace-name "$LOG_WORKSPACE_NAME" \
  --query "[?starts_with(name, 'App')].name" \
  --output tsv || true)"

if [ -z "$APP_TABLES" ]; then
  warn "No App* tables in the workspace yet (no telemetry has been ingested)."
  warn "Start the app in this environment, send a request, then re-run this script to apply"
  warn "the ${RETENTION_DAYS}-day retention to AppRequests/AppDependencies/AppTraces/AppMetrics."
else
  for table in $APP_TABLES; do
    # -1 for total retention means "same as interactive retention": no archive, no extra cost.
    az monitor log-analytics workspace table update \
      --resource-group "$RESOURCE_GROUP" \
      --workspace-name "$LOG_WORKSPACE_NAME" \
      --name "$table" \
      --retention-time "$RETENTION_DAYS" \
      --total-retention-time -1 \
      --output none
    printf '    %s -> %s days\n' "$table" "$RETENTION_DAYS"
  done
fi

CONNECTION_STRING="$(az monitor app-insights component show \
  --resource-group "$RESOURCE_GROUP" \
  --app "$APP_INSIGHTS_NAME" \
  --query connectionString --output tsv)"

cat <<EOF

Resources are ready.

  Environment             : $ENVIRONMENT
  Resource group          : $RESOURCE_GROUP
  Log Analytics workspace : $LOG_WORKSPACE_NAME
  Application Insights    : $APP_INSIGHTS_NAME (workspace-based)
  Retention               : $RETENTION_DAYS days (workspace + App* tables)

Export the connection string, with the variable for this environment, then start the app
with the matching Spring profile:

  export $CONNECTION_STRING_VAR='$CONNECTION_STRING'
  SPRING_PROFILES_ACTIVE=$ENVIRONMENT ./gradlew bootRun

Or put it in .env (see .env.example).

Once requests have been sent (see README), open Application Insights > Logs and run:

  // Request + dependency spans for one trace
  union AppRequests, AppDependencies
  | where OperationId == "<32-hex trace id>"
  | project TimeGenerated, ItemType, Name, Target, DurationMs, Success, OperationId, Id

  // Correlation id is a custom dimension on every telemetry item
  // (workspace-based tables expose custom dimensions as the dynamic Properties column)
  AppTraces
  | where tostring(Properties.correlationId) == "checkout-2026-0001"
  | project TimeGenerated, Message, OperationId, Properties

  // Business span attributes set explicitly in OrderService
  AppDependencies
  | where Name == "order.process"
  | project TimeGenerated, OperationId, Properties["app.order_id"], Properties["app.correlation_id"]

Check the retention that is actually applied:

  az monitor log-analytics workspace show -g $RESOURCE_GROUP -n $LOG_WORKSPACE_NAME \\
    --query retentionInDays --output tsv
  az monitor log-analytics workspace table list -g $RESOURCE_GROUP -n $LOG_WORKSPACE_NAME \\
    --query "[?starts_with(name, 'App')].[name, retentionInDays]" --output table
EOF
