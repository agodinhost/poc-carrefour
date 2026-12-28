# Deletes keyvault. Called by ../CloudBP.sh.
# Usage: bash CloudBP.sh azr delete keyvault
source "$(dirname "${BASH_SOURCE[0]}")/commons/commons-az-keyvault.sh"

az_preconditions
resources_load_rg

AZR_KEYVAULT="$(az_get_resource "keyvault.name")"
if [[ -z "${AZR_KEYVAULT}" ]]; then
    log "Key Vault NOT FOUND in CloudBP-Resources.yaml - NOTHING TO DELETE"
else
    az_keyvault_delete "${AZR_KEYVAULT}"
fi

log "DONE."
