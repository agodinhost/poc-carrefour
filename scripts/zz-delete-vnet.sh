#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "${0}")/commons-az-vnet.sh"

az_preconditions
resources_load_rg

AZR_VNET="$(az_get_resource "vnet.name")"
if [[ -z "${AZR_VNET}" ]]; then
    log "Virtual Network NOT FOUND in AZR-RESOURCES.yaml - NOTHING TO DELETE"
else
    az_vnet_delete "${AZR_VNET}"
fi

log "DONE."