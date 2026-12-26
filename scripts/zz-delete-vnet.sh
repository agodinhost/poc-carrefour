#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "${0}")/commons-az-vnet.sh"

az_preconditions
resources_load_rg

AZR_VNET="$(get_resource_required ".app.${gAZ_STAGE}.vnet.name")"
az_vnet_delete "${AZR_VNET}"

log "DONE."