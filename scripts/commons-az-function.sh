# Azure Function App functions.
source "$(dirname "${0}")/commons-az.sh"
# ---------------------------------------------------------------------------
#TODO: today we are creating ONE function - but the configuration should support more than one function.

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


#TODO: the parameters below should be loaded according to a configuration inside the AZR-PARAMETERS.yaml
az_function_parameters_create() {
    local FUNCTION_NAME="${1}"

    local SBUS_TOPIC SBUS_SUBSCRIPTION SBUS_CONNECTION
    #SBUS_NAME="$(az_get_resource_required "servicebus.name")"
    SBUS_TOPIC="$(az_get_resource_required "servicebus.topic")"
    SBUS_SUBSCRIPTION="$(az_get_resource_required "servicebus.subscription")"
    SBUS_CONNECTION="$(az_get_resource_required "servicebus.connection")"

    local COSMOSDB_ENDPOINT COSMOSDB_KEY COSMOSDB_DATABASE COSMOSDB_CONTAINER
    #COSMOSDB_NAME="$(az_get_resource_required "cosmosdb.name")"
    COSMOSDB_ENDPOINT="$(az_get_resource_required "cosmosdb.endpoint")"
    COSMOSDB_KEY="$(az_get_resource_required "cosmosdb.key")"
    COSMOSDB_DATABASE="$(az_get_resource_required "cosmosdb.database.name")"
    COSMOSDB_CONTAINER="$(az_get_resource_required "cosmosdb.database.containers.SaldosDiarios")"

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

az_function_create() {
    local FUNCTION_NAME="${1}"

    local RUNTIME RUNTIME_VERSION FUNCTIONS_VERSION OS_TYPE
    RUNTIME="$(get_parameter_opt "function.runtime" "java")"
    RUNTIME_VERSION="$(get_parameter_opt "function.runtimeVersion" "21")"
    FUNCTIONS_VERSION="$(get_parameter_opt "function.functionsVersion" "4")"
    OS_TYPE="$(get_parameter_opt "function.osType" "Linux")"

    local STORAGE_NAME
    STORAGE_NAME="$(az_get_resource_required "sa.name")"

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

        az_function_parameters_create "${FUNCTION_NAME}"
    fi
    az_set_resource "function.name" "${FUNCTION_NAME}"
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

        az_del_resource "function"
    else
        printf " DOES NOT EXISTS!"
    fi
}

# EOF
