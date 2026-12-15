#!/usr/bin/env bash
#
# Creates the Azure resources that the worker function needs:
#   - Cosmos DB account, database and the 'SaldosDiarios' container (partition key /comercianteId)
#   - Service Bus topic and the worker subscription
#   - Function App (Linux, Java 21) and its application settings
#
# The script is idempotent: it checks each resource first and keeps an existing one.
# The containers 'Lancamentos' and 'Lancamentos-leases' belong to the API and the change-feed,
# not to the worker, so they are not created here.
#
# Usage:
#   ./create-worker-azure-resources.sh
#   RESOURCE_GROUP=my-rg LOCATION=eastus2 ./create-worker-azure-resources.sh
#
# You must be logged in first:  az login
#
set -euo pipefail
az config set core.only_show_errors=true >/dev/null

# ---------------------------------------------------------------------------------------------
# Names. Override them with environment variables.
# ---------------------------------------------------------------------------------------------
RESOURCE_GROUP="${RESOURCE_GROUP:-poc-carrefour-rg-dev}"
LOCATION="${LOCATION:-brazilsouth}"
COSMOS_ACCOUNT="${COSMOS_ACCOUNT:-poc-carrefour-cosmosdb-dev}"
COSMOS_DATABASE="${COSMOS_DATABASE:-API-Lancamentos}"
SALDOS_CONTAINER="${SALDOS_CONTAINER:-SaldosDiarios}"
# 2 years, in seconds. The container deletes old balance documents by itself.
SALDOS_TTL="${SALDOS_TTL:-63072000}"
SB_NAMESPACE="${SB_NAMESPACE:-poc-carrefour-servicebus-dev}"
SB_TOPIC="${SB_TOPIC:-topic-api-lancamentos}"
SB_SUBSCRIPTION="${SB_SUBSCRIPTION:-subscription-worker-api-lancamentos}"
# The worker puts a message back in the queue on failure. After 5 deliveries it goes to the dead-letter queue.
SB_MAX_DELIVERY="${SB_MAX_DELIVERY:-5}"
FUNCTION_APP="${FUNCTION_APP:-poc-carrefour-worker}"
# Storage account of the Function App. The name is global, so change it if it is taken.
STORAGE_ACCOUNT="${STORAGE_ACCOUNT:-poccarrefourworker}"

echo "Resource group: $RESOURCE_GROUP   Location: $LOCATION"

# ---------------------------------------------------------------------------------------------
# 1. Resource group
# ---------------------------------------------------------------------------------------------
if [ "$(az group exists -n "$RESOURCE_GROUP")" != "true" ]; then
  echo "Creating resource group $RESOURCE_GROUP"
  az group create -n "$RESOURCE_GROUP" -l "$LOCATION" -o none
else
  echo "Resource group $RESOURCE_GROUP already exists"
fi

# ---------------------------------------------------------------------------------------------
# 2. Cosmos DB: account, database, 'SaldosDiarios' container
# ---------------------------------------------------------------------------------------------
if ! az cosmosdb show -n "$COSMOS_ACCOUNT" -g "$RESOURCE_GROUP" -o none 2>/dev/null; then
  echo "Creating Cosmos DB account $COSMOS_ACCOUNT (this takes some minutes)"
  az cosmosdb create -n "$COSMOS_ACCOUNT" -g "$RESOURCE_GROUP" \
    --locations regionName="$LOCATION" --kind GlobalDocumentDB -o none
else
  echo "Cosmos DB account $COSMOS_ACCOUNT already exists"
fi

if ! az cosmosdb sql database show -a "$COSMOS_ACCOUNT" -g "$RESOURCE_GROUP" -n "$COSMOS_DATABASE" -o none 2>/dev/null; then
  echo "Creating database $COSMOS_DATABASE"
  az cosmosdb sql database create -a "$COSMOS_ACCOUNT" -g "$RESOURCE_GROUP" -n "$COSMOS_DATABASE" -o none
else
  echo "Database $COSMOS_DATABASE already exists"
fi

if ! az cosmosdb sql container show -a "$COSMOS_ACCOUNT" -g "$RESOURCE_GROUP" \
       -d "$COSMOS_DATABASE" -n "$SALDOS_CONTAINER" -o none 2>/dev/null; then
  echo "Creating container $SALDOS_CONTAINER"
  az cosmosdb sql container create -a "$COSMOS_ACCOUNT" -g "$RESOURCE_GROUP" \
    -d "$COSMOS_DATABASE" -n "$SALDOS_CONTAINER" \
    -p /comercianteId --ttl "$SALDOS_TTL" -o none
else
  echo "Container $SALDOS_CONTAINER already exists"
fi

# ---------------------------------------------------------------------------------------------
# 3. Service Bus: namespace, topic, subscription
# ---------------------------------------------------------------------------------------------
if ! az servicebus namespace show -n "$SB_NAMESPACE" -g "$RESOURCE_GROUP" -o none 2>/dev/null; then
  echo "Creating Service Bus namespace $SB_NAMESPACE"
  az servicebus namespace create -n "$SB_NAMESPACE" -g "$RESOURCE_GROUP" -l "$LOCATION" --sku Standard -o none
else
  echo "Service Bus namespace $SB_NAMESPACE already exists"
fi

if ! az servicebus topic show -n "$SB_TOPIC" --namespace-name "$SB_NAMESPACE" -g "$RESOURCE_GROUP" -o none 2>/dev/null; then
  echo "Creating topic $SB_TOPIC"
  az servicebus topic create -n "$SB_TOPIC" --namespace-name "$SB_NAMESPACE" -g "$RESOURCE_GROUP" -o none
else
  echo "Topic $SB_TOPIC already exists"
fi

if ! az servicebus topic subscription show -n "$SB_SUBSCRIPTION" --topic-name "$SB_TOPIC" \
       --namespace-name "$SB_NAMESPACE" -g "$RESOURCE_GROUP" -o none 2>/dev/null; then
  echo "Creating subscription $SB_SUBSCRIPTION"
  az servicebus topic subscription create -n "$SB_SUBSCRIPTION" --topic-name "$SB_TOPIC" \
    --namespace-name "$SB_NAMESPACE" -g "$RESOURCE_GROUP" \
    --max-delivery-count "$SB_MAX_DELIVERY" -o none
else
  echo "Subscription $SB_SUBSCRIPTION already exists"
fi

# ---------------------------------------------------------------------------------------------
# 4. Storage account of the Function App
# ---------------------------------------------------------------------------------------------
if ! az storage account show -n "$STORAGE_ACCOUNT" -g "$RESOURCE_GROUP" -o none 2>/dev/null; then
  echo "Creating storage account $STORAGE_ACCOUNT"
  az storage account create -n "$STORAGE_ACCOUNT" -g "$RESOURCE_GROUP" -l "$LOCATION" \
    --sku Standard_LRS --kind StorageV2 -o none
else
  echo "Storage account $STORAGE_ACCOUNT already exists"
fi

# ---------------------------------------------------------------------------------------------
# 5. Function App (Linux, Java 21, Consumption)
# ---------------------------------------------------------------------------------------------
if ! az functionapp show -n "$FUNCTION_APP" -g "$RESOURCE_GROUP" -o none 2>/dev/null; then
  echo "Creating Function App $FUNCTION_APP"
  az functionapp create -n "$FUNCTION_APP" -g "$RESOURCE_GROUP" \
    --storage-account "$STORAGE_ACCOUNT" \
    --consumption-plan-location "$LOCATION" \
    --runtime java --runtime-version 21 --functions-version 4 \
    --os-type Linux -o none
else
  echo "Function App $FUNCTION_APP already exists"
fi

# ---------------------------------------------------------------------------------------------
# 6. Application settings of the Function App
#    The keys are read from Azure, so no secret is typed or stored in this file.
# ---------------------------------------------------------------------------------------------
echo "Reading the keys"
SB_CONNECTION="$(az servicebus namespace authorization-rule keys list \
  --namespace-name "$SB_NAMESPACE" -g "$RESOURCE_GROUP" -n RootManageSharedAccessKey \
  --query primaryConnectionString -o tsv)"
COSMOS_ENDPOINT="$(az cosmosdb show -n "$COSMOS_ACCOUNT" -g "$RESOURCE_GROUP" --query documentEndpoint -o tsv)"
COSMOS_KEY="$(az cosmosdb keys list -n "$COSMOS_ACCOUNT" -g "$RESOURCE_GROUP" --query primaryMasterKey -o tsv)"

echo "Setting the application settings"
az functionapp config appsettings set -n "$FUNCTION_APP" -g "$RESOURCE_GROUP" -o none --settings \
  "SERVICEBUS_CONNECTION=$SB_CONNECTION" \
  "SERVICEBUS_TOPIC=$SB_TOPIC" \
  "SERVICEBUS_WORKER_SUBSCRIPTION=$SB_SUBSCRIPTION" \
  "COSMOSDB_ENDPOINT=$COSMOS_ENDPOINT" \
  "COSMOSDB_KEY=$COSMOS_KEY" \
  "COSMOSDB_DATABASE=$COSMOS_DATABASE" \
  "COSMOSDB_SALDOS_CONTAINER=$SALDOS_CONTAINER"

echo
echo "Done."
echo "Next step: publish the code with  ./gradlew :worker:azureFunctionsDeploy"
echo "For local runs, put the same names in worker/local.settings.json (see local.settings.sample.json)."
