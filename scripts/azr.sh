#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Runs one create or delete action.
#
# > azr.sh <create|delete> <resource>
# > azr.sh create aca
# > azr.sh delete otel
#
# Prerequisites: Azure CLI (https://aka.ms/azure-cli) and `az login`.
# Requires an authenticated Azure CLI session (az login).
# ---------------------------------------------------------------------------

gAZR_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
gAZR_RESOURCES="aca appconfig cosmosdb function keyvault otel resource-group servicebus storage-account vnet"

usage() {
    printf 'Usage: %s <create|delete> <resource>\n' "$(basename "${0}")" >&2
    printf 'Resources: %s\n' "${gAZR_RESOURCES}" >&2
}

gAZR_ACTION="${1:-}"
gAZR_RESOURCE="${2:-}"
gAZR_ACTION="${gAZR_ACTION,,}"
gAZR_RESOURCE="${gAZR_RESOURCE,,}"

if [[ -z "${gAZR_ACTION}" || -z "${gAZR_RESOURCE}" ]]; then
    usage
    exit 1
fi

case "${gAZR_ACTION}" in
    create|delete)
        ;;
    *)
        printf "ERROR: unknown action '%s'. Use 'create' or 'delete'.\n" "${gAZR_ACTION}" >&2
        usage
        exit 1
        ;;
esac

gAZR_FILE="${gAZR_DIR}/actions/${gAZR_ACTION}-${gAZR_RESOURCE}.sh"

if [[ ! -f "${gAZR_FILE}" ]]; then
    printf "ERROR: action '%s', unknown resource '%s'.\n" "${gAZR_ACTION}" "${gAZR_RESOURCE}" >&2
    usage
    exit 1
fi

# The action file sources its own commons file and runs the action.
# shellcheck disable=SC1090
source "${gAZR_FILE}"
