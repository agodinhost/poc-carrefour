# Deletes function. Called by ../azr.sh.
# Usage: bash azr.sh function delete
source "$(dirname "${BASH_SOURCE[0]}")/../commons-az-function.sh"

az_preconditions
resources_load_rg

AZR_FUNCTION="$(az_get_resource "function.name")"
if [[ -z "${AZR_FUNCTION}" ]]; then
    log "Function App NOT FOUND in AZR-RESOURCES.yaml - NOTHING TO DELETE"
else
    az_function_delete "${AZR_FUNCTION}"
fi

log "DONE."
