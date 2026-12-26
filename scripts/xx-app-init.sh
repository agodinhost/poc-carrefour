#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "${0}")/commons.sh"

#TODO: parameters from command line OR AZR-PARAMETERS.yaml
AZR_APP_NAME="${1:?Usage: <app-name> [stage:dev|hml|prd] [region:brazilsouth] [tier:Free]}"
AZR_STAGE="${2:-${AZR_STAGE:-dev}}"
AZR_REGION="${3:-${AZR_REGION:-brazilsouth}}"
AZR_TIER="${4:-${AZR_TIER:-Free}}"

[[ -z "${AZR_STAGE}" ]] && AZR_STAGE=dev
case "${AZR_STAGE}" in
    dev|hml|prd)
        ;;
    *)
        error "Invalid Stage: '${AZR_STAGE}'!"
        ;;
esac

set_resource_once '.app.name' "${AZR_APP_NAME}"
set_resource_once '.app.region' "${AZR_REGION}"
set_resource_once '.app.stage' "${AZR_STAGE}"
set_resource_once '.app.tier' "${AZR_TIER}"

log "AppName/ Region: ${AZR_APP_NAME} / ${AZR_REGION}."
log "Stage  / Tier  : ${AZR_STAGE} / ${AZR_TIER}."
log "DONE."