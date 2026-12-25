#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------
source "$(dirname "$0")/commons-azure.sh"

az_preconditions
resources_load_rg

# resource name = AZR_APP_NAME + resource-type + AZR_STAGE
AZR_APPCONFIG="${AZR_APPCONFIG:-${AZR_APP_NAME}-appconfig-${AZR_STAGE}}"
set_resource_once ".app.${AZR_STAGE}.appconfig" "${AZR_APPCONFIG}"
---

# ------------------------------------------------------------------------------
# 1. Environment Variables Definition
# ------------------------------------------------------------------------------
LOCATION="brazilsouth"
RG_NAME="rg-poc-carrefour"

ACR_NAME="acrpoccarrefour"
ACA_ENV_NAME="aca-env-poc-carrefour"
LOG_WORKSPACE_NAME="log-poc-carrefour"

# Application Names
API_APP_NAME="api-lancamentos"
WORKER_APP_NAME="worker-consolidacao"

# Service Bus Configuration for Worker Scaling
SERVICEBUS_NAME="sb-poc-carrefour"
TOPIC_NAME="lancamentos-realizados"
SUB_NAME="sub-consolidacao"

echo "=== [Step 1/8] Checking Azure CLI Extensions ==="
if az extension show --name containerapp >/dev/null 2>&1; then
    echo "Extension 'containerapp' is already installed. Upgrading..."
    az extension update --name containerapp --yes >/dev/null 2>&1 || true
else
    echo "Installing extension 'containerapp'..."
    az extension add --name containerapp --yes
fi

echo ""
echo "=== [Step 2/8] Resource Group Verification ==="
if az group show --name "${RG_NAME}" >/dev/null 2>&1; then
    echo "Resource Group '${RG_NAME}' already exists. Skipping creation."
else
    echo "Creating Resource Group '${RG_NAME}' in location '${LOCATION}'..."
    az group create --name "${RG_NAME}" --location "${LOCATION}"
fi

echo ""
echo "=== [Step 3/8] Azure Container Registry (ACR) Verification ==="
if az acr show --name "${ACR_NAME}" --resource-group "${RG_NAME}" >/dev/null 2>&1; then
    echo "Azure Container Registry '${ACR_NAME}' already exists. Skipping creation."
else
    echo "Creating Azure Container Registry '${ACR_NAME}'..."
    az acr create \
        --resource-group "${RG_NAME}" \
        --name "${ACR_NAME}" \
        --sku Basic \
        --admin-enabled true \
        --location "${LOCATION}"
fi

ACR_LOGIN_SERVER="$(az acr show \
    --name "${ACR_NAME}" \
    --resource-group "${RG_NAME}" \
    --query loginServer \
    --output tsv)"

echo ""
echo "=== [Step 4/8] Log Analytics Workspace Verification ==="
if az monitor log-analytics workspace show \
    --resource-group "${RG_NAME}" \
    --workspace-name "${LOG_WORKSPACE_NAME}" >/dev/null 2>&1; then
    echo "Log Analytics Workspace '${LOG_WORKSPACE_NAME}' already exists."
else
    echo "Log Analytics Workspace '${LOG_WORKSPACE_NAME}' does not exist. Creating..."
    az monitor log-analytics workspace create \
        --resource-group "${RG_NAME}" \
        --workspace-name "${LOG_WORKSPACE_NAME}" \
        --location "${LOCATION}" \
        --retention-time 7
fi

LOG_WORKSPACE_ID="$(az monitor log-analytics workspace show \
    --resource-group "${RG_NAME}" \
    --workspace-name "${LOG_WORKSPACE_NAME}" \
    --query customerId \
    --output tsv)"

LOG_WORKSPACE_KEY="$(az monitor log-analytics workspace get-shared-keys \
    --resource-group "${RG_NAME}" \
    --workspace-name "${LOG_WORKSPACE_NAME}" \
    --query primarySharedKey \
    --output tsv)"

echo ""
echo "=== [Step 5/8] Azure Container Apps Environment Verification ==="
if az containerapp env show \
    --name "${ACA_ENV_NAME}" \
    --resource-group "${RG_NAME}" >/dev/null 2>&1; then
    echo "Container Apps Environment '${ACA_ENV_NAME}' already exists. Skipping creation."
else
    echo "Creating Container Apps Environment '${ACA_ENV_NAME}'..."
    az containerapp env create \
        --name "${ACA_ENV_NAME}" \
        --resource-group "${RG_NAME}" \
        --location "${LOCATION}" \
        --logs-workspace-id "${LOG_WORKSPACE_ID}" \
        --logs-workspace-key "${LOG_WORKSPACE_KEY}"
fi

echo ""
echo "=== [Step 6/8] Container App: ${API_APP_NAME} (REST API) Verification ==="
if az containerapp show \
    --name "${API_APP_NAME}" \
    --resource-group "${RG_NAME}" >/dev/null 2>&1; then
    echo "Container App '${API_APP_NAME}' already exists. Skipping creation."
else
    echo "Creating Container App '${API_APP_NAME}'..."
    az containerapp create \
        --name "${API_APP_NAME}" \
        --resource-group "${RG_NAME}" \
        --environment "${ACA_ENV_NAME}" \
        --image "mcr.microsoft.com/k8se/quickstart:latest" \
        --target-port 8080 \
        --ingress external \
        --min-replicas 1 \
        --max-replicas 10 \
        --cpu 0.5 \
        --memory 1.0Gi
fi

# Ensure System-Assigned Managed Identity is assigned
echo "Checking Managed Identity for '${API_APP_NAME}'..."
API_IDENTITY="$(az containerapp show \
    --name "${API_APP_NAME}" \
    --resource-group "${RG_NAME}" \
    --query identity.principalId \
    --output tsv 2>/dev/null || true)"
if [ -n "${API_IDENTITY}" ] && [ "${API_IDENTITY}" != "null" ]; then
    echo "System-Assigned Managed Identity already assigned for '${API_APP_NAME}': ${API_IDENTITY}"
else
    echo "Assigning System-Assigned Managed Identity for '${API_APP_NAME}'..."
    az containerapp identity assign \
        --name "${API_APP_NAME}" \
        --resource-group "${RG_NAME}" \
        --system-assigned
fi

echo ""
echo "=== [Step 7/8] Container App: ${WORKER_APP_NAME} (Background Worker) Verification ==="
if az containerapp show \
    --name "${WORKER_APP_NAME}" \
    --resource-group "${RG_NAME}" >/dev/null 2>&1; then
    echo "Container App '${WORKER_APP_NAME}' already exists. Skipping creation."
else
    echo "Creating Container App '${WORKER_APP_NAME}'..."
    az containerapp create \
        --name "${WORKER_APP_NAME}" \
        --resource-group "${RG_NAME}" \
        --environment "${ACA_ENV_NAME}" \
        --image "mcr.microsoft.com/k8se/quickstart:latest" \
        --ingress disabled \
        --min-replicas 0 \
        --max-replicas 10 \
        --cpu 0.5 \
        --memory 1.0Gi
fi

# Ensure System-Assigned Managed Identity is assigned
echo "Checking Managed Identity for '${WORKER_APP_NAME}'..."
WORKER_IDENTITY="$(az containerapp show \
    --name "${WORKER_APP_NAME}" \
    --resource-group "${RG_NAME}" \
    --query identity.principalId \
    --output tsv 2>/dev/null || true)"
if [ -n "${WORKER_IDENTITY}" ] && [ "${WORKER_IDENTITY}" != "null" ]; then
    echo "System-Assigned Managed Identity already assigned for '${WORKER_APP_NAME}': ${WORKER_IDENTITY}"
else
    echo "Assigning System-Assigned Managed Identity for '${WORKER_APP_NAME}'..."
    az containerapp identity assign \
        --name "${WORKER_APP_NAME}" \
        --resource-group "${RG_NAME}" \
        --system-assigned
fi

# Link Container Registry
echo ""
echo "Configuring Container Registry access for Container Apps..."
az containerapp registry set \
    --name "${API_APP_NAME}" \
    --resource-group "${RG_NAME}" \
    --server "${ACR_LOGIN_SERVER}" \
    --identity system >/dev/null 2>&1 || true

az containerapp registry set \
    --name "${WORKER_APP_NAME}" \
    --resource-group "${RG_NAME}" \
    --server "${ACR_LOGIN_SERVER}" \
    --identity system >/dev/null 2>&1 || true

echo ""
echo "=== [Step 8/8] Gathering Details for Final Summary ==="

API_FQDN="$(az containerapp show \
    --name "${API_APP_NAME}" \
    --resource-group "${RG_NAME}" \
    --query properties.configuration.ingress.fqdn \
    --output tsv 2>/dev/null || true)"
API_IDENTITY="$(az containerapp show \
    --name "${API_APP_NAME}" \
    --resource-group "${RG_NAME}" \
    --query identity.principalId \
    --output tsv 2>/dev/null || true)"
API_OUTBOUND_IPS="$(az containerapp show \
    --name "${API_APP_NAME}" \
    --resource-group "${RG_NAME}" \
    --query properties.outboundIpAddresses \
    --output tsv 2>/dev/null || true)"

WORKER_IDENTITY="$(az containerapp show \
    --name "${WORKER_APP_NAME}" \
    --resource-group "${RG_NAME}" \
    --query identity.principalId \
    --output tsv 2>/dev/null || true)"

API_FQDN="${API_FQDN:-N/A}"
API_IDENTITY="${API_IDENTITY:-N/A}"
API_OUTBOUND_IPS="${API_OUTBOUND_IPS:-N/A}"
WORKER_IDENTITY="${WORKER_IDENTITY:-N/A}"

echo ""
echo "=============================================================================="
echo "          AZURE CONTAINER APPS (ACA) DEPLOYMENT REPORT"
echo "=============================================================================="
echo ""
echo "Resource Group:               ${RG_NAME}"
echo "Location:                     ${LOCATION}"
echo "Container Registry (ACR):     ${ACR_LOGIN_SERVER}"
echo "Managed Environment (ACA):    ${ACA_ENV_NAME}"
echo ""
echo "------------------------------------------------------------------------------"
echo "1. CONTAINER APP: ${API_APP_NAME} (Spring Boot REST API)"
echo "------------------------------------------------------------------------------"
echo "  * Public URL (FQDN):          https://${API_FQDN}"
echo "  * Health Endpoint:            https://${API_FQDN}/actuator/health"
echo "  * Ingress:                    Enabled (External - Target Port 8080)"
echo "  * Auto-scaling:               1 min - 10 max replicas"
echo "  * Principal ID (Identity):    ${API_IDENTITY}"
echo "  * Outbound Static IP:         ${API_OUTBOUND_IPS}"
echo ""
echo "------------------------------------------------------------------------------"
echo "2. CONTAINER APP: ${WORKER_APP_NAME} (Async Background Worker)"
echo "------------------------------------------------------------------------------"
echo "  * Ingress:                    Disabled (Background Processing)"
echo "  * Auto-scaling:               0 min (Scale-to-Zero) - 10 max replicas"
echo "  * Principal ID (Identity):    ${WORKER_IDENTITY}"
echo "  * Monitored Topic:            ${SERVICEBUS_NAME}/${TOPIC_NAME} (Subscription: ${SUB_NAME})"
echo ""
echo "=============================================================================="
echo "          STEPS TO DEPLOY YOUR CUSTOM JAVA CONTAINER IMAGES"
echo "=============================================================================="
echo "1. Authenticate with Azure Container Registry:"
echo "   az acr login --name ${ACR_NAME}"
echo ""
echo "2. Build and push your API Java image:"
echo "   az acr build --registry ${ACR_NAME} --image ${API_APP_NAME}:v1 ."
echo "   az containerapp update --name ${API_APP_NAME} --resource-group ${RG_NAME} --image ${ACR_LOGIN_SERVER}/${API_APP_NAME}:v1"
echo ""
echo "3. Build and push your Worker Java image:"
echo "   az acr build --registry ${ACR_NAME} --image ${WORKER_APP_NAME}:v1 ."
echo "   az containerapp update --name ${WORKER_APP_NAME} --resource-group ${RG_NAME} --image ${ACR_LOGIN_SERVER}/${WORKER_APP_NAME}:v1"
echo "=============================================================================="
