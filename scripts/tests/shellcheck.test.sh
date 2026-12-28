#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Runs ShellCheck on the dispatcher, the shared lib, and every vendor file.
# Run from any folder: bash scripts/tests/shellcheck.test.sh
# Needs the shellcheck command in PATH.
# ---------------------------------------------------------------------------
set -uo pipefail

gTESTS_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
gSCRIPTS_DIR="$(cd "${gTESTS_DIR}/.." && pwd)"

if ! command -v shellcheck >/dev/null 2>&1; then
    printf 'ERROR: shellcheck is not installed or not in PATH.\n' >&2
    exit 1
fi

cd "${gSCRIPTS_DIR}" || exit 1

# ShellCheck reads .shellcheckrc in the current folder.
gFILES=(
    CloudBP.sh
)

shopt -s nullglob
gFILES+=(lib/*.sh)
gFILES+=(azr/*.sh)
gFILES+=(azr/commons/*.sh)
gFILES+=(azr/xx/*.sh)
shopt -u nullglob

gFAILED=0
gCOUNT=0

for gFILE in "${gFILES[@]}"; do
    gCOUNT=$((gCOUNT + 1))
    if shellcheck "${gFILE}"; then
        printf 'PASS: %s\n' "${gFILE}"
    else
        printf 'FAIL: %s\n' "${gFILE}"
        gFAILED=$((gFAILED + 1))
    fi
done

printf '\nChecked %d files, %d failed.\n' "${gCOUNT}" "${gFAILED}"

if [[ "${gFAILED}" -gt 0 ]]; then
    exit 1
fi
