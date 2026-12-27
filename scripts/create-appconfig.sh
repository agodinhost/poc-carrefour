#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "${0}")/commons-az-appconfig.sh"

az_preconditions
resources_load_rg

AZR_APPCONFIG="$(az_get_resource "appconfig.name")"
if [[ -n "${AZR_APPCONFIG}" ]]; then
    error "App Configuration '${AZR_APPCONFIG}' ALREADY CREATED"
fi

# resource name = gAZ_APP_NAME + resource-type + gAZ_STAGE
AZR_APPCONFIG="${gAZ_APP_NAME}-appconfig-${gAZ_STAGE}"
log "App Configuration: ${AZR_APPCONFIG}"
az_appconfig_purge_and_create "${AZR_APPCONFIG}"
az_set_resource_once "appconfig.name" "${AZR_APPCONFIG}"

log "DONE."