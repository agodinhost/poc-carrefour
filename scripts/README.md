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
`source "$(dirname "${0}")/commons-az.sh"`.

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

## Script names

- `xx-*.sh`: prepare the files the other scripts read. Example: set the app name and the stage.
- `create-*.sh`: create one resource group or one resource.
- `zz-delete-*.sh`: delete one resource group or one resource.
- `commons.sh`, `commons-az.sh`, `commons-az-*.sh`: shared functions only. They are never run alone.

## Add a new script

1. Create the file in this folder. Use the name `create-<resource>.sh` or `zz-delete-<resource>.sh`.
   Start the file with `#!/usr/bin/env bash`.
2. Source `commons-az-<resource>.sh` when it exists. Else source `commons-az.sh`.
   These files already source `commons.sh`.
3. Call `az_preconditions` and then `resources_load_rg` (or `resources_load_app`).
4. Read and write the resource registry with the stage variants: `az_get_resource`,
   `az_get_resource_required`, `az_set_resource`, `az_set_resource_once` and `az_del_resource`.
   Write the short path only. Example: `az_get_resource "vnet.name"`.
   The function adds the `.app.<stage>` part.
5. Quote every variable: write `"${VAR}"`, not `${VAR}`.
6. Check the file in the CI job (or at <https://www.shellcheck.net>) before you open a pull request.

## Good practices for these scripts

- `commons.sh` sets `set -euo pipefail` (fail on error, unset variable and pipeline failure).
  Do not set it again in the other files.
- Use `local` for function variables.
- Quote all variables. Use `"${VAR}"` when the value can have spaces or special characters.
- Use `if ! command; then` to check a failure. Do not check `$?` after the command.
- Use `$(...)` instead of backticks.
- Keep comments short and in simple language.
- Do not put secrets in the scripts. Read them from environment variables or Azure Key Vault.
- Use LF line endings. CRLF makes the script fail on Linux and in GitHub Actions.
- A function in a `commons` file must not call `exit`. Return a status and let the script decide.

## Files

- `*.sh`: provisioning scripts. See **Script names** above.
- `commons.sh`: shared functions without Azure calls (`error`, `log`, `validate_stage`,
  `get_resource`, `set_resource`, `get_parameter_opt`, `foreach_parameter`, ...).
- `commons-az.sh`: shared Azure functions (`az_preconditions`, `resources_load_rg`,
  the `az_*_resource*` stage variants, `az_json_to_args`, `az_resource_provider_register`, ...).
  It sources `commons.sh`.
- `commons-az-<resource>.sh`: Azure functions for one resource. Each one sources `commons-az.sh`
  and is sourced by its action script.
- `AZR-PARAMETERS.yaml`: manual parameters. The scripts only read it.
- `AZR-RESOURCES.yaml`: resource registry. The scripts read and write it.
- `.shellcheckrc`: ShellCheck configuration for this folder.
- `tests/shellcheck.test.sh`: ShellCheck test for the commons, `xx`, create and delete scripts.
- `scraps/`: old files that no script uses. Do not add new files here.
