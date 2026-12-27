#--- #!/usr/bin/env bash
# Azure Function App functions.
source "$(dirname "${0}")/commons-az.sh"
# ---------------------------------------------------------------------------

az_function_create() {
    local FUNCTION_NAME="${1}"

    local STORAGE_NAME
    STORAGE_NAME="$(get_resource_required ".app.${gAZ_STAGE}.sa.name")"

    local RUNTIME RUNTIME_VERSION FUNCTIONS_VERSION OS_TYPE
    RUNTIME="$(get_parameter_opt "function.runtime" "java")"
    RUNTIME_VERSION="$(get_parameter_opt "function.runtimeVersion" "21")"
    FUNCTIONS_VERSION="$(get_parameter_opt "function.functionsVersion" "4")"
    OS_TYPE="$(get_parameter_opt "function.osType" "Linux")"

    log "Checking the Function App '${FUNCTION_NAME}' ..."
    if az functionapp show \
        --name "${FUNCTION_NAME}" \
        --resource-group "${gAZ_RG}" \
        >/dev/null 2>&1; then
        printf ' ALREADY EXISTS.'
    else
        printf ' DOES NOT EXISTS!'
        az_resource_provider_register "Microsoft.Web"
        log "Creating the Function App '${FUNCTION_NAME}' in '${gAZ_LOCATION}' ..."
        if ! az functionapp create \
            --name "${FUNCTION_NAME}" \
            --resource-group "${gAZ_RG}" \
            --storage-account "${STORAGE_NAME}" \
            --consumption-plan-location "${gAZ_LOCATION}" \
            --runtime "${RUNTIME}" \
            --runtime-version "${RUNTIME_VERSION}" \
            --functions-version "${FUNCTIONS_VERSION}" \
            --os-type "${OS_TYPE}" \
            --output none; then
            error "Failed to create the Function App '${FUNCTION_NAME}' in '${gAZ_LOCATION}'."
        fi
        printf ' CREATED.'
    fi
    set_resource ".app.${gAZ_STAGE}.function.name" "${FUNCTION_NAME}"

    local SBUS_NAME SBUS_TOPIC SBUS_SUBSCRIPTION SBUS_CONNECTION
    SBUS_NAME="$(get_resource_required ".app.${gAZ_STAGE}.servicebus.name")"
    SBUS_TOPIC="$(get_resource_required ".app.${gAZ_STAGE}.servicebus.topic")"
    SBUS_SUBSCRIPTION="$(get_resource_required ".app.${gAZ_STAGE}.servicebus.subscription")"

    log "Reading the Service Bus CONNECTION string of '${SBUS_NAME}' ..."
    SBUS_CONNECTION="$(az servicebus namespace authorization-rule keys list \
        --namespace-name "${SBUS_NAME}" \
        --resource-group "${gAZ_RG}" \
        --name RootManageSharedAccessKey \
        --query primaryConnectionString \
        --output tsv)"
    if [[ -z "${SBUS_CONNECTION}" ]]; then
        error "Could not read the Service Bus CONNECTION string of '${SBUS_NAME}'."
    fi
    printf ' OK.'

    local COSMOSDB_NAME COSMOSDB_DATABASE COSMOSDB_CONTAINER
    COSMOSDB_NAME="$(get_resource_required ".app.${gAZ_STAGE}.cosmosdb.name")"
    COSMOSDB_DATABASE="$(get_resource_required ".app.${gAZ_STAGE}.cosmosdb.database.name")"
    COSMOSDB_CONTAINER="$(get_resource_required ".app.${gAZ_STAGE}.cosmosdb.database.containers.SaldosDiarios")"

    local COSMOSDB_ENDPOINT COSMOSDB_KEY
    log "Reading the Cosmos DB ENDPOINT of '${COSMOSDB_NAME}' ..."
    COSMOSDB_ENDPOINT="$(az cosmosdb show \
        --name "${COSMOSDB_NAME}" \
        --resource-group "${gAZ_RG}" \
        --query documentEndpoint \
        --output tsv)"
    if [[ -z "${COSMOSDB_ENDPOINT}" ]]; then
        error "Could not read the Cosmos DB ENDPOINT of '${COSMOSDB_NAME}'."
    fi
    printf ' OK.'

    log "Reading the Cosmos DB KEY of '${COSMOSDB_NAME}' ..."
    COSMOSDB_KEY="$(az cosmosdb keys list \
        --name "${COSMOSDB_NAME}" \
        --resource-group "${gAZ_RG}" \
        --query primaryMasterKey \
        --output tsv)"
    if [[ -z "${COSMOSDB_KEY}" ]]; then
        error "Could not read the Cosmos DB KEY of '${COSMOSDB_NAME}'."
    fi
    printf ' OK.'

    log "Setting the Function App application settings ..."
    if ! az functionapp config appsettings set \
        --name "${FUNCTION_NAME}" \
        --resource-group "${gAZ_RG}" \
        --settings \
        "SERVICEBUS_CONNECTION=${SBUS_CONNECTION}" \
        "SERVICEBUS_TOPIC=${SBUS_TOPIC}" \
        "SERVICEBUS_WORKER_SUBSCRIPTION=${SBUS_SUBSCRIPTION}" \
        "COSMOSDB_ENDPOINT=${COSMOSDB_ENDPOINT}" \
        "COSMOSDB_KEY=${COSMOSDB_KEY}" \
        "COSMOSDB_DATABASE=${COSMOSDB_DATABASE}" \
        "COSMOSDB_SALDOS_CONTAINER=${COSMOSDB_CONTAINER}" \
        --output none; then
        error "Failed to set the application settings of the Function App '${FUNCTION_NAME}'."
    fi
    printf ' UPDATED.'
}

az_function_delete() {
    local FUNCTION_NAME="${1}"

    log "Checking the Function App: '${FUNCTION_NAME}' ..."
    if az functionapp show \
        --name "${FUNCTION_NAME}" \
        --resource-group "${gAZ_RG}" \
        >/dev/null 2>&1; then
        printf " ALREADY EXISTS."

        log "Deleting the Function App: '${FUNCTION_NAME}' ..."
        printf "\n"
        az functionapp delete \
            --name "${FUNCTION_NAME}" \
            --resource-group "${gAZ_RG}" \
            --output none
        printf " DELETED."

        del_resource ".app.${gAZ_STAGE}.function"
    else
        printf " DOES NOT EXISTS!"
    fi
}

# EOF
