#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------

AZR_APP_NAME="${1:-poc-carrefour}"
AZR_STAGE="${2:-dev}"
AZR_RG="${AZR_APP_NAME}-rg-${AZR_STAGE}"
AZR_VNET="${AZR_APP_NAME}-vnet-${AZR_STAGE}"

az network vnet subnet delete \
    --resource-group "${AZR_RG}" \
    --vnet-name "${AZR_VNET}" \
    --name "snet-pe"

az network vnet delete \
    --resource-group "${AZR_RG}" \
    --name "${AZR_VNET}" \
