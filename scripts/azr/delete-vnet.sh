# Deletes vnet. Called by ../CloudBP.sh.
# Usage: bash CloudBP.sh azr delete vnet
source "$(dirname "${BASH_SOURCE[0]}")/commons/commons-az-vnet.sh"

az_preconditions
resources_load_rg

AZR_VNET="$(az_get_resource "vnet.name")"
if [[ -z "${AZR_VNET}" ]]; then
    log "Virtual Network NOT FOUND in CloudBP-Resources.yaml - NOTHING TO DELETE"
else
    az_vnet_delete "${AZR_VNET}"
fi

log "DONE."
