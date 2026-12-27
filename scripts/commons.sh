#--- #!/usr/bin/env bash

# Fail fast on errors, unset variables, and pipeline failures.
set -euo pipefail

# Git Bash / MSYS rewrites arguments that look like Unix paths, which corrupts Azure
# resource IDs such as /subscriptions/<id>/resourceGroups/<rg>/... Pass them through verbatim.
export MSYS_NO_PATHCONV=1

# Resolve paths relative to this script.
gCOMMONS_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
gPARAMETERS_FILE="${gCOMMONS_DIR}/AZR-PARAMETERS.yaml"
gRESOURCES_FILE="${gCOMMONS_DIR}/AZR-RESOURCES.yaml"
# Convert Git Bash paths to Windows paths when necessary.
if command -v cygpath >/dev/null 2>&1; then
    gPARAMETERS_FILE="$(cygpath -w "${gPARAMETERS_FILE}")"
    gRESOURCES_FILE="$(cygpath -w "${gRESOURCES_FILE}")"
fi

# ----------------------------------------------------------------------------------------------------------------------

error() { printf '\n### ERROR - %s!' "${*}" >&2; exit 1; }

warn() { printf '\n==> WARNING - %s' "${*}" >&2; }

log() { printf '\n--> %s' "${*}"; }

# ----------------------------------------------------------------------------------------------------------------------

## Creates the resource file if it does not exist.
#init_resources() {
#    if [[ ! -f "${gRESOURCES_FILE}" ]]; then
#        printf '{}\n' > "${gRESOURCES_FILE}"
#    fi
#}
#init_resources

# Reads a YAML property.
get_resource() {
    local path="${1:?Property path is required}"
    yq -r "${path} // \"\"" "${gRESOURCES_FILE}"
}

# Reads a required YAML property.
get_resource_required() {
    local path="${1:?Property path is required}"
    local value
    value="$(get_resource "${path}")"
    if [[ -z "${value}" ]]; then
        error "REQUIRED RESOURCE property is missing: '${path}'"
    fi
    printf '%s\n' "${value}"
}

# Creates or updates a YAML string property.
# root path, does not uses the stage context.
set_resource() {
    local path="${1:?Property path is required}"
    local value="${2:?Property value is required}"

    VALUE="${value}" yq -i \
        "${path} = strenv(VALUE)" \
        "${gRESOURCES_FILE}"
}

# Sets a YAML property only when it has no existing value.
# root path, does not uses the stage context.
set_resource_once() {
    local path="${1:?Property path is required}"
    local value="${2:?Property value is required}"
    local current
    current="$(get_resource "${path}")"
    if [[ -n "${current}" ]]; then
        error "RESOURCE property already set: '${path}=${current}'"
    fi
    set_resource "${path}" "${value}"
}

# Deletes a YAML property.
# root path, does not uses the stage context.
del_resource() {
    local path="${1:?Property path is required}"
    yq -i "del(${path})" "${gRESOURCES_FILE}"
}

# ----------------------------------------------------------------------------------------------------------------------

# Reads a YAML property.
get_parameter() {
    local path="${1}"
    yq -r "${path} // \"\"" "${gPARAMETERS_FILE}"
}

# .app.stage
# .app
# def
# if no input def then REQUIRED.
get_parameter_opt() {
    local shortPath="${1}"
    # optional
    local defValue="${2:-}"

    local CUR_STAGE
    CUR_STAGE="$(get_resource_required '.app.stage')"
    if [[ -z "${CUR_STAGE}" ]]; then
        error "STAGE no set"
    fi

    local value path
    path=".app.${CUR_STAGE}.${shortPath}"
    value="$(get_parameter "${path}")"
    if [[ -n "${value}" ]]; then
        printf '%s\n' "${value}"
    else
        path=".app.${shortPath}"
        value="$(get_parameter "${path}")"
        if [[ -n "${value}" ]]; then
            printf '%s\n' "${value}"
        else
            if [[ -n "${defValue}" ]]; then
                printf '%s\n' "${defValue}"
            else
                error "PARAMETER not found AND no DEFAULT value"
            fi
        fi
    fi
}

# Iterates over YAML collection entries and invokes a callback.
#
# Parameters:
#   ${1} - YAML property path.
#   ${2} - Callback function name.
#
# The callback receives the entry key and its YAML path.
foreach_parameter() {
    local path="${1:?PARAMTER path is required!}"
    local callback="${2:?Callback function is required!}"
    shift 2

    if ! declare -F "${callback}" >/dev/null; then
        error "Callback function not found: ${callback}"
    fi

    # Read entries preserving YAML declaration order.
    local entries key item
    entries="$(yq -r \
        "${path} | to_entries | .[].key" \
        "${gPARAMETERS_FILE}")" || return 1

    while IFS= read -r key; do
        [[ -z "${key}" ]] && continue

        # Read the complete resource configuration.
        item="$(KEY="${key}" yq -o=json -I=0 \
            "${path}[strenv(KEY)]" \
            "${gPARAMETERS_FILE}")" || return 1

        # Invoke the callback once per resource.
        "${callback}" "${key}" "${item}" "${@}" || return 1

    done <<< "${entries}"
}

# ----------------------------------------------------------------------------------------------------------------------

# Creates or updates a property in an .env file.
#
# > update_env \
#    "../templates/app.env" \
#    "AZURE_STORAGE_ACCOUNT" \
#    "${STORAGE_ACCOUNT}"
update_env() {
    local file="${1}"
    local key="${2}"
    local value="${3}"
    local tmp

    tmp=$(mktemp) || return 1
    touch "${file}" || return 1

    awk -v key="${key}" -v value="${value}" '
        BEGIN { found = 0 }
        index($0, key "=") == 1 {
            if (!found) {
                print key "=" value
                found = 1
            }
            next
        }
        { print }
        END {
            if (!found) print key "=" value
        }
    ' "${file}" > "${tmp}" && mv "${tmp}" "${file}"
}

# Creates or updates a YAML property using yq.
#
# > yq '. | keys | .[]' AZR-RESOURCES.yaml
# > yq '.stages[]' AZR-RESOURCES.yaml
# > yq '.config | keys | .[]' AZR-RESOURCES.yaml
# > yq '.config.cosmosdb | keys | .[]' AZR-RESOURCES.yaml
# > yq '.config.cosmosdb.database' AZR-RESOURCES.yaml
#
# > update_yaml \
# >   "./AZR-RESOURCES.yaml" \
# >   ".config.cosmosdb.database" \
# >   "${COSMOSDB_DATABASE}"
update_yaml() {
    local file="${1}"
    local path="${2}"
    local value="${3}"

    VALUE="${value}" yq -i \
        "${path} = strenv(VALUE)" \
        "${file}"
}

# Creates or updates a JSON property.
#
# > update_json \
# >   "../templates/local.settings.json" \
# >   '["Values","AzureWebJobsStorage"]' \
# >   "${STORAGE_CONNECTION_STRING}"
update_json() {
    local file="${1}"
    local path="${2}"
    local value="${3}"
    local tmp

    tmp=$(mktemp) || return 1

    jq \
        --arg value "${value}" \
        --argjson path "${path}" \
        'setpath($path; $value)' \
        "${file}" > "${tmp}" && mv "${tmp}" "${file}"
}

# EOF