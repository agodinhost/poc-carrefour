#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "${0}")/commons-az-vnet.sh"

az_preconditions
resources_load_rg

az_resource_not_created "vnet.name" "Virtual Network"

# resource name = gAZ_APP_NAME + resource-type + gAZ_STAGE
AZR_VNET="${gAZ_APP_NAME}-vnet-${gAZ_STAGE}"
log "Virtual Network: ${AZR_VNET}"
az_vnet_create "${AZR_VNET}"

log "DONE."