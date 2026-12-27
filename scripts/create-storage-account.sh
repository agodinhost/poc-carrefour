#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "${0}")/commons-az-storage-account.sh"

az_preconditions
resources_load_rg

az_resource_not_created "sa.name" "Storage Account"

# resource name = gAZ_APP_NAME + resource-type + gAZ_STAGE
AZR_TMP="${gAZ_APP_NAME}-${gAZ_STAGE}"
AZR_SA="$(az_storageaccount_name_generate "${AZR_TMP}")"
if [[ -z "${AZR_SA}" ]]; then
    error "Failed to generate a Storage Account NAME from '${AZR_TMP}'"
fi
log "Storage Account: ${AZR_SA}"
az_storageaccount_create "${AZR_SA}"
az_set_resource_once "sa.name" "${AZR_SA}"

log "DONE."