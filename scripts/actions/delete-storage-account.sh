# Deletes storage-account. Called by ../azr.sh.
# Usage: bash azr.sh storage-account delete
source "$(dirname "${BASH_SOURCE[0]}")/../commons-az-storage-account.sh"

az_preconditions
resources_load_rg

AZR_SA="$(az_get_resource "sa.name")"
if [[ -z "${AZR_SA}" ]]; then
    log "Storage Account NOT FOUND in AZR-RESOURCES.yaml - NOTHING TO DELETE"
else
    az_storageaccount_delete "${AZR_SA}"
fi

log "DONE."
