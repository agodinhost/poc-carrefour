# Deletes aca. Called by ../azr.sh.
# Usage: bash azr.sh aca delete
source "$(dirname "${BASH_SOURCE[0]}")/../commons-az-aca.sh"

az_preconditions
resources_load_rg

AZR_ACA="$(az_get_resource "aca.environment.name")"
if [[ -z "${AZR_ACA}" ]]; then
    log "Container Apps Environment NOT FOUND in AZR-RESOURCES.yaml - NOTHING TO DELETE"
else
    az_aca_delete "${AZR_ACA}"
fi

log "DONE."
