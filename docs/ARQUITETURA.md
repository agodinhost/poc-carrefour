# Documento de Arquitetura de Software (DAS) — POC Banco Carrefour
## Template arc42 v3 (Com Mapeamento TOGAF ADM)

## Informações do Documento e Sistema

| Campo | Preenchimento |
| :--- | :--- |
| **Nome do Sistema** | API de Lançamentos — POC Banco Carrefour |
| **Autor(es)** | Equipe de Arquitetura de Soluções e Engenharia de Software / Banco Carrefour |
| **Status da Documentação** | Aprovado / Versão Target POC |
| **Data da Última Atualização** | 08/12/2026 |
| **Versão da Arquitetura** | `v3.0.0` |

## 1. Introdução e Objetivos (Introduction & Goals)
*(Mapeamento TOGAF ADM: **Fase A — Visão da Arquitetura** & **Gerenciamento de Requisitos**)*

### 1.1 Visão Geral dos Requisitos (Requirements Overview)
A API de Lançamentos da **POC do Banco Carrefour** foi projetada para permitir que comerciantes registrem suas movimentações financeiras diárias (entradas de crédito e saídas de débito) e consultem o relatório de saldo consolidado por data civil com alta velocidade, isolamento total e controle rigoroso do ciclo de vida dos dados.

* **Principais Funcionalidades**:
  * **RF-01 — Registrar Lançamento (`POST /v1/lancamentos`)**: Captura imutável de movimentações de débito ou crédito no diário financeiro com latência < 10ms e idempotência estrita.
  * **RF-02 — Consultar Extrato Operacional (`GET /v1/lancamentos`)**: Listagem paginada do histórico recente de movimentações mantidas na camada quente (Hot Tier).
  * **RF-03 — Acumular Saldo Assíncrono**: Processamento orientado a eventos (CDC via Change Feed + Service Bus) que acumula e atualiza os totais diários sem bloquear a escrita.
  * **RF-04 — Consultar Saldo Consolidado (`GET /v1/saldos/consolidado`)**: Relatório do saldo consolidado diário atendendo picos de **50 req/s** com latência < 10ms via Point Reads diretos no Cosmos DB (sem Redis).
  * **RF-05 — Reconciliação e Tratamento de Exceções**: Rastreabilidade e reprocessamento contábil de mensagens com falha retidas na Dead Letter Queue (DLQ).
  * **RF-06 — Gestão do Ciclo de Vida de Dados (DLM)**: Expurgo automático de dados antigos do Cosmos DB NoSQL via TTL (365d/730d) e exportação contínua para Cold Storage em Data Lake (ADLS Gen2) em formato Apache Parquet.
  * **RF-07 — Consultar Histórico Longo (`GET /v1/*/historico`)**: Consultas em dados arquivados (> 1 ou 2 anos) executadas via Azure Synapse Serverless SQL sobre os arquivos Parquet no Data Lake.

### 1.2 Metas de Qualidade (Quality Goals)

| Prioridade | Meta de Qualidade (ISO 25010) | Cenário / Requisito Mensurável |
| :---: | :--- | :--- |
| **1** | **Desempenho (Leitura)** | Sustentar **50 req/s** na consulta de saldo consolidado (`GET /v1/saldos/consolidado`) com latência p(95) < 50ms e taxa máxima de perda de **5%**. |
| **2** | **Disponibilidade e Resiliência (Escrita)** | Registro de lançamentos (`POST /v1/lancamentos`) opera com latência < 10ms e **isolamento total** contra indisponibilidades na consolidação ou mensageria. |
| **3** | **Auditabilidade e Imutabilidade** | Imutabilidade financeira rigorosa (proibidos UPDATE e DELETE); deduplicação estrita via `Idempotency-Key`. |
| **4** | **Eficiência de Custos e Governança (DLM)** | Descarte NoSQL via TTL e arquivamento contínuo em Parquet no ADLS Gen2 (~$0,02/GB/mês), com expurgo definitivo pós-10 anos sob LGPD. |

### 1.3 Matriz de Stakeholders (Stakeholders)

| Papel / Stakeholder | Expectativas e Interesses Principais | O que busca nesta documentação? |
| :--- | :--- | :--- |
| **Comerciante / Merchant** | Registro rápido de vendas no PDV e precisão no saldo diário. | Escopo e Contexto (Seção 3) e Visão de Runtime (Seção 6). |
| **Diretor de TI / Sponsor** | Escalabilidade Serverless, resiliência e controle de custos NoSQL. | Estratégia da Solução (Seção 4) e Restrições (Seção 2). |
| **Segurança & Compliance** | Modelo Zero Trust, mTLS, OAuth2, AES-256 e conformidade fiscal (10 anos). | Conceitos Transversais de Segurança e DLM (Seção 8). |
| **Engenheiros / DevOps** | Padrões de código, C4 Model, paridade Docker Compose e testes k6 em CI/CD. | Visão de Blocos (Seção 5) e Implantação (Seção 7). |

## 2. Restrições da Arquitetura (Architecture Constraints)
*(Mapeamento TOGAF ADM: **Fase Preliminar** & **Fase B — Arquitetura de Negócio**)*

### 2.1 Restrições Técnicas
* **Plataforma Nuvem Alvo**: Microsoft Azure PaaS/Serverless (Azure Container Apps, Azure Cosmos DB NoSQL, Azure Functions, Azure Service Bus, ADLS Gen2, Synapse Serverless SQL, Azure Key Vault).
* **Linguagem & Framework**: Java 17+ / Spring Boot 3.x com representação monetária estrita via `BigDecimal`.
* **Paridade Dev/Local**: Obrigatório suporte a execução local via Docker Compose com os emuladores oficiais da Microsoft (`azure-cosmos-emulator` e `servicebus-emulator`).
* **Formatos de Dados Financieiros**: Padrão BIAN / ISO 20022 utilizando ponto decimal no JSON (`150.50`) e código de moeda ISO 4217 (`BRL`).

### 2.2 Restrições Organizacionais e Políticas
* **Conformidade Regulatória**: Retenção fiscal obrigatória de dados transacionais por até 10 anos (Bacen e Receita Federal), com expurgo definitivo dos dados identificáveis após esse prazo (LGPD Art. 16).
* **Entrega do Desafio**: Publicação do código-fonte e documentação em repositório público no GitHub.
* **Validação em CI/CD**: Quality Gate automatizado em k6 rodando via GitHub Actions, garantindo que nenhum Pull Request seja aprovado sem atender o RNF de 50 req/s.

### 2.3 Convenções e Padrões
* **Estrutura Documental**: Template **arc42 v3** mantido como Docs-as-Code.
* **Notação Visual**: **C4 Model** (Níveis 1 a 4) diagramado em PlantUML.
* **Respostas de Erro HTTP**: Padronização estrita via **RFC 7807 (Problem Details)**.
* **Modelagem Bancária**: Alinhamento com **BIAN** (*Position Keeping*, *Financial Accounting*, *Historical Archiving*).

## 3. Escopo e Contexto do Sistema (System Scope & Context)
*(Mapeamento TOGAF ADM: **Fase A — Visão da Arquitetura**)*

### 3.1 Contexto de Negócio (Business Context)

```plantuml
@startuml proposta-c4-context
!include https://raw.githubusercontent.com/plantuml-stdlib/C4-PlantUML/master/C4_Context.puml

SHOW_PERSON_OUTLINE()
LAYOUT_WITH_LEGEND()

title Diagrama de Contexto (Nível 1) — API de Lançamentos (POC do Banco Carrefour)

Person(comerciante, "Comerciante / PDV", "Ator do sistema que registra movimentações financeiras diárias (crédito/débito) e consulta o saldo consolidado (operacional e histórico).")
Person(admin, "Administrador / Backoffice", "Operador responsável pelo monitoramento de observabilidade, reconciliação (UC05), auditoria e retenção fiscal.")

System(sistemaCarrefour, "API de Lançamentos", "Gerencia lançamentos imutáveis através da api-lancamentos, apura o saldo consolidado diário em tempo real (< 10ms) e executa a retenção de dados (DLM) em Data Lake.")

System_Ext(idp, "Azure Entra ID (IdP)", "Provedor de Identidade para autenticação OAuth 2.0 / OpenID Connect, validação de tokens JWT e certificados mTLS.")
System_Ext(erp, "ERP / Automação Comercial", "Sistemas externos de terceiros (PDVs, ERPs) integrados via REST API para envio automatizado de transações.")

Rel(comerciante, sistemaCarrefour, "Registra lançamentos e consulta saldo consolidado via api-lancamentos", "HTTPS / REST API")
Rel(admin, sistemaCarrefour, "Monitora métricas, DLQ, executa reconciliação e auditoria", "HTTPS / Dashboard")
Rel(erp, sistemaCarrefour, "Envia transações financeiras em tempo real", "HTTPS / mTLS / REST API")
Rel(sistemaCarrefour, idp, "Valida autenticação, escopos JWT (write:lancamentos, read:saldos, read:historico) e mTLS", "HTTPS / OpenID Connect")
@enduml
```

### 3.2 Contexto Técnico (Technical Context)

| Interface Externa | Protocolo / Transporte | Formato de Dados | Garantia de Segurança & Padrão |
| :--- | :--- | :--- | :--- |
| **`POST /v1/lancamentos`** | HTTPS / REST | JSON (`application/json`) | TLS 1.3, OAuth2 JWT (`write:lancamentos`), mTLS B2B, `Idempotency-Key`. |
| **`GET /v1/saldos/consolidado`** | HTTPS / REST | JSON | TLS 1.3, OAuth2 JWT (`read:saldos`), Point Read < 10ms (50 req/s). |
| **`GET /v1/*/historico`** | HTTPS / REST | JSON | TLS 1.3, OAuth2 JWT (`read:historico`), Synapse SQL over Parquet no ADLS. |
| **Barramento de Mensagens** | AMQP | Binary Event Payload | TLS 1.3, Azure Service Bus Topic/Subscriptions + DLQ. |
| **Cosmos DB Change Feed** | Internal CDC | Native Change Stream | CDC Reativo acionando Azure Function Trigger sem perda de dados. |

## 4. Estratégia da Solução (Solution Strategy)
*(Mapeamento TOGAF ADM: **Fase B — Arquitetura de Negócio** & **Fase E — Oportunidades e Soluções**)*

* **Padrão Arquitetural**: CQRS Lógico com Arquitetura Orientada a Eventos (EDA - Event-Driven Architecture) e Transactional Outbox via Change Feed.
* **Decomposição do Domínio**: Domain-Driven Design (DDD) em dois Bounded Contexts autônomos:
  1. *Entry Management (`Position Keeping` / Write Side)*: Gravação imutável de altíssima velocidade (< 10ms).
  2. *Daily Balance Consolidation (`Financial Accounting` / Read Side)*: Projeção de saldos em tempo real e consultas otimizadas.
* **Microsserviço Unificado de API**: Implementação da camada REST na **`api-lancamentos`** (Spring Boot no Azure Container Apps), simplificando a esteira de deploy sem perder a segregação lógica e o desacoplamento de dados.
* **Processamento Assíncrono**: Background worker **`worker-consolidacao`** consome eventos do Service Bus e atualiza os saldos de forma eventual e resiliente.
* **Dispensa de Cluster Redis**: Uso de *Point Reads* no Cosmos DB (`PartitionKey = comercianteId`, `id = dataConsolidacao`), consumindo apenas **1 RU** e respondendo em **< 10ms**, atendendo perfeitamente as **50 req/s** e economizando de $40 a $130/mês.
* **Descarte de Trava Síncrona de Saldo**: Lançamentos de débito não bloqueiam por saldo insuficiente na escrita, garantindo o RNF de resiliência total do PDV, autonomia do domínio BIAN *Position Keeping* e gravação em < 10ms.
* **Estratégia de Data Lifecycle Management (DLM)**:
  * *Hot Tier (Cosmos DB)*: Retenção de 365 dias para Lançamentos e 730 dias para Saldos via TTL nativo.
  * *Cold Tier (ADLS Gen2)*: Synapse Link / Change Feed exporta continuamente dados em arquivos Apache Parquet (~$0,02/GB/mês).
  * *Consultas Frias*: Azure Synapse Serverless SQL executando queries `OPENROWSET` sob demanda.
  * *Purga Definitiva (10 Anos)*: Lifecycle Management Policy no Storage Account deletando ou anonimizando arquivos Parquet após 3.650 dias.

## 5. Visão de Blocos de Construção (Building Block View)
*(Mapeamento TOGAF ADM: **Fase C — Arquitetura de SI / Aplicações**)*

### 5.1 Nível 1: Diagrama de Contêineres (C4 Model Nível 2)

```plantuml
@startuml proposta-c4-container
!include https://raw.githubusercontent.com/plantuml-stdlib/C4-PlantUML/master/C4_Container.puml

SHOW_PERSON_OUTLINE()
LAYOUT_WITH_LEGEND()

title Diagrama de Contêineres (Nível 2) — CQRS + EDA + Data Lifecycle Management (DLM) na Azure

Person(comerciante, "Comerciante / PDV", "Usuário final interagindo via Dashboard Web, App ou PDV.")

System_Boundary(azure, "Microsoft Azure Cloud Environment (VNet)") {
    Container(apim, "API Gateway & WAF", "Azure API Management (Layer 7)", "Ponto de entrada único L7. Aplica Rate Limiting, mTLS, validação RFC 7807 e autenticação JWT.")
    
    Container(apiLancamentos, "API de Lançamentos", "Java / Spring Boot (Azure Container Apps)", "Microsserviço unificado. Exposição das rotas REST de escrita, extratos operacionais, saldos consolidados e consultas históricas (CQRS Lógico).")
    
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

### 5.2 Nível 2: Diagrama de Componentes (C4 Model Nível 3)

#### Componentes do Microsserviço de API (`api-lancamentos`)

```plantuml
@startuml proposta-c4-component-write
!include https://raw.githubusercontent.com/plantuml-stdlib/C4-PlantUML/master/C4_Component.puml

LAYOUT_WITH_LEGEND()

title Diagrama de Componentes (Nível 3) — Microsserviço, API de Lançamentos)

Container_Boundary(apiLancamentos, "API de Lançamentos (Spring Boot)") {
    Component(controllerWrite, "LancamentosController", "REST Controller", "Expõe POST /v1/lancamentos e GET /v1/lancamentos, validando o payload conforme RFC 7807.")
    Component(controllerRead, "SaldosQueryController", "REST Controller", "Expõe GET /v1/saldos/consolidado e rotas históricas GET /v1/*/historico.")
    Component(authFilter, "Auth & Scope Filter", "Spring Security Middleware", "Valida a assinatura do token JWT (escopos write:lancamentos, read:saldos, read:historico) e mTLS.")
    Component(idempotencyValidator, "ChaveIdempotenciaValidator", "Domain Service", "Verifica no repositório se a chaveIdempotencia (id) já foi processada.")
    Component(commandHandler, "RegistrarLancamentoCommandHandler", "CQRS Command Handler", "Orquestra a regra de negócio de criação do lançamento imutável.")
    Component(domainAggregate, "LancamentoAggregate", "DDD Aggregate Root", "Garante invariantes de domínio (valor > 0, moeda BRL, imutabilidade financeira).")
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

#### Componentes do Worker de Consolidação (`worker-consolidacao`)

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

## 6. Visão de Runtime (Runtime View)
*(Mapeamento TOGAF ADM: **Fase C — Arquitetura de SI / Dados e Aplicações**)*

### 6.1 Cenário 1: Registrar Lançamento e Consolidação Assíncrona (`POST /v1/lancamentos`)

1. O cliente (PDV/Comerciante) envia `POST /v1/lancamentos` com o cabeçalho `Idempotency-Key`.
2. O **APIM** valida o token JWT (`write:lancamentos`), o certificado mTLS e a conformidade do payload.
3. A **`api-lancamentos`** verifica se a `Idempotency-Key` já existe no Cosmos DB (`Lancamentos`). Se sim, retorna `HTTP 200 OK` (Re-submissão Idempotente).
4. Sendo nova, a API grava o documento imutável no Cosmos DB em **< 10ms** e responde `HTTP 201 Created`.
5. O **Cosmos DB Change Feed** detecta a gravação e aciona a **Azure Function Trigger**.
6. A Azure Function publica o evento `LancamentoRealizadoEvent` no **Azure Service Bus Topic**.
7. O **`worker-consolidacao`** consome o evento da Subscription, executa o *Point Read* do saldo do dia no container `SaldosDiarios`, acumula o novo valor no agregador DDD e grava o *Upsert* atualizado.

### 6.2 Cenário 2: Consulta de Saldo Consolidado Operacional (`GET /v1/saldos/consolidado`)

1. O cliente solicita `GET /v1/saldos/consolidado?comercianteId=X&data=2026-12-08`.
2. O **APIM** valida o escopo `read:saldos`.
3. A **`api-lancamentos`** chama o `SaldoCosmosRepository` executando um *Point Read* direto por chave de partição no container `SaldosDiarios`.
4. O Cosmos DB responde em **< 10ms** consumindo apenas **1 RU**, retornando `HTTP 200 OK` com os totais consolidados.

### 6.3 Cenário 3: Consulta Histórica de Longo Prazo (`GET /v1/saldos/historico`)

1. O cliente consulta saldos de um ano anterior (ex: `2022`), período cujo dado NoSQL já foi expurgado via TTL (730d).
2. A **`api-lancamentos`** identifica que a data é superior ao TTL e aciona o `SynapseHistoricoAdapter`.
3. O adapter dispara uma query T-SQL com `OPENROWSET` no **Azure Synapse Serverless SQL Pool**.
4. O Synapse lê diretamente os arquivos compactados **Apache Parquet** no **ADLS Gen2** e retorna a resposta formatada ao cliente.

## 7. Visão de Implantação (Deployment View)
*(Mapeamento TOGAF ADM: **Fase D — Arquitetura de Tecnologia**)*

### 7.1 Topologia de Infraestrutura (Deployment Environment)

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
            Container(api_app, "api-lancamentos", "Java / Spring Boot", "API de Lançamentos (Auto-scaling KEDA)")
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

### 7.2 Mapeamento de Recursos e Requisitos Técnicos

| Nó / Componente | Tecnologia Target (Azure Cloud) | Tecnologia Local (Docker Compose) | Estratégia de Escalabilidade |
| :--- | :--- | :--- | :--- |
| **API Gateway / Borda** | Azure API Management com WAF | Nginx Reverse Proxy | Auto-scaling Gerenciado L7. |
| **Microsserviço de API** | Azure Container Apps (`api-lancamentos`) | Contêiner Docker Java (`poc-api-lancamentos`) | Auto-scaling KEDA baseado em requisições HTTP. |
| **Worker Assíncrono** | Azure Container Apps (`worker-consolidacao`) | Contêiner Docker Java (`poc-worker-consolidacao`) | Auto-scaling KEDA baseado no tamanho da fila AMQP. |
| **Processador CDC** | Azure Function App (Trigger) | Listener CDC Local | Scaling nativo por partição do Cosmos DB. |
| **Banco NoSQL Hot** | Azure Cosmos DB Serverless | `azure-cosmos-emulator` (Porta 8081) | Distribuição global automática por chave de partição. |
| **Barramento de Mensagens**| Azure Service Bus (Topic / Sub) | `servicebus-emulator` (Porta 5672) | Escalabilidade de partições e Subscriptions. |
| **Cold Storage (DLM)** | ADLS Gen2 (Blob Storage) | Local Volume / MinIO | Capacidade Ilimitada em arquivos Apache Parquet. |
| **Motor de Consulta Fria** | Synapse Serverless SQL Pool | DuckDB / Local Export Worker | Processing Serverless sob demanda (`OPENROWSET`). |

## 8. Conceitos Transversais (Cross-cutting Concepts)
*(Mapeamento TOGAF ADM: **Fase E — Oportunidades e Soluções**)*

### 8.1 Segurança Zero Trust, Autenticação e Criptografia
* **Identidade & OAuth2**: Autenticação via Azure Entra ID emitindo JWT assinado com escopos granulares (`write:lancamentos`, `read:saldos`, `read:historico`).
* **Proteção de Borda B2B**: mTLS (Mutual TLS) obrigatório no APIM para integrações comerciais e PDVs.
* **Criptografia Transparente em Repouso**: Criptografia AES-256 nativa no Cosmos DB e ADLS Gen2, gerenciada via Azure Key Vault e Managed Identities (Zero Hardcoding de senhas).

### 8.2 Observabilidade (Logging, Metrics & Tracing)
* **Tracing Distribuído**: Propagação do cabeçalho `X-Correlation-Id` em toda a cadeia (APIM ➔ `api-lancamentos` ➔ Cosmos DB ➔ CDC ➔ Service Bus ➔ `worker-consolidacao`).
* **Métricas & Logs**: OpenTelemetry exportando métricas de latência p(95), p(99), RUs do Cosmos DB e consumo do Service Bus para o Azure Application Insights.

### 8.3 Resiliência, Idempotência e Dead Letter Queue (DLQ)
* **Resiliência da Escrita**: Gravação de lançamentos imutável em < 10ms no Cosmos DB, operando de forma 100% isolada da disponibilidade da mensageria ou consolidação.
* **Idempotência Estrita**: Cabeçalho `Idempotency-Key` associado ao `id` do documento NoSQL com deduplicação nativa.
* **Tratamento de Exceções & DLQ**: Mensagens de consolidação que falharem após 3 retentativas são movidas para a Dead Letter Queue (DLQ) com alertas automáticos e rotinas de reconciliação contábil (`UC05`).

### 8.4 Data Lifecycle Management (DLM) & Política de Expurgo (10 Anos)
* **Hot Tier NoSQL**: Expurgo automático em segundo plano sem consumo de RUs via TTL (365 dias para Lançamentos, 730 dias para Saldos).
* **Cold Storage Parquet**: Replicação contínua sem custo de RU via Synapse Link para ADLS Gen2 em arquivos compactados Parquet (~$0,02/GB/mês).
* **Expurgo Definitivo LGPD**: Lifecycle Management Policy no Azure Blob Storage deletando ou anonimizando arquivos Parquet após 3.650 dias (10 anos), cumprindo o encerramento da obrigação legal (Bacen/Receita) e a LGPD (Art. 16).

## 9. Decisões Arquiteturais (Architecture Decisions - ADRs)
*(Mapeamento TOGAF ADM: **Fase G — Governança da Implementação** & **Fase H — Gerenciamento de Mudanças**)*

| ID | Título da Decisão | Status | Data | Resumo da Decisão |
| :---: | :--- | :---: | :---: | :--- |
| **ADR-001** | CQRS Lógico no Microsserviço Unificado `api-lancamentos` | `Accepted` | 06/12/2026 | Unificação da exposição REST no microsserviço `api-lancamentos`, mantendo a segregação de comandos/consultas no código e na base NoSQL. |
| **ADR-002** | Dispensa de Cluster Redis e Uso de Point Reads no Cosmos DB | `Accepted` | 06/12/2026 | Atendimento do RNF de 50 req/s na consulta de saldo via *Point Reads* (< 10ms, 1 RU) no Cosmos DB `SaldosDiarios`, reduzindo custos. |
| **ADR-003** | Não Aplicação de Trava Síncrona de Saldo Mínimo em Débitos | `Accepted` | 06/12/2026 | Permissão de lançamentos de débito sem verificação síncrona de saldo, garantindo isolamento total do PDV, autonomia BIAN e gravação em < 10ms. |
| **ADR-004** | Adocão de Data Lifecycle Management (DLM) com TTL e ADLS Gen2 | `Accepted` | 06/12/2026 | Uso de TTL no Cosmos DB (365d/730d) com exportação contínua Parquet para ADLS Gen2 e consultas históricas no Synapse Serverless SQL. |
| **ADR-005** | Expurgo Definitivo de Dados Pessoais Transacionais Pós-10 Anos | `Accepted` | 08/12/2026 | Implementação de política automática de expurgo de arquivos Parquet após 10 anos de criação no Data Lake, cumprindo o fim da obrigação legal e LGPD. |

## 10. Requisitos de Qualidade (Quality Requirements)
*(Mapeamento TOGAF ADM: **Gerenciamento de Requisitos** & **Fase G — Governança**)*

### 10.1 Árvore de Qualidade (Quality Tree - ISO 25010)

```text
Atributos de Qualidade (ISO 25010)
├── Desempenho (Performance Efficiency)
│   ├── Latência de Leitura ─────────> [Cenário Q1: GET /v1/saldos/consolidado < 10ms em 50 req/s]
│   └── Latência de Escrita ─────────> [Cenário Q2: POST /v1/lancamentos < 10ms imutável]
├── Confiabilidade & Resiliência (Reliability)
│   ├── Isolamento de Falhas ────────> [Cenário Q3: Escrita opera 100% se a consolidação/fila cair]
│   └── Idempotência e Deduplicação ─> [Cenário Q4: Re-submissão com mesma Idempotency-Key não duplica]
└── Governança de Dados & Custos (Cost & Compliance)
    └── Retenção Histórica & Purga ──> [Cenário Q5: TTL NoSQL + Parquet no ADLS Gen2 + Purga pós-10 anos]
```

### 10.2 Cenários de Qualidade Específicos

* **Cenário Q1 (Carga de Consulta de Saldo)**:
  * *Estímulo*: Pico de **50 requisições por segundo** sustentadas no `GET /v1/saldos/consolidado`.
  * *Resposta*: A `api-lancamentos` executa Point Reads no Cosmos DB `SaldosDiarios` consumindo 1 RU.
  * *Medida*: Latência p(95) < 50ms e taxa de perda < 5% em simulação de teste de carga k6.
* **Cenário Q2 (Garantia de Idempotência)**:
  * *Estímulo*: Re-tentativa de rede enviando a mesma `Idempotency-Key` no `POST /v1/lancamentos`.
  * *Resposta*: A API detecta a chave no Cosmos DB e responde imediatamente `HTTP 200 OK` com o registro original.
  * *Medida*: 0% de duplicação financeira e nenhuma nova mensagem publicada no Change Feed.

## 11. Riscos e Dívida Técnica (Risks & Technical Debt)
*(Mapeamento TOGAF ADM: **Fase F — Planejamento da Migração** & **Fase H — Gerenciamento de Mudanças**)*

| ID | Descrição do Risco / Débito Técnico | Impacto no Sistema | Estratégia de Mitigação / Resolução | Prazo Limite |
| :---: | :--- | :--- | :--- | :---: |
| **RSK-01** | Picos de gravação excedendo a cota do Cosmos DB Serverless. | Risco de HTTP 429 (Too Many Requests). | Configuração de retry com Backoff Exponencial no SDK do Cosmos DB e alerta de RUs no APIM. | Contínuo |
| **RSK-02** | Consulta em arquivos Parquet no Data Lake com tempo de resposta elevado. | Lentidão em buscas de dados antigos (> 1 ou 2 anos). | Particionamento adequado de pastas por ano/mês/comercianteId no ADLS Gen2 e indexação no Synapse. | Fase de Testes |
| **DEB-01** | Emulação local do Synapse Link via script de sincronização no Docker Compose. | Paridade de testes de consulta histórica local ligeiramente diferente da nuvem. | Script Python background sincronizando arquivos Parquet locais no volume MinIO. | MVP POC |

## 12. Glossário (Glossary)
*(Mapeamento TOGAF ADM: **Fase Preliminar** & **Gerenciamento de Requisitos**)*

| Termo / Sigla | Definição e Contexto no Sistema |
| :--- | :--- |
| **arc42** | Padrão internacional para documentação de arquitetura de software estruturado em 12 seções. |
| **BIAN** | *Banking Industry Architecture Network* — Padrão global de serviços bancários (*Position Keeping*, *Financial Accounting*, *Historical Archiving*). |
| **CDC** | *Change Data Capture* — Captura nativa de alterações de dados via Cosmos DB Change Feed. |
| **CQRS** | *Command Query Responsibility Segregation* — Padrão de separação entre fluxos de escrita (Commands) e leitura (Queries). |
| **DLM** | *Data Lifecycle Management* — Gestão automatizada do ciclo de vida de dados (Hot Tier NoSQL, Cold Tier Parquet e Expurgo). |
| **ISO 20022** | Norma internacional de dados financeiros adotada na estrutura de mensagens e moedas. |
| **Point Read / Write** | Operação direta por chave de partição e ID no Cosmos DB com consumo mínimo de RUs (1 RU para leitura). |
| **RU (Request Unit)** | Unidade de medida de taxa de transferência e computação no Azure Cosmos DB. |
| **TTL (Time to Live)** | Configuração de tempo de vida em segundos para expurgo automático de documentos no Cosmos DB. |

## 13. Histórico de Alterações

| Data | Versão | Autor | Alteração | Ticket |
| ---- | ------ | ----- | --------- | ------ |
| 2026-12-08 | 1.0 | Equipe de Arquitetura de Soluções | atualização dos diagramas da POC | OPS-101 |
