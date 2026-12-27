# Azure Storage Account functions.
source "$(dirname "${0}")/commons-az.sh"
# ---------------------------------------------------------------------------

az_storageaccount_set_endpoint() {
    local SA_NAME="${1}"

    log "Reading the Storage Account CONNECTION string of '${SA_NAME}' ..."
    local SA_CONNECTION
    SA_CONNECTION="$(az storage account show-connection-string \
            --resource-group "${gAZ_RG}" \
            --name "${SA_NAME}" \
            --query connectionString \
            --output tsv)"
    if [[ -z "${SA_CONNECTION}" ]]; then
        error "Could not read the Storage Account CONNECTION string of '${SA_NAME}'."
    fi
    printf ' OK.'
    az_set_resource "sa.connection" "${SA_CONNECTION}"
}

# Validates the Azure Storage Account naming rules.
az_storageaccount_name_validate() {
    local SA_NAME="${1}"
    if [[ ! "${SA_NAME}" =~ ^[a-z0-9]{3,24}$ ]]; then
        error "Invalid Storage Account name: ${SA_NAME} - Use 3-24 lowercase letters or numbers only"
    fi
}

# Generates a valid Azure Storage Account name.
# Format: <sanitized-app-name><random-suffix>
# Maximum length: 24 characters.
az_storageaccount_name_generate() {
    local APPNAME="${1}"

    # Generate an 4-character random suffix.
    local suffix
    suffix=""
    if command -v uuidgen >/dev/null 2>&1; then
        suffix="$(uuidgen | tr -d '-' | tr '[:upper:]' '[:lower:]' | cut -c1-4)"
    elif command -v openssl >/dev/null 2>&1; then
        suffix="$(openssl rand -hex 8 | cut -c1-4)"
    else
        suffix="$(date +%s%N | sha256sum | cut -c1-4)"
    fi

    # Convert to lowercase and remove invalid characters.
    local prefix
    prefix="$(printf '%s' "${APPNAME}" |
        tr '[:upper:]' '[:lower:]' |
        tr -cd 'a-z0-9')"

    # Reserve 4 characters for the suffix.
    prefix="${prefix:0:20}"

    # Ensure the prefix is not empty.
    if [[ -z "${prefix}" ]]; then
        prefix="st"
    fi

    local SA_NAME
    SA_NAME="${prefix}${suffix}"
    az_storageaccount_name_validate "${SA_NAME}"

    printf '%s%s\n' "${prefix}" "${suffix}"
}

az_storageaccount_create() {
    local SA_NAME="${1}"
    log "Checking the Azure Storage Account '${SA_NAME}' ..."
    if az storage account show \
    --resource-group "${gAZ_RG}" \
    --name "${SA_NAME}" \
    >/dev/null 2>&1; then
        printf ' ALREADY EXISTS.'
    else
        printf ' DOES NOT EXISTS!'

        az_resource_provider_register "Microsoft.Storage"

        log "Creating the Azure Storage Account '${SA_NAME}' in location '${gAZ_LOCATION}' ..."
        az storage account create \
            --resource-group "${gAZ_RG}" \
            --name "${SA_NAME}" \
            --location "${gAZ_LOCATION}" \
            --sku "Standard_LRS" \
            --kind "StorageV2" \
            --access-tier "Hot" \
            -o none
        printf ' CREATED.'
    fi

    # Record the name and the connection string also when the account already exists.
    if [[ -z "$(az_get_resource "sa.name")" ]]; then
        az_set_resource "sa.name" "${SA_NAME}"
    fi
    if [[ -z "$(az_get_resource "sa.connection")" ]]; then
        az_storageaccount_set_endpoint "${SA_NAME}"
    fi
}

az_storageaccount_delete() {
    local SA_NAME="${1}"
    log "Checking Storage Account: '${SA_NAME}' ..."
    if az storage account show \
        --name "${SA_NAME}" \
        --resource-group "${gAZ_RG}" \
        >/dev/null 2>&1; then
        printf " ALREADY EXISTS."

        log "Deleting Storage Account: '${SA_NAME}' ..."
        printf "\n"
        az storage account delete \
            --name "${SA_NAME}" \
            --resource-group "${gAZ_RG}" \
            --output none \
            --yes
        printf " DELETED."
    else
        printf " DOES NOT EXISTS!"
    fi
    az_del_resource "sa"
}

# EOF
