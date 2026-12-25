#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "$0")/azure-commons.sh"

az_preconditions
resources_load_rg

AZR_APPCONFIG="$(get_resource ".app.appconfig.name.${gAZ_STAGE}")"
if [[ -n "${AZR_APPCONFIG}" ]]; then
    error "App Configuration '${AZR_APPCONFIG}' ALREADY CREATED!"
fi

# resource name = gAZ_APP_NAME + resource-type + gAZ_STAGE
AZR_APPCONFIG="${gAZ_APP_NAME}-appconfig-${gAZ_STAGE}"
log "App Configuration: ${AZR_APPCONFIG}"
az_appconfig_purge_and_create "${AZR_APPCONFIG}"
set_resource_once ".app.appconfig.name.${gAZ_STAGE}" "${AZR_APPCONFIG}"

log "DONE."
