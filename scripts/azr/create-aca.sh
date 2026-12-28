# Creates aca. Called by ../CloudBP.sh.
# Usage: bash CloudBP.sh azr create aca
# Requires the Log Analytics workspace. Run `bash CloudBP.sh azr create otel` first.
source "$(dirname "${BASH_SOURCE[0]}")/commons/commons-az-aca.sh"

az_preconditions
resources_load_rg

az_resource_not_created "aca.environment.name" "Container Apps Environment"

# resource name = gAZ_APP_NAME + resource-type + gAZ_STAGE
AZR_ACA="${gAZ_APP_NAME}-aca-${gAZ_STAGE}"
log "Container Apps Environment: ${AZR_ACA}"
az_aca_create "${AZR_ACA}"

log "DONE."
