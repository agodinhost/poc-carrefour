#!/usr/bin/env bash
source "$(dirname "$0")/azure-commons.sh"

az_preconditions
resources_load_app

gAZ_RG="$(get_resource ".app.${gAZ_STAGE}.rg")"
if [[ -n "${gAZ_RG}" ]]; then
    error "Resource Group '${gAZ_RG}' ALREADY CREATED!"
fi

# resource name = AZR_APP_NAME + resource-type + AZR_STAGE
gAZ_RG="${gAZ_APP_NAME}-rg-${gAZ_STAGE}"
log "Resource Group: ${gAZ_RG}"
set_resource_once ".app.${gAZ_STAGE}.rg" "${gAZ_RG}"
az_rg_create

log "DONE."