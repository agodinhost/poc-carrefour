#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "$0")/commons-azure.sh"

az_preconditions
resources_load_rg

AZR_SBUS="$(get_resource_required ".app.${gAZ_STAGE}.servicebus.name")"
log "Checking Service Bus: '${AZR_SBUS}' ..."
if az appconfig show \
--name "${AZR_SBUS}" \
--resource-group "${gAZ_RG}" \
>/dev/null 2>&1; then
    printf " ALREADY EXISTS."

    log "Deleting Service Bus: '${AZR_SBUS}' ..."
    az appconfig delete \
      --name "${AZR_SBUS}" \
      --resource-group "${gAZ_RG}" \
      --yes
    printf " DELETED."

    if az_appconfig_purge "${AZR_SBUS}"; then
        echo "Waiting for STORE to become available ..."
    fi

    del_resource ".app.${gAZ_STAGE}.servicebus.name"
else
    printf " DOES NOT EXISTS!"
fi

log "DONE."
