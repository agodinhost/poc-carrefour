# Artefato TOGAF ADM — Fase B: Arquitetura de Negócio
## Especificação do Domínio de Negócio, Alinhamento BIAN, Casos de Uso (UC01 a UC07) e Rastreabilidade

## Informações Gerais do Artefato

| Campo | Preenchimento |
| :--- | :--- |
| **Nome do Projeto** | API de Lançamentos da POC do Banco Carrefour |
| **Artefato TOGAF ADM** | Business Architecture Document (Fase B) |
| **Padrões de Referência** | BIAN (Banking Industry Architecture Network) v10 & ISO 20022 |
| **Data de Emissão** | 08/12/2026 |
| **Versão** | `v3.0.0` |

## 1. Arquitetura de Negócio: Baseline vs. Target

| Capacidade de Negócio | Estado Atual (Baseline) | Estado Futuro (Target) | Benefício de Negócio |
| :--- | :--- | :--- | :--- |
| **Controle de Lançamentos** | Gravação síncrona em banco relacional legado com risco de bloqueio de tabela. | Ingestão imutável de alta velocidade no Azure Cosmos DB (`api-lancamentos`), isolada do relatório. | PDV opera sem interrupções e com latência < 10ms. |
| **Consolidado Diário** | Consulta de saldo calculada via queries SQL de agregação pesadas na base operacional. | Projeção NoSQL pré-calculada em tempo real com Point Reads (`< 10ms`, 1 RU) para 50 req/s. | Elimina gargalos de leitura e dispensa custos com cluster Redis. |
| **Guarda Histórica e Retenção** | Sem política formal de purga NoSQL, gerando crescimento e custo descontrolado. | Exportação Parquet no Data Lake (ADLS Gen2) via Synapse Link com purga NoSQL via TTL (365d/730d). | Redução de mais de 80% nos custos de armazenamento NoSQL. |

## 2. Mapeamento para BIAN Service Domains & Control Records

| BIAN Service Domain | BIAN Control Record (CR) | Descrição do Domínio no Padrão BIAN | Mapeamento na Solução POC |
| :--- | :--- | :--- | :--- |
| **Position Keeping** | `Position Keeping Transaction` | Captura e registra instruções individuais de movimentação financeira no diário operacional em tempo real. | Bounded Context de Controle de Lançamentos (`POST /v1/lancamentos`). |
| **Financial Accounting** | `Account Balance / Position Summary` | Processamento contábil, agregação de totais acumulados de débito/crédito e apuração de saldos diários. | Bounded Context de Consolidado Diário (`GET /v1/saldos/consolidado` e `worker-consolidacao`). |
| **Historical Archiving** | `Archived Financial Record` | Gerencia a retenção de longo prazo, descarregando históricos frios para Cold Storage e atendendo auditorias. | Pipeline de DLM (TTL Cosmos DB + Parquet em ADLS Gen2 + Synapse SQL). |

## 3. Especificação Completa dos Casos de Uso (UC01 a UC07)

### **UC01 — Registrar Lançamento Financeiro**
* **Ator**: Comerciante / PDV / ERP Terceiro.
* **Domínio BIAN**: *Position Keeping*.
* **Descrição**: Registra uma movimentação financeira individual de crédito ou débito no fluxo de caixa.
* **Pré-condições**: Autenticação OAuth2 (`write:lancamentos`), mTLS ativo e cabeçalho `Idempotency-Key` preenchido.
* **Fluxo Principal**:
  1. O cliente envia `POST /v1/lancamentos` com payload JSON e `Idempotency-Key`.
  2. A `api-lancamentos` verifica se a chave já foi processada. Se sim, responde `HTTP 200 OK` (Re-submissão Idempotente).
  3. Sendo nova, valida as regras do agregador `FluxoDeCaixa` (valor > 0, moeda BRL).
  4. Persiste o documento imutável no Cosmos DB `Lancamentos` em < 10ms.
  5. Retorna `HTTP 201 Created`.
* **Pós-condições**: Lançamento gravado no Hot Tier (TTL = 365 dias) e evento CDC disparado no Change Feed.

### **UC02 — Consultar Extrato Operacional Recente**
* **Ator**: Comerciante / Aplicativo Mobile.
* **Domínio BIAN**: *Position Keeping*.
* **Descrição**: Consulta a listagem paginada de lançamentos do comerciante referente aos últimos 365 dias.
* **Fluxo Principal**:
  1. O cliente envia `GET /v1/lancamentos?comercianteId=X&dataInicio=Y&dataFim=Z`.
  2. A `api-lancamentos` executa busca paginada por chave de partição no container `Lancamentos`.
  3. Retorna `HTTP 200 OK` com a lista JSON de lançamentos.

### **UC03 — Acumular Saldo Consolidado Assincronamente**
* **Ator**: Sistema Assíncrono (`worker-consolidacao`).
* **Domínio BIAN**: *Financial Accounting*.
* **Descrição**: Processa o evento de lançamento e atualiza a projeção pré-calculada do saldo diário.
* **Fluxo Principal**:
  1. O Cosmos DB Change Feed aciona a Azure Function que publica o `LancamentoRealizadoEvent` no Service Bus.
  2. O `worker-consolidacao` consome a mensagem da Subscription.
  3. Executa Point Read do saldo atual do dia no container `SaldosDiarios`.
  4. O agregador `SaldoDiarioConsolidado` aplica o incremento de crédito/débito.
  5. Efetua Upsert da projeção atualizada no Cosmos DB.

### **UC04 — Consultar Saldo Diário Consolidado (50 req/s)**
* **Ator**: Comerciante / Dashboard / APP.
* **Domínio BIAN**: *Financial Accounting*.
* **Descrição**: Consulta o relatório de saldo consolidado de um dia específico em menos de 10ms.
* **Fluxo Principal**:
  1. O cliente envia `GET /v1/saldos/consolidado?comercianteId=X&data=2026-12-08`.
  2. A `api-lancamentos` realiza Point Read direto no container `SaldosDiarios` (chave: `comercianteId`, id: `dataConsolidacao`).
  3. O Cosmos DB responde em < 10ms (1 RU).
  4. Retorna `HTTP 200 OK` com o saldo consolidado.

### **UC05 — Reconciliar Pendências e Reprocessar DLQ**
* **Ator**: Operador de Backoffice / Administrador.
* **Domínio BIAN**: *Management & Recovery*.
* **Descrição**: Rastreia mensagens com falha no barramento e executa o batimento e reprocessamento contábil.
* **Fluxo Principal**:
  1. Eventos que falham após 3 retentativas no Service Bus são movidos para a Dead Letter Queue (DLQ).
  2. O alerta de observabilidade notifica o time de suporte.
  3. O operador analisa o payload e dispara a rotina de reprocessamento para zerar pendências contábeis.

### **UC06 — Descarregar Dados e Aplicar TTL (DLM)**
* **Ator**: Processo Automático Azure (Synapse Link & Cosmos DB Engine).
* **Domínio BIAN**: *Historical Archiving*.
* **Descrição**: Gerencia o ciclo de vida dos dados NoSQL, aplicando purga por TTL e arquivamento em Data Lake.
* **Fluxo Principal**:
  1. O Synapse Link / Change Feed exporta dados do Cosmos DB para arquivos Parquet no ADLS Gen2 de forma contínua.
  2. O motor do Cosmos DB purga automaticamente documentos com idade > TTL (365d Lançamentos / 730d Saldos) sem consumo de RUs.
  3. A Lifecycle Management Policy do Storage Account deleta ou anonimiza arquivos Parquet no Data Lake após 3.650 dias (10 anos).

### **UC07 — Consultar Histórico Longo no Cold Storage (> 1 ou 2 Anos)**
* **Ator**: Comerciante / Auditoria / Compliance.
* **Domínio BIAN**: *Historical Archiving*.
* **Descrição**: Permite consultar lançamentos ou saldos antigos já expurgados do banco NoSQL.
* **Fluxo Principal**:
  1. O cliente envia `GET /v1/lancamentos/historico` ou `GET /v1/saldos/historico` com período > TTL.
  2. A `api-lancamentos` direciona a busca para o `SynapseHistoricoAdapter`.
  3. Executa query T-SQL com `OPENROWSET` no Azure Synapse Serverless SQL sobre os arquivos Parquet no ADLS Gen2.
  4. Retorna `HTTP 200 OK` com os registros históricos.

## 4. Matriz de Rastreabilidade: Requisitos x BIAN x Casos de Uso

| ID Requisito | Requisito de Negócio / RNF | Domínio BIAN | Caso de Uso | Componente Técnico Responsável |
| :--- | :--- | :--- | :--- | :--- |
| **REQ-01** | Gravação isolada e imutável de lançamentos (< 10ms). | *Position Keeping* | **UC01** | `api-lancamentos` / Cosmos DB (`Lancamentos`) |
| **REQ-02** | Extrato recente paginado (último 1 ano). | *Position Keeping* | **UC02** | `api-lancamentos` / Cosmos DB (`Lancamentos`) |
| **REQ-03** | Consolidação eventual assíncrona sem afetar a escrita. | *Financial Accounting* | **UC03** | Change Feed / Service Bus / `worker-consolidacao` |
| **REQ-04** | Consulta de saldo com 50 req/s sustentadas e latência < 10ms. | *Financial Accounting* | **UC04** | `api-lancamentos` / Cosmos DB Point Read (`SaldosDiarios`) |
| **REQ-05** | Tratamento de falhas, DLQ e reconciliação contábil. | *Management & Recovery*| **UC05** | `DeadLetterQueueHandler` / Azure Service Bus DLQ |
| **REQ-06** | Engenharia de custos NoSQL via TTL e retenção em Data Lake. | *Historical Archiving*| **UC06** | Synapse Link / ADLS Gen2 Parquet / TTL NoSQL |
| **REQ-07** | Consultas históricas longas para auditoria e Bacen (> 1/2 anos).| *Historical Archiving*| **UC07** | Azure Synapse Serverless SQL / Parquet em ADLS Gen2 |

## 5. Histórico de Alterações

| Data | Versão | Autor | Alteração | Ticket |
| ---- | ------ | ----- | --------- | ------ |
| 2026-12-08 | 1.0 | Equipe de Arquitetura de Soluções | revisão final | OPS-101 |