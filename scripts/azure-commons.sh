#--- #!/usr/bin/env bash
source "$(dirname "$0")/commons.sh"

# Fail fast on errors, unset variables, and pipeline failures.
set -euo pipefail

# Git Bash / MSYS rewrites arguments that look like Unix paths, which corrupts Azure
# resource IDs such as /subscriptions/<id>/resourceGroups/<rg>/... Pass them through verbatim.
export MSYS_NO_PATHCONV=1

resources_load_app() {
    AZR_APP_NAME="$(get_resource_required '.app.name')"
    AZR_REGION="$(get_resource_required '.app.region')"
    AZR_STAGE="$(get_resource_required '.app.stage')"
    AZR_TIER="$(get_resource_required '.app.tier')"
    log "${AZR_APP_NAME} / ${AZR_REGION} / ${AZR_STAGE} / ${AZR_TIER}."
}

resources_load_rg() {
    resources_load_app
    AZR_RG="$(get_resource_required ".app.${AZR_STAGE}.rg")"
    log "Resource Group: ${AZR_RG}."
}

az_preconditions() {
    log 'Azure CLI installed?'
    if ! command -v az >/dev/null 2>&1; then
        printf ' NOPE!'
        error "The Azure CLI is not installed OR not on PATH."
    fi
    printf ' YES.'
    log 'Azure CLI logged in?'
    if ! az account show >/dev/null 2>&1; then
        printf ' NOPE!'
        error "The Azure CLI is not logged in. Run 'az login' first."
    fi
    printf ' YES.'
}

az_preconditions_func() {
    log 'Azure Functions Core Tools installed?'
    # The Core Tools installer does not always add 'func' to the PATH.
    FUNC="${FUNC:-func}"
    if ! command -v "${FUNC}" >/dev/null 2>&1; then
        for candidate in \
        "/c/Program Files/Microsoft/Azure Functions Core Tools/func.exe" \
        "/c/Program Files (x86)/Microsoft/Azure Functions Core Tools/func.exe"; do
            if [ -x "${candidate}" ]; then
                FUNC="${candidate}"
                break
            fi
        done
    fi
    if ! command -v "${FUNC}" >/dev/null 2>&1; then
        printf ' NOPE!'
        error "The Azure Functions Core Tools is not installed!"
        exit 1
    fi
    printf ' YES.'
    log "Azure Functions Core Tools: $("${FUNC}" --version | tail -1)"
}

az_rg_create() {
    log "Checking Resource Group: '${AZR_RG}' ..."
    if az group show --name "${AZR_RG}" >/dev/null 2>&1; then
        printf ' ALREADY EXISTS.'
    else
        printf ' DOES NOT EXISTS!'
        log "Creating Resource Group '${AZR_RG}' in '${AZR_REGION}' ..."
        if ! az group create \
            --name "${AZR_RG}" \
            --location "${AZR_REGION}" \
            --output none; then
            error "Failed to create Resource Group '${AZR_RG}' in '${AZR_REGION}'."
        fi
        printf ' CREATED.'
    fi
}

# Ensures that an Azure Resource Provider is registered.
# Registers the provider only when necessary.
#
# > RESOURCE_PROVIDERS=(
# >   "Microsoft.Storage"
# >   "Microsoft.DocumentDB"
# >   "Microsoft.ServiceBus"
# >   "Microsoft.App"
# >   "Microsoft.DBforPostgreSQL"
# > )
# > for provider in "${RESOURCE_PROVIDERS[@]}"; do
# >   az_resource_provider_register "${provider}" || exit 1
# > done
az_resource_provider_register() {
    local namespace="$1"
    local state

    log "Checking Azure Resource Provider: '${namespace}' ..."
    state=$(az provider show \
        --namespace "${namespace}" \
        --query "registrationState" \
        --output tsv) || return 1
    if [[ "${state}" == "Registered" ]]; then
        printf ' ALREADY REGISTERED.'
        return 0
    else
        printf ' NOT REGISTERED!'
    fi

    log "Registering Resource Provider: '${namespace}' ..."
    az provider register \
        --namespace "${namespace}" \
        --wait \
        --output none || return 1
    printf ' REGISTERED.'
}

# ---------------------------------------------------------------------------
# sku = standard OU premium, não tem free tier.
# pago conforme o uso.
az_keyvault_create() {
    log "Checking Key Vault: '${AZR_KV}' ..."
    if az keyvault show --name "${AZR_KV}" >/dev/null 2>&1; then
        printf ' ALREADY EXISTS.'
    else
        printf ' DOES NOT EXISTS!'
        log "Creating Key Vault '${AZR_KV}' in '${AZR_REGION}' ..."
        if ! az keyvault create \
        --name "${AZR_KV}" \
        --resource-group "${AZR_RG}" \
        --location "${AZR_REGION}" \
        --sku standard \
        --enable-rbac-authorization true \
        --output none; then
            error "Failed to create Key Vault '${AZR_RG}' in '${AZR_REGION}'."
        fi
        printf ' CREATED.'
    fi
}

# ---------------------------------------------------------------------------

az_appconfig_purge() {
    local deleted_location
    deleted_location="$(az appconfig list-deleted \
        --query "[?name=='${STORE}'].location | [0]" \
        -o tsv)"
    if [[ -n "${deleted_location}" ]]; then
        log "Purging soft-deleted App Configuration store '${STORE}' (${deleted_location}) ..."
        az appconfig purge \
            --name "${STORE}" \
            --location "${deleted_location}" \
            --yes
        printf ' PURGED.'
        return 0
    fi
    return 1
}

# sku = free, standard OU premium.
# --sku free - the cheapeast tier, throwaway store
# --sku standard - enables labels with more than a handful of keys and is the
# cheapest tier that fits normal use; switch to 'free' for a throwaway store.
# standard = pago mais ou menos por dias - no standard 2 semanas de uso batem +- R$ 100,00.
az_appconfig_create() {
    local max_retries=12
    local retry_delay=10
    for ((i=1; i<=max_retries; i++)); do
        log "Creating the App Configuration store '${STORE}' in '${AZR_REGION}' (attempt ${i}/${max_retries}) ..."
        if az appconfig create \
            --name "${STORE}" \
            --resource-group "${AZR_RG}" \
            --location "${AZR_REGION}" \
			      --sku "${PRICE_TIER}" \
            --output none; then
            printf ' CREATED.'
            return 0
        fi
        if [[ ${i} -lt ${max_retries} ]]; then
            echo "Store not available yet. Waiting ${retry_delay}s ..."
            sleep "${retry_delay}"
        fi
    done
    error "Failed to create App Configuration store '${STORE}' in '${AZR_REGION}'." >&2
}

# ---------------------------------------------------------------------------

# Validates the Azure Storage Account naming rules.
az_storageaccount_name_validate() {
    local name="$1"
    if [[ ! "$name" =~ ^[a-z0-9]{3,24}$ ]]; then
        error "Invalid Storage Account name: ${name} - Use 3-24 lowercase letters or numbers only!"
        return 1
    fi
}

# Generates a valid Azure Storage Account name.
# Format: <sanitized-app-name><random-suffix>
# Maximum length: 24 characters.
az_storageaccount_name_generate() {
    local app_name="$1"
    local suffix
    local prefix

    # Generate an 8-character random suffix.
    suffix=""
    if command -v uuidgen >/dev/null 2>&1; then
        suffix="$(uuidgen | tr -d '-' | tr '[:upper:]' '[:lower:]' | cut -c1-4)"
    elif command -v openssl >/dev/null 2>&1; then
        suffix="$(openssl rand -hex 8 | cut -c1-4)"
    else
        suffix="$(date +%s%N | sha256sum | cut -c1-4)"
    fi

    # Convert to lowercase and remove invalid characters.
    prefix="$(printf '%s' "$app_name" |
        tr '[:upper:]' '[:lower:]' |
        tr -cd 'a-z0-9')"

    # Reserve 8 characters for the suffix.
    prefix="${prefix:0:16}"

    # Ensure the prefix is not empty.
    if [[ -z "$prefix" ]]; then
        prefix="st"
    fi

    printf '%s%s\n' "$prefix" "$suffix"
}

az_storageaccount_create() {
    log "Checking the Azure Storage Account '${AZR_SA}' ..."
    if az storage account show \
    --resource-group "${AZR_RG}" \
    --name "${AZR_SA}" \
    >/dev/null 2>&1; then
        printf ' ALREADY EXISTS.'
    else
        printf ' DOES NOT EXISTS!'

        az_resource_provider_register "Microsoft.Storage"

        log "Creating the Azure Storage Account '${AZR_SA}' in location '${AZR_REGION}' ..."
        az storage account create \
            --resource-group "${AZR_RG}" \
            --name "${AZR_SA}" \
            --location "${AZR_REGION}" \
            --sku "Standard_LRS" \
            --kind "StorageV2" \
            --access-tier "Hot" \
            -o none
        printf ' CREATED.'
    fi
}
