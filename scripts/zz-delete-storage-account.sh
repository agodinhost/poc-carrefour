#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "$0")/commons-az-storage-account.sh"

az_preconditions
resources_load_rg

AZR_SA="$(get_resource_required ".app.${gAZ_STAGE}.sa.name")"
log "Checking Storage Account: '${AZR_SA}' ..."
if az storage account show \
--name "${AZR_SA}" \
--resource-group "${gAZ_RG}" \
>/dev/null 2>&1; then
    printf " ALREADY EXISTS."

    log "Deleting Storage Account: '${AZR_SA}' ..."
    printf "\n"
    az storage account delete \
        --name "${AZR_SA}" \
        --resource-group "${gAZ_RG}" \
        --output none \
        --yes
    printf " DELETED."

    del_resource ".app.${gAZ_STAGE}.sa"
else
    printf " DOES NOT EXISTS!"
fi

log "DONE."