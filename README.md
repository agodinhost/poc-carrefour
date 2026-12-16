# README.md — API de Lançamentos da POC do Banco Carrefour

**Arquitetura:** CQRS | EDA | DDD | DLM  
**Padrões:** BIAN | ISO 20022  
**Tecnologia:** Azure Cosmos DB | Change Feed CDC | Azure Service Bus | ADLS Gen2  
**Local:** Docker Compose | Azure Emulators  

Esta Prova de Conceito (POC) apresenta a solução de arquitetura de software para a API de Lançamentos da **POC do Banco Carrefour**, desenvolvida para atender aos requisitos de alta disponibilidade, resiliência, alta volumetria de consultas e Gestão do Ciclo de Vida de Dados (Data Lifecycle Management - DLM).

## 1. Visão Geral e Requisitos de Negócio

O sistema permite que comerciantes registrem suas movimentações financeiras diárias (crédito e débito) e consultem o relatório consolidado de saldo por data civil.

### Requisitos Não-Funcionais (RNFs) Críticos:
* **Isolamento e Resiliência (Write Side):** A API de Lançamentos **não pode ficar indisponível** em caso de indisponibilidade ou lentidão no sistema de consolidado diário ou barramento de mensagens.
* **Desempenho e Volumetria (Read Side):** O Serviço de Consolidado Diário foi projetado para suportar picos de **50 requisições por segundo**, com latência inferior a **10ms** e taxa máxima de perda de **5%**.
* **Imutabilidade Financeira:** Registros transacionais não podem ser alterados ou excluídos (correções ocorrem exclusivamente por lançamentos compensatórios).
* **Idempotência:** Garantia de descarte imediato de requisições duplicadas via `Idempotency-Key`.
* **Gestão de Custos e Retenção de Dados (DLM):** Expurgo automático de dados antigos do Cosmos DB via TTL e exportação para Cold Storage em Data Lake.

## 2. Arquitetura e Padrões Adotados

### 2.1 Domain-Driven Design (DDD) e CQRS
A solução é dividida em dois **Bounded Contexts** autônomos seguindo o padrão **CQRS (Command Query Responsibility Segregation)**:
* **Contexto de Controle de Lançamentos (Write Side):** Focado em gravação imutável de alta velocidade no Azure Cosmos DB.
* **Contexto de Consolidado Diário (Read Side):** Focado em leitura agregada e projeções performáticas alimentadas via **Cosmos DB Change Feed (CDC Nativo)** e **Azure Service Bus**.

### 2.2 Alinhamento com o BIAN (Banking Industry Architecture Network)
Alinhado aos padrões globais da indústria bancária:
* **Position Keeping:** Controle e registro imutável do diário de lançamentos (*Control Record: Position Keeping Transaction*).
* **Financial Accounting:** Apuração e consulta de saldos diários acumulados (*Control Record: Account Balance / Position Summary*).
* **Historical Archiving:** Descarregamento e guarda histórica de longo prazo (*Control Record: Archived Financial Record*).

## 3. Desenho da Arquitetura Alvo (Azure), DLM e Execução Local (Docker)

### Arquitetura Alvo e Pipeline de Retenção de Dados

![c4 1 contexto](./docs/diagrams/c4-readme-arquitetura.svg)

### Política de Retenção de Dados (Data Lifecycle Management - DLM)
1. **Container `Lancamentos` (Hot Tier):** Retenção de **365 dias (1 ano)** via TTL (`ttl = 31536000`). Purga automática em segundo plano sem consumo de RUs.
2. **Container `SaldosDiarios` (Hot Tier):** Retenção de **730 dias (2 anos)** via TTL (`ttl = 63072000`).
3. **Cold Storage (ADLS Gen2):** Réplica contínua via Synapse Link em arquivos compactados **Apache Parquet** para auditoria de longo prazo (5 a 10 anos) a um custo reduzido.
4. **Consultas Históricas Longas:** Executadas via **Azure Synapse Serverless SQL Pool** (`OPENROWSET`) sobre os arquivos Parquet no Data Lake.

## 4. Casos de Uso e Matriz de Rastreabilidade

| ID | Caso de Uso | Bounded Context | BIAN Service Domain | Descrição |
| :--- | :--- | :--- | :--- | :--- |
| **UC01** | Registrar Lançamento | Controle de Lançamentos | Position Keeping | Registro imutável no Cosmos DB (< 10ms) com idempotência. |
| **UC02** | Consultar Extrato Operacional | Controle de Lançamentos | Position Keeping | Histórico recente (até 365 dias). |
| **UC03** | Acumular Saldo Assíncrono | Consolidado Diário | Financial Accounting | Worker Event-Driven acionado via Change Feed CDC + Service Bus. |
| **UC04** | Consultar Saldo Consolidado | Consolidado Diário | Financial Accounting | Point Read no Cosmos DB (< 10ms) atendendo **50 req/s** sem Redis. |
| **UC05** | Reconciliar Pendências | Resiliência e Suporte | Management & Recovery | Batimento contábil e reprocessamento via Dead Letter Queue (DLQ). |
| **UC06** | Descarregar Dados e Aplicar TTL | Arquitetura de Dados / DLM | Historical Archiving | Controle de custos NoSQL, purge automático via TTL e exportação Parquet. |
| **UC07** | Consultar Histórico Longo | Relatórios e Compliance | Historical Archiving | Consultas em Cold Storage (> 1 ou 2 anos) via Synapse Serverless SQL. |

## 5. Contratos de API e Segurança (Zero Trust)

### Segurança (Zero Trust e Defesa em Profundidade):
* **Autenticação e Autorização:** OAuth 2.0 / OpenID Connect com JWT e escopos granulares (`write:lancamentos`, `read:saldos`, `read:historico`).
* **Proteção B2B:** mTLS (Mutual TLS) para integração entre parceiros/comerciantes e o API Gateway.
* **Segurança de Borda:** Azure API Management com WAF (Web Application Firewall) e políticas de Rate Limiting.
* **Zero Hardcoding:** Credenciais no Azure Key Vault e uso de **Managed Identities** em produção.
* **Criptografia em Repouso:** Containers do Cosmos DB criptografados com credenciais no Azure Vault key para casos de extravio de disco (improvável, mas há norma para aplicações financeiras).
* **Tratamento de Erros:** Respostas padronizadas via **RFC 7807 (Problem Details)**.

## 6. Como Executar o Projeto Localmente

- **O quê você irá precisar** para executar essa poc:
  - java 21 (estou usando o OpenJDK 21.0.13 Temurin)
  - k6
  > winget install GrafanaLabs.k6

- **Você irá precisar do arquivo .env** com meus endppoints da Azure e suas chaves de acesso para executar a aplicação (isso está fora do repositório, por questão de segurança). Mande um email para [agodinhost@gmail.com](agodinhost@gmail.com) solicitando esse arquivo .env ou ajustamos isso na hora de rodar a POC.

```bash
git clone --branch main --single-branch --depth 1 https://github.com/agodinhost/poc-carrefour.git

cd poc-carrefour
gradlew -p xCatalog-Java21 publishToMavenLocal   # publish the version catalog (xCatalog-Java21/libs.versions.toml) once
gradlew clean build

# para levantar a api de lancamentos:
gradlew api-lancamentos:bootrun

# para levantar o change-feed, rodando em outro command.
gradlew change-feed:bootrun

# a trigger de consolidação (worker) está rodando dentro da azure, não é necessário refazer o deploy dela.

# executando os testes do k6.
k6 run api-lancamentos/scripts/script-teste-carga-k6.js
```

- Swagger em [/swagger-ui.html](http://localhost:8080/swagger-ui/index.html)
- endpoints dos casos de uso
  - registrar lançamento: post em /v1/lancamentos
  - consultar extrato de lançamentos: get em /v1/lancamentos
  - consultar saldo consolidado diário: get em /v1/saldos/consolidado
- teste de carga
  - k6


## 7. Estratégia de Testes e Observabilidade

* **Testes Unitários:** Cobertura de regras de domínio e calculadora de saldo.
* **Testes de Integração:** TODO - Testes com Testcontainers rodando os emuladores Azure.
* **Testes de Carga:** Script **k6** (`script-teste-carga-k6.js`) simulando **50 req/s** sustentadas com latência p(95) < 50ms.
* **Observabilidade:** Tracing distribuído via `X-Correlation-Id` e exportação de métricas OpenTelemetry / Application Insights.

## 8. Arquitetura de Transição e Evoluções Futuras

1. **Platô 1 (Desacoplamento da Leitura):** CDC no legado replicando para o Read Model NoSQL no Cosmos DB.
2. **Platô 2 (Migração Gradual da Escrita):** Canary Release / Feature Toggle por `comercianteId` na nova API de Lançamentos.
3. **Platô 3 (Target e Decommissioning):** Ativação de DLM (TTL + ADLS Gen2) e desligamento do legado.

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
| Disaster Recovery Plan | [DRP-todo.md](./docs/DRP-todo.md) |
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
| 2026-12-08 | 1.0 | Anaximandro de Godinho | revisão final | OPS-101 |