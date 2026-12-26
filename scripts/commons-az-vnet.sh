#--- #!/usr/bin/env bash
# Azure Virtual Network functions.
source "$(dirname "${0}")/commons-az.sh"
# ---------------------------------------------------------------------------

az_vnet_create() {
    local VNET_NAME="${1}"

    log "Checking the Virtual Network '${VNET_NAME}' ..."
    if az network vnet show \
    --resource-group "${gAZ_RG}" \
    --name "${VNET_NAME}" \
    >/dev/null 2>&1; then
        printf ' ALREADY EXISTS.'
    else
        printf ' DOES NOT EXISTS!'

        az_resource_provider_register "Microsoft.Network"

        local VNET_PREFIX SNET_APP_NAME SNET_APP_PREFIX
        VNET_PREFIX="$(get_parameter_opt "vnet.prefix")"
        SNET_APP_NAME="$(get_parameter_opt "vnet.snetAppName")"
        SNET_APP_PREFIX="$(get_parameter_opt "vnet.snetAppPrefix")"

        log "Creating the Virtual Network (VNet) ..."
        printf "\n"
        az network vnet create \
            --resource-group "${gAZ_RG}" \
            --name "${VNET_NAME}" \
            --address-prefixes "${VNET_PREFIX}" \
            --subnet-name "${SNET_APP_NAME}" \
            --subnet-prefixes "${SNET_APP_PREFIX}" \
            --output none
        printf ' CREATED.'

        local SNET_PE_NAME SNET_PE_PREFIX
        SNET_PE_NAME="$(get_parameter_opt "vnet.snetPeName")"
        SNET_PE_PREFIX="$(get_parameter_opt "vnet.snetPePrefix")"

        log "Creating the Private Endpoint Subnet ..."
        printf "\n"
        az network vnet subnet create \
            --resource-group "${gAZ_RG}" \
            --vnet-name "${VNET_NAME}" \
            --name "${SNET_PE_NAME}" \
            --address-prefixes "${SNET_PE_PREFIX}" \
            --output none
        printf ' CREATED.'

        set_resource ".app.${gAZ_STAGE}.vnet.name" "${VNET_NAME}"
    fi
}

az_vnet_delete() {
    local VNET_NAME="${1}"
    log "Checking Virtual Network: '${VNET_NAME}' ..."
    if az network vnet show \
        --name "${VNET_NAME}" \
        --resource-group "${gAZ_RG}" \
        >/dev/null 2>&1; then
        printf " ALREADY EXISTS."

        log "Deleting Virtual Network: '${VNET_NAME}' ..."
        printf "\n"
        az network vnet delete \
            --resource-group "${gAZ_RG}" \
            --name "${VNET_NAME}" \
            --output none
        printf " DELETED."

        del_resource ".app.${gAZ_STAGE}.vnet"
    else
        printf " DOES NOT EXISTS!"
    fi
}

# EOF
