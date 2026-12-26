#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "${0}")/commons-az-servicebus.sh"

az_preconditions
resources_load_rg

AZR_SBUS="$(get_resource_required ".app.${gAZ_STAGE}.servicebus.name")"
az_servicebus_delete "${AZR_SBUS}"

log "DONE."