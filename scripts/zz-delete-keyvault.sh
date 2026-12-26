#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "$0")/commons-az-keyvault.sh"

az_preconditions
resources_load_rg

AZR_KEYVAULT="$(get_resource_required ".app.${gAZ_STAGE}.keyvault.name")"
log "Checking Key Vault: '${AZR_KEYVAULT}' ..."
if az keyvault show \
--name "${AZR_KEYVAULT}" \
--resource-group "${gAZ_RG}" \
>/dev/null 2>&1; then
    printf " ALREADY EXISTS."

    log "Deleting Key Vault: '${AZR_KEYVAULT}' ..."
    printf "\n"
    az keyvault delete \
        --name "${AZR_KEYVAULT}" \
        --resource-group "${gAZ_RG}" \
        --output none \
        --yes
    printf " DELETED."

    log "Purging Key Vault: '${AZR_KEYVAULT}' ..."
    printf "\n"
    az keyvault purge \
        --name "${AZR_KEYVAULT}" \
        --location "${gAZ_LOCATION}" \
        --output none
    printf " PURGED."

    del_resource ".app.${gAZ_STAGE}.keyvault"
else
    printf " DOES NOT EXISTS!"
fi

log "DONE."