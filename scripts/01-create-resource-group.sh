#!/usr/bin/env bash
source "$(dirname "$0")/azure-commons.sh"

az_preconditions
resources_load_app

AZR_RG="$(get_resource ".app.${AZR_STAGE}.rg")"
if [[ -n "${AZR_RG}" ]]; then
    error "Resource Group '${AZR_RG}' already created!"
fi

# resource name = AZR_APP_NAME + resource-type + AZR_STAGE
AZR_RG="${AZR_APP_NAME}-rg-${AZR_STAGE}"
log "Resource Group: ${AZR_RG}"
set_resource_once ".app.${AZR_STAGE}.rg" "${AZR_RG}"
az_rg_create

log "DONE."