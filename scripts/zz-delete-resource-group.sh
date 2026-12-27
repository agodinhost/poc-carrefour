#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "${0}")/commons-az-resource-group.sh"

az_preconditions
resources_load_app

AZR_RG="$(az_get_resource "rg.name")"
if [[ -z "${AZR_RG}" ]]; then
    log "Resource Group NOT FOUND in AZR-RESOURCES.yaml - NOTHING TO DELETE"
else
    az_resourcegroup_delete "${AZR_RG}"
fi

log "DONE."