#--- #!/usr/bin/env bash
# Azure Key Vault functions.
source "$(dirname "${0}")/commons-az.sh"
# ---------------------------------------------------------------------------

# sku = standard OU premium, não tem free tier.
# pago conforme o uso.
az_keyvault_create() {
    local KV_NAME="${1}"
    log "Checking Key Vault: '${KV_NAME}' ..."
    if az keyvault show --name "${KV_NAME}" >/dev/null 2>&1; then
        printf ' ALREADY EXISTS.'
    else
        printf ' DOES NOT EXISTS!'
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
    if az keyvault show \
        --name "${KV_NAME}" \
        --resource-group "${gAZ_RG}" \
        >/dev/null 2>&1; then
        printf " ALREADY EXISTS."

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

        del_resource ".app.${gAZ_STAGE}.keyvault"
    else
        printf " DOES NOT EXISTS!"
    fi
}

# EOF
