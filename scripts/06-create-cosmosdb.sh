#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "${0}")/commons-az-cosmosdb.sh"

az_preconditions
resources_load_rg

AZR_COSMOSDB="$(get_resource ".app.${gAZ_STAGE}.cosmosdb.name")"
if [[ -n "${AZR_COSMOSDB}" ]]; then
    error "CosmosDB '${AZR_COSMOSDB}' ALREADY CREATED"
fi

# resource name = gAZ_APP_NAME + resource-type + gAZ_STAGE
AZR_COSMOSDB="${gAZ_APP_NAME}-cosmosdb-${gAZ_STAGE}"
log "CosmosDB: ${AZR_COSMOSDB}"
az_cosmosdb_create "${AZR_COSMOSDB}"

log 'DONE.'