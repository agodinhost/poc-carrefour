#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "${0}")/commons-az-function.sh"

az_preconditions
resources_load_rg

AZR_FUNCTION="$(get_resource_required ".app.${gAZ_STAGE}.function.name")"
az_function_delete "${AZR_FUNCTION}"

log "DONE."
