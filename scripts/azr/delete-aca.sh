# Deletes aca. Called by ../CloudBP.sh.
# Usage: bash CloudBP.sh azr delete aca
source "$(dirname "${BASH_SOURCE[0]}")/commons/commons-az-aca.sh"

az_preconditions
resources_load_rg

AZR_ACA="$(az_get_resource "aca.environment.name")"
if [[ -z "${AZR_ACA}" ]]; then
    log "Container Apps Environment NOT FOUND in CloudBP-Resources.yaml - NOTHING TO DELETE"
else
    az_aca_delete "${AZR_ACA}"
fi

log "DONE."
