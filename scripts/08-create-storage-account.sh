#!/bin/bash
# ---------------------------------------------------------------------------
# Script de Provisionamento de Infraestrutura - POC Banco Carrefour
# Compatível com Azure CLI no Windows (Git Bash / WSL / Terminal)
# ---------------------------------------------------------------------------
source "$(dirname "$0")/azure-commons.sh"
az_preconditions
rg_create

# ---------------------------------------------------------------------------
# Storage account of the Function App. The name is global, so change it if it is taken.
# storage account = APP_NAME + resource-type + ENVIRONMENT
STORAGE_ACCOUNT="${STORAGE_ACCOUNT:-${APP_NAME}-sa-${ENVIRONMENT}}"

log "Checking the Azure Storage Account '${STORAGE_ACCOUNT}' ..."
if az storage account show \
    --resource-group "${RESOURCE_GROUP}" \
    --name "${STORAGE_ACCOUNT}" \
    >/dev/null 2>&1; then
    printf ' ALREADY EXISTS.'
else
    printf ' DOES NOT EXISTS!'

    ensure_resource_provider "Microsoft.Storage"

    validate_storage_account_name "${STORAGE_ACCOUNT}" || exit 1

    log "Creating the Azure Storage Account '${STORAGE_ACCOUNT}' in location '${LOCATION}' ..."
    az storage account create \
      --resource-group "${RESOURCE_GROUP}" \
      --name "${STORAGE_ACCOUNT}" \
      --location "${LOCATION}" \
      --sku "Standard_LRS" \
      --kind "StorageV2" \
      --access-tier "Hot" \
      -o none
    printf ' CREATED.'
fi

log "DONE."
