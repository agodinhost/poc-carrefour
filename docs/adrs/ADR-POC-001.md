# ADR-POC-001 — Seleção do Azure Cosmos DB como Banco de Dados NoSQL Transacional e Read Model

* **Projeto**: POC Banco Carrefour — API de Lançamentos
* **Status:** Approved / Accepted
* **Data:** 09/12/2026
* **Autores:** Arquiteto de Soluções — Anaximandro

## 1. Contexto e Declaração do Problema

A API de Lançamentos da **POC do Banco Carrefour** necessita de uma solução de persistência capaz de suportar alta volumetria de movimentações financeiras no PDV com isolamento total de falhas, baixa latência de gravação e consulta performática de saldos consolidados.

### Requisitos Não-Funcionais (RNFs) Impulsionadores:
1. **Resiliência e Isolamento de Escrita (Write Side)**: A gravação de lançamentos (`POST /v1/lancamentos`) deve responder em menos de **10ms** e **nunca pode ficar indisponível** em caso de queda ou lentidão no barramento de mensageria ou no worker de consolidação.
2. **Desempenho e Volumetria de Leitura (Read Side)**: A consulta de saldo consolidado (`GET /v1/saldos/consolidado`) deve suportar **50 req/s** sustentadas com latência inferior a **10ms** e taxa de erro < 5%.
3. **Idempotência e Imutabilidade**: Garantir a rejeição de requisições duplicadas via `Idempotency-Key` na camada de dados e proibir operações de `UPDATE` ou `DELETE` no diário financeiro.
4. **Governança e Gestão do Ciclo de Vida (DLM)**: Impedir o crescimento descontrolado da base NoSQL de alta velocidade (*Hot Tier*), aplicando expurgo automático de dados antigos sem custos computacionais excessivos.

## 2. Decisão de Arquitetura

Decidiu-se pela adoção do **Azure Cosmos DB (NoSQL API)** gerenciado no modo *Serverless* como a plataforma principal de persistência transacional e de projeção de leitura para a aplicação, estruturada em dois containers dedicados:

1. **Container `Lancamentos` (Write Model)**:
   * **Chave de Partição**: `comercianteId`
   * **Identificador Único (`id`)**: `Idempotency-Key` (ou `comercianteId_IdempotencyKey`)
   * **Política de Retenção (TTL)**: `365 dias` (`ttl = 31536000`)
   * **Mecanismo CDC**: Ativação nativa do **Change Feed** acionando uma Azure Function reativa para publicar o evento `LancamentoRealizadoEvent` no Azure Service Bus.

2. **Container `SaldosDiarios` (Read Model)**:
   * **Chave de Partição**: `comercianteId`
   * **Identificador Único (`id`)**: `comercianteId:YYYY-MM-DD`
   * **Política de Retenção (TTL)**: `730 dias` (`ttl = 63072000`)
   * **Estratégia de Acesso**: Leitura direta via **Point Read** (`1 RU`, latência `< 10ms`), **dispensando a necessidade de um cluster de cache Redis externo**.

3. **Nível de Consistência Distribuída**:
   * Configuração do nível de consistência em **Sessão (*Session Consistency*)**, garantindo consistência imediata para o próprio comerciante (*Read-your-own-writes*) e consistência eventual rápida (< 100ms) para o restante do ecossistema.

## 3. Racional de Defesa Técnica

### 3.1 Resiliência com Change Feed Nativo (Transactional Outbox / CDC)
Em bancos relacionais, o padrão *Transactional Outbox* exige tabelas adicionais e conectores CDC externos (ex: Debezium, Kafka Connect). No Cosmos DB, o **Change Feed** é um recurso nativo gravado no log de transações de cada partição física:
* O microsserviço grava o lançamento em < 10ms no container `Lancamentos` e responde `HTTP 201 Created`.
* O Change Feed espelha essa gravação em tempo real (sem consumir RUs de leitura) para a Azure Function, que publica no Service Bus.
* Se o Service Bus ou o `worker-consolidacao` sofrerem indisponibilidade, **o fluxo de vendas no PDV continua 100% operacional**, pois os eventos ficam retidos com segurança no Change Feed log.

### 3.2 Eliminação do Redis via Point Reads (ADR-002 / FinOps)
Consultas ao container `SaldosDiarios` filtradas por `partitionKey` e `id` são executadas pelo Cosmos DB como **Point Reads**:
* O *Point Read* acessa diretamente o índice primário em memória/disco da partição física sem escanear índices.
* O custo de um *Point Read* é fixo em exatamente **1 RU (Request Unit)** e o tempo de resposta é de **< 10ms**.
* **Economia**: Para 50 req/s, o banco consome 50 RUs/s. Esta eficiência permitiu eliminar a camada de cache Redis, economizando de **$40 a $130/mês** e erradicando qualquer risco de inconsistência por invalidação de cache (*Stale Data*).

### 3.3 Idempotência Nativa na Camada de Dados
A restrição de unicidade da chave composta `(partitionKey, id)` garante que retentativas de rede duplicadas com o mesmo `Idempotency-Key` sejam rejeitadas nativamente pela máquina do Cosmos DB com **HTTP 409 Conflict**, desonerando a lógica de aplicação.

### 3.4 Data Lifecycle Management (DLM) com Expurgo de Custo Zero
O recurso de **TTL (Time to Live)** expurga os documentos antigos do disco NoSQL quando atingem a idade limite (365/730 dias) em segundo plano, **sem consumir RUs de leitura ou escrita**. O descarregamento contínuo para arquivos **Apache Parquet no ADLS Gen2** via Synapse Link garante a guarda histórica por 10 anos a um custo irrisório (~$0,02/GB/mês).

## 4. Opções Consideradas

### Opção 1: Banco de Dados Relacional PaaS (Azure SQL / PostgreSQL)
* **Prós**: Forte consistência ACID tradicional e familiaridade da equipe.
* **Contras**: Alta contenção em tabelas de saldo sob alta concorrência; necessidade de tabelas de Outbox e agentes CDC externos para desacoplamento; expurgo histórico exige *jobs* de `DELETE` pesados que travam tabelas e consomem I/O.
* **Resultado**: **Rejeitada**.

### Opção 2: Banco Relacional + Cluster Azure Cache for Redis
* **Prós**: Resposta ultra-rápida no Redis para leitura de saldos.
* **Contras**: Custo adicional fixo elevado ($40 a $130/mês); complexidade de gerenciamento de invalidação de cache distribuído; risco de servir dados obsoletos (*Stale Data*) se a invalidação falhar durante atualizações do worker.
* **Resultado**: **Rejeitada**.

### Opção 3: MongoDB / Apache Cassandra em IaaS (VMs na Azure)
* **Prós**: Controle total sobre o motor NoSQL.
* **Contras**: Elevado custo de manutenção operacional, patching, backup e gerenciamento de alta disponibilidade (SRE); falta de integração nativa com Synapse Link e Serverless SQL.
* **Resultado**: **Rejeitada**.

## 5. Análise de Teoremas (CAP / PACELC)

* **Teorema CAP**: A arquitetura classifica-se como **AP (Availability / Partition Tolerance)**. Em caso de partição ou falha na rede de mensagens, a disponibilidade de escrita na borda é priorizada. A consistência com o lado de leitura é restabelecida assincronamente (< 100ms).
* **Teorema PACELC**: Em condições normais de operação sem partição (Else), o Cosmos DB com consistência de **Sessão** prioriza a **Baixa Latência (L)** sobre a consistência estrita (C), atendendo aos SLAs de < 10ms.

## 6. Consequências e Trade-offs

### Consequências Positivas:
1. **Atendimento aos RNFs**: Gravação em < 10ms, 50 req/s em saldo consolidado e resiliência total contra falhas na mensageria.
2. **Eficiência Financeira (FinOps)**: Eliminação do custo fixo do Redis e expurgo por TTL sem consumo de RUs.
3. **Arquitetura Serverless Cloud-Native**: Escala automática de 0 a milhares de RUs via Azure Container Apps e Cosmos DB Serverless.

### Consequências Negativas / Riscos Mitigados:
1. **Lock-in de Fornecedor (Azure)**: A dependência das APIs do Cosmos DB é mitigada em ambiente de desenvolvimento local via uso do **`azure-cosmos-emulator`** em contêineres **Podman** e abstração por interfaces no código Java (DDD).
2. **Consistência Eventual**: Há uma janela de milissegundos (< 100ms) até o saldo consolidado ser atualizado no Read Side, o que é perfeitamente aderente às especificações do padrão bancário **BIAN**.

## 7. Aprovadores

| Papel | Nome | Status |
| :--- | :--- | :---: |
| **Enterprise Architect** | Equipe de Arquitetura Corporativa | `[X] Aprovado` |
| **Cloud Solutions Architect** | Equipe de Plataforma Cloud & Data | `[X] Aprovado` |
| **Tech Lead / Lead Dev** | Engenharia de Software | `[X] Aprovado` |
