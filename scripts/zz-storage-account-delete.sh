#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------

AZR_APP_NAME="${1:-poc-carrefour}"
AZR_STAGE="${2:-dev}"
AZR_RG="${AZR_APP_NAME}-rg-${AZR_STAGE}"
AZR_SA="${3:?Usage <app-name> <stage> <sa>}"

az storage account delete \
    --name "${AZR_SA}" \
    --resource-group "${AZR_RG}" \
    --yes \
    --output none