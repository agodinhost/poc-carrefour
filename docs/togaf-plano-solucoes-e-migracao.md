# Artefato TOGAF ADM — Fases E & F: Oportunidades, Soluções & Migração
## Análise de Gaps, Pacotes de Trabalho (WP-01 a WP-06), Roadmap de Arquitetura por Ondas e Platôs de Transição

## Informações Gerais do Artefato

| Campo | Preenchimento |
| :--- | :--- |
| **Nome do Projeto** | API de Lançamentos da POC do Banco Carrefour |
| **Artefato TOGAF ADM** | Opportunities & Solutions and Migration Planning Document (Fases E e F) |
| **Estratégia de Migração** | Padrão Strangler Fig (Estrangulamento de Legado) com Canary Release |
| **Data de Emissão** | 08/12/2026 |
| **Versão** | `v3.0.0` |

## 1. Análise de Gaps (Baseline vs. Target Architecture)

| ID Gap | Categoria | Descrição do Gap | Solução Proposta no Target |
| :--- | :--- | :--- | :--- |
| **GAP-01** | Resiliência | API de escrita legada sofre bloqueios quando há sobrecarga no relatório de saldos. | Segregação CQRS com gravação imutável no Cosmos DB em < 10ms e desacoplamento via Service Bus. |
| **GAP-02** | Desempenho | Consultas de saldos calculavam agregações `SUM()` pesadas em banco relacional. | Projeção NoSQL pré-calculada em `SaldosDiarios` respondendo a Point Reads (< 10ms, 1 RU) para 50 req/s. |
| **GAP-03** | Custos NoSQL | Ausência de política de expurgo gerava custos proibitivos de armazenamento NoSQL. | Política de DLM com TTL (365d/730d), exportação Parquet em ADLS Gen2 e Synapse Serverless SQL. |
| **GAP-04** | Segurança | Falta de mTLS B2B e credenciais expostas em código. | Modelo Zero Trust: OAuth2 JWT, mTLS B2B no APIM WAF e Azure Key Vault com Managed Identities. |

## 2. Consolidação dos Pacotes de Trabalho (Work Packages)

| ID Pacote | Nome do Pacote de Trabalho | Escopo Detalhado do Pacote | Abordagem |
| :--- | :--- | :--- | :--- |
| **WP-01** | *Plataforma de Borda e Segurança Zero Trust* | Provisionamento do Azure APIM com WAF L7, rotas OAuth2 / Entra ID, mTLS B2B e integração com Key Vault via Managed Identity. | *Configure (PaaS)* |
| **WP-02** | *Microsserviço de API (`api-lancamentos`)* | Desenvolvimento da API Spring Boot unificada com rotas `POST /v1/lancamentos`, `GET /v1/lancamentos` e `GET /v1/saldos/consolidado`. | *Build (In-house)* |
| **WP-03** | *Pipeline de CDC e Mensageria Assíncrona* | Configuração do Cosmos DB Change Feed Trigger, Azure Function e Tópico/Subscriptions no Azure Service Bus com DLQ. | *Configure (PaaS)* |
| **WP-04** | *Worker de Consolidação (`worker-consolidacao`)* | Desenvolvimento do background service para consumo de eventos AMQP e atualização por Upsert no Cosmos DB `SaldosDiarios`. | *Build (In-house)* |
| **WP-05** | *Data Lifecycle Management (DLM) & Cold Storage*| Habilitação do Synapse Link, política de TTL NoSQL, armazenamento Parquet em ADLS Gen2 e consultas Synapse SQL. | *Build & Configure* |
| **WP-06** | *Esteira CI/CD e Quality Gate k6* | Pipeline GitHub Actions automatizado com execução de testes de carga k6 validando o RNF de 50 req/s antes do merge. | *Build (DevOps)* |

## 3. Roadmap de Arquitetura por Ondas (Chronological Waves)

```text
Evolução do Roadmap por Ondas
├── Onda 1: Fundação, MVP & CI/CD (Mês 1 a 2) ────────► [WP-01, WP-02, WP-06] (Ambiente Cloud/Docker, API & k6)
├── Onda 2: CDC, Consolidação & DLM (Mês 3 a 4) ─────► [WP-03, WP-04, WP-05] (Platô 1 Ativo, 50 req/s & ADLS Gen2)
└── Onda 3: Canary Release & Target (Mês 5 a 6) ──────► [Platôs 2 e 3] (Migração por Merchant & Decommissioning)
```

## 4. Arquitetura de Transição: Os 3 Platôs de Migração

### **Platô 1 — Desacoplamento da Leitura (Read Model Migration)**
* **Estratégia**: O banco relacional legado continua recebendo as escritas de lançamentos. Um job de CDC no legado replica as movimentações para o Read Model NoSQL no Cosmos DB (`SaldosDiarios`).
* **Objetivo**: A rota `GET /v1/saldos/consolidado` passa a ser atendida pela nova arquitetura, absorvendo os picos de **50 req/s** sem afetar o legado.

### **Platô 2 — Migração Gradual da Escrita (Canary Release por Merchant)**
* **Estratégia**: A nova `api-lancamentos` assume o recebimento de escritas (`POST /v1/lancamentos`). O API Gateway (APIM) realiza roteamento Canary baseado na chave `comercianteId`.
* **Objetivo**: Transição progressiva do tráfego (10% ➔ 50% ➔ 100% dos comerciantes), validando latência e resiliência em produção de forma controlada.

### **Platô 3 — Arquitetura Alvo & Desligamento do Legado (Decommissioning)**
* **Estratégia**: 100% do tráfego migrado para a `api-lancamentos` e `worker-consolidacao`. Abertura da política de DLM (TTL + ADLS Gen2 + Synapse SQL) e desligamento definitivo das tabelas de fluxo de caixa no banco relacional legado.

## 5. Histórico de Alterações

| Data | Versão | Autor | Alteração | Ticket |
| ---- | ------ | ----- | --------- | ------ |
| 2026-12-08 | 1.0 | Equipe de Arquitetura de Soluções | revisão final | OPS-101 |