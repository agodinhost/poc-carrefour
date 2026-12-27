# Creates appconfig. Called by ../azr.sh.
# Usage: bash azr.sh appconfig create
source "$(dirname "${BASH_SOURCE[0]}")/../commons-az-appconfig.sh"

az_preconditions
resources_load_rg

az_resource_not_created "appconfig.name" "App Configuration"

# resource name = gAZ_APP_NAME + resource-type + gAZ_STAGE
AZR_APPCONFIG="${gAZ_APP_NAME}-appconfig-${gAZ_STAGE}"
log "App Configuration: ${AZR_APPCONFIG}"
az_appconfig_purge_and_create "${AZR_APPCONFIG}"
az_set_resource_once "appconfig.name" "${AZR_APPCONFIG}"

log "DONE."
