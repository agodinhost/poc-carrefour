#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "$0")/commons-az-cosmosdb.sh"

az_preconditions
resources_load_rg

AZR_COSMOSDB="$(get_resource_required ".app.${gAZ_STAGE}.cosmosdb.name")"
log "Checking Cosmos DB: '${AZR_COSMOSDB}' ..."
if az cosmosdb show \
--name "${AZR_COSMOSDB}" \
--resource-group "${gAZ_RG}" \
>/dev/null 2>&1; then
    printf " ALREADY EXISTS."

    log "Deleting Cosmos DB: '${AZR_COSMOSDB}' ..."
    printf "\n"
    az cosmosdb delete \
      --name "${AZR_COSMOSDB}" \
      --resource-group "${gAZ_RG}" \
      --output none
    printf " DELETED."

    del_resource ".app.${gAZ_STAGE}.cosmosdb"
else
    printf " DOES NOT EXISTS!"
fi

log "DONE."