#!/usr/bin/env bash
# Tests for scripts/azure-commons.sh.
# Run from the project root:  bash scripts/tests/azure-commons.test.sh
# Uses only Bash. It does not call Azure: a fake 'az' command replaces the real one.

set -uo pipefail

cd "$(dirname "$0")/.." || exit 1

pass=0
fail=0

ok() {
    pass=$((pass + 1))
    printf 'ok   - %s\n' "$1"
}

fail() {
    fail=$((fail + 1))
    printf 'FAIL - %s\n' "$1"
    printf '       %s\n' "$2"
}

assert_eq() {
    local name="$1" expected="$2" actual="$3"
    if [ "${expected}" = "${actual}" ]; then
        ok "${name}"
    else
        fail "${name}" "expected '${expected}', got '${actual}'"
    fi
}

assert_contains() {
    local name="$1" needle="$2" haystack="$3"
    case "${haystack}" in
        *"${needle}"*) ok "${name}" ;;
        *) fail "${name}" "expected to contain '${needle}', got '${haystack}'" ;;
    esac
}

# 1. Default values.
out="$(bash -c 'source ./azure-commons.sh; printf "%s|%s|%s" "${ENVIRONMENT}" "${LOCATION}" "${RESOURCE_GROUP}"')"
assert_eq 'default environment, location and resource group' \
    'dev|brazilsouth|poc-carrefour-rg-dev' "${out}"

# 2. Environment from the first argument.
out="$(bash -c 'source ./azure-commons.sh hml; printf "%s|%s" "${ENVIRONMENT}" "${RESOURCE_GROUP}"')"
assert_eq 'environment from argument' 'hml|poc-carrefour-rg-hml' "${out}"

# 3. Environment from AZURE_ENVIRONMENT.
out="$(AZURE_ENVIRONMENT=prd bash -c 'source ./azure-commons.sh; printf "%s" "${ENVIRONMENT}"')"
assert_eq 'environment from AZURE_ENVIRONMENT' 'prd' "${out}"

# 4. Invalid environment stops the script.
out="$(bash -c 'source ./azure-commons.sh qa' 2>&1)"
status=$?
assert_eq 'invalid environment exits with code 1' '1' "${status}"
assert_contains 'invalid environment prints an error' "invalid environment 'qa'" "${out}"

# 5. az_preconditions fails when the Azure CLI is missing.
empty_bin="$(mktemp -d)"
trap 'rm -rf "${empty_bin}"' EXIT
bash_bin="$(command -v bash)"
out="$(PATH="${empty_bin}" "${bash_bin}" -c 'source ./azure-commons.sh; az_preconditions' 2>&1)"
status=$?
assert_eq 'missing Azure CLI exits with code 1' '1' "${status}"
assert_contains 'missing Azure CLI prints an error' 'Azure CLI is not installed' "${out}"

# 6. az_preconditions passes with a fake Azure CLI on PATH.
fake_bin="$(mktemp -d)"
trap 'rm -rf "${empty_bin}" "${fake_bin}"' EXIT
printf '#!/bin/sh\nexit 0\n' > "${fake_bin}/az"
chmod +x "${fake_bin}/az"

out="$(PATH="${fake_bin}:${PATH}" bash -c 'source ./azure-commons.sh; az_preconditions' 2>&1)"
status=$?
assert_eq 'present Azure CLI exits with code 0' '0' "${status}"
assert_contains 'az_preconditions prints the environment' "ENVIRONMENT: 'dev'" "${out}"
assert_contains 'az_preconditions prints the location' "LOCATION: 'brazilsouth'" "${out}"

printf '\n%d passed, %d failed\n' "${pass}" "${fail}"
[ "${fail}" -eq 0 ]
