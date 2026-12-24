#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "$0")/azure-commons.sh"

az_preconditions
resources_load_rg

# resource name = AZR_APP_NAME + resource-type + AZR_STAGE
AZR_APPCONFIG="${AZR_APPCONFIG:-${AZR_APP_NAME}-appconfig-${AZR_STAGE}}"
set_resource_once ".app.${AZR_STAGE}.appconfig" "${AZR_APPCONFIG}"
---

# ---------------------------------------------------------------------------
COSMOSDB_ACCOUNT="${COSMOSDB_ACCOUNT:-${APP_NAME}-cosmosdb-${ENVIRONMENT}}"
COSMOSDB_NAME="API-Lancamentos"

log "Checking the Azure Cosmos DB account '${COSMOSDB_ACCOUNT}' ..."
if az cosmosdb show \
    --resource-group "${RESOURCE_GROUP}" \
    --name "${COSMOSDB_ACCOUNT}" \
    >/dev/null 2>&1; then
    printf ' ALREADY EXISTS.'
else
    printf ' DOES NOT EXISTS!'
    log "Creating the Cosmos DB account '${COSMOSDB_ACCOUNT}' ..."
    az cosmosdb create \
      --name "${COSMOSDB_ACCOUNT}" \
      --resource-group "${RESOURCE_GROUP}" \
      --locations regionName="${LOCATION}" failoverPriority=0 isZoneRedundant=False \
      --enable-free-tier true \
      --capabilities EnableServerless \
      --default-consistency-level Session \
      --output none
    printf ' CREATED.'
fi

log "Checking the Azure Cosmos DB database '${COSMOSDB_NAME}' ..."
if az cosmosdb sql database show \
    --account-name "${COSMOSDB_ACCOUNT}" \
    --resource-group "${RESOURCE_GROUP}" \
    --name "${COSMOSDB_NAME}" \
    >/dev/null 2>&1; then
    printf ' ALREADY EXISTS.'
else
    printf ' DOES NOT EXISTS!'
    log "Creating the Cosmos DB database '${COSMOSDB_NAME}' ..."
    az cosmosdb sql database create \
      --account-name "${COSMOSDB_ACCOUNT}" \
      --resource-group "${RESOURCE_GROUP}" \
      --name "${COSMOSDB_NAME}" \
      --output none
    printf ' CREATED.'
fi

COSMOSDB_CONTAINER="Lancamentos"
log "Checking the Azure Cosmos DB container '${COSMOSDB_CONTAINER}' ..."
if az cosmosdb sql container show \
    --account-name "${COSMOSDB_ACCOUNT}" \
    --resource-group "${RESOURCE_GROUP}" \
    --database-name "${COSMOSDB_NAME}" \
    --name "${COSMOSDB_CONTAINER}" \
    >/dev/null 2>&1; then
    printf ' ALREADY EXISTS.'
else
    printf ' DOES NOT EXISTS!'
    log "Creating the Cosmos DB container '${COSMOSDB_CONTAINER}' ..."
    az cosmosdb sql container create \
      --account-name "${COSMOSDB_ACCOUNT}" \
      --resource-group "${RESOURCE_GROUP}" \
      --database-name "${COSMOSDB_NAME}" \
      --name "${COSMOSDB_CONTAINER}" \
      --partition-key-path "/comercianteId" \
      --ttl 31536000 \
      --output none
    printf ' CREATED.'
fi

COSMOSDB_CONTAINER="SaldosDiarios"
log "Checking the Azure Cosmos DB container '${COSMOSDB_CONTAINER}' ..."
if az cosmosdb sql container show \
    --account-name "${COSMOSDB_ACCOUNT}" \
    --resource-group "${RESOURCE_GROUP}" \
    --database-name "${COSMOSDB_NAME}" \
    --name "${COSMOSDB_CONTAINER}" \
    >/dev/null 2>&1; then
    printf ' ALREADY EXISTS.'
else
    printf ' DOES NOT EXISTS!'
    log "Creating the Cosmos DB container '${COSMOSDB_CONTAINER}' ..."
    az cosmosdb sql container create \
      --account-name "${COSMOSDB_ACCOUNT}" \
      --resource-group "${RESOURCE_GROUP}" \
      --database-name "${COSMOSDB_NAME}" \
      --name "${COSMOSDB_CONTAINER}" \
      --partition-key-path "/comercianteId" \
      --ttl 63072000 \
      --output none
    printf ' CREATED.'
fi

log 'DONE.'
