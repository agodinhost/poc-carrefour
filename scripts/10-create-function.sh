#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "${0}")/commons-az.sh"

az_preconditions
az_preconditions_func
resources_load_rg

# resource name = AZR_APP_NAME + resource-type + AZR_STAGE
AZR_APPCONFIG="${AZR_APPCONFIG:-${AZR_APP_NAME}-appconfig-${AZR_STAGE}}"
set_resource_once ".app.${AZR_STAGE}.appconfig" "${AZR_APPCONFIG}"
---

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
FUNCTION_APP="${FUNCTION_APP:-poc-carrefour-worker}"

# ---------------------------------------------------------------------------------------------
# 5. Function App (Linux, Java 21, Consumption)
# ---------------------------------------------------------------------------------------------
if ! az functionapp show -n "${FUNCTION_APP}" -g "${RESOURCE_GROUP}" -o none 2>/dev/null; then
  echo "Creating Function App ${FUNCTION_APP}"
  az functionapp create -n "${FUNCTION_APP}" -g "${RESOURCE_GROUP}" \
    --storage-account "${STORAGE_ACCOUNT}" \
    --consumption-plan-location "${LOCATION}" \
    --runtime java --runtime-version 21 --functions-version 4 \
    --os-type Linux -o none
else
  echo "Function App ${FUNCTION_APP} already exists"
fi

# ---------------------------------------------------------------------------------------------
# 6. Application settings of the Function App
#    The keys are read from Azure, so no secret is typed or stored in this file.
# ---------------------------------------------------------------------------------------------
echo "Reading the keys"
SB_CONNECTION="$(az servicebus namespace authorization-rule keys list \
  --namespace-name "${SB_NAMESPACE}" -g "${RESOURCE_GROUP}" -n RootManageSharedAccessKey \
  --query primaryConnectionString -o tsv)"
COSMOS_ENDPOINT="$(az cosmosdb show -n "${COSMOS_ACCOUNT}" -g "${RESOURCE_GROUP}" --query documentEndpoint -o tsv)"
COSMOS_KEY="$(az cosmosdb keys list -n "${COSMOS_ACCOUNT}" -g "${RESOURCE_GROUP}" --query primaryMasterKey -o tsv)"

echo "Setting the application settings"
az functionapp config appsettings set -n "${FUNCTION_APP}" -g "${RESOURCE_GROUP}" -o none --settings \
  "SERVICEBUS_CONNECTION=${SB_CONNECTION}" \
  "SERVICEBUS_TOPIC=${SB_TOPIC}" \
  "SERVICEBUS_WORKER_SUBSCRIPTION=${SB_SUBSCRIPTION}" \
  "COSMOSDB_ENDPOINT=${COSMOS_ENDPOINT}" \
  "COSMOSDB_KEY=${COSMOS_KEY}" \
  "COSMOSDB_DATABASE=${COSMOS_DATABASE}" \
  "COSMOSDB_SALDOS_CONTAINER=${SALDOS_CONTAINER}"

echo
echo "Done."
echo "Next step: publish the code with  ./gradlew :worker:azureFunctionsDeploy"
echo "For local runs, put the same names in worker/local.settings.json (see local.settings.sample.json)."
