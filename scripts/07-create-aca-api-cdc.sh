#!/bin/bash
# ==============================================================================
# Script Name: 06-create-aca-api-worker.sh
# Description: Provisions Azure Container Apps (ACA) for api-lancamentos and
#              worker-consolidacao, Azure Container Registry (ACR), and ACA
#              Managed Environment with existence checks for all resources.
# ==============================================================================

set -e # Exit immediately if a command exits with a non-zero status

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
if az extension show --name containerapp &>/dev/null; then
    echo "Extension 'containerapp' is already installed. Upgrading..."
    az extension update --name containerapp --yes &>/dev/null || true
else
    echo "Installing extension 'containerapp'..."
    az extension add --name containerapp --yes
fi

echo ""
echo "=== [Step 2/8] Resource Group Verification ==="
if az group show --name "" &>/dev/null; then
    echo "Resource Group '' already exists. Skipping creation."
else
    echo "Creating Resource Group '' in location ''..."
    az group create --name "" --location ""
fi

echo ""
echo "=== [Step 3/8] Azure Container Registry (ACR) Verification ==="
if az acr show --name "" --resource-group "" &>/dev/null; then
    echo "Azure Container Registry '' already exists. Skipping creation."
else
    echo "Creating Azure Container Registry ''..."
    az acr create         --resource-group ""         --name ""         --sku Basic         --admin-enabled true         --location ""
fi

ACR_LOGIN_SERVER=

echo ""
echo "=== [Step 4/8] Log Analytics Workspace Verification ==="
if az monitor log-analytics workspace show --resource-group "" --workspace-name "" &>/dev/null; then
    echo "Log Analytics Workspace '' already exists."
else
    echo "Log Analytics Workspace '' does not exist. Creating..."
    az monitor log-analytics workspace create         --resource-group ""         --workspace-name ""         --location ""         --retention-time 7
fi

LOG_WORKSPACE_ID=

LOG_WORKSPACE_KEY=

echo ""
echo "=== [Step 5/8] Azure Container Apps Environment Verification ==="
if az containerapp env show --name "" --resource-group "" &>/dev/null; then
    echo "Container Apps Environment '' already exists. Skipping creation."
else
    echo "Creating Container Apps Environment ''..."
    az containerapp env create         --name ""         --resource-group ""         --location ""         --logs-workspace-id ""         --logs-workspace-key ""
fi

echo ""
echo "=== [Step 6/8] Container App:  (REST API) Verification ==="
if az containerapp show --name "" --resource-group "" &>/dev/null; then
    echo "Container App '' already exists. Skipping creation."
else
    echo "Creating Container App ''..."
    az containerapp create         --name ""         --resource-group ""         --environment ""         --image "mcr.microsoft.com/k8se/quickstart:latest"         --target-port 8080         --ingress external         --min-replicas 1         --max-replicas 10         --cpu 0.5         --memory 1.0Gi
fi

# Ensure System-Assigned Managed Identity is assigned
echo "Checking Managed Identity for ''..."
API_IDENTITY=""
if [ -n "" ] && [ "" != "null" ]; then
    echo "System-Assigned Managed Identity already assigned for '': "
else
    echo "Assigning System-Assigned Managed Identity for ''..."
    az containerapp identity assign         --name ""         --resource-group ""         --system-assigned
fi

echo ""
echo "=== [Step 7/8] Container App:  (Background Worker) Verification ==="
if az containerapp show --name "" --resource-group "" &>/dev/null; then
    echo "Container App '' already exists. Skipping creation."
else
    echo "Creating Container App ''..."
    az containerapp create         --name ""         --resource-group ""         --environment ""         --image "mcr.microsoft.com/k8se/quickstart:latest"         --ingress disabled         --min-replicas 0         --max-replicas 10         --cpu 0.5         --memory 1.0Gi
fi

# Ensure System-Assigned Managed Identity is assigned
echo "Checking Managed Identity for ''..."
WORKER_IDENTITY=""
if [ -n "" ] && [ "" != "null" ]; then
    echo "System-Assigned Managed Identity already assigned for '': "
else
    echo "Assigning System-Assigned Managed Identity for ''..."
    az containerapp identity assign         --name ""         --resource-group ""         --system-assigned
fi

# Link Container Registry
echo ""
echo "Configuring Container Registry access for Container Apps..."
az containerapp registry set     --name ""     --resource-group ""     --server ""     --identity system &>/dev/null || true

az containerapp registry set     --name ""     --resource-group ""     --server ""     --identity system &>/dev/null || true

echo ""
echo "=== [Step 8/8] Gathering Details for Final Summary ==="

API_FQDN="N/A"
API_IDENTITY="N/A"
API_OUTBOUND_IPS="N/A"

WORKER_IDENTITY="N/A"

echo ""
echo "=============================================================================="
echo "          AZURE CONTAINER APPS (ACA) DEPLOYMENT REPORT"
echo "=============================================================================="
echo ""
echo "Resource Group:               "
echo "Location:                     "
echo "Container Registry (ACR):     "
echo "Managed Environment (ACA):    "
echo ""
echo "------------------------------------------------------------------------------"
echo "1. CONTAINER APP:  (Spring Boot REST API)"
echo "------------------------------------------------------------------------------"
echo "  * Public URL (FQDN):          https://"
echo "  * Health Endpoint:            https:///actuator/health"
echo "  * Ingress:                    Enabled (External - Target Port 8080)"
echo "  * Auto-scaling:               1 min - 10 max replicas"
echo "  * Principal ID (Identity):    "
echo "  * Outbound Static IP:         "
echo ""
echo "------------------------------------------------------------------------------"
echo "2. CONTAINER APP:  (Async Background Worker)"
echo "------------------------------------------------------------------------------"
echo "  * Ingress:                    Disabled (Background Processing)"
echo "  * Auto-scaling:               0 min (Scale-to-Zero) - 10 max replicas"
echo "  * Principal ID (Identity):    "
echo "  * Monitored Topic:             (Subscription: )"
echo ""
echo "=============================================================================="
echo "          STEPS TO DEPLOY YOUR CUSTOM JAVA CONTAINER IMAGES"
echo "=============================================================================="
echo "1. Authenticate with Azure Container Registry:"
echo "   az acr login --name "
echo ""
echo "2. Build and push your API Java image:"
echo "   az acr build --registry  --image api-lancamentos:v1 ."
echo "   az containerapp update --name  --resource-group  --image /api-lancamentos:v1"
echo ""
echo "3. Build and push your Worker Java image:"
echo "   az acr build --registry  --image worker-consolidacao:v1 ."
echo "   az containerapp update --name  --resource-group  --image /worker-consolidacao:v1"
echo "=============================================================================="
