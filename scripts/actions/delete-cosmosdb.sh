# Deletes cosmosdb. Called by ../azr.sh.
# Usage: bash azr.sh cosmosdb delete
source "$(dirname "${BASH_SOURCE[0]}")/../commons-az-cosmosdb.sh"

az_preconditions
resources_load_rg

AZR_COSMOSDB="$(az_get_resource "cosmosdb.name")"
if [[ -z "${AZR_COSMOSDB}" ]]; then
    log "CosmosDB NOT FOUND in AZR-RESOURCES.yaml - NOTHING TO DELETE"
else
    az_cosmosdb_delete "${AZR_COSMOSDB}"
fi

log "DONE."
