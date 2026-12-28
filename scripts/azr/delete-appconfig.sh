# Deletes appconfig. Called by ../CloudBP.sh.
# Usage: bash CloudBP.sh azr delete appconfig
source "$(dirname "${BASH_SOURCE[0]}")/commons/commons-az-appconfig.sh"

az_preconditions
resources_load_rg

AZR_APPCONFIG="$(az_get_resource "appconfig.name")"
if [[ -z "${AZR_APPCONFIG}" ]]; then
    log "App Configuration NOT FOUND in CloudBP-Resources.yaml - NOTHING TO DELETE"
else
    az_appconfig_delete "${AZR_APPCONFIG}"
fi

log "DONE."
