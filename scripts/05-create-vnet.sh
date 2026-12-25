#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "$0")/commons-azure.sh"

az_preconditions
resources_load_rg

AZR_VNET="$(get_resource ".app.vnet.name.${gAZ_STAGE}")"
if [[ -n "${AZR_VNET}" ]]; then
    error "Virtual Network '${AZR_VNET}' ALREADY CREATED!"
fi

# resource name = gAZ_APP_NAME + resource-type + gAZ_STAGE
AZR_VNET="${gAZ_APP_NAME}-vnet-${gAZ_STAGE}"
log "Virtual Network: ${AZR_VNET}"
az_vnet_create "${AZR_VNET}"
set_resource_once ".app.vnet.name.${gAZ_STAGE}" "${AZR_VNET}"

log "DONE."