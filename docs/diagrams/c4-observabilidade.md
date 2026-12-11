# Diagrama C4 de Observabilidade & OpenTelemetry (Microsoft Azure Stack)

Este documento especifica a Arquitetura de Observabilidade e Tracing Distribuído da POC do Banco Carrefour (API de Lançamentos da POC), baseada no Microsoft Recommended Stack para Java / Spring Boot no Azure com OpenTelemetry (OTLP).

O diagrama contempla EXCLUSIVAMENTE a camada de aplicação (api-lancamentos), o gatilho reativo (change-feed-trigger), o worker de consolidação (worker-consolidacao) e os recursos nativos de observabilidade da Microsoft Azure.

## 1. Diagrama C4 de Observabilidade (PlantUML)

![c4](./c4-observabilidade-azure.svg)

## 2. Política de Retenção de Dados de Observabilidade

A política de retenção de dados para logs estruturados, traces distribuídos e métricas de aplicação no Log Analytics Workspace / Application Insights é definida por ambiente:

| Ambiente | Sigla | Período de Retenção | Configuração no Azure Log Analytics | Propósito Operacional |
| :--- | :--- | :--- | :--- | :--- |
| **Desenvolvimento** | des / dev | **1 semana** (7 dias) | retentionInDays: 7 | Validação imediata de deploys e testes locais. Baixo custo de armazenamento. |
| **Homologação / QA** | hml / qa | **1 mês** (30 dias) | retentionInDays: 30 | Suporte a ciclos de homologação, testes de carga k6 e validação de regressão. |
| **Produção** | prd | **3 meses** (90 dias) | retentionInDays: 90 | Análise de incidentes complexos, relatórios operacionais mensais e auditoria de segurança SRE. |

### Configuração e Automação de Retenção (Bicep / Terraform)

A retenção é configurada declarativamente na infraestrutura como código (IaC):

```bicep
resource logAnalyticsWorkspace 'Microsoft.OperationalInsights/workspaces@2022-10-01' = {
  name: 'log-${environmentName}'
  location: location
  properties: {
    sku: {
      name: 'PerGB2018'
    }
    retentionInDays: environmentName == 'prd' ? 90 : (environmentName == 'hml' ? 30 : 7)
  }
}
```

## 3. Detalhamento dos Componentes e Fluxo de Observabilidade

### 3.1 Tabela de Mapeamento dos Componentes de Observabilidade

| Componente Origem | Tecnologia / Agente | Função no Ecossistema de Observabilidade | Métrica / Artefato Gerado |
| :--- | :--- | :--- | :--- |
| **api-lancamentos** | **Application Insights Java Agent 3.x (OpenTelemetry)** | Auto-instrumentação síncrona de requisições HTTP REST, chamadas SDK do Cosmos DB, métricas JVM (Heap, GC, Threads) e logs Logback com MDC context. | Spans HTTP, Traces Cosmos DB (Point Write / Point Read), Métricas jvm_gc_memory_allocated. |
| **change-feed-trigger** | **OpenTelemetry Azure Functions Extension** | Captura o tempo de resposta do gatilho CDC do Cosmos DB e injeta os cabeçalhos W3C traceparent no cabeçalho AMQP da mensagem enviada ao Azure Service Bus. | Spans CDC, Latência de Ingestão Event-Driven. |
| **worker-consolidacao** | **Application Insights Java Agent 3.x (OpenTelemetry)** | Auto-instrumentação assíncrona da leitura da fila AMQP do Service Bus, cálculo de saldo consolidado em BigDecimal e gravação Upsert no container SaldosDiarios. | Spans AMQP, Latência de Consolidação, Finalização do Trace E2E. |
| **Azure Application Insights** | **Azure PaaS (APM & Tracing Engine)** | Agregador central APM. Fornece visualização dinâmica do Application Map, monitoramento de saúde Live Metrics (QuickPulse) e análise de causa raiz via Transaction Search. | Diagrama de topologia viva, Grafos de dependência, Latência P95/P99. |
| **Log Analytics Workspace** | **Azure PaaS (Data Lake KQL)** | Repositório central onde todos os logs estruturados JSON, métricas e traces são armazenados e consultados segundo a política de retenção por ambiente. | Tabelas AppRequests, AppDependencies, AppTraces, AppExceptions. |
| **Azure Monitor & Action Groups** | **Azure Alerting & Escalation Engine** | Avalia em tempo real as métricas coletadas e aciona alertas de severidade P1, P2 e P3 via PagerDuty ou Microsoft Teams. | Alertas de HTTP 5xx > 2%, Mensagens na DLQ > 0, CPU > 85%. |
| **Azure Workbooks & Managed Grafana** | **Azure Visualization Layer** | Painéis visuais para equipes SRE, NOC e Negócio monitorarem a saúde do sistema e a reconciliação contábil (UC05). | Dashboards NOC, SRE Deep-Dive, Relatório de DLQ. |
| **Azure Key Vault** | **Azure Security (Secrets Vault)** | Guarda com segurança a Connection String e Instrumentation Key do Application Insights. | Managed Identities (Zero Hardcoding de senhas). |

## 4. Fluxo do Tracing Distribuído End-to-End (W3C Trace Context)

A rastreabilidade fim a fim ao longo de toda a cadeia distribuída segue rigorosamente o padrão internacional W3C Trace Context:

```text
[ Cliente / APIM ]
       |  (Injeta: X-Correlation-Id: CORR-20261209-98765 + W3C traceparent)
       v
[ api-lancamentos (Spring Boot) ]  <--- (Criado TraceId: 4bf92f3577b34da6a3ce929d0e0e4736, SpanId: 00f067aa0ba902b7)
       |  (Point Write no Cosmos DB 'Lancamentos' com metadata de trace)
       v
[ Cosmos DB Change Feed (CDC) ]
       |  (Cosmos DB dispara o Change Feed mantendo o traceparent)
       v
[ change-feed-trigger (Azure Function) ]  <--- (Cria Child SpanId: 5a8e3211bc901a2d)
       |  (Publica mensagem AMQP com ApplicationProperties['traceparent'])
       v
[ Azure Service Bus (Topic) ]
       |  (Mensagem retida no tópico AMQP 1.0)
       v
[ worker-consolidacao (Worker Service) ]  <--- (Cria Child SpanId: 9f8e7d6c5b4a3f2e)
       |  (Conclui o Trace E2E e faz Upsert em 'SaldosDiarios')
       v
[ Log Analytics Workspace ]  <--- (Retenção: DES = 7d, HML = 30d, PRD = 90d)
```

## 5. Consultas Úteis KQL (Log Analytics)

### 5.1 Busca de Traces por X-Correlation-Id
```kql
AppTraces
| where Properties["X-Correlation-Id"] == "CORR-20261209-98765"
| project TimeGenerated, Message, SeverityLevel, OperationId, Properties
| order by TimeGenerated asc
```

### 5.2 Monitoramento de Erros por Ambiente
```kql
AppRequests
| where Success == false
| summarize ErrorCount = count() by ResultCode, OperationName, AppRoleName
| order by ErrorCount desc
```

## 6. Histórico de Alterações

| Data | Versão | Autor | Alteração | Ticket |
| ---- | ------ | ----- | --------- | ------ |
| 2026-12-08 | 1.0 | Equipe de Arquitetura de Soluções | revisão final | OPS-101 |