# Deletes appconfig. Called by ../azr.sh.
# Usage: bash azr.sh appconfig delete
source "$(dirname "${BASH_SOURCE[0]}")/../commons-az-appconfig.sh"

az_preconditions
resources_load_rg

AZR_APPCONFIG="$(az_get_resource "appconfig.name")"
if [[ -z "${AZR_APPCONFIG}" ]]; then
    log "App Configuration NOT FOUND in AZR-RESOURCES.yaml - NOTHING TO DELETE"
else
    az_appconfig_delete "${AZR_APPCONFIG}"
fi

log "DONE."
