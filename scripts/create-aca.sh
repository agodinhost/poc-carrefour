#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# Requires the Log Analytics workspace from create-otel.sh.
# ---------------------------------------------------------------------------
source "$(dirname "${0}")/commons-az-aca.sh"

az_preconditions
resources_load_rg

AZR_ACA="$(get_resource ".app.${gAZ_STAGE}.aca.environment.name")"
if [[ -n "${AZR_ACA}" ]]; then
    error "Container Apps Environment '${AZR_ACA}' ALREADY CREATED"
fi

# resource name = gAZ_APP_NAME + resource-type + gAZ_STAGE
AZR_ACA="${gAZ_APP_NAME}-aca-${gAZ_STAGE}"
log "Container Apps Environment: ${AZR_ACA}"
az_aca_create "${AZR_ACA}"

log "DONE."
