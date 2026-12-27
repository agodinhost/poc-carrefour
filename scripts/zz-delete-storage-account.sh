#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "${0}")/commons-az-storage-account.sh"

az_preconditions
resources_load_rg

AZR_SA="$(az_get_resource "sa.name")"
if [[ -z "${AZR_SA}" ]]; then
    log "Storage Account NOT FOUND in AZR-RESOURCES.yaml - NOTHING TO DELETE"
else
    az_storageaccount_delete "${AZR_SA}"
fi

log "DONE."