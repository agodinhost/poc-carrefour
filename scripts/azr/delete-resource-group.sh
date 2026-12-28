# Deletes resource-group. Called by ../CloudBP.sh.
# Usage: bash CloudBP.sh azr delete resource-group
source "$(dirname "${BASH_SOURCE[0]}")/commons/commons-az-resource-group.sh"

az_preconditions
resources_load_app

AZR_RG="$(az_get_resource "rg.name")"
if [[ -z "${AZR_RG}" ]]; then
    log "Resource Group NOT FOUND in CloudBP-Resources.yaml - NOTHING TO DELETE"
else
    az_resourcegroup_delete "${AZR_RG}"
fi

log "DONE."
