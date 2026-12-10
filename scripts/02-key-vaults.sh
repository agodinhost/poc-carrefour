#!/bin/bash

set -e

################################################################################
# CONFIGURAÇÃO
################################################################################

RESOURCE_GROUP="rg-poc-carrefour"
LOCATION="brazilsouth"

SYSTEM="poc-carrefour"

################################################################################
# FUNÇÃO DE CRIAÇÃO
################################################################################

create_keyvault() {

  ENVIRONMENT=$1

  KEYVAULT_NAME="kv-poc-carrefour-${ENVIRONMENT}"

  echo ""
  echo "====================================================="
  echo "Criando ${KEYVAULT_NAME}"
  echo "====================================================="

  az keyvault create \
    --name "${KEYVAULT_NAME}" \
    --resource-group "${RESOURCE_GROUP}" \
    --location "${LOCATION}" \
    --enable-rbac-authorization true \
    --tags \
      system="${SYSTEM}" \
      env="${ENVIRONMENT}" \
      resource-type="keyVault"

  echo "Key Vault criado."
}

################################################################################
# DES
################################################################################

create_keyvault des

################################################################################
# HML
################################################################################

create_keyvault hml

################################################################################
# PRD
################################################################################

create_keyvault prd

################################################################################
# SEGREDOS INICIAIS (OPCIONAL)
################################################################################

echo ""
echo "Criando segredos iniciais..."

#
# DES
#

az keyvault secret set \
  --vault-name kv-poc-carrefour-des \
  --name cosmos-primary-key \
  --value "ALTERAR-VALOR" \
  > /dev/null

az keyvault secret set \
  --vault-name kv-poc-carrefour-des \
  --name customer-api-client-secret \
  --value "ALTERAR-VALOR" \
  > /dev/null

#
# HML
#

az keyvault secret set \
  --vault-name kv-poc-carrefour-hml \
  --name cosmos-primary-key \
  --value "ALTERAR-VALOR" \
  > /dev/null

az keyvault secret set \
  --vault-name kv-poc-carrefour-hml \
  --name customer-api-client-secret \
  --value "ALTERAR-VALOR" \
  > /dev/null

#
# PRD
#

az keyvault secret set \
  --vault-name kv-poc-carrefour-prd \
  --name cosmos-primary-key \
  --value "ALTERAR-VALOR" \
  > /dev/null

az keyvault secret set \
  --vault-name kv-poc-carrefour-prd \
  --name customer-api-client-secret \
  --value "ALTERAR-VALOR" \
  > /dev/null

################################################################################
# RESUMO
################################################################################

echo ""
echo "====================================================="
echo "KEY VAULTS CRIADOS"
echo "====================================================="
echo ""
echo "kv-poc-carrefour-des"
echo "kv-poc-carrefour-hml"
echo "kv-poc-carrefour-prd"
echo ""
echo "Tags:"
echo "system=poc-carrefour"
echo "resource-type=keyVault"
echo "env=des|hml|prd"
echo ""