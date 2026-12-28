# Creates servicebus. Called by ../CloudBP.sh.
# Usage: bash CloudBP.sh azr create servicebus
source "$(dirname "${BASH_SOURCE[0]}")/commons/commons-az-servicebus.sh"

az_preconditions
resources_load_rg

az_resource_not_created "servicebus.name" "Service Bus"

# resource name = gAZ_APP_NAME + resource-type + gAZ_STAGE
AZR_SBUS="${gAZ_APP_NAME}-servicebus-${gAZ_STAGE}"
log "Service Bus: ${AZR_SBUS}"
az_servicebus_create "${AZR_SBUS}"

log 'DONE.'
