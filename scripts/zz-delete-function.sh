#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "${0}")/commons-az-function.sh"

az_preconditions
resources_load_rg

AZR_FUNCTION="$(az_get_resource "function.name")"
if [[ -z "${AZR_FUNCTION}" ]]; then
    log "Function App NOT FOUND in AZR-RESOURCES.yaml - NOTHING TO DELETE"
else
    az_function_delete "${AZR_FUNCTION}"
fi

log "DONE."
