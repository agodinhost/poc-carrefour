#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "$0")/azure-commons.sh"
case "${ENVIRONMENT}" in
    dev|hml)
        warn "key vault not used in environment '$ENVIRONMENT'." >&2
        ;;
esac
az_preconditions
rg_create

# ---------------------------------------------------------------------------
echo "Creating key vaults ..."
create_keyvault dev
create_keyvault hml
create_keyvault prd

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