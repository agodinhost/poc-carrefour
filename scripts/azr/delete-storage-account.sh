# Deletes storage-account. Called by ../CloudBP.sh.
# Usage: bash CloudBP.sh azr delete storage-account
source "$(dirname "${BASH_SOURCE[0]}")/commons/commons-az-storage-account.sh"

az_preconditions
resources_load_rg

AZR_SA="$(az_get_resource "sa.name")"
if [[ -z "${AZR_SA}" ]]; then
    log "Storage Account NOT FOUND in CloudBP-Resources.yaml - NOTHING TO DELETE"
else
    az_storageaccount_delete "${AZR_SA}"
fi

log "DONE."
