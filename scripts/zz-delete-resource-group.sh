#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "${0}")/commons-az-resource-group.sh"

az_preconditions
resources_load_app

AZR_RG="$(get_resource_required ".app.${gAZ_STAGE}.rg.name")"
az_resourcegroup_delete "${AZR_RG}"

log "DONE."