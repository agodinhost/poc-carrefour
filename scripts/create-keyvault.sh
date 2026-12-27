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

az_resource_not_created "keyvault.name" "Key Vault"

# resource name = gAZ_APP_NAME + resource-type + gAZ_STAGE
AZR_KV="${gAZ_APP_NAME}-keyvault-${gAZ_STAGE}"
log "Key Vault: ${AZR_KV}"
az_keyvault_create "${AZR_KV}"
az_set_resource_once "keyvault.name" "${AZR_KV}"

log "DONE."