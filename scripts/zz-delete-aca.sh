#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "${0}")/commons-az-aca.sh"

az_preconditions
resources_load_rg

AZR_ACA="$(az_get_resource "aca.environment.name")"
if [[ -z "${AZR_ACA}" ]]; then
    log "Container Apps Environment NOT FOUND in AZR-RESOURCES.yaml - NOTHING TO DELETE"
else
    az_aca_delete "${AZR_ACA}"
fi

log "DONE."
