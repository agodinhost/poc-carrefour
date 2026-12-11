# Diagramas de Sequência dos Casos de Uso (PlantUML) — POC Banco Carrefour

Este documento especifica os **Diagramas de Sequência (PlantUML)** detalhados para os **7 Casos de Uso (UC01 a UC07)** da API de Lançamentos da **POC do Banco Carrefour**. Cada diagrama reflete fielmente o comportamento dinâmico do sistema, as garantias de resiliência, a separação CQRS/EDA, a segurança Zero Trust e a governança de dados (DLM).

## Sumário dos Casos de Uso

1. **UC01 — Registrar Lançamento Financeiro** (*Position Keeping — Write Side*)
2. **UC02 — Consultar Extrato de Lançamentos Operacional** (*Position Keeping — Recent Read Side*)
3. **UC03 — Acumular Saldo Consolidado Assíncrono** (*Financial Accounting — Event-Driven Worker*)
4. **UC04 — Consultar Saldo Consolidado Diário** (*Financial Accounting — Read Side 50 req/s*)
5. **UC05 — Reconciliar Pendências e Reprocessar DLQ** (*Management & Recovery — Resiliência & Auditoria*)
6. **UC06 — Descarregar Dados e Aplicar Retenção (DLM)** (*Historical Archiving — Cold Offload & Purge*)
7. **UC07 — Consultar Histórico Longo (Cold Storage Query)** (*Historical Archiving — Synapse Serverless SQL*)

## 1. UC01 — Registrar Lançamento Financeiro

### 1.1 Diagrama de Sequência

![UC01](./UC01-sequencia-registrar-lancamento.svg)

### 1.2 Leitura e Explicação dos Passos

| Passo | Componente Origem ➔ Destino | Operação / Ação | Detalhamento Técnico & Justificativa |
| :---: | :--- | :--- | :--- |
| **1** | Comerciante/PDV ➔ APIM | `POST /v1/lancamentos` | O cliente envia a requisição de crédito ou débito contendo o cabeçalho obrigatório `Idempotency-Key` e o token OAuth2 JWT. |
| **2** | APIM (Interno) | Validação de Segurança Zero Trust | O API Gateway valida a camada de WAF L7, certificados mTLS B2B e o escopo `write:lancamentos` do JWT retido no Entra ID. |
| **3** | APIM ➔ `api-lancamentos` | Encaminhamento HTTP | O gateway repassa a requisição limpa para o microsserviço de escrita rodando no Azure Container Apps. |
| **4** | `api-lancamentos` (Interno) | Validação de Domínio (DDD) | Valida o DTO em Java, convertendo o tipo para o Enum `TipoLancamento` e garantindo `BigDecimal` estritamente maior que zero. |
| **5** | `api-lancamentos` ➔ Cosmos DB | Point Write Imutável | Gravação direta no container `Lancamentos` NoSQL com `id = Idempotency-Key` (garantindo deduplicação nativa 409) e `TTL = 365 dias`. |
| **6** | Cosmos DB ➔ `api-lancamentos` | Confirmação de Gravacao | O banco NoSQL responde em menos de 10ms confirmando a gravação física do documento imutável. |
| **7** | Cosmos DB ➔ Change Feed CDC | Gatilho Reativo Assíncrono | O mecanismo de Change Feed do Cosmos DB captura a gravação em tempo real sem consumir RUs de leitura ou afetar a API. |
| **8** | CDC ➔ Azure Service Bus | Publicação de Evento | A Azure Function publica o `LancamentoRealizadoEvent` no tópico AMQP para consumo do worker de consolidação. |
| **9-10**| `api-lancamentos` ➔ Cliente | Retorno `HTTP 201 Created` | A resposta de sucesso retorna ao cliente em < 10ms. A operação de escrita está concluída sem depender da consolidação. |

## 2. UC02 — Consultar Extrato de Lançamentos Operacional

### 2.1 Diagrama de Sequência

![UC02](./UC02-sequencia-consultar-extrato.svg)

### 2.2 Leitura e Explicação dos Passos

| Passo | Componente Origem ➔ Destino | Operação / Ação | Detalhamento Técnico & Justificativa |
| :---: | :--- | :--- | :--- |
| **1** | Comerciante ➔ APIM | `GET /v1/lancamentos` | Solicitação de listagem dos lançamentos recentes do comerciante com parâmetros de paginação. |
| **2** | APIM (Interno) | Autenticação & Autorização | Valida o token JWT exigindo a permissão `read:lancamentos`. |
| **3** | APIM ➔ `api-lancamentos` | Repasse de Consulta | Roteia a chamada de leitura para o microsserviço de lançamentos. |
| **4** | `api-lancamentos` (Interno) | Validação da Janela Operacional | Verifica se o intervalo solicitado está dentro da janela do Hot Tier (até 365 dias). |
| **5** | `api-lancamentos` ➔ Cosmos DB | Execução de Query Paginada | Executa busca filtrada pela chave de partição (`partitionKey = comercianteId`), garantindo consumo otimizado de RUs. |
| **6** | Cosmos DB ➔ `api-lancamentos` | Retorno dos Documentos | O Cosmos DB retorna o lote de documentos JSON ordenados cronologicamente. |
| **7-8**| `api-lancamentos` ➔ Cliente | Retorno `HTTP 200 OK` | Resposta formatada em JSON com links de paginação enviada de volta ao comerciante. |

## 3. UC03 — Acumular Saldo Consolidado Assíncrono

### 3.1 Diagrama de Sequência

![UC03](./UC03-sequencia-acumular-saldo-assincrono.svg)

### 3.2 Leitura e Explicação dos Passos

| Passo | Componente Origem ➔ Destino | Operação / Ação | Detalhamento Técnico & Justificativa |
| :---: | :--- | :--- | :--- |
| **1** | Service Bus ➔ Worker | Entrega de Mensagem AMQP | O `worker-consolidacao` consome o evento de lançamento da fila de subscrição de forma assíncrona. |
| **2** | Worker (Interno) | Extração de Payload | Extrai os dados essenciais (ID do comerciante, valor em `BigDecimal`, tipo e data civil). |
| **3-4**| Worker ➔ Cosmos DB | Point Read de Saldo Atual | Busca a projeção de saldo existente para aquele dia via busca direta por chave (`< 10ms`). |
| **5** | Worker (Interno) | Aritmética de Consistência | Aplica o acúmulo exato de débitos e créditos, recalculando o `SaldoFinal` sem erros de arredondamento. |
| **6-7**| Worker ➔ Cosmos DB | `Upsert` de Saldo Consolidado | Grava a nova projeção no container `SaldosDiarios` NoSQL com `TTL = 730 dias`. |
| **8** | Worker ➔ Service Bus | Confirmação de Processamento | Envia o ACK (`CompleteMessage`) removendo a mensagem da fila. Em caso de falha, aciona retentativa e DLQ (`UC05`). |

## 4. UC04 — Consultar Saldo Consolidado Diário

### 4.1 Diagrama de Sequência

![UC04](./UC04-sequencia-consultar-saldo-consolidado.svg)

### 4.2 Leitura e Explicação dos Passos

| Passo | Componente Origem ➔ Destino | Operação / Ação | Detalhamento Técnico & Justificativa |
| :---: | :--- | :--- | :--- |
| **1** | Comerciante ➔ APIM | `GET /v1/saldos/consolidado` | Requisição do saldo diário consolidado para uma data civil específica. |
| **2** | APIM (Interno) | Segurança & Limitação de Taxa | Valida o token JWT (escopo `read:saldos`) e aplica proteção WAF contra abusos. |
| **3** | APIM ➔ `api-lancamentos` | Encaminhamento de Alta Volumetria | Envia a requisição para o microsserviço (suportando picos de 50 req/s com < 5% de perda). |
| **4** | `api-lancamentos` ➔ Cosmos DB | **Point Read Direto (1 RU)** | Executa busca direta por chave primária no container `SaldosDiarios`. **Dispensa Redis (ADR-002)**. |
| **5** | Cosmos DB ➔ `api-lancamentos` | Resposta em Sub-10ms | Retorna a projeção pré-calculada em menos de 10ms consumindo exatamente 1 Unit Resource (RU). |
| **6-7**| `api-lancamentos` ➔ Cliente | Retorno `HTTP 200 OK` | Devolve o saldo consolidado com total precisão financeira para a tela do comerciante. |

## 5. UC05 — Reconciliar Pendências e Reprocessar DLQ

### 5.1 Diagrama de Sequência

![UC05](./UC05-sequencia-reconciliar-dlq.svg)

### 5.2 Leitura e Explicação dos Passos

| Passo | Componente Origem ➔ Destino | Operação / Ação | Detalhamento Técnico & Justificativa |
| :---: | :--- | :--- | :--- |
| **1** | Operador/SRE ➔ Service | Acionamento de Reconciliação | Disparo do processo de auditoria e batimento de consistência eventual. |
| **2-3**| Service ➔ Service Bus DLQ | Leitura da Fila de Exceção | Inspeção e consumo das mensagens que excederam o limite de retentativas na Dead Letter Queue. |
| **4-5**| Service ➔ `Lancamentos` | Busca da Fonte da Verdade | Consulta o documento original imutável no Write Side para obter os valores reais gravados pelo comerciante. |
| **6-7**| Service ➔ `SaldosDiarios` | Inspeção da Projeção | Lê o saldo consolidado atual no Read Side para detectar eventual descompasso ou evento perdido. |
| **8** | Service (Interno) | Batimento Contábil | Recalcula a soma exata dos lançamentos e compara com o saldo gravado no Read Side. |
| **9-10**| Service ➔ `SaldosDiarios` | Restauração de Consistência | Realiza o `Upsert` do saldo correto, garantindo 0% de divergência contábil. |
| **11-12**| Service ➔ Service Bus DLQ | Purga da Mensagem Tratada | Remove definitivamente o item da DLQ e registra o log de auditoria rastreado por `X-Correlation-Id`. |

## 6. UC06 — Descarregar Dados e Aplicar Retenção (DLM)

### 6.1 Diagrama de Sequência

![UC06](./UC06-sequencia-dlm-descarregar-dados.svg)

### 6.2 Leitura e Explicação dos Passos

| Passo | Componente Origem ➔ Destino | Operação / Ação | Detalhamento Técnico & Justificativa |
| :---: | :--- | :--- | :--- |
| **1-3**| Cosmos DB ➔ ADLS Gen2 | Replicação CDC para Parquet | O Synapse Link / CDC Offload espelha continuamente as transações do NoSQL para o Data Lake Gen2 em formato `Apache Parquet` sem consumir RUs de leitura/escrita. |
| **4** | Cosmos DB (Background) | Controle de Idade (TTL) | O motor interno do Cosmos DB monitora o tempo de vida de cada documento gravado. |
| **5** | Cosmos DB Engine | **Purga Automática 365 Dias** | Documentos do container `Lancamentos` que completam 1 ano (365 dias) são deletados do Hot Tier NoSQL sem custo computacional. |
| **6** | Cosmos DB Engine | **Purga Automática 730 Dias** | Documentos do container `SaldosDiarios` que completam 2 anos (730 dias) são expurgados do NoSQL. |
| **7** | ADLS Gen2 (Cold Storage) | Guarda Histórica Regulamentar | Os dados permanecem preservados em Parquet compactado por até 10 anos (atendendo Bacen/LGPD) com custo irrisório (~$0,02/GB/mês). |

## 7. UC07 — Consultar Histórico Longo (Cold Storage Query)

### 7.1 Diagrama de Sequência

![UC07](./UC07-sequencia-consultar-historico-longo.svg)

### 7.2 Leitura e Explicação dos Passos

| Passo | Componente Origem ➔ Destino | Operação / Ação | Detalhamento Técnico & Justificativa |
| :---: | :--- | :--- | :--- |
| **1** | Cliente ➔ APIM | `GET /v1/lancamentos/historico` | Requisição de extrato ou saldo referente a períodos antigos (superiores a 1 ou 2 anos). |
| **2** | APIM (Interno) | Segurança de Consulta Fria | Valida o token JWT exigindo o escopo estendido `read:historico`. |
| **3** | APIM ➔ `api-lancamentos` | Encaminhamento para Rota Fria | Roteia o chamado para a camada de relatórios históricos. |
| **4-5**| `api-lancamentos` ➔ Synapse | Query T-SQL Serverless | A API dispara uma consulta no motor **Azure Synapse Serverless SQL** usando a função `OPENROWSET` direcionada às partições Parquet no Data Lake. |
| **6-7**| Synapse ➔ ADLS Gen2 | Varredura de Arquivos Parquet | O Synapse Serverless lê apenas as colunas e partições Parquet necessárias em frações de segundo, minimizando custo de varredura. |
| **8** | Synapse ➔ `api-lancamentos` | Retorno do Resultset | O motor Serverless devolve o conjunto de dados processado em formato tabular/JSON. |
| **9-10**| `api-lancamentos` ➔ Cliente | Retorno `HTTP 200 OK` | O relatório histórico completo é entregue ao comerciante ou órgão regulador sem impactar o banco NoSQL. |

## 8. Resumo de Integração com o DAS (`ARQUITETURA.md`)

Esses 7 diagramas de sequência garantem rastreabilidade total entre as requisitos não-funcionais da POC, o modelo **arc42 v3** e as fases do **TOGAF ADM**:

* **Imutabilidade e Latência < 10ms**: Cobertos pelo **UC01**.
* **CQRS & Consistência Eventual**: Cobertos pelo **UC03** e **UC04**.
* **Resiliência e Zero Perda**: Cobertos pelo **UC05** (Reconciliação DLQ).
* **Governança de Custos e DLM**: Cobertos pelo **UC06** (TTL + Parquet) e **UC07** (Synapse SQL).

## 9. Histórico de Alterações

| Data | Versão | Autor | Alteração | Ticket |
| ---- | ------ | ----- | --------- | ------ |
| 2026-12-08 | 1.0 | Equipe de Arquitetura de Soluções | revisão final | OPS-101 |