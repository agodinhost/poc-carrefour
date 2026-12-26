#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "$0")/commons-az-resource-group.sh"

az_preconditions
resources_load_app

AZR_RG="$(get_resource_required ".app.${gAZ_STAGE}.rg.name")"
log "Checking Resource Group: '${AZR_RG}' ..."
if az group show \
--name "${AZR_RG}" \
>/dev/null 2>&1; then
    printf " ALREADY EXISTS."

    log "Deleting Resource Group: '${AZR_RG}' ..."
    printf "\n"
    az group delete \
        --name "${AZR_RG}" \
        --output none \
        --yes
        #--no-wait
    printf " DELETED."

    del_resource ".app.${gAZ_STAGE}.rg"
else
    printf " DOES NOT EXISTS!"
fi

log "DONE."