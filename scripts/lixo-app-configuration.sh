#!/bin/bash

set -e

################################################################################
# CONFIGURAÇÃO
################################################################################

RESOURCE_GROUP="rg-poc-carrefour"
LOCATION="brazilsouth"

APP_CONFIG_NAME="appcfg-poc-carrefour"

SYSTEM="poc-carrefour"
APPLICATION="finops-api"

################################################################################
# CRIAÇÃO DO RESOURCE GROUP
################################################################################

echo "Criando Resource Group..."

az group create \
  --name "${RESOURCE_GROUP}" \
  --location "${LOCATION}"

################################################################################
# CRIAÇÃO DO APP CONFIGURATION
################################################################################

echo "Criando Azure App Configuration..."

az appconfig create \
  --name "${APP_CONFIG_NAME}" \
  --resource-group "${RESOURCE_GROUP}" \
  --location "${LOCATION}" \
  --sku Standard

################################################################################
# TAGS
################################################################################

echo "Aplicando tags..."

RESOURCE_ID=$(
  az appconfig show \
    --name "${APP_CONFIG_NAME}" \
    --resource-group "${RESOURCE_GROUP}" \
    --query id \
    --output tsv
)

az tag create \
  --resource-id "${RESOURCE_ID}" \
  --tags \
    system=poc-carrefour \
    resource-type=appConfig

################################################################################
# FUNÇÃO AUXILIAR
################################################################################

create_kv() {

  ENVIRONMENT=$1
  PROPERTY=$2
  VALUE=$3

  echo "Criando ${ENVIRONMENT} -> ${PROPERTY}"

  az appconfig kv set \
    --name "${APP_CONFIG_NAME}" \
    --key "/${SYSTEM}/${APPLICATION}/${ENVIRONMENT}/${PROPERTY}" \
    --value "${VALUE}" \
    --yes \
    --output none
}

################################################################################
# DES
################################################################################

ENV=des

create_kv $ENV "application/name"                 "finops-api"

create_kv $ENV "observability/log-level"          "DEBUG"
create_kv $ENV "observability/tracing-enabled"    "true"
create_kv $ENV "observability/metrics-enabled"    "true"
create_kv $ENV "observability/sample-rate"        "1.0"

create_kv $ENV "cosmos/database"                  "finops"
create_kv $ENV "cosmos/container"                 "cost-center"
create_kv $ENV "cosmos/endpoint"                  "https://cosmos-des.documents.azure.com"

create_kv $ENV "actuator/health-details"          "always"

create_kv $ENV "resilience/connect-timeout-ms"    "3000"
create_kv $ENV "resilience/read-timeout-ms"       "10000"
create_kv $ENV "resilience/retry-max-attempts"    "3"

create_kv $ENV "security/cors-enabled"            "true"
create_kv $ENV "security/cors-allowed-origins"    "*"

create_kv $ENV "feature/new-dashboard"            "true"
create_kv $ENV "feature/export-excel"             "true"

create_kv $ENV "integration/customer-api/base-url" \
              "https://customer-api-des.carrefour.internal"

create_kv $ENV "integration/order-api/base-url" \
              "https://order-api-des.carrefour.internal"

################################################################################
# HML
################################################################################

ENV=hml

create_kv $ENV "application/name"                 "finops-api"

create_kv $ENV "observability/log-level"          "INFO"
create_kv $ENV "observability/tracing-enabled"    "true"
create_kv $ENV "observability/metrics-enabled"    "true"
create_kv $ENV "observability/sample-rate"        "1.0"

create_kv $ENV "cosmos/database"                  "finops"
create_kv $ENV "cosmos/container"                 "cost-center"
create_kv $ENV "cosmos/endpoint"                  "https://cosmos-hml.documents.azure.com"

create_kv $ENV "actuator/health-details"          "always"

create_kv $ENV "resilience/connect-timeout-ms"    "3000"
create_kv $ENV "resilience/read-timeout-ms"       "10000"
create_kv $ENV "resilience/retry-max-attempts"    "3"

create_kv $ENV "security/cors-enabled"            "true"
create_kv $ENV "security/cors-allowed-origins"    "*"

create_kv $ENV "feature/new-dashboard"            "true"
create_kv $ENV "feature/export-excel"             "false"

create_kv $ENV "integration/customer-api/base-url" \
              "https://customer-api-hml.carrefour.internal"

create_kv $ENV "integration/order-api/base-url" \
              "https://order-api-hml.carrefour.internal"

################################################################################
# PRD
################################################################################

ENV=prd

create_kv $ENV "application/name"                 "finops-api"

create_kv $ENV "observability/log-level"          "WARN"
create_kv $ENV "observability/tracing-enabled"    "true"
create_kv $ENV "observability/metrics-enabled"    "true"
create_kv $ENV "observability/sample-rate"        "0.10"

create_kv $ENV "cosmos/database"                  "finops"
create_kv $ENV "cosmos/container"                 "cost-center"
create_kv $ENV "cosmos/endpoint"                  "https://cosmos-prd.documents.azure.com"

create_kv $ENV "actuator/health-details"          "never"

create_kv $ENV "resilience/connect-timeout-ms"    "3000"
create_kv $ENV "resilience/read-timeout-ms"       "10000"
create_kv $ENV "resilience/retry-max-attempts"    "3"

create_kv $ENV "security/cors-enabled"            "true"
create_kv $ENV "security/cors-allowed-origins"    "https://portal.carrefour.com.br"

create_kv $ENV "feature/new-dashboard"            "true"
create_kv $ENV "feature/export-excel"             "false"

create_kv $ENV "integration/customer-api/base-url" \
              "https://customer-api.carrefour.internal"

create_kv $ENV "integration/order-api/base-url" \
              "https://order-api.carrefour.internal"

################################################################################
# RESUMO
################################################################################

echo ""
echo "============================================================"
echo "Azure App Configuration criado com sucesso"
echo "============================================================"
echo ""
echo "Resource Group : ${RESOURCE_GROUP}"
echo "App Config     : ${APP_CONFIG_NAME}"
echo ""
echo "Estrutura:"
echo "/poc-carrefour/finops-api/des"
echo "/poc-carrefour/finops-api/hml"
echo "/poc-carrefour/finops-api/prd"
echo ""