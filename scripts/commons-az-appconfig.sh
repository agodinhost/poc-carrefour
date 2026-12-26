#--- #!/usr/bin/env bash
# Azure App Configuration functions.
source "$(dirname "${0}")/commons-az.sh"
# ---------------------------------------------------------------------------

az_appconfig_purge() {
    local APPCONFIG_NAME="${1}"
    log "Checking App Configuration STORE soft delete '${APPCONFIG_NAME}' ..."
    local deleted_location
    deleted_location="$(az appconfig list-deleted \
        --query "[?name=='${APPCONFIG_NAME}'].location | [0]" \
        -o tsv)"
    if [[ -n "${deleted_location}" ]]; then
        log "Purging App Configuration STORE '${APPCONFIG_NAME}' (${deleted_location}) ..."
        az appconfig purge \
            --name "${APPCONFIG_NAME}" \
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
az_appconfig_create() {
    local APPCONFIG_NAME="${1}"
    local max_retries=15
    local retry_delay=90
    for ((i=1; i<=max_retries; i++)); do
        log "Creating the App Configuration STORE '${APPCONFIG_NAME}' in '${gAZ_LOCATION}' (attempt ${i}/${max_retries}) ..."
        if az appconfig create \
            --name "${APPCONFIG_NAME}" \
            --resource-group "${gAZ_RG}" \
            --location "${gAZ_LOCATION}" \
			      --sku "${gAZ_TIER}" \
            --output none; then
            printf ' CREATED.'
            return 0
        fi
        if [[ ${i} -lt ${max_retries} ]]; then
            echo " STORE not available yet, waiting ${retry_delay}s ..."
            sleep "${retry_delay}"
        fi
    done
    error "Failed to create App Configuration STORE '${APPCONFIG_NAME}' in '${gAZ_LOCATION}'" >&2
}

# Data-plane access for the current user (passwordless authentication)
az_appconfig_grant_access() {
    local APPCONFIG_NAME="${1}"
    local APPCONFIG_ROLE="${2}"

    local APPCONFIG_ID
    APPCONFIG_ID=$(az appconfig show \
        --name "${APPCONFIG_NAME}" \
        --resource-group "${gAZ_RG}" \
        --query id -o tsv)
    log "App Configuration ID: '${APPCONFIG_ID}'."

    local USER_ID
    USER_ID=$(az ad signed-in-user show --query id -o tsv 2>/dev/null || true)
    log "Signed-in user ID: '${USER_ID:-(not resolved)}'."

    if [[ -n "${USER_ID}" ]]; then
        log "Granting '${APPCONFIG_ROLE}' to the signed-in user ..."
        az role assignment create \
            --assignee "${USER_ID}" \
            --role "${APPCONFIG_ROLE}" \
            --scope "${APPCONFIG_ID}" \
            --output none 2>/dev/null || echo "  (role assignment already exists or could not be created)"
        printf ' GRANTED.'
    else
        warn "Skipping role assignment, could not resolve the signed-in user (service principal or managed identity login). Grant read access manually if needed."
    fi
}

az_appconfig_purge_and_create() {
    local APPCONFIG_NAME="${1}"
    log "Checking the App Configuration STORE: '${APPCONFIG_NAME}' ..."
    if az appconfig show --name "${APPCONFIG_NAME}" --resource-group "${gAZ_RG}" >/dev/null 2>&1; then
        printf " ALREADY EXISTS."
        exit 0
    else
        printf " DOES NOT EXISTS!"
        az_resource_provider_register "Microsoft.AppConfiguration"
        if az_appconfig_purge "${APPCONFIG_NAME}"; then
            echo "Waiting for STORE to become available..."
        fi
        az_appconfig_create "${APPCONFIG_NAME}"
        az_appconfig_grant_access "${APPCONFIG_NAME}" "App Configuration Data Reader"

        local APPCONFIG_ENDPOINT
        APPCONFIG_ENDPOINT=$(az appconfig show \
            --name "${APPCONFIG_NAME}" \
            --resource-group "${gAZ_RG}" \
            --query endpoint -o tsv)
        log "App Configuration ENDPOINT: '${APPCONFIG_ENDPOINT}'."
        set_resource ".app.${gAZ_STAGE}.appconfig.endpoint" "${APPCONFIG_ENDPOINT}"
    fi
}

az_appconfig_delete() {
    local APPCONFIG_NAME="${1}"
    log "Checking App Configuration STORE: '${APPCONFIG_NAME}' ..."
    if az appconfig show \
        --name "${APPCONFIG_NAME}" \
        --resource-group "${gAZ_RG}" \
        >/dev/null 2>&1; then
        printf " ALREADY EXISTS."

        log "Deleting App Configuration STORE: '${APPCONFIG_NAME}' ..."
        printf "\n"
        az appconfig delete \
            --name "${APPCONFIG_NAME}" \
            --resource-group "${gAZ_RG}" \
            --output none \
            --yes
        printf " DELETED."

        if az_appconfig_purge "${APPCONFIG_NAME}"; then
            echo "Waiting for STORE to become available ..."
        fi

        del_resource ".app.${gAZ_STAGE}.appconfig"
    else
        printf " DOES NOT EXISTS!"
    fi
}

# EOF
