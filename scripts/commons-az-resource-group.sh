#--- #!/usr/bin/env bash
# Azure Resource Group functions.
source "$(dirname "${0}")/commons-az.sh"
# ---------------------------------------------------------------------------

az_resourcegroup_create() {
    local RG_NAME="${1}"
    log "Checking Resource Group: '${RG_NAME}' ..."
    if az group show --name "${RG_NAME}" >/dev/null 2>&1; then
        printf ' ALREADY EXISTS.'
    else
        printf ' DOES NOT EXISTS!'
        az_resource_provider_register "Microsoft.Resources"
        log "Creating Resource Group '${RG_NAME}' in '${gAZ_LOCATION}' ..."
        if ! az group create \
            --name "${RG_NAME}" \
            --location "${gAZ_LOCATION}" \
            --output none; then
            error "Failed to create Resource Group '${RG_NAME}' in '${gAZ_LOCATION}'"
        fi
        printf ' CREATED.'
    fi
}

az_resourcegroup_delete() {
    local RG_NAME="${1}"
    log "Checking Resource Group: '${RG_NAME}' ..."
    if az group show \
        --name "${RG_NAME}" \
        >/dev/null 2>&1; then
        printf " ALREADY EXISTS."

        log "Deleting Resource Group: '${RG_NAME}' ..."
        printf "\n"
        az group delete \
            --name "${RG_NAME}" \
            --output none \
            --yes
            #--no-wait
        printf " DELETED."

        del_resource ".app.${gAZ_STAGE}.rg"
    else
        printf " DOES NOT EXISTS!"
    fi
}

# EOF
