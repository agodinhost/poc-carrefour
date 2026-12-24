#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "$0")/azure-commons.sh"

az_preconditions
resources_load_rg

# resource name = AZR_APP_NAME + resource-type + AZR_STAGE
AZR_APPCONFIG="${AZR_APPCONFIG:-${AZR_APP_NAME}-appconfig-${AZR_STAGE}}"
set_resource_once ".app.${AZR_STAGE}.appconfig" "${AZR_APPCONFIG}"
---

# ---------------------------------------------------------------------------
VNET_NAME="${VNET_NAME:-${APP_NAME}-vnet-${ENVIRONMENT}}"
ADDRESS_PREFIX="10.0.0.0/16"                       # Faixa de IP da VNet.
SNET_APP_NAME="snet-app"                           # Subrede das Aplicações.
SNET_APP_PREFIX="10.0.1.0/24"                      # Faixa de IP da Subrede App.
SNET_PE_NAME="snet-pe"                             # Subrede de Private Endpoints.
SNET_PE_PREFIX="10.0.2.0/24"                       # Faixa de IP da Subrede PE.

log "==> Location: ${LOCATION}"
log "==> Resource Group: ${RESOURCE_GROUP}"

log "==> Creating the Virtual Network (VNet) ..."
az network vnet create \
  --resource-group "${RESOURCE_GROUP}" \
  --name "${VNET_NAME}" \
  --address-prefixes "${ADDRESS_PREFIX}" \
  --subnet-name "${SNET_APP_NAME}" \
  --subnet-prefixes "${SNET_APP_PREFIX}"

log "==> Creating the Private Endpoint Subnet ..."
az network vnet subnet create \
  --resource-group "${RESOURCE_GROUP}" \
  --vnet-name "${VNET_NAME}" \
  --name "${SNET_PE_NAME}" \
  --address-prefixes "${SNET_PE_PREFIX}"

log "DONE."