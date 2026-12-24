#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "$0")/azure-commons.sh"

az_preconditions
resources_load_rg

case "${AZ_STAGE}" in
    dev|hml)
        warn "key vault not used in environment '${AZ_STAGE}'." >&2
        ;;
esac

# ---------------------------------------------------------------------------

# resource name = AZR_APP_NAME + resource-type + AZR_STAGE
AZR_APPCONFIG="${AZR_APPCONFIG:-${AZR_APP_NAME}-appconfig-${AZR_STAGE}}"
set_resource_once ".app.${AZR_STAGE}.appconfig" "${AZR_APPCONFIG}"

echo "Creating key vaults ..."
az_keyvault_create dev
az_keyvault_create hml
az_keyvault_create prd

echo "Creating initial secrets..."

# ---------------------------------------------------------------------------
# dev
# ---------------------------------------------------------------------------
az keyvault secret set \
  --vault-name poc-carrefour-keyvault-dev \
  --name cosmos-primary-key \
  --value "ALTERAR-VALOR" \
  > /dev/null
az keyvault secret set \
  --vault-name poc-carrefour-keyvault-dev \
  --name customer-api-client-secret \
  --value "ALTERAR-VALOR" \
  > /dev/null

# ---------------------------------------------------------------------------
# hml
# ---------------------------------------------------------------------------
az keyvault secret set \
  --vault-name poc-carrefour-keyvault-hml \
  --name cosmos-primary-key \
  --value "ALTERAR-VALOR" \
  > /dev/null
az keyvault secret set \
  --vault-name poc-carrefour-keyvault-hml \
  --name customer-api-client-secret \
  --value "ALTERAR-VALOR" \
  > /dev/null

# ---------------------------------------------------------------------------
# prd
# ---------------------------------------------------------------------------
az keyvault secret set \
  --vault-name poc-carrefour-keyvault-prd \
  --name cosmos-primary-key \
  --value "ALTERAR-VALOR" \
  > /dev/null
az keyvault secret set \
  --vault-name poc-carrefour-keyvault-prd \
  --name customer-api-client-secret \
  --value "ALTERAR-VALOR" \
  > /dev/null

# ---------------------------------------------------------------------------
echo ""
echo "====================================================="
echo "Created Key Vaults and initial secrets for environments: dev, hml, prd"
echo "====================================================="
echo ""
echo "poc-carrefour-keyvault-dev"
echo "poc-carrefour-keyvault-hml"
echo "poc-carrefour-keyvault-prd"
echo ""
echo "Tags:"
echo "app_name=$APP_NAME"
echo "resource-type=keyVault"
echo "env=dev|hml|prd"
echo ""