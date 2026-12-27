#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "${0}")/commons-az-otel.sh"

az_preconditions
resources_load_rg

AZR_WORKSPACE="$(get_resource_required ".app.${gAZ_STAGE}.otel.workspace.name")"
AZR_APPINSIGHTS="$(get_resource_required ".app.${gAZ_STAGE}.otel.appInsights.name")"
az_otel_delete "${AZR_WORKSPACE}" "${AZR_APPINSIGHTS}"

log "DONE."
