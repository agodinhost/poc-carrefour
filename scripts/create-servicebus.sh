#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "${0}")/commons-az-servicebus.sh"

az_preconditions
resources_load_rg

az_resource_not_created "servicebus.name" "Service Bus"

# resource name = gAZ_APP_NAME + resource-type + gAZ_STAGE
AZR_SBUS="${gAZ_APP_NAME}-servicebus-${gAZ_STAGE}"
log "Service Bus: ${AZR_SBUS}"
az_servicebus_create "${AZR_SBUS}"

log 'DONE.'
