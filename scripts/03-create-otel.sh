#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Creates the Azure resources needed by this demo, idempotently, for one environment:
#   resource group -> Log Analytics workspace -> workspace-based Application Insights
# and applies that environment's telemetry retention window.
#
# Usage:
#   ./scripts/create-azure-resources.sh [dev|hml|prd]     # default: dev
#
# Retention (interactive retention of the workspace and of the Application Insights tables):
#   dev -> 7 days    hml -> 30 days    prd -> 90 days
# Override with TABLE_RETENTION=<n>.
#
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "$0")/azure-commons.sh"
az_preconditions
rg_create

# ---------------------------------------------------------------------------
# Configuration
# Subscription limits: https://docs.microsoft.com/en-us/azure/azure-resource-manager/management/azure-subscription-service-limits#log-analytics-workspaces.
# ---------------------------------------------------------------------------
case "${ENVIRONMENT}" in
    dev)
      WORKSPACE_RETENTION="${WORKSPACE_RETENTION:-30}"
      TABLE_RETENTION="${TABLE_RETENTION:-7}"
        ;;
    hml)
      WORKSPACE_RETENTION="${WORKSPACE_RETENTION:-30}"
      TABLE_RETENTION="${TABLE_RETENTION:-30}"
        ;;
    prd)
      WORKSPACE_RETENTION="${WORKSPACE_RETENTION:-90}"
      TABLE_RETENTION="${TABLE_RETENTION:-90}"
        ;;
esac
LOG_WORKSPACE_NAME="${LOG_WORKSPACE_NAME:-${APP_NAME}-log-${ENVIRONMENT}}"
APP_INSIGHTS_NAME="${APP_INSIGHTS_NAME:-${APP_NAME}-appi-${ENVIRONMENT}}"
CONNECTION_STRING_VAR="APPLICATIONINSIGHTS_CONNECTION_STRING_$(printf '%s' "${ENVIRONMENT}" | tr '[:lower:]' '[:upper:]')"

# ---------------------------------------------------------------------------
# Install the Application Insights CLI extension if not present, then create the resources.
# ---------------------------------------------------------------------------
if ! az extension show --name application-insights >/dev/null 2>&1; then
  log "Installing the 'application-insights' CLI extension ..."
  az extension add --name application-insights --yes --output none
  printf ' INSTALLED.'
fi

# ---------------------------------------------------------------------------
# Create the log analytics workspace.
# ---------------------------------------------------------------------------
log "Checking the Log Analytics WORKSPACE '${LOG_WORKSPACE_NAME}' ..."
WORKSPACE_ID="$(az monitor log-analytics workspace show \
    --resource-group "${RESOURCE_GROUP}" \
    --workspace-name "${LOG_WORKSPACE_NAME}" \
    --query id \
    --output tsv \
    2>/dev/null || true)"
if [[ -n "${WORKSPACE_ID}" ]]; then
    printf ' ALREADY EXISTS.'
else
    printf ' DOES NOT EXISTS!'
    log "Creating the Log Analytics WORKSPACE '${LOG_WORKSPACE_NAME}' ..."
    az monitor log-analytics workspace create \
      --resource-group "${RESOURCE_GROUP}" \
      --workspace-name "${LOG_WORKSPACE_NAME}" \
      --location "${LOCATION}" \
      --output none
    if [[ $? -ne 0 ]]; then
        error "Failed to create the Log Analytics WORKSPACE '${LOG_WORKSPACE_NAME}' in '${LOCATION}'." >&2
    fi
    WORKSPACE_ID="$(az monitor log-analytics workspace show \
        --resource-group "${RESOURCE_GROUP}" \
        --workspace-name "${LOG_WORKSPACE_NAME}" \
        --query id \
        --output tsv)"
    printf ' CREATED.'

    # Retention is a property of the Azure Monitor resources, never of the application.
    log "Updating the Log Analytics Workspace RETENTION to ${WORKSPACE_RETENTION} days ..."
    if ! az monitor log-analytics workspace update \
      --resource-group "${RESOURCE_GROUP}" \
      --workspace-name "${LOG_WORKSPACE_NAME}" \
      --retention-time "${WORKSPACE_RETENTION}" \
      --output none; then
      warn "Could not set the workspace RETENTION to ${WORKSPACE_RETENTION} days. Set it manually under\n\tLog Analytics workspace > Usage and estimated costs > Data Retention."
    fi
    printf ' UPDATED.'
fi
log "Log Analytics workspace ID: ${WORKSPACE_ID}"

# ---------------------------------------------------------------------------
# Create the application insights resource (workspace-based).
# ---------------------------------------------------------------------------
log "Checking the Application Insights (workspace-based): ${APP_INSIGHTS_NAME} ..."
if ! az monitor app-insights component show \
    --resource-group "${RESOURCE_GROUP}" \
    --app "${APP_INSIGHTS_NAME}" \
    --output none 2>/dev/null; then
  printf ' DOES NOT EXISTS!'
  log "Creating the Application Insights: ${APP_INSIGHTS_NAME} ..."
  az monitor app-insights component create \
    --resource-group "${RESOURCE_GROUP}" \
    --app "${APP_INSIGHTS_NAME}" \
    --location "${LOCATION}" \
    --workspace "${WORKSPACE_ID}" \
    --application-type web \
    --output none
  printf ' CREATED.'

  # The App* tables created by Application Insights keep data for 90 days by default and do NOT
  # follow the workspace default, so lower them explicitly. The tables only exist after the first
  # telemetry arrived; re-run this script once the app has sent some.
  log "Checking the Application Insights table retention ..."
  APP_TABLES="$(az monitor log-analytics workspace table list \
    --resource-group "${RESOURCE_GROUP}" \
    --workspace-name "${LOG_WORKSPACE_NAME}" \
    --query "[?starts_with(name, 'App')].name" \
    --output tsv || true)"
  if [ -z "${APP_TABLES}" ]; then
    printf ' NO TABLES YET.'
    warn "No App* tables in the workspace yet (no telemetry has been ingested)."
    warn "Start the app in this environment, send a request, then re-run this script to apply"
    warn "the ${TABLE_RETENTION}-day retention to AppRequests/AppDependencies/AppTraces/AppMetrics."
  else
    printf ' TABLES ALREADY EXISTS.'
    # Retention is a property of the Azure Monitor resources, never of the application.
    log "Setting the Application Insights Tables RETENTION (it may take a few minutes):\n"
    for table in ${APP_TABLES}; do
      # -1 for total retention means "same as interactive retention": no archive, no extra cost.
      az monitor log-analytics workspace table update \
        --resource-group "${RESOURCE_GROUP}" \
        --workspace-name "${LOG_WORKSPACE_NAME}" \
        --name "${table}" \
        --retention-time "${TABLE_RETENTION}" \
        --total-retention-time -1 \
        --output none
      printf '    %s -> %s days\n' "${table}" "${TABLE_RETENTION}"
    done
    echo "Application Insights Tables RETENTION updated."
  fi
else
  printf ' ALREADY EXISTS.'
fi

log 'DONE.'

CONNECTION_STRING="$(az monitor app-insights component show \
  --resource-group "${RESOURCE_GROUP}" \
  --app "${APP_INSIGHTS_NAME}" \
  --query connectionString --output tsv)"

cat <<EOF

==> Log Analytics workspace : ${LOG_WORKSPACE_NAME}
==> Application Insights    : ${APP_INSIGHTS_NAME} (workspace-based)
==> Workspace retention     : ${WORKSPACE_RETENTION} days
==> Tables retention        : ${TABLE_RETENTION} days

Export the connection string, with the variable for this environment, then start the app
with the matching Spring profile:

  export ${CONNECTION_STRING_VAR}='${CONNECTION_STRING}'
  SPRING_PROFILES_ACTIVE=${ENVIRONMENT} ./gradlew bootRun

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

  az monitor log-analytics workspace show -g ${RESOURCE_GROUP} -n ${LOG_WORKSPACE_NAME} \\
    --query retentionInDays --output tsv
  az monitor log-analytics workspace table list -g ${RESOURCE_GROUP} -n ${LOG_WORKSPACE_NAME} \\
    --query "[?starts_with(name, 'App')].[name, retentionInDays]" --output table
EOF