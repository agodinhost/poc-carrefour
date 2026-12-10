# Documentação de Diagramas C4 Model em PlantUML — POC Banco Carrefour (v3)

Este documento consolida a suíte completa de **Diagramas C4 Model** (Níveis 1 a 4) desenvolvidos em sintaxe **PlantUML** utilizando a biblioteca oficial `C4-PlantUML` (`https://github.com/plantuml-stdlib/C4-PlantUML`), incorporando todos os tópicos e refinamentos de arquitetura discutidos:
* **Microsserviço de API Unificado (`api-lancamentos`)** e **Worker de Consolidação (`worker-consolidacao`)**
* **CQRS Lógico + EDA (Event-Driven Architecture)**
* **Azure Container Apps (Serverless Containers)** para o microsserviço `api-lancamentos` e `worker-consolidacao`
* **Azure Function App** para o Listener do Cosmos DB Change Feed (CDC)
* **Criptografia em Repouso (TDE / AES-256)** transparente no Cosmos DB com Azure Key Vault e Managed Identities
* **Dispensa do Redis:** Point Reads no Cosmos DB (`< 10ms`, `1 RU`) atendendo a **50 req/s** na consulta de saldo
* **Data Lifecycle Management (DLM):** Retenção NoSQL via TTL (365 dias para Lançamentos, 730 dias para Saldos), exportação em Apache Parquet para **Azure Data Lake Storage Gen2 (ADLS)** e consultas históricas longas via **Azure Synapse Serverless SQL** (`OPENROWSET`).

## 1. Nível 1: Diagrama de Contexto (`proposta-c4-context.puml`)

Apresenta a visão de mais alto nível da solução de Fluxo de Caixa do Banco Carrefour com seus atores e integrações externas.

```plantuml
@startuml proposta-c4-context
!include https://raw.githubusercontent.com/plantuml-stdlib/C4-PlantUML/master/C4_Context.puml

SHOW_PERSON_OUTLINE()
LAYOUT_WITH_LEGEND()

title Diagrama de Contexto (Nível 1) — Fluxo de Caixa Banco Carrefour

Person(comerciante, "Comerciante / PDV", "Ator do sistema que registra movimentações financeiras diárias (crédito/débito) e consulta o saldo consolidado (operacional e histórico).")
Person(admin, "Administrador / Backoffice", "Operador responsável pelo monitoramento de observabilidade, reconciliação (UC05), auditoria e retenção fiscal.")

System(sistemaCarrefour, "API de Lançamentos da POC do Banco Carrefour", "Gerencia lançamentos imutáveis através da api-lancamentos, apura o saldo consolidado diário em tempo real (< 10ms) e executa a retenção de dados (DLM) em Data Lake.")

System_Ext(idp, "Azure Entra ID (IdP)", "Provedor de Identidade para autenticação OAuth 2.0 / OpenID Connect, validação de tokens JWT e certificados mTLS.")
System_Ext(erp, "ERP / Automação Comercial", "Sistemas externos de terceiros (PDVs, ERPs) integrados via REST API para envio automatizado de transações.")

Rel(comerciante, sistemaCarrefour, "Registra lançamentos e consulta saldo consolidado via api-lancamentos", "HTTPS / REST API")
Rel(admin, sistemaCarrefour, "Monitora métricas, DLQ, executa reconciliação e auditoria", "HTTPS / Dashboard")
Rel(erp, sistemaCarrefour, "Envia transações financeiras em tempo real", "HTTPS / mTLS / REST API")
Rel(sistemaCarrefour, idp, "Valida autenticação, escopos JWT (write:lancamentos, read:saldos, read:historico) e mTLS", "HTTPS / OpenID Connect")
@enduml
```

## 2. Nível 2: Diagrama de Contêineres com DLM (`proposta-c4-container.puml`)

Detalha a topologia de microsserviços na **Microsoft Azure**, o microsserviço unificado de API **`api-lancamentos`**, o **`worker-consolidacao`**, a segregação **CQRS Lógico + EDA**, criptografia TDE AES-256 e a camada de **Data Lifecycle Management (DLM)** com ADLS Gen2 e Synapse SQL.

```plantuml
@startuml proposta-c4-container
!include https://raw.githubusercontent.com/plantuml-stdlib/C4-PlantUML/master/C4_Container.puml

SHOW_PERSON_OUTLINE()
LAYOUT_WITH_LEGEND()

title Diagrama de Contêineres (Nível 2) — CQRS + EDA + Data Lifecycle Management (DLM) na Azure

Person(comerciante, "Comerciante / PDV", "Usuário final interagindo via Dashboard Web, App ou PDV.")

System_Boundary(azure, "Microsoft Azure Cloud Environment (VNet)") {
    Container(apim, "API Gateway & WAF", "Azure API Management (Layer 7)", "Ponto de entrada único L7. Aplica Rate Limiting, mTLS, validação RFC 7807 e autenticação JWT.")
    
    Container(apiLancamentos, "API de Fluxo de Caixa (api-lancamentos)", "Java / Spring Boot (Azure Container Apps)", "Microsserviço unificado de API. Exposição das rotas REST de escrita, extratos operacionais, saldos consolidados e consultas históricas (CQRS Lógico).")
    
    ContainerDb(cosmosWrite, "Cosmos DB: Lancamentos", "Azure Cosmos DB (NoSQL)", "Documentos imutáveis (partitionKey = comercianteId). TTL = 365 dias. Criptografia AES-256 em repouso.")
    
    Container(changeFeedTrigger, "CDC Processor", "Azure Function (FaaS Trigger)", "Escuta o Cosmos DB Change Feed nativamente (CDC) e publica o evento LancamentoRealizadoEvent.")
    
    ContainerQueue(serviceBus, "Barramento de Eventos", "Azure Service Bus (Topic)", "Tópico assíncrono (lancamentos-realizados) com Subscription worker-consolidacao e Dead Letter Queue (DLQ).")
    
    Container(workerConsolidacao, "Worker de Consolidação (worker-consolidacao)", "Worker Service (Azure Container Apps)", "Consome eventos assincronamente do Service Bus, acumula totais diários e faz Upsert no container SaldosDiarios.")
    
    ContainerDb(cosmosRead, "Cosmos DB: SaldosDiarios", "Azure Cosmos DB (NoSQL)", "Projeção pré-calculada por (comercianteId, dataConsolidacao). TTL = 730 dias. Point Read < 10ms (1 RU) para 50 req/s sem Redis. Criptografia AES-256 em repouso.")
    
    ContainerDb(adlsGen2, "Data Lake Storage (ADLS Gen2)", "Azure Storage (Cold Tier)", "Cold Storage de longo prazo (5-10 anos). Armazena lançamentos e saldos antigos em Apache Parquet.")
    
    Container(synapseSql, "Synapse Serverless SQL", "Azure Synapse Analytics", "Executa queries OPENROWSET sobre Parquet em ADLS Gen2 para consultas históricas longas (> 1/2 anos).")
    
    Container(keyVault, "Cofre de Segredos", "Azure Key Vault", "Armazena certificados mTLS e chaves de criptografia. Acesso via Managed Identities (Zero Hardcoding).")
}

Rel(comerciante, apim, "Chamadas REST HTTPS", "JSON / TLS 1.3")
Rel(apim, apiLancamentos, "Encaminha requisições REST autenticadas (POST/GET)", "HTTP / Private Endpoint")
Rel(apiLancamentos, cosmosWrite, "Point Write imutável no POST e Point Read no GET (/v1/lancamentos)", "SDK Cosmos DB NoSQL (< 10ms)")
Rel(cosmosWrite, changeFeedTrigger, "Dispara CDC em ordem de partição", "Cosmos DB Change Feed")
Rel(changeFeedTrigger, serviceBus, "Publica LancamentoRealizadoEvent", "AMQP / TLS 1.3")
Rel(serviceBus, workerConsolidacao, "Consumo assíncrono via Subscription", "AMQP / TLS 1.3")
Rel(workerConsolidacao, cosmosRead, "Upsert de saldo consolidado", "SDK Cosmos DB NoSQL")
Rel(apiLancamentos, cosmosRead, "Point Read no GET /v1/saldos/consolidado", "SDK Cosmos DB NoSQL (< 10ms, 1 RU - 50 req/s)")

Rel(cosmosWrite, adlsGen2, "Exporta contínuo via Synapse Link / CDC Offload", "Parquet / Zero RU")
Rel(cosmosRead, adlsGen2, "Exporta consolidados para Cold Storage", "Parquet / Zero RU")
Rel(apiLancamentos, synapseSql, "Roteia consultas históricas GET /v1/*/historico (> TTL)", "HTTPS / T-SQL")
Rel(synapseSql, adlsGen2, "Query Serverless OPENROWSET sobre Parquet", "ABFSS Driver")
Rel(apiLancamentos, keyVault, "Obtém segredos via Managed Identity", "HTTPS")
Rel(workerConsolidacao, keyVault, "Obtém segredos via Managed Identity", "HTTPS")
@enduml
```

## 3. Nível 3: Diagramas de Componentes

### 3.1 Microsserviço de API — `api-lancamentos` (`proposta-c4-component-write.puml`)

```plantuml
@startuml proposta-c4-component-write
!include https://raw.githubusercontent.com/plantuml-stdlib/C4-PlantUML/master/C4_Component.puml

LAYOUT_WITH_LEGEND()

title Diagrama de Componentes (Nível 3) — Microsserviço de API (api-lancamentos)

Container_Boundary(apiLancamentos, "API de Fluxo de Caixa (api-lancamentos / Spring Boot)") {
    Component(controllerWrite, "LancamentosController", "REST Controller", "Expõe POST /v1/lancamentos e GET /v1/lancamentos, validando o payload conforme RFC 7807.")
    Component(controllerRead, "SaldosQueryController", "REST Controller", "Expõe GET /v1/saldos/consolidado e rotas históricas GET /v1/*/historico.")
    Component(authFilter, "Auth & Scope Filter", "Spring Security Middleware", "Valida a assinatura do token JWT (escopos write:lancamentos, read:saldos, read:historico) e mTLS.")
    Component(idempotencyValidator, "ChaveIdempotenciaValidator", "Domain Service", "Verifica no repositório se a chaveIdempotencia (id) já foi processada.")
    Component(commandHandler, "RegistrarLancamentoCommandHandler", "CQRS Command Handler", "Orquestra a regra de negócio de criação do lançamento imutável.")
    Component(domainAggregate, "FluxoDeCaixaAggregate", "DDD Aggregate Root", "Garante invariantes de domínio (valor > 0, moeda BRL, imutabilidade financeira).")
    Component(writeRepository, "LancamentoCosmosRepository", "Infrastructure Adapter", "Persiste e consulta lançamentos no Azure Cosmos DB via SDK NoSQL.")
    Component(readRepository, "SaldoCosmosRepository", "Infrastructure Adapter", "Executa Point Reads diretos no container SaldosDiarios (< 10ms, 1 RU - 50 req/s).")
    Component(synapseAdapter, "SynapseHistoricoAdapter", "Infrastructure Adapter", "Consulta arquivos Parquet no Data Lake via Synapse Serverless SQL (> TTL).")
    Component(managedIdentity, "ManagedIdentitySecurityConfig", "Spring Cloud Azure Security", "Autentica o serviço no Cosmos DB e Synapse sem hardcoding de senhas.")
}

ContainerDb(cosmosWriteDB, "Cosmos DB: Lancamentos", "Azure Cosmos DB (NoSQL)", "Container de escrita imutável. Criptografia AES-256 (TDE). TTL = 365 dias.")
ContainerDb(cosmosReadDB, "Cosmos DB: SaldosDiarios", "Azure Cosmos DB (NoSQL)", "Container de leitura de saldos. Criptografia AES-256 (TDE). TTL = 730 dias.")
ContainerDb(adlsGen2Storage, "ADLS Gen2 Data Lake", "Azure Storage (Cold Tier)", "Arquivos Parquet históricos de saldos e lançamentos (> TTL).")

Rel(controllerWrite, authFilter, "Filtra requisição por escopo e token")
Rel(controllerRead, authFilter, "Filtra requisição por escopo e token")
Rel(controllerWrite, commandHandler, "Envia RegistrarLancamentoCommand")
Rel(commandHandler, idempotencyValidator, "Valida duplicidade de chave")
Rel(commandHandler, domainAggregate, "Instancia lançamento e valida regras")
Rel(commandHandler, writeRepository, "Persiste lançamento imutável")
Rel(writeRepository, cosmosWriteDB, "Insere/busca documento JSON")

Rel(controllerRead, readRepository, "Point Read direto (< 10ms, 1 RU)", "SDK Cosmos DB NoSQL")
Rel(controllerRead, synapseAdapter, "Roteia consultas históricas (> TTL)")
Rel(synapseAdapter, adlsGen2Storage, "Query Serverless OPENROWSET", "T-SQL / ABFSS Driver")
Rel(writeRepository, managedIdentity, "Usa token Azure Entra ID")
Rel(readRepository, managedIdentity, "Usa token Azure Entra ID")
@enduml
```

### 3.2 Worker de Consolidação Assíncrona — `worker-consolidacao` (`proposta-c4-component-read.puml`)

```plantuml
@startuml proposta-c4-component-read
!include https://raw.githubusercontent.com/plantuml-stdlib/C4-PlantUML/master/C4_Component.puml

LAYOUT_WITH_LEGEND()

title Diagrama de Componentes (Nível 3) — Worker de Consolidação Assíncrona (worker-consolidacao)

Container_Boundary(workerConsolidacao, "Worker de Consolidação Assíncrona (Background Service)") {
    Component(eventListener, "ServiceBusEventListener", "AMQP Listener", "Escuta a Subscription do Azure Service Bus e gerencia checkpoints de mensagens.")
    Component(deduplicationFilter, "DeduplicationFilter", "Application Service", "Evita reprocessamento de eventos duplicados através do tracking de lancamentoId.")
    Component(eventHandler, "AcumularSaldoEventHandler", "CQRS Event Handler", "Orquestra a leitura da projeção atual e cálculo do novo saldo acumulado.")
    Component(saldoAggregate, "SaldoDiarioConsolidadoAggregate", "DDD Aggregate Root", "Calcula totais acumulados (TotalCreditos, TotalDebitos, SaldoFinal).")
    Component(readRepository, "SaldoCosmosRepository", "Infrastructure Adapter", "Executa Point Read e Upsert do saldo no container SaldosDiarios (< 10ms).")
    Component(dlqHandler, "DeadLetterQueueHandler", "ErrorHandler / Reconciliador", "Encaminha mensagens com falha persistente para a DLQ e gera alertas de observabilidade (UC05).")
}

ContainerQueue(serviceBusTopic, "Azure Service Bus", "Topic / Subscription", "Fonte dos eventos LancamentoRealizadoEvent.")
ContainerDb(cosmosReadDB, "Cosmos DB: SaldosDiarios", "Azure Cosmos DB (NoSQL)", "Container de leitura de saldos consolidado. Criptografia AES-256 em repouso. Retenção TTL = 730 dias.")

Rel(eventListener, serviceBusTopic, "Consome mensagens via Subscription")
Rel(eventListener, deduplicationFilter, "Valida evento duplicado")
Rel(deduplicationFilter, eventHandler, "Repassa evento válido")
Rel(eventHandler, readRepository, "Realiza Point Read do saldo do dia")
Rel(eventHandler, saldoAggregate, "Aplica incremento de crédito/débito")
Rel(eventHandler, readRepository, "Realiza Upsert da projeção atualizada")
Rel(readRepository, cosmosReadDB, "Grava JSON em SaldosDiarios (< 10ms)")
Rel(eventListener, dlqHandler, "Em caso de falha persistente (MaxDeliveryCount)")
@enduml
```

## 4. Nível 4: Diagrama de Implantação com DLM (`proposta-c4-deployment.puml`)

Ilustra a paridade entre o ambiente Serverless da **Microsoft Azure** e o ambiente de desenvolvimento local via **Docker Compose**, incluindo a camada de Cold Storage em Data Lake.

```plantuml
@startuml proposta-c4-deployment
!include https://raw.githubusercontent.com/plantuml-stdlib/C4-PlantUML/master/C4_Deployment.puml

LAYOUT_WITH_LEGEND()

title Diagrama de Implantação (Nível 4) — Paridade Azure Cloud (DLM) vs. Docker Compose Local

Deployment_Node(cloud, "Microsoft Azure (Target Cloud Environment)", "Region: Brazil South / East US") {
    Deployment_Node(vnet, "Azure Virtual Network (VNet)", "Isolation 10.0.0.0/16") {
        Deployment_Node(apim_node, "Azure API Management", "PaaS Gateway") {
            Container(apim_instance, "API Gateway / WAF", "Azure APIM", "HTTPS / mTLS / WAF Entrypoint / Layer 7")
        }
        
        Deployment_Node(aca_node, "Azure Container Apps Environment", "Serverless Container Cluster") {
            Container(api_app, "api-lancamentos", "Java / Spring Boot", "API Unificada de Fluxo de Caixa (Auto-scaling KEDA)")
            Container(worker_app, "worker-consolidacao", "Worker Service", "Background Worker de Consolidação (Auto-scaling KEDA)")
        }
        
        Deployment_Node(fn_node, "Azure Function App", "Serverless FaaS") {
            Container(cdc_fn, "cdc-function-trigger", "Azure Function", "Cosmos DB Change Feed Trigger")
        }
        
        Deployment_Node(cosmos_node, "Azure Cosmos DB Account", "NoSQL Database PaaS") {
            ContainerDb(cosmos_db, "Cosmos DB (Lancamentos & SaldosDiarios)", "NoSQL Engine (TTL 365d/730d)", "AES-256 Criptografia em repouso (TDE)")
        }
        
        Deployment_Node(adls_node, "Azure Data Lake Storage Gen2", "Storage Account PaaS") {
            ContainerDb(adls_db, "ADLS Gen2 Container (cold-storage)", "Blob / Parquet Store", "Cold Tier (5-10 anos)")
        }
        
        Deployment_Node(synapse_node, "Azure Synapse Analytics", "Analytics Workspace") {
            Container(synapse_sql, "Synapse Serverless SQL Pool", "T-SQL Engine", "OPENROWSET over Parquet")
        }
        
        Deployment_Node(kv_node, "Azure Key Vault Namespace", "Security PaaS") {
            Container(key_vault, "Azure Key Vault", "Cofre de Segredos", "Certificados mTLS & Chaves AES-256 via Managed Identity")
        }
        
        Deployment_Node(sb_node, "Azure Service Bus Namespace", "Messaging PaaS") {
            ContainerQueue(sb_topic, "Service Bus Topic & Subscriptions", "AMQP Broker", "Tópico: lancamentos-realizados + DLQ")
        }
    }
}

Deployment_Node(local, "Ambiente de Desenvolvimento / Demo Local", "Docker Engine / Docker Compose") {
    Deployment_Node(compose, "Docker Compose Network Bridge", "Local Container Network") {
        Container(local_api, "poc-api-lancamentos", "Docker Container", "Port 8080 (API Java - api-lancamentos)")
        Container(local_cdc, "poc-cdc-trigger", "Docker Container", "Change Feed Listener Local")
        Container(local_worker, "poc-worker-consolidacao", "Docker Container", "Worker Service Local (worker-consolidacao)")
        ContainerDb(local_cosmos, "azure-cosmos-emulator", "Microsoft Docker Image", "Cosmos DB & Change Feed (Port 8081)")
        ContainerQueue(local_sb, "servicebus-emulator", "Microsoft Docker Image", "Service Bus AMQP (Port 5672)")
        ContainerDb(local_storage, "local-cold-storage", "Docker Volume / MinIO", "Emula ADLS Gen2 / Parquet Local")
    }
}

Rel(apim_instance, api_app, "HTTPS / Private Endpoint", "VNet Privada")
Rel(api_app, cosmos_db, "Point Write imutável (< 10ms)", "SDK Cosmos DB NoSQL")
Rel(cosmos_db, cdc_fn, "CDC Change Feed Event", "Trigger Nativo")
Rel(cdc_fn, sb_topic, "AMQP / TLS 1.3", "VNet Privada")
Rel(sb_topic, worker_app, "AMQP / TLS 1.3", "VNet Privada")
Rel(worker_app, cosmos_db, "Point Read & Upsert (< 10ms)", "SDK Cosmos DB NoSQL")
Rel(apim_instance, cosmos_db, "Point Read (50 req/s)", "SDK Cosmos DB NoSQL")
Rel(cosmos_db, adls_db, "Synapse Link / CDC Offload", "Parquet Export")
Rel(apim_instance, synapse_sql, "HTTPS / Query Histórica (> TTL)", "T-SQL / OPENROWSET")
Rel(synapse_sql, adls_db, "Lê arquivos Parquet", "ABFSS Driver")
Rel(api_app, key_vault, "Obtém certificados mTLS e segredos", "Managed Identity")

Rel(local_api, local_cosmos, "HTTP / SDK (Port 8081)", "Docker Network")
Rel(local_cosmos, local_cdc, "CDC Event Local", "Docker Network")
Rel(local_cdc, local_sb, "AMQP (Port 5672)", "Docker Network")
Rel(local_sb, local_worker, "AMQP (Port 5672)", "Docker Network")
Rel(local_worker, local_cosmos, "HTTP / SDK (Port 8081)", "Docker Network")
Rel(local_cosmos, local_storage, "Export Local Parquet", "Docker Volume")
@enduml
```

## 5. Matriz de Mapeamento C4 Model vs. Requisitos do Banco Carrefour

| Nível C4 | Elemento no Diagrama | Requisito Atendido na POC | Justificativa Técnica |
| :--- | :--- | :--- | :--- |
| **Nível 1** | Integrantes / ERPs / IdP | Segurança B2B, OAuth 2.0 JWT & mTLS | Proteção de borda com escopos granulares (`write:lancamentos`, `read:saldos`, `read:historico`) e canal seguro. |
| **Nível 2** | Microsserviço `api-lancamentos` | CQRS Lógico e API REST Unificada | Concentra a exposição de rotas REST operacionais e históricas, reduzindo a complexidade de deploy. |
| **Nível 2** | Cosmos DB Change Feed (CDC) | Resiliência e Isolamento Total | Garante que a API de escrita nunca caia ou sofra degradação se a consolidação ou mensageria falharem. |
| **Nível 2** | Cosmos DB `SaldosDiarios` Point Read | Volumetria de **50 req/s** com latência < 10ms | Responde Point Reads diretos (`1 RU`, `< 10ms`) eliminando a necessidade e custo de cluster Redis. |
| **Nível 2** | ADLS Gen2 & Synapse Serverless SQL | Gestão de Custos & Retenção de Dados (DLM) | Exportação contínua para Apache Parquet em Data Lake e expurgo NoSQL via TTL (365d/730d), com queries `OPENROWSET` em históricos. |
| **Nível 3** | `ChaveIdempotenciaValidator` | Idempotência e Imutabilidade | Garante que requisições duplicadas sejam descartadas antes da persistência imutável no Cosmos DB. |
| **Nível 3** | `DeadLetterQueueHandler` | Reconciliação e Operabilidade (`UC05`) | Rastreabilidade por `CorrelationId` e reprocessamento contábil de mensagens com falha retidas na DLQ. |
| **Nível 4** | Emuladores Azure em Docker Compose | Paridade Total Dev/Prod e Testes de Carga | Permite simulação local fidedigna com `azure-cosmos-emulator` e `servicebus-emulator` integrada ao k6. |

## 6. Histórico de Alterações

| Data | Versão | Autor | Alteração | Ticket |
| ---- | ------ | ----- | --------- | ------ |
| 2026-12-08 | 1.0 | Equipe de Arquitetura de Soluções | revisão final | OPS-101 |