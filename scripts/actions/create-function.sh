# Creates function. Called by ../azr.sh.
# Usage: bash azr.sh function create
source "$(dirname "${BASH_SOURCE[0]}")/../commons-az-function.sh"

az_preconditions
resources_load_rg

az_resource_not_created "function.name" "Function App"

# resource name = gAZ_APP_NAME + resource-type + gAZ_STAGE
AZR_FUNCTION="${gAZ_APP_NAME}-function-${gAZ_STAGE}"
log "Function App: ${AZR_FUNCTION}"
az_function_create "${AZR_FUNCTION}"

log "DONE."
