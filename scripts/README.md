# CloudBP Scripts

Shell scripts for the Azure provisioning of the API de Lançamentos POC (Banco Carrefour).

The scripts use Bash and the provider CLI. For Azure, that CLI is `az`.
The tool is CloudBP. It can get more providers later, for example AWS and GCP.

## Structure

```text
scripts/
├── CloudBP.sh               dispatcher: runs one action
├── lib/commons.sh           shared functions, no provider CLI calls
├── azr/                     provider folder for Azure
│   ├── create-<resource>.sh one action file per resource
│   ├── delete-<resource>.sh one action file per resource
│   ├── commons/             Azure shared functions
│   └── xx/                  preparation helpers
├── CloudBP.yaml             manual parameters (read only)
├── CloudBP-Resources.yaml   resource registry (read and written)
├── CloudBP-Vault.yaml       vault names (read only)
├── tests/                   checks that do not need a cloud account
└── scraps/                  old files that no script uses
```

Every provider has the same shape: `<vendor>/<action>-<resource>.sh` and `<vendor>/commons/`.
Only `CloudBP.sh` is in the root.

## How to run an action

`CloudBP.sh` takes the vendor, the action and the resource.

```bash
bash CloudBP.sh azr create otel
bash CloudBP.sh azr create aca
bash CloudBP.sh azr delete otel
```

Vendors: `azr`.

Azure resources: `aca appconfig cosmosdb function keyvault otel resource-group
servicebus storage-account vnet`.

`CloudBP.sh` reads `azr/<action>-<resource>.sh`.
Each action file is small. It sources its commons file and runs the action,
so no action lives in the dispatcher.

## Add a new action

1. Create the file `azr/<action>-<resource>.sh` in the `azr` folder.
   The action is `create` or `delete`.
   Start the file with a short `#` comment and the line
   `# Usage: bash CloudBP.sh azr <action> <resource>`.
2. Source `commons/commons-az-<resource>.sh` when it exists. Else source `commons/commons-az.sh`.
   Use `source "$(dirname "${BASH_SOURCE[0]}")/commons/commons-az.sh"`.
   These files already source `../../lib/commons.sh`.
3. Call `az_preconditions` and then `resources_load_rg` (or `resources_load_app`).
4. Read and write the resource registry with the stage variants: `az_get_resource`,
   `az_get_resource_required`, `az_set_resource`, `az_set_resource_once` and `az_del_resource`.
   Write the short path only. Example: `az_get_resource "vnet.name"`.
   The function adds the `.app.<stage>` part.
5. Quote every variable: write `"${VAR}"`, not `${VAR}`.
6. Check the file in the CI job (or at <https://www.shellcheck.net>) before you open a pull request.

## Add a new vendor

1. Create the folder for the vendor. Example: `aws/`.
2. Add `aws/commons/` for the shared functions of that vendor.
3. Create one action file per resource: `aws/create-<resource>.sh`, `aws/delete-<resource>.sh`.
4. Add the vendor name to `gCLOUDBP_VENDORS` in `CloudBP.sh`.
5. Keep the provider code inside its folder. Put provider-neutral code in `lib/`.

## Online ways to check the scripts

### GitHub Actions (automatic)

The workflow `.github/workflows/ci.yml` has a job named `shell-scripts`.
It runs on every push and pull request.
It does three checks:

1. **Lint:** runs ShellCheck on every script.
2. **Syntax:** runs `bash -n` on every script.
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
`source` calls such as `lib/commons.sh` and `azr/commons/commons-az.sh`.

## Run the checks on your machine (optional)

You only need Bash and, for lint, ShellCheck.

```bash
# Lint (needs the shellcheck command)
cd scripts
shellcheck CloudBP.sh lib/*.sh azr/*.sh azr/commons/*.sh azr/xx/*.sh tests/*.sh

# Syntax check (only Bash)
for f in CloudBP.sh lib/*.sh azr/*.sh azr/commons/*.sh azr/xx/*.sh; do bash -n "$f"; done

# Tests (only Bash, no Azure account needed)
bash tests/shellcheck.test.sh
```

The test needs ShellCheck and does not touch Azure.

## Script names

- `CloudBP.sh`: the dispatcher. It checks the arguments and runs one action file.
- `lib/commons.sh`: shared functions without provider CLI calls.
- `azr/create-<resource>.sh`: create one resource group or one resource.
- `azr/delete-<resource>.sh`: delete one resource group or one resource.
- `azr/commons/*.sh`: shared Azure functions only. They are never run alone.
- `azr/xx/*.sh`: prepare the files the other scripts read. Example: set the app name and the stage.

## Good practices for these scripts

- `lib/commons.sh` sets `set -euo pipefail` (fail on error, unset variable and pipeline failure).
  Do not set it again in the other files.
- Use `local` for function variables.
- Quote all variables. Use `"${VAR}"` when the value can have spaces or special characters.
- Use `if ! command; then` to check a failure. Do not check `$?` after the command.
- Use `$(...)` instead of backticks.
- Keep comments short and in simple language.
- Do not put secrets in the scripts. Read them from environment variables or the vault.
- Use LF line endings. CRLF makes the script fail on Linux and in GitHub Actions.
- A function in a `commons` file must not call `exit`. Return a status and let the script decide.

## Files

- `CloudBP.sh`: the dispatcher.
- `lib/commons.sh`: shared functions without provider CLI calls (`error`, `log`, `validate_stage`,
  `get_resource`, `set_resource`, `get_parameter_opt`, `foreach_parameter`, ...).
  It also holds the paths of the YAML files.
- `azr/commons/commons-az.sh`: shared Azure functions (`az_preconditions`, `resources_load_rg`,
  the `az_*_resource*` stage variants, `az_json_to_args`, `az_resource_provider_register`, ...).
  It sources `lib/commons.sh`.
- `azr/commons/commons-az-<resource>.sh`: Azure functions for one resource.
  Each one sources `commons-az.sh` and is sourced by its action script.
- `CloudBP.yaml`: manual parameters. The scripts only read it.
- `CloudBP-Resources.yaml`: resource registry. The scripts read and write it.
- `CloudBP-Vault.yaml`: vault names. The scripts only read it.
- `.shellcheckrc`: ShellCheck configuration for this folder.
- `tests/shellcheck.test.sh`: ShellCheck test for the dispatcher and every script.
- `scraps/`: old files that no script uses. Do not add new files here.
