#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "${BASH_SOURCE[0]}")/../../lib/commons.sh"

AZR_STAGE="${1:?Usage: <stage:dev|hml|prd>}"

[[ -z "${AZR_STAGE}" ]] && AZR_STAGE=dev
validate_stage "${AZR_STAGE}"

set_resource '.app.stage' "${AZR_STAGE}"

log "DONE."