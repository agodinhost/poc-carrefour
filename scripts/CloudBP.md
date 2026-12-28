# CloudBP: Cloud Blueprint

## Overview

**CloudBP** is a lightweight CLI for organizing, executing, and recording incremental cloud resource provisioning. It combines reusable, prefilled blueprints with YAML-defined parameters and provider-specific provisioning operations, without attempting to hide the differences between Azure, AWS, and Google Cloud.

> **Core principle:** Standardize the provisioning workflow, not the cloud providers' resources.

## The Problem It Solves

Projects often duplicate scripts, parameters, naming conventions, and procedures for provisioning interdependent resources. Cloud configuration also involves many options that are difficult to remember or recreate consistently. CloudBP centralizes automation and provides reusable blueprint templates for common scenarios, while each project retains its own configuration files.

## Goals

- Offer reusable, prefilled blueprints tailored to common project needs and specific cloud providers.
- Accelerate setup by providing practical defaults and reminders of required resource settings.
- Allow teams to customize a blueprint without rewriting provisioning logic.
- Execute individual steps to provision, inspect, and delete resources.
- Reuse scripts and shared functions across projects.
- Separate desired parameters from the values actually used.
- Pass resource names, endpoints, and identifiers between dependent steps.
- Support safe reruns by checking resources against the actual cloud environment.
- Keep provider-specific implementations separate without promising identical service behavior.
- Remain lightweight, portable, and easy to debug.

## Proposed Structure

**Tool installation**, outside application projects:

```text
cloudbp/
├── bin/cloudbp
├── lib/
│   ├── commons.sh
│   └── yaml.sh
├── blueprints/
│   ├── azure/
│   │   ├── web-api/
│   │   └── event-worker/
│   ├── aws/          # future
│   └── gcp/          # future
└── providers/
    ├── azure/
    ├── aws/          # future
    └── gcp/          # future
```

**Within each application project:**

```text
infra/
├── CLOUDBP-PARAMETERS.yaml
├── CLOUDBP-RESOURCES.yaml
├── policies/
│   └── no-index.json
└── templates/
    ├── local.settings.json
    └── host.json
```

### Blueprint Templates

Blueprints are **starting points, not rigid abstractions**. Each template can include prefilled parameters, naming conventions, typical resource dependencies, and example configuration files for a specific provider and workload.

For example, an Azure event-driven application blueprint could suggest a document database, messaging resources, a worker, and the related configuration keys. A different blueprint could target a simple web API. Templates make commonly needed settings easier to discover, review, and adapt without requiring developers to remember every cloud-specific option.

The proposed workflow is to **select a blueprint, copy its configuration into the project, customize it, and provision resources step by step**. Provider-specific options remain visible and editable. Templates are curated examples, not guarantees that equivalent services exist across clouds.

### Configuration File Responsibilities

| File | Purpose |
|---|---|
| `CLOUDBP-PARAMETERS.yaml` | Defines desired settings, defaults, and stage-specific overrides. Maintained manually and read by provisioning scripts. |
| `CLOUDBP-RESOURCES.yaml` | Records resource names, identifiers, and actual configuration values used during provisioning. Updated by scripts. |
| JSON and ENV templates | Supply local development and application runtime configuration. |

The resource registry **does not replace querying the cloud provider**. A recorded entry does not prove that a resource still exists.

## Provisioning Step Workflow

1. Optionally initialize the project from a provider- and workload-specific blueprint.
2. Resolve the project, provider, and deployment stage (`dev`, `hml`, or `prd`).
3. Read global defaults and stage-specific overrides.
4. Check the actual resource in the selected cloud provider.
5. Create or reuse the resource as appropriate.
6. Verify the outcome and record the resulting values in the resource registry.
7. Make those values available to subsequent steps and application templates.

Proposed CLI usage:

```bash
cloudbp init --provider azure --blueprint event-worker
cloudbp azure create rg
cloudbp azure create cosmosdb 
cloudbp azure create servicebus
cloudbp azure create aca
cloudbp azure delete cosmosdb
```

These commands illustrate the intended interface; they are not a claim that every command is already implemented.

## Architecture and Evolution

The **shared core** handles CLI dispatch, blueprint initialization, YAML access, validation, logging, and execution context. **Provider adapters** contain the Azure CLI, AWS CLI, or gcloud-specific logic. **Application projects** supply configuration without copying provisioning scripts.

The initial migration can use a dispatcher that invokes existing Bash scripts with their original arguments and shared functions. The main structural change is separating the tool installation directory from the application project directory.

## Intentional Non-Goals

CloudBP is **not intended to**:

- Replace Terraform, OpenTofu, or Pulumi as a full infrastructure-as-code engine.
- Guarantee identical behavior across services such as Cosmos DB, DynamoDB, and Firestore.
- Maintain an exhaustive catalog of every cloud service or configuration option.
- Implement comprehensive state management, infrastructure diffing, automatic rollback, or continuous reconciliation.
- Conceal provider-specific capabilities when they matter to the application.

## Suggested Next Steps

1. Wrap the existing Azure scripts behind the `cloudbp` command.
2. Standardize paths, validation, and error handling.
3. Formalize and document the two YAML file conventions.
4. Extract one or two curated Azure blueprints from working POC configurations.
5. Add `validate` and `status` commands, followed by `dry-run` if useful.
6. Test a second cloud provider with one simple resource before expanding support.

## One-Sentence Summary

**CloudBP is a lightweight, step-by-step provisioning toolkit: projects start from reusable, provider-specific blueprints, customize parameters, run cloud-specific provisioning steps, and record the results for reuse.**
