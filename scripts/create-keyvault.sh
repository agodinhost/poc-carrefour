#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "${0}")/commons-az-keyvault.sh"

az_preconditions
resources_load_rg

#case "${gAZ_STAGE}" in
#    dev|hml)
#        error "key vault not used in environment '${gAZ_STAGE}'."
#        ;;
#esac

AZR_KV="$(get_resource ".app.${gAZ_STAGE}.keyvault.name")"
if [[ -n "${AZR_KV}" ]]; then
    error "Key Vault '${AZR_KV}' ALREADY CREATED"
fi

# resource name = gAZ_APP_NAME + resource-type + gAZ_STAGE
AZR_KV="${gAZ_APP_NAME}-keyvault-${gAZ_STAGE}"
log "Key Vault: ${AZR_KV}"
az_keyvault_create "${AZR_KV}"
set_resource_once ".app.${gAZ_STAGE}.keyvault.name" "${AZR_KV}"

log "DONE."