#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "${0}")/commons-az-keyvault.sh"

az_preconditions
resources_load_rg

AZR_KEYVAULT="$(get_resource_required ".app.${gAZ_STAGE}.keyvault.name")"
az_keyvault_delete "${AZR_KEYVAULT}"

log "DONE."