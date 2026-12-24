

```bash
#!/usr/bin/env bash

set -euo pipefail

source "$(dirname "$0")/../config/common.sh"
source "$(dirname "$0")/../config/provision.env"

# Create the Storage Account.
az storage account create \
    --resource-group "${RESOURCE_GROUP}" \
    --name "${STORAGE_ACCOUNT}" \
    --location "${LOCATION}" \
    --sku Standard_LRS \
    --kind StorageV2 \
    --access-tier Hot \
    --output none

# Retrieve the connection string.
STORAGE_CONNECTION_STRING=$(
    az storage account show-connection-string \
        --resource-group "${RESOURCE_GROUP}" \
        --name "${STORAGE_ACCOUNT}" \
        --query connectionString \
        --output tsv
)

# Update application configuration.
set_env \
    "../templates/app.env" \
    "AZURE_STORAGE_ACCOUNT" \
    "${STORAGE_ACCOUNT}"

# Update Azure Functions configuration.
set_json \
    "../templates/local.settings.json" \
    '["Values","AzureWebJobsStorage"]' \
    "${STORAGE_CONNECTION_STRING}"
```

Arquivo	            Estratégia
.env	              Atualização por chave
local.settings.json	Atualização com jq
host.json	          Preferencialmente estático
provision-XXX.env   Configuração central dos scripts, por stage (dev, hml e prod)
common.sh	          Funções reutilizáveis

.env	              Bash
.json	              jq
.yaml / .yml	      yq
application.yaml
do Spring Boot	    Preferencialmente estático

Também colocaria os arquivos gerados com credenciais no .gitignore, mantendo no Git apenas templates sem segredos.

Uma melhoria que considero especialmente importante: não usar os arquivos locais como fonte definitiva do estado dos recursos Azure. Os scripts devem consultar os recursos existentes pelo Azure CLI e atualizar os arquivos com os valores reais.

Assim, se você executar novamente o provisionamento, os arquivos locais serão sincronizados com a infraestrutura existente.

renomear hml para qa

# para ler/gravar arquivos json
> winget install --id jqlang.jq --exact

# para ler/gravar arquivos yaml
> winget install --id MikeFarah.yq --exact

---
TODO: set app config
  OU
  env (quando for local)

TODO: set key vault
  apenas prod?

