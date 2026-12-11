#!/bin/bash
# ==============================================================================
# Script de Provisionamento de Infraestrutura - POC Banco Carrefour
# Compatível com Azure CLI no Windows (Git Bash / WSL / Terminal)
# see main.bicep
# ==============================================================================
set -euo pipefail

# Git Bash / MSYS rewrites arguments that look like Unix paths, which corrupts Azure
# resource IDs such as /subscriptions/<id>/resourceGroups/<rg>/... Pass them through verbatim.
export MSYS_NO_PATHCONV=1

ENVIRONMENT="${1:-${AZURE_ENVIRONMENT:-dev}}"
LOCATION="${AZURE_LOCATION:-brazilsouth}"

# APP_NAME + resource-type + ENVIRONMENT
APP_NAME="${APP_NAME:-poc-carrefour}"
RESOURCE_GROUP="${RESOURCE_GROUP:-$APP_NAME-rg-$ENVIRONMENT}"

# ---------------------------------------------------------------------------
# Preconditions
# ---------------------------------------------------------------------------
if ! command -v az >/dev/null 2>&1; then
    echo "Error: the Azure CLI ('az') is not installed or not on PATH." >&2
    exit 1
fi
echo "Azure CLI OK."

if ! az account show >/dev/null 2>&1; then
    echo "Error: not logged in. Run 'az login' first." >&2
    exit 1
fi
echo "Logged in into Azure OK."

# ---------------------------------------------------------------------------
# Resource group
# ---------------------------------------------------------------------------
if az group show --name "$RESOURCE_GROUP" >/dev/null 2>&1; then
    echo "Resource group '$RESOURCE_GROUP' already exists."
else
    echo "Creating resource group '$RESOURCE_GROUP' in '$LOCATION'..."
    az group create --name "$RESOURCE_GROUP" --location "$LOCATION" --output none
fi
echo "Resource group '$RESOURCE_GROUP' OK."

# ------------------------------------------------------------------------------
# 1. Definição de Variáveis do Ambiente
# ------------------------------------------------------------------------------
VNET_NAME="${VNET_NAME:-$APP_NAME-vnet-$ENVIRONMENT}"

ADDRESS_PREFIX="10.0.0.0/16"                       # Faixa de IP da VNet.
SNET_APP_NAME="snet-app"                           # Subrede das Aplicações.
SNET_APP_PREFIX="10.0.1.0/24"                      # Faixa de IP da Subrede App.
SNET_PE_NAME="snet-pe"                             # Subrede de Private Endpoints.
SNET_PE_PREFIX="10.0.2.0/24"                       # Faixa de IP da Subrede PE.

COSMOSDB_ACCOUNT="${COSMOSDB_ACCOUNT:-$APP_NAME-cosmosdb-$ENVIRONMENT}"    # Nome da Conta Cosmos DB (NoSQL).
COSMOSDB_NAME="API-Lancamentos"                                                # Nome da Base NoSQL.

SERVICEBUS_NAME="${SERVICEBUS_NAME:-$APP_NAME-servicebus-$ENVIRONMENT}"    # Configurações do Service Bus.
SERVICEBUS_TOPIC="topic-lancamentos"                                       # Tópico AMQP.
SERVICEBUS_SUBSCRIPTION="sub-consolidacao"                                 # Assinatura do Worker.

echo "==> [1/3] Criando a Rede Virtual (VNet) e Subredes isoladas..."
az network vnet create \
  --resource-group $RESOURCE_GROUP \
  --name $VNET_NAME \
  --address-prefixes $ADDRESS_PREFIX \
  --subnet-name $SNET_APP_NAME \
  --subnet-prefixes $SNET_APP_PREFIX

az network vnet subnet create \
  --resource-group $RESOURCE_GROUP \
  --vnet-name $VNET_NAME \
  --name $SNET_PE_NAME \
  --address-prefixes $SNET_PE_PREFIX

echo "==> [2/3] Provisionando Azure Cosmos DB (NoSQL API Serverless) e Containers..."
az cosmosdb create \
  --name $COSMOSDB_ACCOUNT \
  --resource-group $RESOURCE_GROUP \
  --locations regionName=$LOCATION failoverPriority=0 isZoneRedundant=False \
  --capabilities EnableServerless \
  --default-consistency-level Session

az cosmosdb sql database create \
  --account-name $COSMOSDB_ACCOUNT \
  --resource-group $RESOURCE_GROUP \
  --name $COSMOSDB_NAME

az cosmosdb sql container create \
  --account-name $COSMOSDB_ACCOUNT \
  --resource-group $RESOURCE_GROUP \
  --database-name $COSMOSDB_NAME \
  --name "Lancamentos" \
  --partition-key-path "/comercianteId" \
  --ttl 31536000

az cosmosdb sql container create \
  --account-name $COSMOSDB_ACCOUNT \
  --resource-group $RESOURCE_GROUP \
  --database-name $COSMOSDB_NAME \
  --name "SaldosDiarios" \
  --partition-key-path "/comercianteId" \
  --ttl 63072000

echo "==> [3/3] Provisionando Azure Service Bus (Tópico & Subscription)..."
az servicebus namespace create \
  --resource-group $RESOURCE_GROUP \
  --name $SERVICEBUS_NAME \
  --location $LOCATION \
  --sku Standard

az servicebus topic create \
  --resource-group $RESOURCE_GROUP \
  --namespace-name $SERVICEBUS_NAME \
  --name $SERVICEBUS_TOPIC

az servicebus topic subscription create \
  --resource-group $RESOURCE_GROUP \
  --namespace-name $SERVICEBUS_NAME \
  --topic-name $SERVICEBUS_TOPIC \
  --name $SERVICEBUS_SUBSCRIPTION \
  --max-delivery-count 5

## Nomes únicos dos serviços PaaS
#APPCONFIG_NAME="appcs-poc-carrefour"               # Azure App Configuration
#LOG_ANALYTICS_NAME="log-poc-carrefour"             # Log Analytics Workspace
#APP_INSIGHTS_NAME="appi-poc-carrefour"             # Application Insights

#echo "==> [3/6] Provisionando Azure App Configuration..."
#az appconfig create \
#  --name $APPCONFIG_NAME \
#  --resource-group $RESOURCE_GROUP \
#  --location $LOCATION \
#  --sku Free
#
#echo "==> [4/6] Provisionando a pilha de Observabilidade (Log Analytics & App Insights)..."
#az monitor log-analytics workspace create \
#  --resource-group $RESOURCE_GROUP \
#  --workspace-name $LOG_ANALYTICS_NAME \
#  --location $LOCATION \
#  --retention-time 7
#
#LOG_ANALYTICS_ID=$(az monitor log-analytics workspace show \
#  --resource-group $RESOURCE_GROUP \
#  --workspace-name $LOG_ANALYTICS_NAME \
#  --query id -o tsv)
#
#az monitor app-insights component create \
#  --app $APP_INSIGHTS_NAME \
#  --location $LOCATION \
#  --resource-group $RESOURCE_GROUP \
#  --workspace $LOG_ANALYTICS_ID \
#  --application-type web

echo "=============================================================================="
echo " INFRAESTRUTURA DA POC CONCLUÍDA COM SUCESSO NO RG: $RESOURCE_GROUP"
echo "=============================================================================="
