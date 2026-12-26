#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "$0")/commons-azure.sh"

az_preconditions
resources_load_rg

AZR_SBUS="$(get_resource ".app.${gAZ_STAGE}.servicebus.name")"
if [[ -n "${AZR_SBUS}" ]]; then
    error "Service Bus '${AZR_VNET}' ALREADY CREATED"
fi

# resource name = gAZ_APP_NAME + resource-type + gAZ_STAGE
AZR_SBUS="${gAZ_APP_NAME}-servicebus-${gAZ_STAGE}"
log "Service Bus: ${AZR_SBUS}"
az_servicebus_create "${AZR_SBUS}"
set_resource_once ".app.${gAZ_STAGE}.servicebus.name" "${AZR_VNET}"

log 'DONE.'
