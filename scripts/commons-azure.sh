#--- #!/usr/bin/env bash
source "$(dirname "$0")/commons.sh"

# Fail fast on errors, unset variables, and pipeline failures.
set -euo pipefail

# Git Bash / MSYS rewrites arguments that look like Unix paths, which corrupts Azure
# resource IDs such as /subscriptions/<id>/resourceGroups/<rg>/... Pass them through verbatim.
export MSYS_NO_PATHCONV=1

resources_load_app() {
    gAZ_APP_NAME="$(get_resource_required '.app.name')"
    gAZ_LOCATION="$(get_resource_required '.app.region')"
    gAZ_STAGE="$(get_resource_required '.app.stage')"
    gAZ_TIER="$(get_resource_required '.app.tier')"
    log "${gAZ_APP_NAME} / ${gAZ_LOCATION} / ${gAZ_STAGE} / ${gAZ_TIER}."
}

resources_load_rg() {
    resources_load_app
    gAZ_RG="$(get_resource_required ".app.${gAZ_STAGE}.rg.name")"
    log "Resource Group: ${gAZ_RG}."
}

az_preconditions() {
    log 'Azure CLI installed?'
    if ! command -v az >/dev/null 2>&1; then
        printf ' NOPE!'
        error "The Azure CLI is not installed OR not on PATH"
    fi
    printf ' YES.'
    log 'Azure CLI logged in?'
    if ! az account show >/dev/null 2>&1; then
        printf ' NOPE!'
        error "The Azure CLI is not logged in. Run 'az login' first"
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
        error "The Azure Functions Core Tools is not installed"
    fi
    printf ' YES.'
    log "Azure Functions Core Tools: $("${FUNC}" --version | tail -1)"
}

# ---------------------------------------------------------------------------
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
    local NAMESPACE="${1}"
    local state

    log "Checking Azure Resource Provider: '${NAMESPACE}' ..."
    state=$(az provider show \
        --namespace "${NAMESPACE}" \
        --query "registrationState" \
        --output tsv) || return 1
    if [[ "${state}" == "Registered" ]]; then
        printf ' ALREADY REGISTERED.'
        return 0
    else
        printf ' NOT REGISTERED!'
    fi

    log "Registering Resource Provider: '${NAMESPACE}' ..."
    az provider register \
        --namespace "${NAMESPACE}" \
        --wait \
        --output none || return 1
    printf ' REGISTERED.'
}

# ---------------------------------------------------------------------------

az_resourcegroup_create() {
    local RG_NAME="${1}"
    log "Checking Resource Group: '${RG_NAME}' ..."
    if az group show --name "${RG_NAME}" >/dev/null 2>&1; then
        printf ' ALREADY EXISTS.'
    else
        printf ' DOES NOT EXISTS!'
        az_resource_provider_register "Microsoft.Resources"
        log "Creating Resource Group '${RG_NAME}' in '${gAZ_LOCATION}' ..."
        if ! az group create \
            --name "${RG_NAME}" \
            --location "${gAZ_LOCATION}" \
            --output none; then
            error "Failed to create Resource Group '${RG_NAME}' in '${gAZ_LOCATION}'"
        fi
        printf ' CREATED.'
    fi
}

# ---------------------------------------------------------------------------
# sku = standard OU premium, não tem free tier.
# pago conforme o uso.
az_keyvault_create() {
    local KV_NAME="${1}"
    log "Checking Key Vault: '${KV_NAME}' ..."
    if az keyvault show --name "${KV_NAME}" >/dev/null 2>&1; then
        printf ' ALREADY EXISTS.'
    else
        printf ' DOES NOT EXISTS!'
        az_resource_provider_register "Microsoft.KeyVault"
        log "Creating Key Vault '${KV_NAME}' in '${gAZ_LOCATION}' ..."
        if ! az keyvault create \
        --name "${KV_NAME}" \
        --resource-group "${gAZ_RG}" \
        --location "${gAZ_LOCATION}" \
        --sku standard \
        --enable-rbac-authorization true \
        --output none; then
            error "Failed to create Key Vault '${KV_NAME}' in '${gAZ_LOCATION}'"
        fi
        printf ' CREATED.'
    fi
}

# ---------------------------------------------------------------------------

az_appconfig_purge() {
    local APPCONFIG_NAME="${1}"
    log "Checking App Configuration STORE soft delete '${APPCONFIG_NAME}' ..."
    local deleted_location
    deleted_location="$(az appconfig list-deleted \
        --query "[?name=='${APPCONFIG_NAME}'].location | [0]" \
        -o tsv)"
    if [[ -n "${deleted_location}" ]]; then
        log "Purging App Configuration STORE '${APPCONFIG_NAME}' (${deleted_location}) ..."
        az appconfig purge \
            --name "${APPCONFIG_NAME}" \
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
    local APPCONFIG_NAME="${1}"
    local max_retries=15
    local retry_delay=90
    for ((i=1; i<=max_retries; i++)); do
        log "Creating the App Configuration STORE '${APPCONFIG_NAME}' in '${gAZ_LOCATION}' (attempt ${i}/${max_retries}) ..."
        if az appconfig create \
            --name "${APPCONFIG_NAME}" \
            --resource-group "${gAZ_RG}" \
            --location "${gAZ_LOCATION}" \
			      --sku "${gAZ_TIER}" \
            --output none; then
            printf ' CREATED.'
            return 0
        fi
        if [[ ${i} -lt ${max_retries} ]]; then
            echo "STORE not available yet, waiting ${retry_delay}s ..."
            sleep "${retry_delay}"
        fi
    done
    error "Failed to create App Configuration STORE '${APPCONFIG_NAME}' in '${gAZ_LOCATION}'" >&2
}

# Data-plane access for the current user (passwordless authentication)
az_appconfig_grant_access() {
    local APPCONFIG_NAME="${1}"
    local APPCONFIG_ROLE="${2}"

    local APPCONFIG_ID
    APPCONFIG_ID=$(az appconfig show \
        --name "${APPCONFIG_NAME}" \
        --resource-group "${gAZ_RG}" \
        --query id -o tsv)
    log "App Configuration ID: '${APPCONFIG_ID}'."

    local USER_ID
    USER_ID=$(az ad signed-in-user show --query id -o tsv 2>/dev/null || true)
    log "Signed-in user ID: '${USER_ID:-(not resolved)}'."

    if [[ -n "${USER_ID}" ]]; then
        log "Granting '${APPCONFIG_ROLE}' to the signed-in user ..."
        az role assignment create \
            --assignee "${USER_ID}" \
            --role "${APPCONFIG_ROLE}" \
            --scope "${APPCONFIG_ID}" \
            --output none 2>/dev/null || echo "  (role assignment already exists or could not be created)"
        printf ' GRANTED.'
    else
        warn "Skipping role assignment, could not resolve the signed-in user (service principal or managed identity login). Grant read access manually if needed."
    fi
}

az_appconfig_purge_and_create() {
    local APPCONFIG_NAME="${1}"
    log "Checking the App Configuration STORE: '${APPCONFIG_NAME}' ..."
    if az appconfig show --name "${APPCONFIG_NAME}" --resource-group "${gAZ_RG}" >/dev/null 2>&1; then
        printf " ALREADY EXISTS."
        exit 0
    else
        printf " DOES NOT EXISTS!"
        az_resource_provider_register "Microsoft.AppConfiguration"
        if az_appconfig_purge "${APPCONFIG_NAME}"; then
            echo "Waiting for STORE to become available..."
        fi
        az_appconfig_create "${APPCONFIG_NAME}"
        az_appconfig_grant_access "${APPCONFIG_NAME}" "App Configuration Data Reader"

        local APPCONFIG_ENDPOINT
        APPCONFIG_ENDPOINT=$(az appconfig show \
            --name "${APPCONFIG_NAME}" \
            --resource-group "${gAZ_RG}" \
            --query endpoint -o tsv)
        log "App Configuration ENDPOINT: '${APPCONFIG_ENDPOINT}'."
        set_resource ".app.${gAZ_STAGE}.appconfig.endpoint" "${APPCONFIG_ENDPOINT}"
    fi
}

# ---------------------------------------------------------------------------

# Validates the Azure Storage Account naming rules.
az_storageaccount_name_validate() {
    local SA_NAME="${1}"
    if [[ ! "${SA_NAME}" =~ ^[a-z0-9]{3,24}$ ]]; then
        error "Invalid Storage Account name: ${SA_NAME} - Use 3-24 lowercase letters or numbers only"
        return 1
    fi
}

# Generates a valid Azure Storage Account name.
# Format: <sanitized-app-name><random-suffix>
# Maximum length: 24 characters.
az_storageaccount_name_generate() {
    local APPNAME="${1}"

    # Generate an 4-character random suffix.
    local suffix
    suffix=""
    if command -v uuidgen >/dev/null 2>&1; then
        suffix="$(uuidgen | tr -d '-' | tr '[:upper:]' '[:lower:]' | cut -c1-4)"
    elif command -v openssl >/dev/null 2>&1; then
        suffix="$(openssl rand -hex 8 | cut -c1-4)"
    else
        suffix="$(date +%s%N | sha256sum | cut -c1-4)"
    fi

    # Convert to lowercase and remove invalid characters.
    local prefix
    prefix="$(printf '%s' "$APPNAME" |
        tr '[:upper:]' '[:lower:]' |
        tr -cd 'a-z0-9')"

    # Reserve 4 characters for the suffix.
    prefix="${prefix:0:20}"

    # Ensure the prefix is not empty.
    if [[ -z "$prefix" ]]; then
        prefix="st"
    fi

    local SA_NAME
    SA_NAME="${prefix}${suffix}"
    az_storageaccount_name_validate "${SA_NAME}"

    printf '%s%s\n' "$prefix" "$suffix"
}

az_storageaccount_create() {
    local SA_NAME="${1}"
    log "Checking the Azure Storage Account '${SA_NAME}' ..."
    if az storage account show \
    --resource-group "${gAZ_RG}" \
    --name "${SA_NAME}" \
    >/dev/null 2>&1; then
        printf ' ALREADY EXISTS.'
    else
        printf ' DOES NOT EXISTS!'
        az_resource_provider_register "Microsoft.Storage"
        log "Creating the Azure Storage Account '${SA_NAME}' in location '${gAZ_LOCATION}' ..."
        az storage account create \
            --resource-group "${gAZ_RG}" \
            --name "${SA_NAME}" \
            --location "${gAZ_LOCATION}" \
            --sku "Standard_LRS" \
            --kind "StorageV2" \
            --access-tier "Hot" \
            -o none
        printf ' CREATED.'
    fi
}

# ---------------------------------------------------------------------------

az_vnet_create() {
    local VNET_NAME="${1}"

    log "Checking the Virtual Network '${VNET_NAME}' ..."
    if az network vnet show \
    --resource-group "${gAZ_RG}" \
    --name "${VNET_NAME}" \
    >/dev/null 2>&1; then
        printf ' ALREADY EXISTS.'
    else
        printf ' DOES NOT EXISTS!'

        az_resource_provider_register "Microsoft.Network"

        local VNET_PREFIX SNET_APP_NAME SNET_APP_PREFIX
        VNET_PREFIX="$(get_parameter_opt "vnet.prefix")"
        SNET_APP_NAME="$(get_parameter_opt "vnet.snetAppName")"
        SNET_APP_PREFIX="$(get_parameter_opt "vnet.snetAppPrefix")"

        log "Creating the Virtual Network (VNet) ..."
        az network vnet create \
            --resource-group "${gAZ_RG}" \
            --name "${VNET_NAME}" \
            --address-prefixes "${VNET_PREFIX}" \
            --subnet-name "${SNET_APP_NAME}" \
            --subnet-prefixes "${SNET_APP_PREFIX}"
        printf ' CREATED.'

        local SNET_PE_NAME SNET_PE_PREFIX
        SNET_PE_NAME="$(get_parameter_opt "vnet.snetPeName")"
        SNET_PE_PREFIX="$(get_parameter_opt "vnet.snetPePrefix")"

        log "Creating the Private Endpoint Subnet ..."
        az network vnet subnet create \
            --resource-group "${gAZ_RG}" \
            --vnet-name "${VNET_NAME}" \
            --name "${SNET_PE_NAME}" \
            --address-prefixes "${SNET_PE_PREFIX}"
        printf ' CREATED.'

        set_resource ".app.${gAZ_STAGE}.vnet.name" "${VNET_NAME}"
    fi
}

az_servicebus_create() {
    local SBUS_NAME="${1}"

    log "Checking the Azure Service Bus '${SBUS_NAME}' ..."
    if az servicebus namespace show \
        --resource-group "${gAZ_RG}" \
        --name "${SBUS_NAME}" \
        >/dev/null 2>&1; then
        printf ' ALREADY EXISTS.'
    else
        printf ' DOES NOT EXISTS!'
        az_resource_provider_register "Microsoft.ServiceBus"
        log "Creating the Service Bus '${SBUS_NAME}' ..."
        az servicebus namespace create \
          --resource-group "${gAZ_RG}" \
          --name "${SBUS_NAME}" \
          --location "${gAZ_LOCATION}" \
          --sku Standard \
          --output none
        printf ' CREATED.'
        set_resource ".app.${gAZ_STAGE}.servicebus.name" "${SBUS_NAME}"

        local SBUS_TOPIC_DEF SBUS_TOPIC
        SBUS_TOPIC_DEF="${SBUS_NAME}-topic"
        SBUS_TOPIC="$(get_parameter_opt "servicebus.topic" "${SBUS_TOPIC_DEF}")"

        log "Checking the Azure Service Bus TOPIC '${SBUS_TOPIC}' ..."
        if az servicebus topic show \
            --resource-group "${gAZ_RG}" \
            --namespace-name "${SBUS_NAME}" \
            --name "${SBUS_TOPIC}" \
            >/dev/null 2>&1; then
            printf ' ALREADY EXISTS.'
        else
            printf ' DOES NOT EXISTS!'
            log "Creating the Service Bus TOPIC '${SBUS_TOPIC}' ..."
            az servicebus topic create \
              --resource-group "${gAZ_RG}" \
              --namespace-name "${SBUS_NAME}" \
              --name "${SBUS_TOPIC}" \
              --output none
            printf ' CREATED.'
            set_resource ".app.${gAZ_STAGE}.servicebus.topic" "${SBUS_TOPIC}"
        fi

        local SBUS_SUBSCRIPTION_DEF SBUS_SUBSCRIPTION
        SBUS_SUBSCRIPTION_DEF="${SBUS_NAME}-subscription"
        SBUS_SUBSCRIPTION="$(get_parameter_opt "servicebus.subscription" "${SBUS_SUBSCRIPTION_DEF}")"

        log "Checking the Azure Service Bus SUBSCRIPTION '${SBUS_SUBSCRIPTION}' ..."
        if az servicebus topic subscription show \
            --resource-group "${gAZ_RG}" \
            --namespace-name "${SBUS_NAME}" \
            --topic-name "${SBUS_TOPIC}" \
            --name "${SBUS_SUBSCRIPTION}" \
            >/dev/null 2>&1; then
            printf ' ALREADY EXISTS.'
        else
            printf ' DOES NOT EXISTS!'
            log "Creating the Service Bus SUBSCRIPTION '${SBUS_SUBSCRIPTION}' ..."
            az servicebus topic subscription create \
              --resource-group "${gAZ_RG}" \
              --namespace-name "${SBUS_NAME}" \
              --topic-name "${SBUS_TOPIC}" \
              --name "${SBUS_SUBSCRIPTION}" \
              --max-delivery-count 5 \
              --output none
            printf ' CREATED.'
            set_resource ".app.${gAZ_STAGE}.servicebus.subscription" "${SBUS_SUBSCRIPTION}"
        fi
    fi
}

az_cosmosdb_container_create() {
    local key="${1}"
    local json="${2}"
    local COSMOSDB_NAME="${3}"
    local COSMOSDB_DATABASE="${4}"
    local COSMOSDB_RG="${5}"

    local COSMOSDB_CONTAINER partitionKey ttl indexingPolicy lease

    COSMOSDB_CONTAINER="$(jq -r '.name' <<< "$json")"
    capacityMode="$(jq -r '.capacityMode' <<< "$json")" # propriedade do banco, não do container!
    partitionKey="$(jq -r '.partitionKeyPath' <<< "$json")"
    ttl="$(jq -r '.ttl' <<< "$json")"
    indexingMode="$(jq -r '.indexingMode' <<< "$json")"
    indexingPolicy="$(jq -r '.indexingPolicy' <<< "$json")"
    lease="$(jq -r '.lease' <<< "$json")"

    local args=(
        --name "${COSMOSDB_CONTAINER}"
        --account-name "${COSMOSDB_NAME}"
        --database-name "${COSMOSDB_DATABASE}"
        --resource-group "${gAZ_RG}"
        --partition-key-path "${partition_key}"
        --output none
    )
    # Configure throughput only when capacityMode is Provisioned (not Serverless).
    if [[ "${capacityMode}" != "serverless" ]]; then
        if [[ -n "${throughput}" ]]; then
            args+=(--throughput "${throughput}")
        fi
    fi
    # Configure TTL only when provided.
    if [[ -n "${ttl}" ]]; then
        args+=(--ttl "${ttl}")
    fi
    # Configure indexing mode when provided.
    if [[ -n "${indexingMode}" ]]; then
        args+=(--todo "@${indexingMode}")
    fi
    # Configure indexing only when provided.
    if [[ -n "${indexingPolicy}" ]]; then
        args+=(--idx "@${indexingPolicy}")
    fi
    az cosmosdb sql container create "${args[@]}"

    log "Checking the Cosmos DB ${key} '${COSMOSDB_CONTAINER}' ..."
    if az cosmosdb sql container show \
    --name "${COSMOSDB_CONTAINER}" \
    --database-name "${COSMOSDB_DATABASE}" \
    --account-name "${COSMOSDB_NAME}" \
    --resource-group "${COSMOSDB_RG}" \
    >/dev/null 2>&1; then
        printf ' ALREADY EXISTS.'
    else
        printf ' DOES NOT EXISTS!'
        log "Creating the Cosmos DB ${key} '${COSMOSDB_CONTAINER}' ..."
        printf "\n"
        az cosmosdb sql container create \
            --name "${COSMOSDB_CONTAINER}" \
            --database-name "${COSMOSDB_DATABASE}" \
            --account-name "${COSMOSDB_NAME}" \
            --resource-group "${COSMOSDB_RG}" \
            --partition-key-path "${partitionKey}" \
            --ttl "${ttl}" \
            --output none
        printf ' CREATED.'
        set_resource ".app.${gAZ_STAGE}.cosmosdb.database.containers.${key}" "${COSMOSDB_CONTAINER}"
    fi
}

az_cosmosdb_create() {
    local COSMOSDB_NAME="${1}"

    log "Checking the Azure Cosmos DB '${COSMOSDB_NAME}' ..."
    if az cosmosdb show \
    --name "${COSMOSDB_NAME}" \
    --resource-group "${gAZ_RG}" \
    >/dev/null 2>&1; then
        printf ' ALREADY EXISTS.'
    else
        printf ' DOES NOT EXISTS!'

        az_resource_provider_register "Microsoft.DocumentDB"

        log "Creating the Cosmos DB '${COSMOSDB_NAME}' ..."
        printf "\n"
        az cosmosdb create \
            --name "${COSMOSDB_NAME}" \
            --resource-group "${gAZ_RG}" \
            --locations regionName="${gAZ_LOCATION}" failoverPriority=0 isZoneRedundant=False \
            --enable-free-tier true \
            --capabilities EnableServerless \
            --default-consistency-level Session \
            --output none
        printf ' CREATED.'
        set_resource ".app.${gAZ_STAGE}.cosmosdb.name" "${COSMOSDB_NAME}"

        local COSMOSDB_DATABASE
        COSMOSDB_DATABASE="$(get_parameter_opt "cosmosdb.database.name")"

        log "Checking the Cosmos DB Database '${COSMOSDB_DATABASE}' ..."
        if az cosmosdb sql database show \
        --account-name "${COSMOSDB_NAME}" \
        --name "${COSMOSDB_DATABASE}" \
        --resource-group "${gAZ_RG}" \
        >/dev/null 2>&1; then
            printf ' ALREADY EXISTS.'
        else
            printf ' DOES NOT EXISTS!'
            log "Creating the Cosmos DB Database '${COSMOSDB_DATABASE}' ..."
            printf "\n"
            az cosmosdb sql database create \
                --account-name "${COSMOSDB_NAME}" \
                --name "${COSMOSDB_DATABASE}" \
                --resource-group "${gAZ_RG}" \
                --output none
            printf ' CREATED.'
            set_resource ".app.${gAZ_STAGE}.cosmosdb.database.name" "${COSMOSDB_DATABASE}"
        fi

        foreach_parameter \
            ".app.${gAZ_STAGE}.cosmosdb.database.containers" \
            az_cosmosdb_container_create \
            "${COSMOSDB_NAME}" \
            "${COSMOSDB_DATABASE}" \
            "${gAZ_RG}"
    fi
}

# EOF