# Azure Resource Group functions.
# shellcheck source=azr/commons/commons-az.sh
source "$(dirname "${BASH_SOURCE[0]}")/commons-az.sh"
# ---------------------------------------------------------------------------

az_resourcegroup_create() {
    local RG_NAME="${1}"
    log "Checking Resource Group: '${RG_NAME}' ..."
    if ! az_resource_exists az group show --name "${RG_NAME}"; then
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
    if az_resource_exists az group show \
        --name "${RG_NAME}"; then
        log "Deleting Resource Group: '${RG_NAME}' ..."
        printf "\n"
        az group delete \
            --name "${RG_NAME}" \
            --output none \
            --yes
            #--no-wait
        printf " DELETED."
    fi
    az_del_resource "rg"
}

# EOF
