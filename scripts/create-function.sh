#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "${0}")/commons-az-function.sh"

az_preconditions
resources_load_rg

AZR_FUNCTION="$(get_resource ".app.${gAZ_STAGE}.function.name")"
if [[ -n "${AZR_FUNCTION}" ]]; then
    error "Function App '${AZR_FUNCTION}' ALREADY CREATED"
fi

# resource name = gAZ_APP_NAME + resource-type + gAZ_STAGE
AZR_FUNCTION="${gAZ_APP_NAME}-function-${gAZ_STAGE}"
log "Function App: ${AZR_FUNCTION}"
az_function_create "${AZR_FUNCTION}"

log "DONE."
