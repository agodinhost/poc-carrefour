#--- #!/usr/bin/env bash
# Azure Container Apps functions.
source "$(dirname "${0}")/commons-az.sh"
# ---------------------------------------------------------------------------

# Resolves a parameter path. A stage value overrides the app default.
az_aca_param_path() {
    local SHORT_PATH="${1}"
    local STAGE_PATH=".app.${gAZ_STAGE}.${SHORT_PATH}"
    if yq -e "${STAGE_PATH}" "${gPARAMETERS_FILE}" >/dev/null 2>&1; then
        printf '%s\n' "${STAGE_PATH}"
        return 0
    fi
    printf '.app.%s\n' "${SHORT_PATH}"
}

# Converts a JSON object into az CLI arguments.
# Each key becomes --kebab-case with its value.
# A list of objects becomes repeated --flag key=value groups.
# Another object becomes a JSON string. "tags" becomes key=value pairs.
# KEYS_TO_SKIP is a comma-separated list of keys to ignore.
az_aca_json_to_args() {
    local JSON="${1}"
    local KEYS_TO_SKIP="${2:-}"

    jq -r --arg skipKeys "${KEYS_TO_SKIP}" '
        def kebab:
            gsub("(?<a>[a-z0-9])(?<b>[A-Z])"; "\(.a)-\(.b)") | ascii_downcase;

        def make_args($key; $value):
            ("--" + ($key | kebab)) as $flag
            | ($value | type) as $type
            | if $type == "boolean" or $type == "number" or $type == "string" then
                  [$flag, ($value | tostring)]
              elif $type == "array" then
                  if ($value | length) == 0 then []
                  elif ($value[0] | type) == "object" then
                      $value
                      | map([$flag] + [to_entries[] | "\(.key)=\(.value)"])
                      | add
                  else
                      [$flag] + ($value | map(tostring))
                  end
              elif $type == "object" then
                  if $key == "tags" then
                      [$flag] + ($value | to_entries | map("\(.key)=\(.value)"))
                  else
                      [$flag, ($value | tojson)]
                  end
              else [] end;

        ($skipKeys | split(",") | map(select(length > 0))) as $skip
        | to_entries
        | map(select(.key as $key | ($skip | index($key)) == null))
        | map(select(.value != null and .value != ""))
        | map(make_args(.key; .value))
        | add // []
        | .[]
    ' <<< "${JSON}" | tr -d '\r'
}

# Installs the containerapp CLI extension if it is not present.
az_aca_extension_ensure() {
    log "Checking the 'containerapp' CLI extension ..."
    if az extension show --name containerapp >/dev/null 2>&1; then
        printf ' ALREADY EXISTS.'
    else
        printf ' DOES NOT EXISTS!'
        log "Installing the 'containerapp' CLI extension ..."
        if ! az extension add --name containerapp --yes --output none; then
            error "Failed to install the 'containerapp' CLI extension."
        fi
        printf ' INSTALLED.'
    fi
}

# Generates the default Container Registry name.
# ACR names allow only lowercase letters and numbers.
az_aca_registry_default_name() {
    local PREFIX
    PREFIX="$(printf '%s' "${gAZ_APP_NAME}" | tr '[:upper:]' '[:lower:]' | tr -cd 'a-z0-9')"
    PREFIX="${PREFIX:0:40}"
    printf '%s%s%s\n' "${PREFIX}" "acr" "${gAZ_STAGE}"
}

az_aca_registry_ensure() {
    local ACR_NAME="${1}"

    if [[ ! "${ACR_NAME}" =~ ^[a-z0-9]{5,50}$ ]]; then
        error "Invalid Container Registry name: ${ACR_NAME} - Use 5-50 lowercase letters or numbers only"
    fi

    log "Checking the Container Registry '${ACR_NAME}' ..."
    if az acr show \
        --name "${ACR_NAME}" \
        --resource-group "${gAZ_RG}" \
        >/dev/null 2>&1; then
        printf ' ALREADY EXISTS.'
    else
        printf ' DOES NOT EXISTS!'
        az_resource_provider_register "Microsoft.ContainerRegistry"
        log "Creating the Container Registry '${ACR_NAME}' in '${gAZ_LOCATION}' ..."
        if ! az acr create \
            --name "${ACR_NAME}" \
            --resource-group "${gAZ_RG}" \
            --location "${gAZ_LOCATION}" \
            --sku Basic \
            --admin-enabled true \
            --output none; then
            error "Failed to create the Container Registry '${ACR_NAME}' in '${gAZ_LOCATION}'."
        fi
        printf ' CREATED.'
    fi
    set_resource ".app.${gAZ_STAGE}.acr.name" "${ACR_NAME}"
}

az_aca_environment_ensure() {
    local ENV_NAME="${1}"

    local WORKSPACE_NAME
    WORKSPACE_NAME="$(get_resource ".app.${gAZ_STAGE}.otel.workspace.name")"
    if [[ -z "${WORKSPACE_NAME}" ]]; then
        error "Log Analytics workspace is missing in AZR-RESOURCES.yaml. Run create-otel.sh first."
    fi

    log "Checking the Container Apps Environment '${ENV_NAME}' ..."
    if az containerapp env show \
        --name "${ENV_NAME}" \
        --resource-group "${gAZ_RG}" \
        >/dev/null 2>&1; then
        printf ' ALREADY EXISTS.'
    else
        printf ' DOES NOT EXISTS!'
        az_resource_provider_register "Microsoft.App"

        local WORKSPACE_ID WORKSPACE_KEY
        log "Reading the Log Analytics workspace '${WORKSPACE_NAME}' ..."
        WORKSPACE_ID="$(az monitor log-analytics workspace show \
            --resource-group "${gAZ_RG}" \
            --workspace-name "${WORKSPACE_NAME}" \
            --query customerId \
            --output tsv)"
        if [[ -z "${WORKSPACE_ID}" ]]; then
            error "Could not read the Log Analytics workspace ID of '${WORKSPACE_NAME}'."
        fi
        printf ' OK.'

        log "Reading the Log Analytics workspace KEY ..."
        WORKSPACE_KEY="$(az monitor log-analytics workspace get-shared-keys \
            --resource-group "${gAZ_RG}" \
            --workspace-name "${WORKSPACE_NAME}" \
            --query primarySharedKey \
            --output tsv)"
        if [[ -z "${WORKSPACE_KEY}" ]]; then
            error "Could not read the Log Analytics workspace KEY of '${WORKSPACE_NAME}'."
        fi
        printf ' OK.'

        local ENV_PATH ENV_JSON
        ENV_PATH="$(az_aca_param_path "aca.environment")"
        ENV_JSON="$(yq -o=json -I=0 "${ENV_PATH} // {}" "${gPARAMETERS_FILE}")"

        local args=()
        local arg
        while IFS= read -r arg; do
            args+=("${arg}")
        done < <(az_aca_json_to_args "${ENV_JSON}" "name")

        log "Creating the Container Apps Environment '${ENV_NAME}' in '${gAZ_LOCATION}' ..."
        printf '\n'
        if ! az containerapp env create \
            --name "${ENV_NAME}" \
            --resource-group "${gAZ_RG}" \
            --location "${gAZ_LOCATION}" \
            --logs-workspace-id "${WORKSPACE_ID}" \
            --logs-workspace-key "${WORKSPACE_KEY}" \
            "${args[@]}" \
            --output none; then
            error "Failed to create the Container Apps Environment '${ENV_NAME}' in '${gAZ_LOCATION}'."
        fi
        printf ' CREATED.'
    fi
    set_resource ".app.${gAZ_STAGE}.aca.environment.name" "${ENV_NAME}"
}

# Creates one Container App when it does not exist.
# > az_aca_container_ensure KEY JSON ENV_NAME ACR_LOGIN_SERVER
az_aca_container_ensure() {
    local key="${1}"
    local json="${2}"
    local ENV_NAME="${3}"
    local ACR_LOGIN_SERVER="${4}"

    local APP_NAME
    APP_NAME="$(jq -j -r '.name // empty' <<< "${json}")"
    if [[ -z "${APP_NAME}" ]]; then
        APP_NAME="${gAZ_APP_NAME}-${key}-${gAZ_STAGE}"
    fi

    local IMAGE
    IMAGE="$(jq -j -r '.image // empty' <<< "${json}")"
    if [[ -z "${IMAGE}" ]]; then
        IMAGE="mcr.microsoft.com/k8se/quickstart:latest"
    fi

    local args=()
    local arg
    while IFS= read -r arg; do
        args+=("${arg}")
    done < <(az_aca_json_to_args "${json}" "name,image")

    log "Checking the Container App '${APP_NAME}' ..."
    if az containerapp show \
        --name "${APP_NAME}" \
        --resource-group "${gAZ_RG}" \
        >/dev/null 2>&1; then
        printf ' ALREADY EXISTS.'
    else
        printf ' DOES NOT EXISTS!'
        log "Creating the Container App '${APP_NAME}' ..."
        printf '\n'
        if ! az containerapp create \
            --name "${APP_NAME}" \
            --resource-group "${gAZ_RG}" \
            --environment "${ENV_NAME}" \
            --image "${IMAGE}" \
            "${args[@]}" \
            --output none; then
            error "Failed to create the Container App '${APP_NAME}'."
        fi
        printf ' CREATED.'
    fi

    # Ensure the System-Assigned Managed Identity is assigned.
    local IDENTITY
    IDENTITY="$(az containerapp show \
        --name "${APP_NAME}" \
        --resource-group "${gAZ_RG}" \
        --query identity.principalId \
        --output tsv 2>/dev/null || true)"
    if [[ -n "${IDENTITY}" && "${IDENTITY}" != "null" ]]; then
        printf ' IDENTITY EXISTS.'
    else
        log "Assigning the System-Assigned Managed Identity to '${APP_NAME}' ..."
        if ! az containerapp identity assign \
            --name "${APP_NAME}" \
            --resource-group "${gAZ_RG}" \
            --system-assigned \
            --output none; then
            error "Failed to assign the System-Assigned Managed Identity to '${APP_NAME}'."
        fi
        printf ' IDENTITY ASSIGNED.'
    fi

    # Link the Container Registry with the managed identity.
    log "Configuring the Container Registry access for '${APP_NAME}' ..."
    if az containerapp registry set \
        --name "${APP_NAME}" \
        --resource-group "${gAZ_RG}" \
        --server "${ACR_LOGIN_SERVER}" \
        --identity system \
        --output none 2>/dev/null; then
        printf ' REGISTRY SET.'
    else
        warn "Could not set the Container Registry access for '${APP_NAME}'. Set it manually if needed."
    fi

    set_resource ".app.${gAZ_STAGE}.aca.containers.${key}" "${APP_NAME}"
}

az_aca_containers_ensure() {
    local ENV_NAME="${1}"
    local ACR_LOGIN_SERVER="${2}"

    local CONTAINERS_PATH
    CONTAINERS_PATH="$(az_aca_param_path "aca.containers")"

    foreach_parameter \
        "${CONTAINERS_PATH}" \
        az_aca_container_ensure \
        "${ENV_NAME}" \
        "${ACR_LOGIN_SERVER}"
}

az_aca_create() {
    local ENV_NAME="${1}"

    az_aca_extension_ensure

    local ACR_NAME
    ACR_NAME="$(get_resource ".app.${gAZ_STAGE}.acr.name")"
    if [[ -z "${ACR_NAME}" ]]; then
        ACR_NAME="$(get_parameter_opt "aca.registryName" "$(az_aca_registry_default_name)")"
    fi
    az_aca_registry_ensure "${ACR_NAME}"

    local ACR_LOGIN_SERVER
    log "Reading the Container Registry LOGIN SERVER of '${ACR_NAME}' ..."
    ACR_LOGIN_SERVER="$(az acr show \
        --name "${ACR_NAME}" \
        --resource-group "${gAZ_RG}" \
        --query loginServer \
        --output tsv)"
    if [[ -z "${ACR_LOGIN_SERVER}" ]]; then
        error "Could not read the Container Registry LOGIN SERVER of '${ACR_NAME}'."
    fi
    printf ' OK.'
    log "Container Registry LOGIN SERVER: ${ACR_LOGIN_SERVER}"

    az_aca_environment_ensure "${ENV_NAME}"
    az_aca_containers_ensure "${ENV_NAME}" "${ACR_LOGIN_SERVER}"
}

az_aca_delete() {
    local ENV_NAME="${1}"

    local CONTAINERS KEY APP_NAME
    CONTAINERS="$(yq -r ".app.${gAZ_STAGE}.aca.containers // {} | keys | .[]" "${gRESOURCES_FILE}")"
    while IFS= read -r KEY; do
        [[ -z "${KEY}" ]] && continue
        APP_NAME="$(get_resource ".app.${gAZ_STAGE}.aca.containers.${KEY}")"
        [[ -z "${APP_NAME}" ]] && continue

        log "Checking the Container App '${APP_NAME}' ..."
        if az containerapp show \
            --name "${APP_NAME}" \
            --resource-group "${gAZ_RG}" \
            >/dev/null 2>&1; then
            printf ' ALREADY EXISTS.'
            log "Deleting the Container App '${APP_NAME}' ..."
            printf '\n'
            az containerapp delete \
                --name "${APP_NAME}" \
                --resource-group "${gAZ_RG}" \
                --yes \
                --output none
            printf ' DELETED.'
        else
            printf ' DOES NOT EXISTS!'
        fi
    done <<< "${CONTAINERS}"

    log "Checking the Container Apps Environment '${ENV_NAME}' ..."
    if az containerapp env show \
        --name "${ENV_NAME}" \
        --resource-group "${gAZ_RG}" \
        >/dev/null 2>&1; then
        printf ' ALREADY EXISTS.'
        log "Deleting the Container Apps Environment '${ENV_NAME}' ..."
        printf '\n'
        az containerapp env delete \
            --name "${ENV_NAME}" \
            --resource-group "${gAZ_RG}" \
            --yes \
            --output none
        printf ' DELETED.'
    else
        printf ' DOES NOT EXISTS!'
    fi
    del_resource ".app.${gAZ_STAGE}.aca"

    local ACR_NAME
    ACR_NAME="$(get_resource ".app.${gAZ_STAGE}.acr.name")"
    if [[ -n "${ACR_NAME}" ]]; then
        log "Checking the Container Registry '${ACR_NAME}' ..."
        if az acr show \
            --name "${ACR_NAME}" \
            --resource-group "${gAZ_RG}" \
            >/dev/null 2>&1; then
            printf ' ALREADY EXISTS.'
            log "Deleting the Container Registry '${ACR_NAME}' ..."
            printf '\n'
            az acr delete \
                --name "${ACR_NAME}" \
                --resource-group "${gAZ_RG}" \
                --yes \
                --output none
            printf ' DELETED.'
        else
            printf ' DOES NOT EXISTS!'
        fi
    fi
    del_resource ".app.${gAZ_STAGE}.acr"
}

# EOF
