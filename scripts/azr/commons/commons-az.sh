# shellcheck source=lib/commons.sh
source "$(dirname "${BASH_SOURCE[0]}")/../../lib/commons.sh"

# Shared Azure functions. Per-resource files import this file.
# commons.sh already sets the shell options and MSYS_NO_PATHCONV.

# ----------------------------------------------------------------------------------------------------------------------

resources_load_app() {
    gAZ_APP_NAME="$(get_resource_required '.app.name')"
    gAZ_LOCATION="$(get_resource_required '.app.region')"
    gAZ_STAGE="$(get_resource_required '.app.stage')"
    gAZ_TIER="$(get_resource_required '.app.tier')"
    log "Base Res. Name: '${gAZ_APP_NAME}' @ '${gAZ_LOCATION}' (${gAZ_STAGE}/${gAZ_TIER})."
}

resources_load_rg() {
    resources_load_app
    gAZ_RG="$(az_get_resource_required '.rg.name')"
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

# ----------------------------------------------------------------------------------------------------------------------

# Reads a YAML property using the current stage context.
az_get_resource() {
    local path="${1:?Property path is required}"
    get_resource ".app.${gAZ_STAGE}.${path#.}"
}

# Reads a required YAML property using the current stage context.
az_get_resource_required() {
    local path="${1:?Property path is required}"
    get_resource_required ".app.${gAZ_STAGE}.${path#.}"
}

# Creates or updates a YAML string property.
# Uses the current stage as path context.
az_set_resource() {
    local path="${1:?Property path is required}"
    local value="${2?Property value is required}"
    set_resource ".app.${gAZ_STAGE}.${path#.}" "${value}"
}

# Sets a YAML property only when it has no existing value.
# Uses the current stage as path context.
az_set_resource_once() {
    local path="${1:?Property path is required}"
    local value="${2?Property value is required}"
    set_resource_once ".app.${gAZ_STAGE}.${path#.}" "${value}"
}

# Deletes a YAML property.
# Uses the current stage as path context.
az_del_resource() {
    local path="${1:?Property path is required}"
    del_resource ".app.${gAZ_STAGE}.${path#.}"
}

# Checks whether an Azure CLI read command finds the resource.
# Prints the standard state line and returns 0 when the resource exists.
# > if az_resource_exists az group show --name "${RG_NAME}"; then
az_resource_exists() {
    if "$@" >/dev/null 2>&1; then
        printf ' ALREADY EXISTS.'
        return 0
    fi
    printf ' DOES NOT EXISTS!'
    return 1
}

# Stops when the resource is already recorded for the current stage.
az_resource_not_created() {
    local path="${1:?Property path is required}"
    local label="${2:?Resource label is required}"
    local name

    name="$(az_get_resource "${path}")"
    if [[ -n "${name}" ]]; then
        error "${label} '${name}' ALREADY CREATED"
    fi
}

# Resolves a parameter path. A stage value overrides the app default.
az_parameter_path() {
    local SHORT_PATH="${1}"
    local STAGE_PATH=".app.${gAZ_STAGE}.${SHORT_PATH}"
    if yq -e "${STAGE_PATH}" "${gPARAMETERS_FILE}" >/dev/null 2>&1; then
        printf '%s\n' "${STAGE_PATH}"
        return 0
    fi
    printf '.app.%s\n' "${SHORT_PATH}"
}

# ---------------------------------------------------------------------------

# Converts a JSON object into az CLI arguments.
# Each key becomes --kebab-case with its value.
# A list of objects becomes repeated --flag key=value groups.
# Another object becomes a JSON string. "tags" becomes key=value pairs.
# KEYS_TO_SKIP is a comma-separated list of keys to ignore.
az_json_to_args() {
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
