# Fail fast on errors, unset variables, and pipeline failures.
set -euo pipefail

# Git Bash / MSYS rewrites arguments that look like Unix paths, which corrupts Azure
# resource IDs such as /subscriptions/<id>/resourceGroups/<rg>/... Pass them through verbatim.
export MSYS_NO_PATHCONV=1

error() { printf '\n\tERROR: %s' "$*" >&2; exit 1; }
warn() { printf '\n\tWARNING: %s' "$*" >&2; }
log() { printf '\n==> %s' "$*"; }

ENVIRONMENT="${1:-${AZURE_ENVIRONMENT:-dev}}"
[[ -z "${ENVIRONMENT}" ]] && ENVIRONMENT=dev
case "${ENVIRONMENT}" in
    dev|hml|prd)
        ;;
    *)
        error "Error: invalid environment '$ENVIRONMENT'." >&2
        ;;
esac

LOCATION="${AZURE_LOCATION:-brazilsouth}"
PRICE_TIER="${PRICE_TIER:-Free}"

# resource name = APP_NAME + resource-type + ENVIRONMENT
APP_NAME="${APP_NAME:-poc-carrefour}"
RESOURCE_GROUP="${RESOURCE_GROUP:-${APP_NAME}-rg-${ENVIRONMENT}}"

az_preconditions() {
    log 'Azure CLI installed?'
    if ! command -v az >/dev/null 2>&1; then
        printf ' NOPE!'
        error "The Azure CLI is not installed OR not on PATH."
    fi
    printf ' YES.'
    log 'Azure CLI logged in?'
    if ! az account show >/dev/null 2>&1; then
        printf ' NOPE!'
        error "The Azure CLI is not logged in. Run 'az login' first."
    fi
    printf ' YES.'
    log "ENVIRONMENT: '${ENVIRONMENT}'"
    log "LOCATION: '${LOCATION}'"
}

az_preconditions_func() {
  log 'Azure Functions Core Tools installed?'
  # The Core Tools installer does not always add 'func' to the PATH.
  FUNC="${FUNC:-func}"
  if ! command -v "${FUNC}" >/dev/null 2>&1; then
    for candidate in \
      "/c/Program Files/Microsoft/Azure Functions Core Tools/func.exe" \
      "/c/Program Files (x86)/Microsoft/Azure Functions Core Tools/func.exe"; do
      if [ -x "${candidate}" ]; then
        FUNC="${candidate}"
        break
      fi
    done
  fi
  if ! command -v "${FUNC}" >/dev/null 2>&1; then
    printf ' NOPE!'
    error "The Azure Functions Core Tools is not installed.."
    exit 1
  fi
  printf ' YES.'
  log "Azure Functions Core Tools: $("${FUNC}" --version | tail -1)"
}

rg_create() {
    log "Checking Resource Group: '${RESOURCE_GROUP}' ..."
    if az group show --name "${RESOURCE_GROUP}" >/dev/null 2>&1; then
        printf ' ALREADY EXISTS.'
    else
        printf ' DOES NOT EXISTS!'
        log "Creating Resource Group '${RESOURCE_GROUP}' in '${LOCATION}' ..."
        if ! az group create \
            --name "${RESOURCE_GROUP}" \
            --location "${LOCATION}" \
            --output none; then
            error "Failed to create Resource Group '${RESOURCE_GROUP}' in '${LOCATION}'." >&2
        fi
        printf ' CREATED.'
    fi
}

# Ensures that an Azure Resource Provider is registered.
# Registers the provider only when necessary.
ensure_resource_provider() {
    local namespace="$1"
    local state

    log "Checking Azure Resource Provider: ${namespace} ..."
    state=$(az provider show \
        --namespace "${namespace}" \
        --query "registrationState" \
        --output tsv) || return 1
    if [[ "${state}" == "Registered" ]]; then
        printf ' ALREADY REGISTERED.'
        return 0
    else
        printf ' NOT REGISTERED!'
    fi

    log "Registering Resource Provider: ${namespace} ..."
    az provider register \
        --namespace "${namespace}" \
        --wait \
        --output none || return 1
    printf ' REGISTERED.'
}

# Validates the Azure Storage Account naming rules.
validate_storage_account_name() {
    local name="$1"

    if [[ ! "$name" =~ ^[a-z0-9]{3,24}$ ]]; then
        error "Invalid storage account name: ${name} - Use 3-24 lowercase letters or numbers only!"
        return 1
    fi
}

# ---------------------------------------------------------------------------

# sku = standard OU premium, não tem free tier.
# pago conforme o uso.
create_keyvault() {
  CUR_ENV=$1
  KEYVAULT_NAME="${APP_NAME}-keyvault-${CUR_ENV}"
  log "Creating key vault ${KEYVAULT_NAME} ..."
  az keyvault create \
    --name "${KEYVAULT_NAME}" \
    --resource-group "${RESOURCE_GROUP}" \
    --location "${LOCATION}" \
	--sku standard \
    --enable-rbac-authorization true \
    --tags \
      app_name="${APP_NAME}" \
      env="${CUR_ENV}" \
      resource-type="keyVault"
  printf ' CREATED.'
}

appconfig_purge_soft_deleted() {
    local deleted_location
    deleted_location="$(az appconfig list-deleted \
        --query "[?name=='${STORE}'].location | [0]" \
        -o tsv)"
    if [[ -n "${deleted_location}" ]]; then
        log "Purging soft-deleted App Configuration store '${STORE}' (${deleted_location}) ..."
        az appconfig purge \
            --name "${STORE}" \
            --location "${deleted_location}" \
            --yes
        printf ' PURGED.'
        return 0
    fi
    return 1
}

# sku = free, standard OU premium.
# --sku free - the cheapeast tier, throwaway store
# --sku standard - enables labels with more than a handful of keys and is the
# cheapest tier that fits normal use; switch to 'free' for a throwaway store.
# standard = pago mais ou menos por dias - no standard 2 semanas de uso batem +- R$ 100,00.
appconfig_create() {
    local max_retries=12
    local retry_delay=10
    for ((i=1; i<=max_retries; i++)); do
        log "Creating the App Configuration store '${STORE}' in '${LOCATION}' (attempt ${i}/${max_retries}) ..."
        if az appconfig create \
            --name "${STORE}" \
            --resource-group "${RESOURCE_GROUP}" \
            --location "${LOCATION}" \
			--sku "${PRICE_TIER}" \
            --output none; then
            printf ' CREATED.'
            return 0
        fi
        if [[ ${i} -lt ${max_retries} ]]; then
            echo "Store not available yet. Waiting ${retry_delay}s ..."
            sleep "${retry_delay}"
        fi
    done
    error "Failed to create App Configuration store '${STORE}' in '${LOCATION}'." >&2
}
