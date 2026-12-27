#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "${0}")/commons-az-aca.sh"

az_preconditions
resources_load_rg

AZR_ACA="$(get_resource_required ".app.${gAZ_STAGE}.aca.environment.name")"
az_aca_delete "${AZR_ACA}"

log "DONE."
