# Scripts

Shell scripts for the Azure provisioning of the API de Lançamentos POC (Banco Carrefour).

The scripts use Bash and Azure CLI (`az`).
Keep them in this folder, and keep this folder in good shape like any other project.

## Online ways to check the scripts

### GitHub Actions (automatic)

The workflow `.github/workflows/ci.yml` has a job named `shell-scripts`.
It runs on every push and pull request.
It does three checks:

1. **Lint:** runs ShellCheck on every `*.sh` file.
2. **Syntax:** runs `bash -n` on every `*.sh` file.
3. **Tests:** runs `scripts/tests/shellcheck.test.sh`.

You do not install anything on your machine. GitHub runs the checks.

To see the result, open the repository **Actions** tab and select the `CI` workflow.

### ShellCheck.net (one file at a time)

Open <https://www.shellcheck.net>.
Paste a script in the page and click **Check**.
The site shows common errors, best practices and suggestions for each line.

This is the same tool that the CI job uses.
The CI job uses the command line version, so it checks all files together.

ShellCheck reads the file `scripts/.shellcheckrc`.
That file tells ShellCheck that these scripts are Bash and how to follow
`source "$(dirname "$0")/azure-commons.sh"`.

## Run the checks on your machine (optional)

You only need Bash and, for lint, ShellCheck.

```bash
# Lint (needs the shellcheck command)
cd scripts
shellcheck *.sh tests/*.sh

# Syntax check (only Bash)
for f in scripts/*.sh; do bash -n "$f"; done

# Tests (only Bash, no Azure account needed)
bash scripts/tests/shellcheck.test.sh
```

The test needs ShellCheck and does not touch Azure.

## Add a new script

1. Create the file in this folder with the name `NN-name.sh` and a `#!/bin/bash` line.
2. Copy `commons-az.sh` (or the specific `commons-az-<resource>.sh`) at the start when the script uses Azure, and call
   `az_preconditions` and `rg_create`.
3. Quote every variable: write `"${VAR}"`, not `${VAR}`.
4. Use `"${1:-${AZURE_ENVIRONMENT:-dev}}"` for the environment argument.
5. Check the file in the CI job (or at <https://www.shellcheck.net>) before you open a pull request.

## Good practices for these scripts

- Start with `set -euo pipefail` (fail on error, unset variable and pipeline failure).
- Use `local` for function variables.
- Quote all variables. Use `"${VAR}"` when the value can have spaces or special characters.
- Use `if ! command; then` to check a failure. Do not check `$?` after the command.
- Use `$(...)` instead of backticks.
- Keep comments short and in simple language.
- Do not put secrets in the scripts. Read them from environment variables or Azure Key Vault.
- Use LF line endings. CRLF makes the script fail on Linux and in GitHub Actions.
- Keep helper functions in `commons-az.sh`. The tests cover this file.

## Files

- `*.sh`: provisioning scripts. The number is the run order.
- `commons-az.sh`: shared Azure functions (`az_preconditions`, `resources_load_rg`, ...). It sources `commons.sh`.
- `commons-az-*.sh`: Azure functions per resource. Each one sources `commons-az.sh` and is sourced by its action script.
- `.shellcheckrc`: ShellCheck configuration for this folder.
- `tests/shellcheck.test.sh`: ShellCheck test for `commons.sh`, `commons-az.sh`, and all create and delete scripts.
- `*.TODO` and `*.out`: notes and sample output. They are not scripts.
