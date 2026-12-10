# Especificação dos Contratos de API — POC Banco Carrefour (v3)

**Microsserviço de Aplicação:** `api-lancamentos` (*Position Keeping*, *Financial Accounting* e *Historical Archiving*)  
**Arquitetura:** CQRS Lógico | EDA | RESTful OpenAPI 3.0 | Zero Trust  
**Segurança:** OAuth 2.0 (Azure Entra ID) | mTLS B2B | WAF (Azure APIM)  
**Tratamento de Erros:** RFC 7807 (Problem Details)  

Este documento descreve detalhadamente os contratos de API RESTful expostos pelo microsserviço **`api-lancamentos`** para a Prova de Conceito (POC) do Banco Carrefour, incluindo rotas operacionais (*Hot Tier* no Azure Cosmos DB), rotas de consulta histórica (*Cold Tier* no Azure Data Lake Storage Gen2 via Azure Synapse Serverless SQL), métodos HTTP, cabeçalhos de controle, payloads de requisição/resposta, códigos de status e tratamento de erros padronizado conforme a **RFC 7807**.

## 1. Diretrizes Gerais dos Contratos de API & Segurança Zero Trust

### 1.1 Convenções Gerais
* **Protocolo:** HTTPS obrigatório (TLS 1.3 no gateway e TLS 1.2+ interno via Private Endpoints).
* **Formato de Dados:** `application/json` (UTF-8) para APIs REST operacionais e `application/problem+json` para erros.
* **Padrão de Datas:** ISO 8601 UTC (ex: `2026-12-06T12:00:00Z`) para timestamps e `YYYY-MM-DD` para datas civis.
* **Valores Monetários:** Representados como decimais numéricos (com 2 casas decimais, ex: `150.50`) acompanhados pelo código da moeda ISO 4217 (`BRL`).

### 1.2 Autenticação, Autorização & mTLS
* **Provedor de Identidade (IdP):** Azure Entra ID emitindo tokens OAuth 2.0 Bearer JWT assinados.
* **mTLS (Mutual TLS):** Exigido na borda do **Azure API Management (APIM)** para autenticação mútua no tráfego B2B com parceiros e PDVs.
* **Escopos OAuth Granulares:**
  * `write:lancamentos`: Permissão para registrar lançamentos de débito/crédito (`POST /v1/lancamentos`).
  * `read:lancamentos`: Permissão para consultar extrato de lançamentos recentes no Hot Tier (`GET /v1/lancamentos`).
  * `read:saldos`: Permissão para consultar saldo consolidado diário no Hot Tier (`GET /v1/saldos/consolidado`).
  * `read:historico`: Permissão para consultar dados históricos antigos no Cold Storage / Data Lake (`GET /v1/lancamentos/historico` e `GET /v1/saldos/historico`).

### 1.3 Cabeçalhos Padrão de Requisição (*Request Headers*)

| Cabeçalho | Tipo | Obrigatoriedade | Descrição |
| :--- | :--- | :--- | :--- |
| `Authorization` | String | **Obrigatório** | Token OAuth 2.0 Bearer JWT (ex: `Bearer <TOKEN_JWT>`). |
| `Content-Type` | String | **Obrigatório (POST)**| Deve ser `application/json`. |
| `Idempotency-Key` | String | **Obrigatório (POST)**| Chave única de transação (UUID v4 ou String alfanumérica). Evita duplicações. |
| `X-Correlation-Id` | String | Opcional | Identificador de rastreabilidade distribuída. Gerado pelo APIM se omitido. |

### 1.4 Cabeçalhos Padrão de Resposta (*Response Headers*)

| Cabeçalho | Descrição |
| :--- | :--- |
| `X-Correlation-Id` | Retorna o ID de correlação para rastreabilidade de ponta a ponta nos logs/traces. |
| `X-Cache-Status` | Indica o status da consulta (`HIT`, `MISS` ou `STALE`). Presente em endpoints de leitura. |
| `Strict-Transport-Security` | `max-age=31536000; includeSubDomains` (HSTS). |
| `X-Content-Type-Options` | `nosniff`. |

## 2. Endpoints do Contexto de Controle de Lançamentos (*Position Keeping / Write Side*)

Serviço: **`api-lancamentos`** (Executado no Azure Container Apps com persistência NoSQL no Azure Cosmos DB).

### 2.1 `POST /v1/lancamentos` — Registrar Lançamento Financeiro

Registra uma movimentação financeira individual de crédito ou débito no fluxo de caixa do comerciante com gravação imutável em menos de **10ms** e garantia de idempotência estrita.

* **Método:** `POST`
* **Escopo OAuth Necessário:** `write:lancamentos`
* **Camada de Persistência:** Azure Cosmos DB — Container `Lancamentos` (*Hot Tier*, `PartitionKey = comercianteId`, `id = chaveIdempotencia`, `TTL = 365 dias`).

#### **Payload de Requisição:**
```json
{
  "comercianteId": "merchant-789234",
  "tipoLancamento": "CREDITO",
  "valor": 150.50,
  "moeda": "BRL",
  "descricao": "Venda em cartão de débito - Loja 01"
}
```

#### **Respostas de Sucesso:**

* **`HTTP 201 Created`** (Transação nova registrada com sucesso):
  * **Headers:** `Location: /v1/lancamentos/9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d`, `X-Correlation-Id: c83f92a1-091f-4f2b-9831-29103821039d`
  ```json
  {
    "lancamentoId": "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d",
    "comercianteId": "merchant-789234",
    "chaveIdempotencia": "tx-2026-12-06-0019283",
    "tipoLancamento": "CREDITO",
    "valor": 150.50,
    "moeda": "BRL",
    "descricao": "Venda em cartão de débito - Loja 01",
    "dataHoraLancamento": "2026-12-06T12:00:00Z"
  }
  ```

* **`HTTP 200 OK`** (Re-submissão Idempotente — `Idempotency-Key` já processada anteriormente):
  * Retorna o mesmo corpo da transação previamente registrada sem duplicar o lançamento nem re-publicar no Change Feed.

### 2.2 `GET /v1/lancamentos` — Consultar Extrato Operacional de Lançamentos

Retorna o histórico paginado das movimentações do comerciante referentes ao período recente mantido no Hot Tier (últimos **365 dias** / janela do TTL).

* **Método:** `GET`
* **Escopo OAuth Necessário:** `read:lancamentos`
* **Camada de Persistência:** Azure Cosmos DB — Container `Lancamentos` (*Hot Tier*).
* **Parâmetros de Query (*Query Params*):**
  * `comercianteId` (String, **Obrigatório**): ID do comerciante.
  * `dataInicio` (Date `YYYY-MM-DD`, **Obrigatório**): Data inicial da consulta.
  * `dataFim` (Date `YYYY-MM-DD`, **Obrigatório**): Data final da consulta (janela máxima de 30 dias por chamada).
  * `pagina` (Integer, Opcional, Default: `1`): Número da página.
  * `tamanhoPagina` (Integer, Opcional, Default: `20`, Máx: `100`): Itens por página.

#### **Resposta de Sucesso:** `HTTP 200 OK`
```json
{
  "pagina": 1,
  "tamanhoPagina": 20,
  "totalPaginas": 3,
  "totalRegistros": 52,
  "itens": [
    {
      "lancamentoId": "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d",
      "comercianteId": "merchant-789234",
      "tipoLancamento": "CREDITO",
      "valor": 150.50,
      "moeda": "BRL",
      "descricao": "Venda em cartão de débito - Loja 01",
      "dataHoraLancamento": "2026-12-06T12:00:00Z"
    },
    {
      "lancamentoId": "1a2b3c4d-5e6f-7a8b-9c0d-1e2f3a4b5c6d",
      "comercianteId": "merchant-789234",
      "tipoLancamento": "DEBITO",
      "valor": 45.00,
      "moeda": "BRL",
      "descricao": "Pagamento fornecedor embalagens",
      "dataHoraLancamento": "2026-12-06T10:15:30Z"
    }
  ]
}
```

## 3. Endpoints do Contexto de Consolidado Diário (*Financial Accounting / Read Side*)

Serviço: **`api-lancamentos`** (Executado no Azure Container Apps com leitura otimizada no Azure Cosmos DB e Azure Synapse Analytics).

### 3.1 `GET /v1/saldos/consolidado` — Consultar Saldo Diário Consolidado (Operacional)

Retorna o relatório consolidado de saldo do comerciante referente a uma data civil específica, projetado para suportar picos de **50 req/s** com latência inferior a **10ms** (via Point Reads diretos de 1 RU no Cosmos DB, sem necessidade de Redis).

* **Método:** `GET`
* **Escopo OAuth Necessário:** `read:saldos`
* **Camada de Persistência:** Azure Cosmos DB — Container `SaldosDiarios` (*Hot Tier*, retenção até **730 dias / 2 anos**).
* **Parâmetros de Query (*Query Params*):**
  * `comercianteId` (String, **Obrigatório**): ID do comerciante.
  * `data` (Date `YYYY-MM-DD`, **Obrigatório**): Data civil de referência da apuração.

#### **Resposta de Sucesso:** `HTTP 200 OK`
* **Headers:** `X-Cache-Status: HIT`, `X-Correlation-Id: a92f10b2-381c-4e89-a291-019283019283`
```json
{
  "comercianteId": "merchant-789234",
  "dataConsolidacao": "2026-12-06",
  "totalCreditos": 1250.00,
  "totalDebitos": 450.20,
  "saldoFinal": 799.80,
  "moeda": "BRL",
  "ultimaAtualizacao": "2026-12-06T12:00:00Z"
}
```

## 4. Endpoints de Consulta Histórica de Longo Prazo (*Historical Archiving / Cold Storage*)

Serviço: **`api-lancamentos`** (Roteado via Azure Synapse Serverless SQL Pool sobre arquivos Apache Parquet no Azure Data Lake Storage Gen2).

### 4.1 `GET /v1/lancamentos/historico` — Consultar Extrato Histórico Antigo (> 1 Ano)

Consulta o diário de lançamentos financeiros arquivados no Cold Storage para períodos superiores à retenção de 365 dias do Cosmos DB (atendendo `UC07`).

* **Método:** `GET`
* **Escopo OAuth Necessário:** `read:historico`
* **Camada de Persistência:** Azure Data Lake Storage Gen2 (ADLS) em formato **Apache Parquet**, consultado via **Azure Synapse Serverless SQL** (`OPENROWSET`).
* **Parâmetros de Query (*Query Params*):**
  * `comercianteId` (String, **Obrigatório**): ID do comerciante.
  * `dataInicio` (Date `YYYY-MM-DD`, **Obrigatório**): Data inicial (período em Cold Storage, ex: `2023-01-01`).
  * `dataFim` (Date `YYYY-MM-DD`, **Obrigatório**): Data final.
  * `pagina` (Integer, Opcional, Default: `1`): Página solicitada.
  * `tamanhoPagina` (Integer, Opcional, Default: `50`): Registros por página.

#### **Resposta de Sucesso:** `HTTP 200 OK`
* **Headers:** `X-Storage-Tier: COLD_PARQUET`
```json
{
  "pagina": 1,
  "tamanhoPagina": 50,
  "totalPaginas": 1,
  "totalRegistros": 12,
  "origemDados": "AZURE_DATA_LAKE_PARQUET",
  "itens": [
    {
      "lancamentoId": "f81d4fae-7dec-11d0-a765-00a0c91e6bf6",
      "comercianteId": "merchant-789234",
      "tipoLancamento": "CREDITO",
      "valor": 3200.00,
      "moeda": "BRL",
      "descricao": "Venda Fechamento Trimestral 2023",
      "dataHoraLancamento": "2023-06-15T16:30:00Z"
    }
  ]
}
```

### 4.2 `GET /v1/saldos/historico` — Consultar Saldos Consolidados Históricos (> 2 Anos)

Consulta a projeção de saldos consolidados diários de anos anteriores arquivados no Data Lake (períodos superiores ao TTL de 730 dias do Cosmos DB).

* **Método:** `GET`
* **Escopo OAuth Necessário:** `read:historico`
* **Camada de Persistência:** ADLS Gen2 em Parquet via Azure Synapse Serverless SQL.
* **Parâmetros de Query (*Query Params*):**
  * `comercianteId` (String, **Obrigatório**): ID do comerciante.
  * `ano` (Integer `YYYY`, **Obrigatório**): Ano civil da apuração histórica (ex: `2022`).

#### **Resposta de Sucesso:** `HTTP 200 OK`
```json
{
  "comercianteId": "merchant-789234",
  "ano": 2022,
  "origemDados": "AZURE_DATA_LAKE_PARQUET",
  "totalConsolidados": 365,
  "resumoAnual": {
    "totalCreditosAnual": 450000.00,
    "totalDebitosAnual": 120000.00,
    "saldoFinalAnual": 330000.00,
    "moeda": "BRL"
  }
}
```

## 5. Tratamento Padronizado de Erros (RFC 7807 Problem Details)

Em caso de erro em qualquer endpoint, a API responde no formato padronizado **RFC 7807 (`application/problem+json`)**.

### 5.1 Erro de Validação de Entrada (`HTTP 400 Bad Request`)
```json
{
  "type": "https://api.example.com/errors/bad-request",
  "title": "Dados de entrada inválidos",
  "status": 400,
  "detail": "A requisição contém um ou mais campos inválidos. Por favor, verifique a lista abaixo.",
  "instance": "/v1/lancamentos",
  "invalidParams": [
    {
      "name": "valor",
      "reason": "O valor do lançamento deve ser maior que zero (0.00)."
    },
    {
      "name": "tipoLancamento",
      "reason": "Deve ser 'CREDITO' ou 'DEBITO'."
    }
  ]
}
```

### 5.2 Falta de Chave de Idempotência (`HTTP 400 Bad Request`)
```json
{
  "type": "https://api.example.com/errors/missing-header",
  "title": "Cabeçalho obrigatório ausente",
  "status": 400,
  "detail": "O cabeçalho 'Idempotency-Key' é obrigatório para operações de criação.",
  "instance": "/v1/lancamentos"
}
```

### 5.3 Autenticação Inválida / Token Expirado (`HTTP 401 Unauthorized`)
```json
{
  "type": "https://api.example.com/errors/unauthorized",
  "title": "Não autorizado",
  "status": 401,
  "detail": "O token JWT fornecido está expirado ou é inválido.",
  "instance": "/v1/saldos/consolidado"
}
```

### 5.4 Permissão Insuficiente (`HTTP 403 Forbidden`)
```json
{
  "type": "https://api.example.com/errors/forbidden",
  "title": "Acesso negado",
  "status": 403,
  "detail": "O token não possui o escopo necessário 'write:lancamentos' ou 'read:historico'.",
  "instance": "/v1/lancamentos/historico"
}
```

### 5.5 Limite de Requisições Excedido (`HTTP 429 Too Many Requests`)
```json
{
  "type": "https://api.example.com/errors/rate-limit-exceeded",
  "title": "Taxa de requisições excedida",
  "status": 429,
  "detail": "Limite de requisições por segundo excedido para o comerciante no WAF/APIM. Tente novamente em alguns milissegundos.",
  "instance": "/v1/saldos/consolidado"
}
```

## 6. Resumo da Matriz de Endpoints (`api-lancamentos`)

| Endpoint | Método | Escopo OAuth | Camada de Dados | Sucesso | Propósito |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `/v1/lancamentos` | `POST` | `write:lancamentos` | Cosmos DB (`Lancamentos`, TTL 365d) | `201 Created` / `200 OK` | Registra novo débito/crédito imutável com idempotência (< 10ms). |
| `/v1/lancamentos` | `GET` | `read:lancamentos` | Cosmos DB (`Lancamentos`, TTL 365d) | `200 OK` | Lista extrato operacional recente (até 1 ano). |
| `/v1/saldos/consolidado` | `GET` | `read:saldos` | Cosmos DB (`SaldosDiarios`, TTL 730d) | `200 OK` | Consulta saldo consolidado diário (Point Read < 10ms, 50 req/s). |
| `/v1/lancamentos/historico` | `GET` | `read:historico` | ADLS Gen2 (Parquet) via Synapse SQL | `200 OK` | Consulta lançamentos antigos (> 365 dias em Cold Storage). |
| `/v1/saldos/historico` | `GET` | `read:historico` | ADLS Gen2 (Parquet) via Synapse SQL | `200 OK` | Consulta saldos consolidados históricos (> 2 anos em Cold Storage). |

## 7. Histórico de Alterações

| Data | Versão | Autor | Alteração | Ticket |
| ---- | ------ | ----- | --------- | ------ |
| 2026-12-08 | 1.0 | Equipe de Arquitetura de Soluções | revisão final | OPS-101 |