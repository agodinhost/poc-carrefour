#!/usr/bin/env bash
source "$(dirname "$0")/azure-commons.sh"

az_preconditions
resources_load_app

# resource name = AZR_APP_NAME + resource-type + AZR_STAGE
AZR_RG="${AZR_RG:-${AZR_APP_NAME}-rg-${AZR_STAGE}}"
set_resource_once ".app.${AZR_STAGE}.rg" "${AZR_RG}"
az_rg_create

log "DONE."