# Azure Key Vault functions.
# shellcheck source=azr/commons/commons-az.sh
source "$(dirname "${BASH_SOURCE[0]}")/commons-az.sh"
# ---------------------------------------------------------------------------

# sku = standard OU premium, não tem free tier.
# pago conforme o uso.
az_keyvault_create() {
    local KV_NAME="${1}"
    log "Checking Key Vault: '${KV_NAME}' ..."
    if ! az_resource_exists az keyvault show --name "${KV_NAME}"; then
        az_resource_provider_register "Microsoft.KeyVault"
        log "Creating Key Vault '${KV_NAME}' in '${gAZ_LOCATION}' ..."
        if ! az keyvault create \
        --name "${KV_NAME}" \
        --resource-group "${gAZ_RG}" \
        --location "${gAZ_LOCATION}" \
        --sku standard \
        --enable-rbac-authorization true \
        --output none; then
            error "Failed to create Key Vault '${KV_NAME}' in '${gAZ_LOCATION}'"
        fi
        printf ' CREATED.'
    fi
}

az_keyvault_delete() {
    local KV_NAME="${1}"
    log "Checking Key Vault: '${KV_NAME}' ..."
    if az_resource_exists az keyvault show \
        --name "${KV_NAME}" \
        --resource-group "${gAZ_RG}"; then
        log "Deleting Key Vault: '${KV_NAME}' ..."
        printf "\n"
        az keyvault delete \
            --name "${KV_NAME}" \
            --resource-group "${gAZ_RG}" \
            --output none \
            --yes
        printf " DELETED."

        log "Purging Key Vault: '${KV_NAME}' ..."
        printf "\n"
        az keyvault purge \
            --name "${KV_NAME}" \
            --location "${gAZ_LOCATION}" \
            --output none
        printf " PURGED."
    fi
    az_del_resource "keyvault"
}

# EOF
