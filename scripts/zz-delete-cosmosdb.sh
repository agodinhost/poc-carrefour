#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "${0}")/commons-az-cosmosdb.sh"

az_preconditions
resources_load_rg

AZR_COSMOSDB="$(az_get_resource "cosmosdb.name")"
if [[ -z "${AZR_COSMOSDB}" ]]; then
    log "CosmosDB NOT FOUND in AZR-RESOURCES.yaml - NOTHING TO DELETE"
else
    az_cosmosdb_delete "${AZR_COSMOSDB}"
fi

log "DONE."