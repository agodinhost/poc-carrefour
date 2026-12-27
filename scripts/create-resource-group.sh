#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "${0}")/commons-az-resource-group.sh"

az_preconditions
resources_load_app

AZR_RG="$(az_get_resource "rg.name")"
if [[ -n "${AZR_RG}" ]]; then
    error "Resource Group '${AZR_RG}' ALREADY CREATED"
fi

# resource name = gAZ_APP_NAME + resource-type + gAZ_STAGE
AZR_RG="${gAZ_APP_NAME}-rg-${gAZ_STAGE}"
log "Resource Group: ${AZR_RG}"
az_resourcegroup_create "${AZR_RG}"
az_set_resource_once "rg.name" "${AZR_RG}"

log "DONE."