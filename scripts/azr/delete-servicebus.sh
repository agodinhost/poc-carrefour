# Deletes servicebus. Called by ../CloudBP.sh.
# Usage: bash CloudBP.sh azr delete servicebus
source "$(dirname "${BASH_SOURCE[0]}")/commons/commons-az-servicebus.sh"

az_preconditions
resources_load_rg

AZR_SBUS="$(az_get_resource "servicebus.name")"
if [[ -z "${AZR_SBUS}" ]]; then
    log "Service Bus NOT FOUND in CloudBP-Resources.yaml - NOTHING TO DELETE"
else
    az_servicebus_delete "${AZR_SBUS}"
fi

log "DONE."
