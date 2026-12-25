#!/usr/bin/env bash

AZR_APP_NAME="${1:-poc-carrefour}"
AZR_STAGE="${2:-dev}"

AZR_KV="${AZR_APP_NAME}-kv-${AZR_STAGE}"
AZR_RG="${AZR_APP_NAME}-rg-${AZR_STAGE}"

az keyvault delete \
    --name "${AZR_KV}" \
    --resource-group "${AZR_RG}"

az keyvault purge \
    --name "${AZR_KV}" \
    --location "${AZR_REGION}"
