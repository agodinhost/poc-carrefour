#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "$0")/azure-commons.sh"

az_preconditions
resources_load_rg

AZR_SA="$(get_resource ".app.${AZR_STAGE}.sa")"
if [[ -n "${AZR_SA}" ]]; then
    error "Storage Account '${AZR_SA}' already created!"
fi

# storage account = APP_NAME + resource-type + ENVIRONMENT
AZR_TMP="${AZR_APP_NAME}-sa-${AZR_STAGE}"
AZR_SA="$(az_storageaccount_name_generate "${AZR_TMP}")"
if [[ -z "${AZR_SA}" ]]; then
    error "Failed to generate a Storage Account name from '${AZR_TMP}'!"
fi
log "Storage Account: ${AZR_SA}"
az_storageaccount_name_validate "${AZR_SA}"
set_resource_once ".app.${AZR_STAGE}.sa" "${AZR_SA}"
az_storageaccount_create

log "DONE."