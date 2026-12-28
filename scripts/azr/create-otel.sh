# Creates otel. Called by ../CloudBP.sh.
# Usage: bash CloudBP.sh azr create otel
source "$(dirname "${BASH_SOURCE[0]}")/commons/commons-az-otel.sh"

az_preconditions
resources_load_rg

az_resource_not_created "otel.workspace.name" "Log Analytics workspace"

# resource name = gAZ_APP_NAME + resource-type + gAZ_STAGE
AZR_WORKSPACE="${gAZ_APP_NAME}-log-${gAZ_STAGE}"
AZR_APPINSIGHTS="${gAZ_APP_NAME}-appi-${gAZ_STAGE}"
log "Log Analytics workspace: ${AZR_WORKSPACE}"
log "Application Insights: ${AZR_APPINSIGHTS}"
az_otel_create "${AZR_WORKSPACE}" "${AZR_APPINSIGHTS}"

log "DONE."
