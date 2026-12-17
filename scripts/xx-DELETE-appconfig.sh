#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# TODO: esse script ainda tem erros, ele falha silenciosamente se o usuário logado não tiver permissão de criar role assignments,
# e não cria a role assignment para o usuário logado se ele for um service principal ou managed identity. O script deve ser melhorado
# para lidar com esses casos.
#
# Creates everything the Azure profiles of this demo need, in one run:
#   1. the resource group (if missing)
#   2. the App Configuration store (if missing)
#   3. "App Configuration Data Reader" for the signed-in user (best effort)
#   4. every key the application reads, under the dev, hml and prd labels
#
# Idempotent: running it again only overwrites the values.
#
# Usage:
#   ./scripts/seed-appconfig.sh [store-name:appconfig-demo] [resource-group:rg-appconfig-demo] [location:brazilsouth]
#
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "$0")/azure-commons.sh"
az_preconditions
rg_create

# ---------------------------------------------------------------------------
# App Configuration store
# ---------------------------------------------------------------------------
STORE="${STORE:-${APP_NAME}-appconfig-${ENVIRONMENT}}"
log "Checking App Configuration store: '${STORE}' ..."
if az appconfig show --name "${STORE}" --resource-group "${RESOURCE_GROUP}" >/dev/null 2>&1; then
    printf " ALREADY EXISTS."

	log "Deleting App Configuration store: '${STORE}' ..."
	az appconfig delete \
	  --name "${STORE}" \
	  --resource-group "${RESOURCE_GROUP}" \
	  --yes
    printf " DELETED."

    if appconfig_purge_soft_deleted; then
        echo "Waiting for store name to become available..."
    fi
else
    printf " DOES NOT EXISTS!"
fi

# ---------------------------------------------------------------------------
# Done
# ---------------------------------------------------------------------------
log "Done."
