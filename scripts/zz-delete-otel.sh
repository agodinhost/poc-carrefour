#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "${0}")/commons-az-otel.sh"

az_preconditions
resources_load_rg

AZR_WORKSPACE="$(az_get_resource "otel.workspace.name")"
AZR_APPINSIGHTS="$(az_get_resource "otel.appInsights.name")"
if [[ -z "${AZR_WORKSPACE}" || -z "${AZR_APPINSIGHTS}" ]]; then
    log "Log Analytics workspace or Application Insights NOT FOUND in AZR-RESOURCES.yaml - NOTHING TO DELETE"
else
    az_otel_delete "${AZR_WORKSPACE}" "${AZR_APPINSIGHTS}"
fi

log "DONE."
