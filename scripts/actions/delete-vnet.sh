# Deletes vnet. Called by ../azr.sh.
# Usage: bash azr.sh vnet delete
source "$(dirname "${BASH_SOURCE[0]}")/../commons-az-vnet.sh"

az_preconditions
resources_load_rg

AZR_VNET="$(az_get_resource "vnet.name")"
if [[ -z "${AZR_VNET}" ]]; then
    log "Virtual Network NOT FOUND in AZR-RESOURCES.yaml - NOTHING TO DELETE"
else
    az_vnet_delete "${AZR_VNET}"
fi

log "DONE."
