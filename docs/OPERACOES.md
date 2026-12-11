> [!IMPORTANT]
> ## Objetivo deste documento
>
> O **template-OPERACOES.md** é a referência operacional oficial da API de Lançamentos da **POC do Banco Carrefour**. Seu objetivo é fornecer todas as informações necessárias para implantação, configuração, monitoramento, sustentação, troubleshooting e recuperação do serviço ao longo de seu ciclo de vida.
>
> Este documento permite que uma equipe de suporte/SRE/NOC que não participou do desenvolvimento da solução consiga:
> - Compreender o propósito, a arquitetura e a criticidade da aplicação;
> - Provisionar novos ambientes (Azure Cloud Native & Docker Compose Local);
> - Configurar a aplicação corretamente via variáveis de ambiente e Key Vault;
> - Executar processos de deploy (GitHub Actions + k6 Quality Gate) e Canary Rollback;
> - Monitorar a saúde do sistema através de dashboards no Azure Monitor / Application Insights;
> - Consultar métricas, logs KQL e tracing distribuído via OpenTelemetry (`X-Correlation-Id`);
> - Diagnosticar incidentes comuns (Cosmos DB RUs, Service Bus DLQ, KEDA Autoscaling);
> - Identificar dependências (Entra ID, Cosmos DB, Service Bus, ADLS Gen2, Synapse SQL) e impactos operacionais;
> - Acionar os responsáveis adequados e executar rotinas de reconciliação contábil (UC05).
>
> ## Público-alvo
>
> Este documento destina-se a:
> - Equipes de Platform Engineering & Cloud Infrastructure;
> - Equipes DevOps e Cloud Operations (Azure);
> - Equipes SRE (Site Reliability Engineering);
> - Equipes de Sustentação, Application Support e NOC 24x7;
> - Arquitetos de Solução, Dados e Segurança;
> - Equipes de FinOps e Governança de TI;
> - Desenvolvedores e Tech Leads do projeto.
>
> ## Princípios
> - Credenciais, segredos e tokens não devem ser mantidos neste arquivo (gestão via Azure Key Vault + Managed Identity).
> - Toda alteração na topologia, limites de alerta ou procedimentos operacionais deve resultar na atualização deste runbook.

## 1. Visão Geral da Aplicação
**Objetivo:** Apresentar o contexto operacional da API de Lançamentos da **POC do Banco Carrefour**, incluindo sua finalidade, criticidade, responsáveis, usuários e impacto no negócio.

| Campo                        | Valor                                                                                                |
| ---------------------------- | ---------------------------------------------------------------------------------------------------- |
| **Sistema**                  | API de Lançamentos (POC Banco Carrefour)                                   |
| **Sigla**                    | **POC-CARREFOUR** (`api-lancamentos` / `worker-consolidacao`)                                        |
| **Unidade de Negócio**       | Banco Carrefour — Serviços Financeiros & Plataforma de Comerciantes (*Merchants*)                    |
| **Squad Responsável**        | Merchant Financial Platform Squad / Core Banking                                                     |
| **Criticidade**              | **Crítica (Tier-1)**                                                                                 |
| **Classificação**            | Missão Crítica (Ingestão de Lançamentos de Vendas e Débitos em PDVs)                                 |
| **SLA de Disponibilidade**   | **99,95%** na API de Lançamentos (Escrita) \| **99,90%** na Consulta de Saldo                       |
| **Horário de Operação**      | 24x7 (Ininterrupto)                                                                                  |
| **Repositório Oficial**      | Repositório Público GitHub (`poc-banco-carrefour`)                                                    |
| **Finalidade**               | Capturar lançamentos imutáveis de débito/crédito (< 10ms), apurar saldos consolidados diários em tempo real (50 req/s) e gerenciar retenção histórica (DLM) em Data Lake. |
| **Usuários Principais**      | Comerciantes, Sistemas de PDV, Automação Comercial, Sistemas de ERP Terceiros, Backoffice & Auditores.|
| **Impacto da Indisponibilidade** | Impedimento de registro de transações financeiras em PDVs ou indisponibilidade de consulta de saldos do caixa. |
| **Impacto Financeiro**       | **Alto**: Risco de desacordo comercial, atraso em fechamentos contábeis e multas regulatórias do Bacen. |

### Ambientes
| Ambiente | Endpoint Interno / Gateway                  | Namespace / Cluster              | Cloud / Infraestrutura |
| -------- | ------------------------------------------- | -------------------------------- | ---------------------- |
| **DEV**  | APIM Gateway Dev (`/v1`)                    | `aca-env-carrefour-dev`          | Azure Cloud (Brazil South) / Docker Compose Local |
| **HML**  | APIM Gateway Staging (`/v1`)                | `aca-env-carrefour-hml`          | Azure Cloud (Brazil South) |
| **PRD**  | APIM Gateway Production (`/v1`)             | `aca-env-carrefour-prd`          | Azure Cloud (Brazil South / Multi-Region East US) |

### Contatos de Emergência & On-Call
| Contato                   | Função                   | Equipe                       | Canal de Comunicação |
| ------------------------- | ------------------------ | ---------------------------- | -------------------- |
| `techlead-flx@carrefour.com` | Owner Técnico           | Merchant Financial Platform  | Canal `#flx-techlead` |
| `sustentacao-flx@carrefour.com` | Sustentação N2/N3     | Application Support          | Canal `#flx-support` / PagerDuty |
| `cloudplatform@carrefour.com` | Cloud Engineering      | Cloud Infrastructure         | Canal `#cloud-platform` |
| `secops@carrefour.com`    | SecOps / CyberSecurity   | Security Operations Center   | Canal `#secops-alerts` |
| `oncall-banking@carrefour.com` | Plantão N3 / On-Call  | Core Banking On-Call         | PagerDuty Tier-1     |

### Documentação Complementar
| Documento                         | Arquivo no Repositório / Localização                                |
| --------------------------------- | ------------------------------------------------------------------- |
| **Documento de Arquitetura (DAS)**| `/ARQUITETURA.md` (Template arc42 v3)   |
| **Especificação Contratos REST**  | `/contratos-api.md` (OpenAPI 3.0 / RFC 7807)                        |
| **Diagramas C4 Model**            | `/c4-diagrams.md` e arquivos PlantUML (`/c4-*.puml`)                 |
| **Script de Teste de Carga**      | `/script-teste-carga-k6.js` (Simulação k6 para 50 req/s)            |

## 2. SLO / SLI (Service Level Objectives & Indicators)
**Objetivo:** Definir os indicadores objetivos que representam a saúde operacional do serviço e os limites para acionamento de incidentes.

| Indicador (SLI)                     | Objetivo (SLO)     | Criticidade | Mapeamento no Sistema | Automatizado? |
| ----------------------------------- | ------------------ | ----------- | --------------------- | ------------- |
| **Disponibilidade da API de Escrita**| **>= 99,95%** /mês | Crítica     | `POST /v1/lancamentos` (Response != 5xx) | Sim (App Insights) |
| **Disponibilidade da API de Saldo** | **>= 99,90%** /mês | Alta        | `GET /v1/saldos/consolidado` | Sim (App Insights) |
| **Latência P95 (Escrita Imutável)** | **<= 10 ms**       | Crítica     | Gravação Point Write NoSQL | Sim (Prometheus/Log Analytics) |
| **Latência P95 (Consulta Saldo)**   | **<= 50 ms**       | Alta        | Point Read < 10ms em 50 req/s | Sim (k6 / App Insights) |
| **Latência P95 (Consulta Histórica)**| **<= 2.000 ms**   | Média       | Synapse SQL over ADLS Parquet | Sim (Log Analytics) |
| **Taxa de Erros HTTP 5xx**          | **<= 0,10%**       | Crítica     | Erros internos do servidor | Sim (Azure Monitor) |
| **Divergência Contábil (UC05)**     | **0,00%** (D+0)    | Crítica     | Reconciliação DLQ vs. Lançamentos | Sim (Batch Reconciliador) |

### Error Budget Mensal
| Indicador / SLO                    | Error Budget Mensal Permitido |
| ---------------------------------- | ----------------------------- |
| **Disponibilidade Escrita 99,95%** | **21 minutos e 54 segundos** / mês |
| **Disponibilidade Leitura 99,90%** | **43 minutos e 49 segundos** / mês |

### Fonte dos Indicadores
| Métrica                          | Ferramenta de Coleta                    |
| -------------------------------- | --------------------------------------- |
| Disponibilidade & Latência HTTP  | Azure Application Insights / APIM Metric |
| RUs e Latência NoSQL (Cosmos DB) | Azure Cosmos DB Metrics / Azure Monitor |
| Fila de Erros e DLQ (Service Bus)| Azure Service Bus Metrics (Active/DLQ Messages) |
| Performance k6 (Quality Gate)    | GitHub Actions Artifacts / Application Insights |

## 3. Health Checks
**Objetivo:** Informar os endpoints utilizados pela plataforma para validar a saúde das aplicações no Azure Container Apps (ACA) e Docker Compose.

| Serviço | Tipo | Endpoint | Frequência | Ação em Falha |
| ------- | ---- | -------- | ---------- | ------------- |
| `api-lancamentos` | **Liveness** | `/actuator/health/liveness` | 10s | Reinício do contêiner no ACA |
| `api-lancamentos` | **Readiness**| `/actuator/health/readiness` | 5s | Remoção do contêiner do APIM Load Balancer |
| `api-lancamentos` | **Health Total**| `/actuator/health` | 15s | Alerta de degradação |
| `worker-consolidacao` | **Liveness** | `/actuator/health/liveness` | 10s | Reinício do Worker Process |
| `worker-consolidacao` | **Readiness**| `/actuator/health/readiness` (Valida conexão Service Bus/Cosmos DB) | 5s | Parada de consumo na Subscription |

### Saída Esperada (JSON HTTP 200 OK)
```json
{
  "status": "UP",
  "components": {
    "cosmosDb": {
      "status": "UP",
      "details": {
        "database": "FluxoDeCaixaDB",
        "containers": ["Lancamentos", "SaldosDiarios"]
      }
    },
    "serviceBus": {
      "status": "UP",
      "details": {
        "topic": "lancamentos-realizados"
      }
    },
    "diskSpace": {
      "status": "UP"
    }
  }
}
```

## 4. Observabilidade
**Objetivo:** Centralizar informações sobre métricas, dashboards, tracing e monitoramento para rápida identificação do estado do sistema.

### Ferramentas Utilizadas
| Tipo | Ferramenta | Descrição |
| ---- | ---------- | --------- |
| **Logs Estruturados** | Azure Log Analytics | Repositório central de logs JSON consultável via KQL. |
| **APM & Métricas** | Azure Application Insights / Prometheus | Coleta de métricas de JVM, RUs Cosmos DB e requisições HTTP. |
| **Tracing Distribuído**| OpenTelemetry / Azure App Insights | Rastreamento E2E via W3C Trace Context e `X-Correlation-Id`. |
| **Dashboards Operacionais**| Azure Monitor Dashboards / Grafana | Telas unificadas para NOC, SRE e Gestão de Negócio. |

### Dashboards Oficiais
| Nome do Dashboard | Acesso Azure | Público |
| ----------------- | ------------ | ------- |
| **NOC - Overview Geral** | Azure Portal Dashboard (`NOC_FLX_Overview`) | Operações / NOC |
| **SRE - ACA & Cosmos DB** | Azure Portal Dashboard (`SRE_FLX_DeepDive`) | SRE / DevOps |
| **Negócio - Ingestão & DLQ**| Azure Portal Dashboard (`BIZ_FLX_Metrics`) | Product Owner / Audit |

### Métricas Técnicas Críticas (Limiares de Alerta)
| Métrica | Limiar Crítico | Ação Automática / Manual |
| ------- | -------------- | ------------------------ |
| **CPU (Container Apps)** | > 80% por 3 min | Scaling automático KEDA (+2 réplicas) |
| **Memória (Container Apps)** | > 85% por 3 min | Scaling automático KEDA / Alerta SRE |
| **Consumo RU/s (Cosmos DB)** | > 80% do teto Serverless | Alerta de ajuste de partição |
| **Mensagens Ativas (Service Bus)** | > 5.000 msgs por 5 min | Scaling KEDA no `worker-consolidacao` |
| **Mensagens em Fila DLQ** | > 0 mensagens | Alerta P2 imediato (Reconciliação UC05) |
| **Latência HTTP POST p(95)** | > 50 ms por 2 min | Alerta P2 no canal SecOps/SRE |

### Distributed Tracing & Correlação
| Item | Valor |
| ---- | ----- |
| **Padrão de Propagação** | W3C Trace Context (`traceparent`, `tracestate`) |
| **Cabeçalho de Correlação B2B** | `X-Correlation-Id` (UUID v4 gerado no APIM se omitido) |
| **Propagação Assíncrona** | Rastreabilidade mantida das mensagens AMQP no Azure Service Bus |

## 5. Logs e Consultas Úteis (KQL)
**Objetivo:** Documentar consultas prontas em **KQL (Kusto Query Language)** no Azure Log Analytics para investigações e troubleshooting rápido.

### Campos Obrigatórios nos Logs JSON
* `timestamp`: Timestamp ISO 8601 em UTC.
* `correlationId`: Identificador único da transação E2E.
* `comercianteId`: ID do comerciante afetado.
* `serviceName`: Nome da aplicação (`api-lancamentos` ou `worker-consolidacao`).
* `environment`: Ambiente (`dev`, `hml`, `prd`).
* `level`: Severidade (`INFO`, `WARN`, `ERROR`).
* `message`: Detalhamento da mensagem.

### Consultas KQL Úteis para Troubleshooting

#### 1. Buscar Erros HTTP 5xx na API de Lançamentos
```kusto
AppRequests
| where TimeGenerated > ago(1h)
| where ResultCode >= 500
| project TimeGenerated, OperationName, ResultCode, DurationMs, Properties.correlationId, Properties.comercianteId
| sort by TimeGenerated desc
```

#### 2. Rastrear Transação E2E por `X-Correlation-Id`
```kusto
AppTraces
| where TimeGenerated > ago(24h)
| where Properties.correlationId == "c83f92a1-091f-4f2b-9831-29103821039d"
| project TimeGenerated, AppRoleName, Message, SeverityLevel, Properties
| sort by TimeGenerated asc
```

#### 3. Identificar Re-submissões Idempotentes (`HTTP 200 OK` no POST)
```kusto
AppRequests
| where TimeGenerated > ago(6h)
| where OperationName == "POST /v1/lancamentos" and ResultCode == 200
| project TimeGenerated, DurationMs, Properties.chaveIdempotencia, Properties.comercianteId
```

#### 4. Monitorar Falhas de Processamento no Worker e Entradas na Fila DLQ
```kusto
AppTraces
| where TimeGenerated > ago(12h)
| where AppRoleName == "worker-consolidacao" and SeverityLevel == 3
| where Message contains "DLQ" or Message contains "MaxDeliveryCountExceeded"
| project TimeGenerated, Message, Properties.lancamentoId, Properties.comercianteId
```

## 6. Matriz de Alertas e Matriz de Incidentes
**Objetivo:** Orientar a tomada de decisão em tempo real durante incidentes operacionais.

| Severidade | Evento / Condição | Impacto | Ação Esperada | Responsável |
| ---------- | ----------------- | ------- | ------------- | ----------- |
| **P1 (Crítica)** | `api-lancamentos` indisponível (HTTP 5xx > 2%) | Falha no registro de vendas nos PDVs | Acionar On-Call PagerDuty + Reiniciar réplicas ACA | SRE / On-Call |
| **P1 (Crítica)** | Azure Cosmos DB inacessível ou falha mTLS | Falha total de persistência e leitura | Escalar para Microsoft Azure Support + Cloud Team | Cloud Engineering |
| **P2 (Alta)**    | Mensagens acumulando na fila DLQ do Service Bus | Divergência temporária nos saldos | Executar script de reconciliação UC05 / Validar Worker | Application Support |
| **P2 (Alta)**    | Latência POST /v1/lancamentos p(95) > 50ms | Lentidão na resposta ao comerciante | Verificar consumo de RUs NoSQL e réplicas KEDA | SRE Team |
| **P2 (Alta)**    | Consumo CPU/Memória > 85% por 5 min | Riscos de estouro de memória nos pods | Validar se KEDA atingiu `maxReplicaCount` (ajustar hpa) | DevOps / SRE |
| **P3 (Média)**   | Latência GET /v1/saldos/consolidado > 100ms | Consulta de saldo lenta no App | Checar se consulta não é Point Read (verificar partição) | Dev / SRE |
| **P3 (Média)**   | Falha no Synapse Serverless SQL em consulta fria | Consulta de histórico antigo (> 1/2 anos) lenta | Validar estrutura de partições Parquet no ADLS Gen2 | Data Engineer |

## 7. Runbook de Troubleshooting (Procedimentos de Diagnóstico)

### 7.1 Aplicação Não Inicia ou Entra em Falha de Inicialização

| Etapa | Verificação | Comando / Ferramenta | Ação Corretiva |
| ----- | ----------- | -------------------- | -------------- |
| 1 | Status das réplicas no ACA | `az containerapp replica list -n api-lancamentos -g rg-carrefour-prd` | Identificar motivo do estado `Failed` |
| 2 | Logs do contêiner | `az containerapp logs show -n api-lancamentos -g rg-carrefour-prd --tail 100` | Verificar erros de inicialização Spring Boot |
| 3 | Acesso ao Azure Key Vault | Log Analytics: buscar `SecretNotFound` ou `403 AccessDenied` | Validar se a **Managed Identity** do ACA possui permissão `Key Vault Secrets User` |
| 4 | Conexão com Cosmos DB | Testar conectividade na porta 443 do Private Endpoint | Verificar regras de Network Security Group (NSG) na VNet |

### 7.2 Falhas de Conexão com Banco NoSQL (Cosmos DB)

| Sintoma | Causa Provável | Procedimento de Resolução |
| ------- | -------------- | ------------------------- |
| `HTTP 429 Too Many Requests` | Excesso imprevisível de RUs no Cosmos DB | O SDK Java retenta com Backoff Exponencial. Se persistir em Serverless, checar chave de partição desbalanceada (`comercianteId` muito concentrado). |
| `CosmosException: ServiceUnavailable` | Indisponibilidade regional da Azure | Verificar status da região Brazil South na Azure. Se habilitado Failover Automático, a conexão migra para East US em < 3 min. |

### 7.3 Mensagens Paradas na Fila DLQ e Processo de Reconciliação (UC05)

```
[ Ingestão Service Bus DLQ ] ──► [ Executar /v1/reconciliacao/batch ] ──► [ Batimento com Cosmos DB Lançamentos ] ──► [ Re-processar SaldosDiarios ]
```

1. **Acessar a Subscription `worker-consolidacao`** no Azure Service Bus via Azure Portal ou Service Bus Explorer.
2. **Inspecionar a Fila de Erros (DLQ)** e exportar os payloads dos eventos com erro.
3. **Identificar o Motivo**:
   * *Erro de Deserialização JSON*: Ajustar schema e reprocessar.
   * *Falha de Conexão Temporária*: Executar a rota de reconciliação de mensagens retidas:
     `POST /v1/reconciliacao/reprocessar-dlq` (Re-envia mensagens da DLQ para o tópico principal).
4. **Executar Batimento Contábil (UC05)**: O job compara a soma dos documentos imutáveis no container `Lancamentos` com a projeção em `SaldosDiarios` e aplica ajustes compensatórios se necessário.

## 8. Dependências Internas, Externas e Impactos

### Dependências Internas (Azure Cloud Environment)
| Serviço Dependente | Variável de Configuração | Criticidade | Impacto em Falha |
| ------------------ | ------------------------ | ----------- | ---------------- |
| **Azure Entra ID (IdP)** | `AZURE_TENANT_ID`, `JWK_SET_URI` | Crítica | Bloqueio de autenticação de tokens JWT (HTTP 401). |
| **Azure Key Vault** | `KEYVAULT_URI` | Crítica | Aplicação não obtém certificados mTLS e falha ao iniciar. |
| **Azure Cosmos DB** | `COSMOS_ENDPOINT` | Crítica | Indisponibilidade total de escrita e leitura de saldos. |
| **Azure Service Bus** | `SERVICEBUS_NAMESPACE` | Alta | Falha na consolidação assíncrona (escrita continua operando). |
| **ADLS Gen2 & Synapse SQL** | `SYNAPSE_JDBC_URL` | Média | Indisponibilidade em relatórios históricos antigos (> 1/2 anos). |

### Dependências Externas
| Serviço Externo | Canal / Protocolo | Criticidade | Impacto em Falha |
| --------------- | ----------------- | ----------- | ---------------- |
| **ERPs Terceiros / PDVs** | REST API HTTPS / mTLS B2B | Alta | Comerciante não consegue enviar vendas via automação comercial. |
| **Receita Federal / Bacen** | Exportação Batch Parquet / Data Lake | Média | Atraso no envio de obrigações fiscais/regulatórias de longo prazo. |

## 9. Arquitetura e Componentes Oficiais

| Componente | Tecnologia | Papel Operacional |
| ---------- | ---------- | ----------------- |
| **API Gateway / WAF** | Azure API Management (APIM) L7 | Borda segura, Rate Limiting, mTLS B2B, validação RFC 7807 e WAF. |
| **API Unificada** | `api-lancamentos` (Java 17 / Spring Boot) | Microsserviço de API REST (Escrita, Saldos operacionais e Histórico). |
| **Worker Process** | `worker-consolidacao` (Java 17 / Worker) | Consolidação assíncrona de saldos via mensagens do Service Bus. |
| **CDC Processor** | Azure Function App (Trigger) | Listener reativo do Cosmos DB Change Feed (Zero perda). |
| **Hot Storage NoSQL**| Azure Cosmos DB (`Lancamentos` / `SaldosDiarios`) | Banco transacional NoSQL (`TTL = 365d / 730d`, Criptografia AES-256). |
| **Barramento de Eventos**| Azure Service Bus (Topic / Subscriptions) | Mensageria assíncrona AMQP com Fila DLQ. |
| **Cold Storage (DLM)**| Azure Data Lake Storage Gen2 (ADLS Gen2) | Repositório de arquivos compactados Apache Parquet (~$0,02/GB/mês). |
| **Motor de Consulta Fria**| Azure Synapse Serverless SQL Pool | Consultas T-SQL `OPENROWSET` sob demanda no Data Lake. |
| **Cofre de Segredos** | Azure Key Vault | Armazenamento de certificados mTLS e chaves AES-256 via Managed Identity. |

## 10. Segurança Operacional (Zero Trust)

| Item de Segurança | Mecanismo de Implantação |
| ----------------- | ------------------------ |
| **Autenticação B2B** | OAuth 2.0 Bearer JWT assinado via Azure Entra ID e certificado mTLS obrigatório no APIM. |
| **Autorização Granular**| Escopos JWT: `write:lancamentos`, `read:saldos`, `read:historico`. |
| **Criptografia em Trânsito**| TLS 1.3 na borda e TLS 1.2+ interno via Private Endpoints na VNet `10.0.0.0/16`. |
| **Criptografia em Repouso**| Criptografia TDE com algoritmo AES-256 no Cosmos DB e ADLS Gen2. |
| **Acesso a Segredos** | Managed Identities do Azure (Zero Hardcoding de senhas em variáveis de ambiente). |

## 11. Deploy e Pipeline de Entrega Contínua (CI/CD)

| Item | Especificação |
| ---- | ------------- |
| **Estratégia de Deploy** | Canary Release por `comercianteId` no APIM (Platô 2) e Rolling Update no ACA. |
| **Orquestrador CI/CD** | GitHub Actions (`.github/workflows/ci-cd.yml`). |
| **Quality Gate Automatizado**| Testes de carga em **k6** (`script-teste-carga-k6.js`) executados no PR validando **50 req/s** com latência < 50ms. |
| **Container Registry** | Azure Container Registry (ACR). |
| **Rollback Automático**| Ativado no ACA caso a taxa de erros HTTP 5xx seja > 1% durante a janela de deploy (5 min). |

## 12. Configurações e Variáveis de Ambiente

### Variáveis de Ambiente Obrigatórias (sem segredos)
| Variável | Obrigatoriedade | Descrição / Exemplo |
| -------- | --------------- | ------------------- |
| `SPRING_PROFILES_ACTIVE` | Sim | Perfil do Spring Boot (`dev`, `hml`, `prd`). |
| `COSMOS_ENDPOINT` | Sim | Endpoint do Azure Cosmos DB. |
| `COSMOS_DATABASE_NAME` | Sim | Nome da base de dados (`FluxoDeCaixaDB`). |
| `SERVICEBUS_NAMESPACE` | Sim | Namespace do Azure Service Bus. |
| `SERVICEBUS_TOPIC_NAME` | Sim | Tópico de eventos (`lancamentos-realizados`). |
| `KEYVAULT_URI` | Sim | Endpoint do Azure Key Vault. |
| `SYNAPSE_JDBC_URL` | Sim | Endpoint JDBC do Synapse Serverless SQL Pool. |

## 13. Provisionamento e Dimensionamento de Recursos

### Computação (Azure Container Apps - ACA)
| Ambiente | CPU Alocada | Memória | Réplicas Mínimas | Réplicas Máximas (KEDA Autoscaling) |
| -------- | ----------- | ------- | ---------------- | ----------------------------------- |
| **DEV**  | 0,5 vCPU    | 1,0 GB  | 1                | 2                                   |
| **HML**  | 1,0 vCPU    | 2,0 GB  | 2                | 5                                   |
| **PRD**  | 2,0 vCPU    | 4,0 GB  | 2                | 10 (Gatilho em 80% CPU ou 5k msgs)  |

### Banco NoSQL (Azure Cosmos DB Serverless)
| Container | Chave de Partição | TTL Nativo (DLM) | Custo Estimado |
| --------- | ------------------ | ---------------- | -------------- |
| `Lancamentos` | `/comercianteId` | **365 dias (1 ano)** | ~$0,25/milhão RUs + $0,25/GB |
| `SaldosDiarios`| `/comercianteId` | **730 dias (2 anos)**| ~$0,25/milhão RUs + $0,25/GB |

## 14. FinOps & Padrão de Etiquetagem (Tagging)

Todos os recursos provisionados na Azure devem conter obrigatoriamente as tags abaixo para governança de custos e chargeback:

| Tag Corporativa | Exemplo de Valor |
| --------------- | ---------------- |
| `cost-center`   | `CC-FIN-CARREFOUR-102` |
| `owner-team`    | `merchant-financial-platform` |
| `system`        | `poc-banco-carrefour` |
| `environment`   | `prd` |
| `resource-type` | `compute` / `database` / `messaging` / `storage` |
| `criticality`   | `critical` |

## 15. Continuidade de Negócio e Recuperação de Desastres (DR / BCP)

| Parâmetro DR | Meta de SLO | Mecanismo de Implantação |
| ------------ | ----------- | ------------------------ |
| **RTO (Recovery Time Objective)** | **< 15 minutos** | Redirecionamento automático de tráfego no APIM Traffic Manager. |
| **RPO (Recovery Point Objective)**| **0 segundos (Escrita)** \| **< 1 min (Consolidação)** | Gravação imutável multi-region no Cosmos DB + Synapse Link. |
| **Região Primária** | `Brazil South` | Região principal de processamento operando 24x7. |
| **Região Secundária** | `East US` | Região de réplica de emergência para Failover. |

## 16. Matriz de Acessos e Grupos do Entra ID

| Recurso Azure | Nível de Permissão | Grupo Entra ID | Aprovador |
| ------------- | ------------------ | -------------- | --------- |
| **ACA Clusters** | Container Apps Contributor | `APP-FLX-ACA-ADMIN` | Platform Lead |
| **Cosmos DB** | Cosmos DB Built-in Data Contributor | `APP-FLX-COSMOS-WRITE` | DBA Team |
| **Key Vault** | Key Vault Secrets User | `APP-FLX-KV-READ` | SecOps Team |
| **Log Analytics**| Log Analytics Reader | `APP-FLX-LOGS-READ` | Application Support |

## 17. Histórico de Alterações

| Data | Versão | Autor | Alteração | Ticket |
| ---- | ------ | ----- | --------- | ------ |
| 2026-12-08 | 1.0 | Equipe de Arquitetura de Soluções | Criação do Manual de Operações POC Banco Carrefour | OPS-101 |
