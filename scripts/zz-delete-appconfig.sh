#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "$0")/commons-az-appconfig.sh"

az_preconditions
resources_load_rg

AZR_APPCONFIG="$(get_resource_required ".app.${gAZ_STAGE}.appconfig.name")"
log "Checking App Configuration STORE: '${AZR_APPCONFIG}' ..."
if az appconfig show \
--name "${AZR_APPCONFIG}" \
--resource-group "${gAZ_RG}" \
>/dev/null 2>&1; then
    printf " ALREADY EXISTS."

    log "Deleting App Configuration STORE: '${AZR_APPCONFIG}' ..."
    printf "\n"
    az appconfig delete \
        --name "${AZR_APPCONFIG}" \
        --resource-group "${gAZ_RG}" \
        --output none \
        --yes
    printf " DELETED."

    if az_appconfig_purge "${AZR_APPCONFIG}"; then
        echo "Waiting for STORE to become available ..."
    fi

    del_resource ".app.${gAZ_STAGE}.appconfig"
else
    printf " DOES NOT EXISTS!"
fi

log "DONE."
