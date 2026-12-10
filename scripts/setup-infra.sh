#!/bin/bash
# ==============================================================================
# Script de Provisionamento de Infraestrutura - POC Banco Carrefour
# Compatível com Azure CLI no Windows (Git Bash / WSL / Terminal)
# ==============================================================================

set -e # Interrompe o script imediatamente se qualquer comando falhar

# ------------------------------------------------------------------------------
# 1. Definição de Variáveis do Ambiente
# ------------------------------------------------------------------------------
LOCATION="brazilsouth"                             # Região Azure (Brasil Sul)
RG_NAME="rg-poc-carrefour"                         # Resource Group especificado
VNET_NAME="vnet-poc-carrefour"                     # Nome da VNet
ADDRESS_PREFIX="10.0.0.0/16"                       # Faixa de IP da VNet
SNET_APP_NAME="snet-app"                           # Subrede das Aplicações
SNET_APP_PREFIX="10.0.1.0/24"                      # Faixa de IP da Subrede App
SNET_PE_NAME="snet-pe"                             # Subrede de Private Endpoints
SNET_PE_PREFIX="10.0.2.0/24"                       # Faixa de IP da Subrede PE

# Nomes únicos dos serviços PaaS
APPCONFIG_NAME="appcs-poc-carrefour"               # Azure App Configuration
LOG_ANALYTICS_NAME="log-poc-carrefour"             # Log Analytics Workspace
APP_INSIGHTS_NAME="appi-poc-carrefour"             # Application Insights

# Configurações do Cosmos DB
COSMOS_ACCOUNT_NAME="cosmos-poc-carrefour"         # Nome da Conta Cosmos DB (NoSQL)
COSMOS_DB_NAME="FluxoDeCaixaDB"                    # Nome da Base NoSQL

# Configurações do Service Bus
SERVICEBUS_NAME="sb-poc-carrefour"                 # Namespace do Service Bus
TOPIC_NAME="lancamentos-realizados"                # Tópico AMQP
SUB_NAME="sub-consolidacao"                        # Assinatura do Worker

echo "==> [1/6] Criando ou confirmando o Resource Group ($RG_NAME em $LOCATION)..."
az group create \
  --name $RG_NAME \
  --location $LOCATION

echo "==> [2/6] Criando a Rede Virtual (VNet) e Subredes isoladas..."
az network vnet create \
  --resource-group $RG_NAME \
  --name $VNET_NAME \
  --address-prefixes $ADDRESS_PREFIX \
  --subnet-name $SNET_APP_NAME \
  --subnet-prefixes $SNET_APP_PREFIX

az network vnet subnet create \
  --resource-group $RG_NAME \
  --vnet-name $VNET_NAME \
  --name $SNET_PE_NAME \
  --address-prefixes $SNET_PE_PREFIX

echo "==> [3/6] Provisionando Azure App Configuration..."
az appconfig create \
  --name $APPCONFIG_NAME \
  --resource-group $RG_NAME \
  --location $LOCATION \
  --sku Free

echo "==> [4/6] Provisionando a pilha de Observabilidade (Log Analytics & App Insights)..."
az monitor log-analytics workspace create \
  --resource-group $RG_NAME \
  --workspace-name $LOG_ANALYTICS_NAME \
  --location $LOCATION \
  --retention-time 7

LOG_ANALYTICS_ID=$(az monitor log-analytics workspace show \
  --resource-group $RG_NAME \
  --workspace-name $LOG_ANALYTICS_NAME \
  --query id -o tsv)

az monitor app-insights component create \
  --app $APP_INSIGHTS_NAME \
  --location $LOCATION \
  --resource-group $RG_NAME \
  --workspace $LOG_ANALYTICS_ID \
  --application-type web

echo "==> [5/6] Provisionando Azure Cosmos DB (NoSQL API Serverless) e Containers..."
az cosmosdb create \
  --name $COSMOS_ACCOUNT_NAME \
  --resource-group $RG_NAME \
  --locations regionName=$LOCATION failoverPriority=0 isZoneRedundant=False \
  --capabilities EnableServerless \
  --default-consistency-level Session

az cosmosdb sql database create \
  --account-name $COSMOS_ACCOUNT_NAME \
  --resource-group $RG_NAME \
  --name $COSMOS_DB_NAME

az cosmosdb sql container create \
  --account-name $COSMOS_ACCOUNT_NAME \
  --resource-group $RG_NAME \
  --database-name $COSMOS_DB_NAME \
  --name "Lancamentos" \
  --partition-key-path "/comercianteId" \
  --ttl 31536000

az cosmosdb sql container create \
  --account-name $COSMOS_ACCOUNT_NAME \
  --resource-group $RG_NAME \
  --database-name $COSMOS_DB_NAME \
  --name "SaldosDiarios" \
  --partition-key-path "/comercianteId" \
  --ttl 63072000

echo "==> [6/6] Provisionando Azure Service Bus (Tópico & Subscription)..."
az servicebus namespace create \
  --resource-group $RG_NAME \
  --name $SERVICEBUS_NAME \
  --location $LOCATION \
  --sku Standard

az servicebus topic create \
  --resource-group $RG_NAME \
  --namespace-name $SERVICEBUS_NAME \
  --name $TOPIC_NAME

az servicebus topic subscription create \
  --resource-group $RG_NAME \
  --namespace-name $SERVICEBUS_NAME \
  --topic-name $TOPIC_NAME \
  --name $SUB_NAME \
  --max-delivery-count 5

echo "=============================================================================="
echo " INFRAESTRUTURA DA POC CONCLUÍDA COM SUCESSO NO RG: $RG_NAME"
echo "=============================================================================="
