# Deletes keyvault. Called by ../azr.sh.
# Usage: bash azr.sh keyvault delete
source "$(dirname "${BASH_SOURCE[0]}")/../commons-az-keyvault.sh"

az_preconditions
resources_load_rg

AZR_KEYVAULT="$(az_get_resource "keyvault.name")"
if [[ -z "${AZR_KEYVAULT}" ]]; then
    log "Key Vault NOT FOUND in AZR-RESOURCES.yaml - NOTHING TO DELETE"
else
    az_keyvault_delete "${AZR_KEYVAULT}"
fi

log "DONE."
