#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "${0}")/commons-az-cosmosdb.sh"

az_preconditions
resources_load_rg

AZR_COSMOSDB="$(get_resource_required ".app.${gAZ_STAGE}.cosmosdb.name")"
az_cosmosdb_delete "${AZR_COSMOSDB}"

log "DONE."