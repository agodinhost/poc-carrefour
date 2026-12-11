# Documentação de Diagramas C4 Model em PlantUML — POC Banco Carrefour (v3)

Este documento consolida a suíte completa de **Diagramas C4 Model** (Níveis 1 a 4) desenvolvidos em sintaxe **PlantUML** utilizando a biblioteca oficial `C4-PlantUML` (`https://github.com/plantuml-stdlib/C4-PlantUML`), incorporando todos os tópicos e refinamentos de arquitetura discutidos:
* **Microsserviço de API Unificado (`api-lancamentos`)** e **Worker de Consolidação (`worker-consolidacao`)**
* **CQRS Lógico + EDA (Event-Driven Architecture)**
* **Azure Container Apps (Serverless Containers)** para o microsserviço `api-lancamentos` e `worker-consolidacao`
* **Azure Function App** para o Listener do Cosmos DB Change Feed (CDC)
* **Criptografia em Repouso (TDE / AES-256)** transparente no Cosmos DB com Azure Key Vault e Managed Identities
* **Dispensa do Redis:** Point Reads no Cosmos DB (`< 10ms`, `1 RU`) atendendo a **50 req/s** na consulta de saldo
* **Data Lifecycle Management (DLM):** Retenção NoSQL via TTL (365 dias para Lançamentos, 730 dias para Saldos), exportação em Apache Parquet para **Azure Data Lake Storage Gen2 (ADLS)** e consultas históricas longas via **Azure Synapse Serverless SQL** (`OPENROWSET`).

## 1. Nível 1: Diagrama de Contexto

Apresenta a visão de mais alto nível da solução de Fluxo de Caixa do Banco Carrefour com seus atores e integrações externas.

![c4 1 contexto](./c4-nivel1-contexto.svg)

## 2. Nível 2: Diagrama de Contêineres com DLM

Detalha a topologia de microsserviços na **Microsoft Azure**, o microsserviço unificado de API **`api-lancamentos`**, o **`worker-consolidacao`**, a segregação **CQRS Lógico + EDA**, criptografia TDE AES-256 e a camada de **Data Lifecycle Management (DLM)** com ADLS Gen2 e Synapse SQL.

![c4 2 container](./c4-nivel2-container.svg)

## 3. Nível 3: Diagramas de Componentes

### 3.1 Microsserviço de API — `api-lancamentos`

![c4 3 componente](./c4-nivel3-componente-escrita.svg)

### 3.2 Worker de Consolidação Assíncrona — `worker-consolidacao`

![c4 3 componente](./c4-nivel3-componente-leitura.svg)

## 4. Nível 4: Diagrama de Implantação com DLM

Ilustra a paridade entre o ambiente Serverless da **Microsoft Azure** e o ambiente de desenvolvimento local via **Docker Compose**, incluindo a camada de Cold Storage em Data Lake.

![c4 4 implantação](./c4-nivel4-implantacao.svg)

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