#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "${0}")/commons-az-otel.sh"

az_preconditions
resources_load_rg

AZR_WORKSPACE="$(get_resource ".app.${gAZ_STAGE}.otel.workspace.name")"
if [[ -n "${AZR_WORKSPACE}" ]]; then
    error "Log Analytics workspace '${AZR_WORKSPACE}' ALREADY CREATED"
fi

# resource name = gAZ_APP_NAME + resource-type + gAZ_STAGE
AZR_WORKSPACE="${gAZ_APP_NAME}-log-${gAZ_STAGE}"
AZR_APPINSIGHTS="${gAZ_APP_NAME}-appi-${gAZ_STAGE}"
log "Log Analytics workspace: ${AZR_WORKSPACE}"
log "Application Insights: ${AZR_APPINSIGHTS}"
az_otel_create "${AZR_WORKSPACE}" "${AZR_APPINSIGHTS}"

log "DONE."
