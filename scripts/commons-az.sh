#--- #!/usr/bin/env bash
source "$(dirname "${0}")/commons.sh"

# Shared Azure functions. Per-resource files import this file.

# Fail fast on errors, unset variables, and pipeline failures.
set -euo pipefail

# Git Bash / MSYS rewrites arguments that look like Unix paths, which corrupts Azure
# resource IDs such as /subscriptions/<id>/resourceGroups/<rg>/... Pass them through verbatim.
export MSYS_NO_PATHCONV=1

resources_load_app() {
    gAZ_APP_NAME="$(get_resource_required '.app.name')"
    gAZ_LOCATION="$(get_resource_required '.app.region')"
    gAZ_STAGE="$(get_resource_required '.app.stage')"
    gAZ_TIER="$(get_resource_required '.app.tier')"
    log "Base Res. Name: '${gAZ_APP_NAME}' @ '${gAZ_LOCATION}' (${gAZ_STAGE}/${gAZ_TIER})."
}

resources_load_rg() {
    resources_load_app
    gAZ_RG="$(get_resource_required ".app.${gAZ_STAGE}.rg.name")"
    log "Resource Group: '${gAZ_RG}'."
}

az_preconditions() {
    log 'Azure CLI installed?'
    if ! command -v az >/dev/null 2>&1; then
        printf ' NOPE!'
        error "The Azure CLI is not installed OR not on PATH"
    fi
    printf ' YES.'
    log 'Azure CLI logged in?'
    if ! az account show >/dev/null 2>&1; then
        printf ' NOPE!'
        error "The Azure CLI is not logged in. Run 'az login' first"
    fi
    printf ' YES.'
    log 'The yaml parser, yq, is installed?'
    if ! yq --version >/dev/null 2>&1; then
        printf ' NOPE!'
        error "yq is not installed OR not on PATH"
    fi
    printf ' YES.'
    log 'The json parser, jq, is installed?'
    if ! jq --version >/dev/null 2>&1; then
        printf ' NOPE!'
        error "jq is not installed OR not on PATH"
    fi
    printf ' YES.'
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
        error "The Azure Functions Core Tools is not installed"
    fi
    printf ' YES.'
    log "Azure Functions Core Tools: $("${FUNC}" --version | tail -1)"
}

# ---------------------------------------------------------------------------
# Ensures that an Azure Resource Provider is registered.
# Registers the provider only when necessary.
#
# > RESOURCE_PROVIDERS=(
# >   "Microsoft.Storage"
# >   "Microsoft.DocumentDB"
# >   "Microsoft.ServiceBus"
# >   "Microsoft.App"
# >   "Microsoft.DBforPostgreSQL"
# > )
# > for provider in "${RESOURCE_PROVIDERS[@]}"; do
# >   az_resource_provider_register "${provider}" || exit 1
# > done
az_resource_provider_register() {
    local NAMESPACE="${1}"
    local state

    log "Checking Azure Resource Provider: '${NAMESPACE}' ..."
    state=$(az provider show \
        --namespace "${NAMESPACE}" \
        --query "registrationState" \
        --output tsv) || return 1
    if [[ "${state}" == "Registered" ]]; then
        printf ' ALREADY REGISTERED.'
        return 0
    else
        printf ' NOT REGISTERED!'
    fi

    log "Registering Resource Provider: '${NAMESPACE}' ..."
    az provider register \
        --namespace "${NAMESPACE}" \
        --wait \
        --output none || return 1
    printf ' REGISTERED.'
}

# EOF
