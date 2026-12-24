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
