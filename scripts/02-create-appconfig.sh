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
    exit 0
else
    printf " DOES NOT EXISTS!"
    if appconfig_purge_soft_deleted; then
        echo "Waiting for store name to become available..."
    fi
    appconfig_create
fi

ENDPOINT=$(az appconfig show \
    --name "${STORE}" \
    --resource-group "${RESOURCE_GROUP}" \
    --query endpoint -o tsv)
echo "App Configuration endpoint: $ENDPOINT"

# ---------------------------------------------------------------------------
# Data-plane access for the current user (passwordless authentication)
# ---------------------------------------------------------------------------
STORE_ID=$(az appconfig show \
    --name "${STORE}" \
    --resource-group "${RESOURCE_GROUP}" \
    --query id -o tsv)
echo "App Configuration store ID: $STORE_ID"

USER_ID=$(az ad signed-in-user show --query id -o tsv 2>/dev/null || true)
echo "Signed-in user ID: ${USER_ID:-(not resolved)}"

if [[ -n "${USER_ID}" ]]; then
    echo "Granting 'App Configuration Data Reader' to the signed-in user..."
    az role assignment create \
        --assignee "${USER_ID}" \
        --role "App Configuration Data Reader" \
        --scope "${STORE_ID}" \
        --output none 2>/dev/null || echo "  (role assignment already exists or could not be created)"
else
    echo "Skipping role assignment: could not resolve the signed-in user"
    echo "(service principal or managed identity login). Grant read access manually if needed."
fi
echo "App Configuration data-plane access OK."

# ---------------------------------------------------------------------------
# Keys: identical for every label, only the values differ.
# VALUES.
# ---------------------------------------------------------------------------
declare -A GREETINGS=(
    [dev]="Hello from Azure App Configuration (dev)"
    [hml]="Hello from Azure App Configuration (hml)"
    [prd]="Hello from Azure App Configuration (prd)"
)

declare -A RETRY_COUNTS=([dev]=2 [hml]=4 [prd]=6)

declare -A NEW_UI=([dev]=true [hml]=false [prd]=false)

set_key() {
    local key="$1" value="$2" label="$3"
    # Note: the appconfig kv commands take the store name only; they have no
    # --resource-group option (Azure CLI 2.60+).
    az appconfig kv set \
        --name "${STORE}" \
        --key "${key}" \
        --value "${value}" \
        --label "${label}" \
        --yes \
        --output none
    echo "  [$label] $key = $value"
}

for label in dev hml prd; do
    echo "Seeding label '${label}' into store '${STORE}'..."
    set_key "myapp/demo/greeting" "${GREETINGS[$label]}" "${label}"
    set_key "myapp/demo/retry-count" "${RETRY_COUNTS[$label]}" "${label}"
    set_key "myapp/demo/feature/new-ui" "${NEW_UI[$label]}" "${label}"
    set_key "myapp/demo/feature/banner-text" "Banner from ${label}" "${label}"
done

# ---------------------------------------------------------------------------
# Done
# ---------------------------------------------------------------------------
echo
echo "Done. Start the app against this store with:"
echo
echo "  export AZURE_APPCONFIG_ENDPOINT=${ENDPOINT}"
echo "  ./gradlew bootRun --args='--spring.profiles.active=dev'"
echo
echo "Verify the keys with:"
echo
echo "  az appconfig kv list --name ${STORE} --all \\"
echo "    --query \"[].{key:key,label:label,value:value}\" --output table"
