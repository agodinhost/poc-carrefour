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
    echo "Purging resource group '$RESOURCE_GROUP' ..."
    az group delete --name "$RESOURCE_GROUP" --yes --no-wait
    echo "Resource group '$RESOURCE_GROUP' OK."
else
    echo "Resource group '$RESOURCE_GROUP' in '$LOCATION' does not exists!"
fi
