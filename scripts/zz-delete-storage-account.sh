#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "${0}")/commons-az-storage-account.sh"

az_preconditions
resources_load_rg

AZR_SA="$(get_resource_required ".app.${gAZ_STAGE}.sa.name")"
az_storageaccount_delete "${AZR_SA}"

log "DONE."