#--- #!/usr/bin/env bash
# Azure Cosmos DB functions.
source "$(dirname "${0}")/commons-az.sh"
# ---------------------------------------------------------------------------

az_cosmosdb_container_create() {
    local key="${1}"
    local json="${2}"
    local COSMOSDB_NAME="${3}"
    local COSMOSDB_DATABASE="${4}"
    local COSMOSDB_RG="${5}"

    local COSMOSDB_CONTAINER partitionKey ttl indexingPolicy lease

    COSMOSDB_CONTAINER="$(jq -r '.name' <<< "${json}")"
    capacityMode="$(jq -r '.capacityMode' <<< "${json}")" # propriedade do banco, não do container!
    partitionKey="$(jq -r '.partitionKeyPath' <<< "${json}")"
    ttl="$(jq -r '.ttl' <<< "${json}")"
    indexingMode="$(jq -r '.indexingMode' <<< "${json}")"
    indexingPolicy="$(jq -r '.indexingPolicy' <<< "${json}")"
    lease="$(jq -r '.lease' <<< "${json}")"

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

az_cosmosdb_delete() {
    local COSMOSDB_NAME="${1}"
    log "Checking Cosmos DB: '${COSMOSDB_NAME}' ..."
    if az cosmosdb show \
        --name "${COSMOSDB_NAME}" \
        --resource-group "${gAZ_RG}" \
        >/dev/null 2>&1; then
        printf " ALREADY EXISTS."

        log "Deleting Cosmos DB: '${COSMOSDB_NAME}' ..."
        printf "\n"
        az cosmosdb delete \
            --name "${COSMOSDB_NAME}" \
            --resource-group "${gAZ_RG}" \
            --output none
        printf " DELETED."

        del_resource ".app.${gAZ_STAGE}.cosmosdb"
    else
        printf " DOES NOT EXISTS!"
    fi
}

# EOF
