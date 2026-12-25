#!/usr/bin/env bash
source "$(dirname "$0")/azure-commons.sh"

az_preconditions
resources_load_rg

case "${gAZ_STAGE}" in
    dev|hml)
        error "key vault not used in environment '${gAZ_STAGE}'."
        ;;
esac

AZR_KV="$(get_resource ".app.${gAZ_STAGE}.kv")"
if [[ -n "${AZR_KV}" ]]; then
    error "Key Vault '${AZR_KV}' ALREADY CREATED!"
fi

# resource name = AZR_APP_NAME + resource-type + gAZ_STAGE
AZR_KV="${gAZ_APP_NAME}-kv-${gAZ_STAGE}"
log "Key Vault: ${AZR_KV}"
set_resource_once ".app.${gAZ_STAGE}.kv" "${AZR_KV}"
az_keyvault_create

log "DONE."