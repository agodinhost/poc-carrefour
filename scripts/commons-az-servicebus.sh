#--- #!/usr/bin/env bash
# Azure Service Bus functions.
source "$(dirname "${0}")/commons-az.sh"
# ---------------------------------------------------------------------------

az_servicebus_set_connection() {
    local SBUS_NAME="${1}"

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
    set_resource ".app.${gAZ_STAGE}.servicebus.connection" "${SBUS_CONNECTION}"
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
    fi
    set_resource ".app.${gAZ_STAGE}.servicebus.name" "${SBUS_NAME}"
    az_servicebus_set_connection "${SBUS_NAME}"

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
    fi
    set_resource ".app.${gAZ_STAGE}.servicebus.topic" "${SBUS_TOPIC}"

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
    fi
    set_resource ".app.${gAZ_STAGE}.servicebus.subscription" "${SBUS_SUBSCRIPTION}"
}

az_servicebus_delete() {
    local SBUS_NAME="${1}"
    log "Checking Service Bus: '${SBUS_NAME}' ..."
    if az servicebus namespace show \
        --name "${SBUS_NAME}" \
        --resource-group "${gAZ_RG}" \
        >/dev/null 2>&1; then
        printf " ALREADY EXISTS."

        log "Deleting Service Bus: '${SBUS_NAME}' ..."
        printf "\n"
        az servicebus namespace delete \
            --name "${SBUS_NAME}" \
            --resource-group "${gAZ_RG}" \
            --output none
        printf " DELETED."

        del_resource ".app.${gAZ_STAGE}.servicebus"
    else
        printf " DOES NOT EXISTS!"
    fi
}

# EOF
