#!/bin/bash
# ---------------------------------------------------------------------------
# Script de Provisionamento de Infraestrutura - POC Banco Carrefour
# Compatível com Azure CLI no Windows (Git Bash / WSL / Terminal)
# ---------------------------------------------------------------------------
source "$(dirname "$0")/azure-commons.sh"
az_preconditions
rg_create

# ---------------------------------------------------------------------------
SERVICEBUS_NAME="${SERVICEBUS_NAME:-${APP_NAME}-servicebus-${ENVIRONMENT}}"
SERVICEBUS_TOPIC="topic-api-lancamentos"
SERVICEBUS_SUBSCRIPTION="subscription-worker-api-lancamentos"

log "Checking the Azure Service Bus NAMESPACE '${SERVICEBUS_NAME}' ..."
if az servicebus namespace show \
    --resource-group "${RESOURCE_GROUP}" \
    --name "${SERVICEBUS_NAME}" \
    >/dev/null 2>&1; then
    printf ' ALREADY EXISTS.'
else
    printf ' DOES NOT EXISTS!'
    log "Creating the Service Bus NAMESPACE '${SERVICEBUS_NAME}' ..."
    az servicebus namespace create \
      --resource-group "${RESOURCE_GROUP}" \
      --name "${SERVICEBUS_NAME}" \
      --location "${LOCATION}" \
      --sku Standard \
      --output none
    printf ' CREATED.'
fi

log "Checking the Azure Service Bus TOPIC '${SERVICEBUS_TOPIC}' ..."
if az servicebus topic show \
    --resource-group "${RESOURCE_GROUP}" \
    --namespace-name "${SERVICEBUS_NAME}" \
    --name "${SERVICEBUS_TOPIC}" \
    >/dev/null 2>&1; then
    printf ' ALREADY EXISTS.'
else
    printf ' DOES NOT EXISTS!'
    log "Creating the Service Bus TOPIC '${SERVICEBUS_TOPIC}' ..."
    az servicebus topic create \
      --resource-group "${RESOURCE_GROUP}" \
      --namespace-name "${SERVICEBUS_NAME}" \
      --name "${SERVICEBUS_TOPIC}" \
      --output none
    printf ' CREATED.'
fi

log "Checking the Azure Service Bus SUBSCRIPTION '${SERVICEBUS_SUBSCRIPTION}' ..."
if az servicebus topic subscription show \
    --resource-group "${RESOURCE_GROUP}" \
    --namespace-name "${SERVICEBUS_NAME}" \
    --topic-name "${SERVICEBUS_TOPIC}" \
    --name "${SERVICEBUS_SUBSCRIPTION}" \
    >/dev/null 2>&1; then
    printf ' ALREADY EXISTS.'
else
    printf ' DOES NOT EXISTS!'
    log "Creating the Service Bus SUBSCRIPTION '${SERVICEBUS_SUBSCRIPTION}' ..."
    az servicebus topic subscription create \
      --resource-group "${RESOURCE_GROUP}" \
      --namespace-name "${SERVICEBUS_NAME}" \
      --topic-name "${SERVICEBUS_TOPIC}" \
      --name "${SERVICEBUS_SUBSCRIPTION}" \
      --max-delivery-count 5 \
      --output none
    printf ' CREATED.'
fi

log 'DONE.'
