#!/usr/bin/env bash
#
# Deploys the worker function to Azure in one step.
#
#   ./worker/scripts/deploy-worker.sh
#
# The script does three things:
#   1. Checks that you are logged in to Azure.
#   2. Creates the Azure resources if they are missing (idempotent, see create-worker-azure-resources.sh).
#   3. Builds the function package with Gradle and sends it to the Function App.
#
# The deployment uses the Run-From-Package mode of the Core Tools: the zip goes to the
# Function App storage and the host loads it from there.

#
# Override the names with environment variables, for example:
#   FUNCTION_APP=my-worker RESOURCE_GROUP=my-rg ./worker/scripts/deploy-worker.sh
#
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
FUNCTION_APP="${FUNCTION_APP:-poc-carrefour-worker}"
RESOURCE_GROUP="${RESOURCE_GROUP:-poc-carrefour-rg-dev}"

# The Core Tools installer does not always add 'func' to the PATH.
FUNC="${FUNC:-func}"
if ! command -v "$FUNC" >/dev/null 2>&1; then
  for candidate in \
    "/c/Program Files/Microsoft/Azure Functions Core Tools/func.exe" \
    "/c/Program Files (x86)/Microsoft/Azure Functions Core Tools/func.exe"; do
    if [ -x "$candidate" ]; then
      FUNC="$candidate"
      break
    fi
  done
fi
if ! command -v "$FUNC" >/dev/null 2>&1; then
  echo "ERROR: 'func' (Azure Functions Core Tools) was not found. Install it first." >&2
  exit 1
fi
echo "Core Tools: $("$FUNC" --version | tail -1)"

# 1. Login check.
if ! az account show -o none 2>/dev/null; then
  echo "ERROR: you are not logged in. Run 'az login' first." >&2
  exit 1
fi
echo "Subscription: $(az account show --query name -o tsv)"

# 2. Resources: resource group, Cosmos DB container, Service Bus topic and subscription, Function App.
FUNCTION_APP="$FUNCTION_APP" RESOURCE_GROUP="$RESOURCE_GROUP" \
  "$ROOT/worker/scripts/create-worker-azure-resources.sh"

# 3. Build and deploy.
echo "Building the package"
"$ROOT/gradlew" -p "$ROOT" :worker:azureFunctionsPackage --console=plain

PACKAGE_DIR="$ROOT/worker/build/azure-functions/$FUNCTION_APP"
if [ ! -d "$PACKAGE_DIR" ]; then
  # The Gradle plugin names the folder after its 'appName' setting.
  PACKAGE_DIR="$(ls -d "$ROOT"/worker/build/azure-functions/*/ 2>/dev/null | head -1)"
  PACKAGE_DIR="${PACKAGE_DIR%/}"
fi
if [ -z "$PACKAGE_DIR" ] || [ ! -d "$PACKAGE_DIR" ]; then
  echo "ERROR: no package folder in worker/build/azure-functions." >&2
  exit 1
fi

# The keys belong to the Function App settings. Do not put them in the uploaded package.
rm -f "$PACKAGE_DIR/local.settings.json"

echo "Publishing $PACKAGE_DIR to $FUNCTION_APP"
cd "$PACKAGE_DIR"
"$FUNC" azure functionapp publish "$FUNCTION_APP" --no-build

echo
echo "Done. The code of the worker is in the Function App '$FUNCTION_APP'."
echo "Check the logs with:  az webapp log tail -n $FUNCTION_APP -g $RESOURCE_GROUP"
