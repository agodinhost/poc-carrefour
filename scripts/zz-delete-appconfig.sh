#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "${0}")/commons-az-appconfig.sh"

az_preconditions
resources_load_rg

AZR_APPCONFIG="$(get_resource_required ".app.${gAZ_STAGE}.appconfig.name")"
az_appconfig_delete "${AZR_APPCONFIG}"

log "DONE."
