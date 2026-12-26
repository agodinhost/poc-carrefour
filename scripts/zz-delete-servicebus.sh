#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "$0")/commons-az-servicebus.sh"

az_preconditions
resources_load_rg

AZR_SBUS="$(get_resource_required ".app.${gAZ_STAGE}.servicebus.name")"
log "Checking Service Bus: '${AZR_SBUS}' ..."
if az servicebus namespace show \
--name "${AZR_SBUS}" \
--resource-group "${gAZ_RG}" \
>/dev/null 2>&1; then
    printf " ALREADY EXISTS."

    log "Deleting Service Bus: '${AZR_SBUS}' ..."
    printf "\n"
    az servicebus namespace delete \
      --name "${AZR_SBUS}" \
      --resource-group "${gAZ_RG}" \
      --output none
    printf " DELETED."

    del_resource ".app.${gAZ_STAGE}.servicebus"
else
    printf " DOES NOT EXISTS!"
fi

log "DONE."