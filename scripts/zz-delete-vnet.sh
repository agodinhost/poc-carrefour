#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "$0")/commons-azure.sh"

az_preconditions
resources_load_rg

AZR_VNET="$(get_resource_required ".app.${gAZ_STAGE}.vnet.name")"
log "Checking Virtual Network: '${AZR_VNET}' ..."
if az network vnet show \
--name "${AZR_VNET}" \
--resource-group "${gAZ_RG}" \
>/dev/null 2>&1; then
    printf " ALREADY EXISTS."

    log "Deleting Virtual Network: '${AZR_VNET}' ..."
    printf "\n"
    az network vnet delete \
        --resource-group "${gAZ_RG}" \
        --name "${AZR_VNET}" \
        --output none
    printf " DELETED."

    del_resource ".app.${gAZ_STAGE}.vnet.name"
else
    printf " DOES NOT EXISTS!"
fi

log "DONE."