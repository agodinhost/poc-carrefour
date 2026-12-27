#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "${0}")/commons-az-servicebus.sh"

az_preconditions
resources_load_rg

AZR_SBUS="$(az_get_resource "servicebus.name")"
if [[ -z "${AZR_SBUS}" ]]; then
    log "Service Bus NOT FOUND in AZR-RESOURCES.yaml - NOTHING TO DELETE"
else
    az_servicebus_delete "${AZR_SBUS}"
fi

log "DONE."