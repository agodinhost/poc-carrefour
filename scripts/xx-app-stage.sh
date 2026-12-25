#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "$0")/azure-commons.sh"

AZR_STAGE="${1:?Usage: <stage:dev|hml|prd>}"

[[ -z "${AZR_STAGE}" ]] && AZR_STAGE=dev
case "${AZR_STAGE}" in
    dev|hml|prd)
        ;;
    *)
        error "Invalid Stage: '$AZR_STAGE'!"
        ;;
esac

set_resource '.app.stage' "${AZR_STAGE}"

resources_load_app

log "DONE."