# Creates aca. Called by ../azr.sh.
# Usage: bash azr.sh aca create
# Requires the Log Analytics workspace. Run `bash azr.sh otel create` first.
source "$(dirname "${BASH_SOURCE[0]}")/../commons-az-aca.sh"

az_preconditions
resources_load_rg

az_resource_not_created "aca.environment.name" "Container Apps Environment"

# resource name = gAZ_APP_NAME + resource-type + gAZ_STAGE
AZR_ACA="${gAZ_APP_NAME}-aca-${gAZ_STAGE}"
log "Container Apps Environment: ${AZR_ACA}"
az_aca_create "${AZR_ACA}"

log "DONE."
