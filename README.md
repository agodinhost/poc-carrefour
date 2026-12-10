# README.md — API de Lançamentos da POC do Banco Carrefour

**Arquitetura:** CQRS | EDA | DDD | DLM  
**Padrões:** BIAN | ISO 20022  
**Tecnologia:** Azure Cosmos DB | Change Feed CDC | Azure Service Bus | ADLS Gen2  
**Local:** Docker Compose | Azure Emulators  

Esta Prova de Conceito (POC) apresenta a solução de arquitetura de software para a API de Lançamentos da **POC do Banco Carrefour**, desenvolvida para atender aos requisitos de alta disponibilidade, resiliencia, alta volumetria de consultas e **Gestao do Ciclo de Vida de Dados (Data Lifecycle Management - DLM)**.

## 1. Visão Geral e Requisitos de Negócio

O sistema permite que comerciantes registrem suas movimentações financeiras diárias (crédito e débito) e consultem o relatorio consolidado de saldo por data civil.

### Requisitos Não-Funcionais (RNFs) Críticos:
* **Isolamento e Resiliência (Write Side):** O API de Lançamentos **não pode ficar indisponível** em caso de indisponibilidade ou lentidao no sistema de consolidado diário ou barramento de mensagens.
* **Desempenho e Volumetria (Read Side):** O Serviço de Consolidado Diário foi projetado para suportar picos de **50 requisições por segundo**, com latencia inferior a **10ms** e taxa maxima de perda de **5%**.
* **Imutabilidade Financeira:** Registros transacionais nao podem ser alterados ou excluidos (correcoes ocorrem exclusivamente por lancamentos compensatorios).
* **Idempotência:** Garantia de descarte imediato de requisições duplicadas via `Idempotency-Key`.
* **Gestao de Custos e Retencao de Dados (DLM):** Expurgo automatico de dados antigos do Cosmos DB via TTL e exportacao para Cold Storage em Data Lake.

## 2. Arquitetura e Padroes Adotados

### 2.1 Domain-Driven Design (DDD) e CQRS
A solucao e dividida em dois **Bounded Contexts** autonomos seguindo o padrao **CQRS (Command Query Responsibility Segregation)**:
* **Contexto de Controle de Lancamentos (Write Side):** Focado em gravacao imutavel de alta velocidade no Azure Cosmos DB.
* **Contexto de Consolidado Diario (Read Side):** Focado em leitura agregada e projecoes performaticas alimentadas via **Cosmos DB Change Feed (CDC Nativo)** e **Azure Service Bus**.

### 2.2 Alinhamento com o BIAN (Banking Industry Architecture Network)
Alinhado aos padroes globais da industria bancaria:
* **Position Keeping:** Controle e registro imutavel do diário de lançamentos (*Control Record: Position Keeping Transaction*).
* **Financial Accounting:** Apuracao e consulta de saldos diarios acumulados (*Control Record: Account Balance / Position Summary*).
* **Historical Archiving:** Descarregamento e guarda historica de longo prazo (*Control Record: Archived Financial Record*).

## 3. Desenho da Arquitetura Alvo (Azure), DLM e Execucao Local (Docker)

### Arquitetura Alvo e Pipeline de Retencao de Dados (DLM em PlantUML)

```plantuml
@startuml proposta-readme-architecture
!include <C4/C4_Container>

SHOW_PERSON_OUTLINE()
LAYOUT_WITH_LEGEND()

title Arquitetura Alvo Azure & Pipeline de Retencao (DLM) — POC Banco Carrefour

Person(cliente, "Cliente / REST API", "Comerciantes, PDVs e sistemas externos integrados.")

System_Boundary(azure, "Microsoft Azure Environment") {
    Container(apiLancamentos, "API de Lançamentos", "Azure Container Apps", "POST /v1/lancamentos (< 10ms)")
    ContainerDb(cosmosWrite, "Cosmos DB: Lancamentos", "Azure Cosmos DB (NoSQL)", "PartitionKey=comercianteId, id=chaveIdempotencia. TTL = 365 dias")
    Container(cdcTrigger, "Change Feed Trigger", "Azure Function", "CDC Nativo - Zero perda")
    ContainerQueue(serviceBus, "Azure Service Bus", "Topic / Subscription", "Topico de Eventos + DLQ")
    Container(worker, "Worker de Consolidacao", "Azure Container Apps", "Upsert Incremental de Saldo")
    ContainerDb(cosmosRead, "Cosmos DB: SaldosDiarios", "Azure Cosmos DB (NoSQL)", "Point Read (< 10ms) para 50 req/s. TTL = 730 dias")
    ContainerDb(adlsGen2, "Data Lake Storage", "ADLS Gen2", "Cold Storage (Parquet / 5-10 anos)")
    Container(synapseSql, "Synapse Serverless SQL", "Azure Synapse", "Queries OPENROWSET em historicos > 1/2 anos")
}

Rel(cliente, apiLancamentos, "POST /v1/lancamentos", "HTTPS / TLS 1.3")
Rel(apiLancamentos, cosmosWrite, "1. Point Write imutavel (< 10ms)", "SDK Cosmos DB NoSQL")
Rel(cosmosWrite, cdcTrigger, "3. Change Feed CDC", "Event Trigger Nativo")
Rel(cdcTrigger, serviceBus, "4. Publica LancamentoRealizadoEvent", "AMQP / TLS 1.3")
Rel(serviceBus, worker, "5. Consumo assincrono via Subscription", "AMQP / TLS 1.3")
Rel(worker, cosmosRead, "6. Upsert Incremental de Saldo", "SDK Cosmos DB NoSQL")
Rel(cliente, cosmosRead, "8. GET /v1/saldos/consolidado (Point Read < 10ms)", "HTTPS / TLS 1.3")

Rel(cosmosWrite, adlsGen2, "2. Synapse Link / CDC Offload (Parquet)", "Replicacao assincrona / Zero RU")
Rel(cosmosRead, adlsGen2, "Offload de Saldos antigos", "Replicacao assincrona / Zero RU")
Rel(cliente, synapseSql, "7. Query Historica (> TTL)", "HTTPS / T-SQL")
Rel(synapseSql, adlsGen2, "OPENROWSET over Parquet", "ABFSS Driver")

@enduml
```

### Politica de Retencao de Dados (Data Lifecycle Management - DLM)
1. **Container `Lancamentos` (Hot Tier):** Retencao de **365 dias (1 ano)** via TTL (`ttl = 31536000`). Purga automatica em segundo plano sem consumo de RUs.
2. **Container `SaldosDiarios` (Hot Tier):** Retencao de **730 dias (2 anos)** via TTL (`ttl = 63072000`).
3. **Cold Storage (ADLS Gen2):** Replica continua via Synapse Link em arquivos compactados **Apache Parquet** para auditoria de longo prazo (5 a 10 anos) a um custo reduzido.
4. **Consultas Historicas Longas:** Executadas via **Azure Synapse Serverless SQL Pool** (`OPENROWSET`) sobre os arquivos Parquet no Data Lake.

## 4. Casos de Uso e Matriz de Rastreabilidade

| ID | Caso de Uso | Bounded Context | BIAN Service Domain | Descricao |
| :--- | :--- | :--- | :--- | :--- |
| **UC01** | Registrar Lancamento | Controle de Lancamentos | Position Keeping | Registro imutavel no Cosmos DB (< 10ms) com idempotencia. |
| **UC02** | Consultar Extrato Operacional | Controle de Lancamentos | Position Keeping | Historico recente (ate 365 dias). |
| **UC03** | Acumular Saldo Assincrono | Consolidado Diario | Financial Accounting | Worker Event-Driven acionado via Change Feed CDC + Service Bus. |
| **UC04** | Consultar Saldo Consolidado | Consolidado Diario | Financial Accounting | Point Read no Cosmos DB (< 10ms) atendendo **50 req/s** sem Redis. |
| **UC05** | Reconciliar Pendencias | Resiliencia e Suporte | Management & Recovery | Batimento contabil e reprocessamento via Dead Letter Queue (DLQ). |
| **UC06** | Descarregar Dados e Aplicar TTL | Arquitetura de Dados / DLM | Historical Archiving | Controle de custos NoSQL, purge automatico via TTL e exportacao Parquet. |
| **UC07** | Consultar Historico Longo | Relatorios e Compliance | Historical Archiving | Consultas em Cold Storage (> 1 ou 2 anos) via Synapse Serverless SQL. |

## 5. Contratos de API e Seguranca (Zero Trust)

### Seguranca (Zero Trust e Defesa em Profundidade):
* **Autenticacao e Autorizacao:** OAuth 2.0 / OpenID Connect com JWT e escopos granulares (`write:lancamentos`, `read:saldos`, `read:historico`).
* **Protecao B2B:** mTLS (Mutual TLS) para integracao entre parceiros/comerciantes e o API Gateway.
* **Seguranca de Borda:** Azure API Management com WAF (Web Application Firewall) e politicas de Rate Limiting.
* **Zero Hardcoding:** Credenciais no Azure Key Vault e uso de **Managed Identities** em producao.
* **Criptografia em Repouso:** Containers do Cosmos DB criptografados com credenciais no Azure Vault key para casos de extravio de disco (improvável mas tem norma para applicações financeiras)
* **Tratamento de Erros:** Respostas padronizadas via **RFC 7807 (Problem Details)**.

## 6. Como Executar o Projeto Localmente

```bash
git clone poc-banco-carrefour
cd poc-banco-carrefour
docker compose up -d
docker compose ps
```

* **Cosmos DB Explorer Local:** `https://localhost:8081/_explorer/index.html`

## 7. Estrategia de Testes e Observabilidade

* **Testes Unitarios:** Cobertura de regras de dominio e calculadora de saldo.
* **Testes de Integracao:** TODO - Testes com Testcontainers rodando os emuladores Azure.
* **Testes de Carga:** Script **k6** (`script-teste-carga-k6.js`) simulando **50 req/s** sustentadas com latencia p(95) < 50ms.
* **Observabilidade:** Tracing distribuido via `X-Correlation-Id` e exportacao de metricas OpenTelemetry / Application Insights.

## 8. Arquitetura de Transicao e Evolucoes Futuras

1. **Plato 1 (Desacoplamento da Leitura):** CDC no legado replicando para o Read Model NoSQL no Cosmos DB.
2. **Plato 2 (Migracao Gradual da Escrita):** Canary Release / Feature Toggle por `comercianteId` na nova API de Lançamentos.
3. **Plato 3 (Target e Decommissioning):** Ativacao de DLM (TTL + ADLS Gen2) e desligamento do legado.

## 9. Documentação

| Documento | Link |
| --------- | ---- |
| Documento de Arquitetura de Software | [ARQUITETURA.md](./docs/ARQUITETURA.md) |
| Guia de Desenvolvimento | [DESENVOLVIMENTO.md](./docs/DESENVOLVIMENTO.md) |
| Guia de Operações | [OPERACOES.md](./docs/OPERACOES.md) |
| Diagramas C4 Model | [diagrams/c4-diagrams.md](./docs/diagrams/c4-diagrams.md) |
| | [diagrams/c4-observabilidade.md](./docs/diagrams/c4-observabilidade.md) |
| Diagramas de Sequencia | [diagrams/casos-de-uso-sequencia.md](./docs/diagrams/casos-de-uso-sequencia.md) |
| Contratos da API de Lançamentos (REST / OpenAPI 3.0) |  [contratos-api.md](./docs/contratos-api.md) |
| Disater Recover Plan | [DRP-todo.md](./docs/DRP-todo.md) |
| TOGAF | [togaf-visao-e-principios.md](./docs/togaf-visao-e-principios.md) |
| | [togaf-arquitetura-negocio-e-casos-uso.md](./docs/togaf-arquitetura-negocio-e-casos-uso.md) |
| | [togaf-governanca-mudancas-e-requisitos.md](./docs/togaf-governanca-mudancas-e-requisitos.md) |
| | [togaf-plano-solucoes-e-migracao.md](./docs/togaf-plano-solucoes-e-migracao.md) |
| ADR - Azure Cosmos DB | [ADR-POC-001.md](./docs/adrs/ADR-POC-001.md) |
| ADR - Transacional Outbox e CDC | [ADR-POC-002.md](./docs/adrs/ADR-POC-002.md) |
| ADR - Azure Service Bus | [ADR-POC-003.md](./docs/adrs/ADR-POC-003.md) |
| ADR - ACA com Keda | [ADR-POC-004.md](./docs/adrs/ADR-POC-004.md) |
| ADR - DLM com Synapse e Parquet | [ADR-POC-005.md](./docs/adrs/ADR-POC-005.md) |
| ADR - Zero Trust & Identity-Based Security | [ADR-POC-006.md](./docs/adrs/ADR-POC-006.md) |
| Backlog | [BACKLOG.md](./docs/BACKLOG.md) |
| Bibliografia | [BIBLIOGRAFIA.md](./docs/BIBLIOGRAFIA.md) |

## 10. Histórico de Alterações

| Data | Versão | Autor | Alteração | Ticket |
| ---- | ------ | ----- | --------- | ------ |
| 2026-12-08 | 1.0 | Equipe de Arquitetura de Soluções | revisão final | OPS-101 |