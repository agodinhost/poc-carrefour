# Deletes function. Called by ../CloudBP.sh.
# Usage: bash CloudBP.sh azr delete function
source "$(dirname "${BASH_SOURCE[0]}")/commons/commons-az-function.sh"

az_preconditions
resources_load_rg

AZR_FUNCTION="$(az_get_resource "function.name")"
if [[ -z "${AZR_FUNCTION}" ]]; then
    log "Function App NOT FOUND in CloudBP-Resources.yaml - NOTHING TO DELETE"
else
    az_function_delete "${AZR_FUNCTION}"
fi

log "DONE."
