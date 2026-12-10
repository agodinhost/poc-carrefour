---
date: 2026-12-05
topic: Notes
tags:
  - 2026/December
  - Templates
---
> [!IMPORTANT]
> ## Objetivo deste documento
>
> O **OPERATIONS.md** é a referência operacional oficial da aplicação. Seu objetivo é fornecer todas as informações necessárias para implantação, configuração, monitoramento, sustentação, troubleshooting e recuperação do serviço ao longo de seu ciclo de vida.
>
> Este documento deve permitir que uma equipe que não participou do desenvolvimento da solução consiga:
> - Compreender o propósito e a criticidade da aplicação;
> - Provisionar novos ambientes;
> - Configurar a aplicação corretamente;
> - Executar processos de deploy e rollback;
> - Monitorar a saúde do sistema;
> - Consultar métricas, logs e traces;
> - Diagnosticar incidentes comuns;
> - Identificar dependências e impactos operacionais;
> - Acionar os responsáveis adequados quando necessário.
>
> ## Público-alvo
>
> Este documento destina-se principalmente a:
> - Equipes de Platform Engineering;
> - Equipes DevOps e Cloud Operations;
> - Equipes SRE (Site Reliability Engineering);
> - Equipes de Sustentação e Application Support;
> - Equipes de NOC (Network/Operations Center);
> - Arquitetos de Solução e Arquitetos de Plataforma;
> - Equipes de Segurança responsáveis pela operação do ambiente;
> - Desenvolvedores responsáveis pela manutenção da aplicação.
>
> ## Princípios
> - O documento deve conter informações suficientes para operar a aplicação sem depender de conhecimento tribal.
> - Informações operacionais devem estar atualizadas e alinhadas com o ambiente em produção.
> - Segredos, senhas, tokens ou credenciais nunca devem ser armazenados neste arquivo.
> - Toda alteração que impacte implantação, operação, monitoramento ou troubleshooting deve resultar na atualização deste documento.
>
> Fonte oficial de informações operacionais da aplicação.
> A ausência ou desatualização deste documento é considerada dívida operacional.

## 1. Visão Geral da Aplicação
**Objetivo:** Apresentar o contexto operacional da aplicação, incluindo sua finalidade, criticidade, responsáveis, usuários e impacto no negócio. Esta seção deve permitir que qualquer pessoa compreenda rapidamente o que é o sistema e qual a importância dele para a organização.

| Campo                        | Valor                                  |
| ---------------------------- | -------------------------------------- |
| Sistema                      | Sistema de Faturamento                 |
| Sigla                        | FAT                                    |
| Unidade de Negócio           | Financeiro                             |
| Squad Responsável            | Billing Platform                       |
| Criticidade                  | Alta                                   |
| Classificação                | Missão Crítica                         |
| SLA                          | 99,9%                                  |
| Horário de Operação          | 24x7                                   |
| Repositório                  | https://github.com/company/billing-api |
|                              |                                        |
| Finalidade                   | Emissão de NF-e                        |
| Usuários Principais          | Equipe Financeira                      |
| Impacto da Indisponibilidade | Faturamento interrompido               |
| Impacto Financeiro           | Alto                                   |

### Ambientes
| Ambiente | URL                         | Namespace   | Cloud |
| -------- | --------------------------- | ----------- | ----- |
| DEV      | https://dev.app.company.com | billing-dev | Azure |
| HML      | https://hml.app.company.com | billing-hml | Azure |
| PRD      | https://app.company.com     | billing-prd | Azure |

### Contatos
| Contato                   | Função         | Equipe              | Canal            |
| ------------------------- | -------------- | ------------------- | ---------------- |
| contato1@empresa.com      | Owner Técnico  | Billing Platform    | Teams            |
| sustentacao@empresa.com   | Sustentação    | Application Support | Teams            |
| cloudPlatform@empresa.com | Cloud Platform | Cloud Team          | \#cloud-platform |
| seguranca@empresa.com     | Segurança      | Security Operations | \#security       |
| onCall@empresa.com        | On-Call        | Billing OnCall      | PagerDuty        |

### Documentação Complementar
| Documento              | Local |
| ---------------------- | ----- |
| Arquitetura            | ...   |
| Runbook Operacional    | ...   |
| Disaster Recovery Plan | ...   |
| Wiki Técnica           | ...   |

## 2. SLO / SLI
**Objetivo:** Definir os indicadores que representam a saúde do serviço e os níveis mínimos aceitáveis de operação. Esta seção fornece critérios objetivos para classificação de incidentes e acompanhamento da confiabilidade da aplicação.

| Indicadores (SLI)       | Objetivo (SLO) | Criticidade | Automatizado? |
| ----------------------- | -------------- | ----------- | ------------- |
| Disponibilidade         | 99,9% mensal   | Alta        | Sim           |
| Latência P95            | <= 500 ms      | Alta        | Sim           |
| Latência P99            | <= 1 s         | Média       | Sim           |
| Taxa de Erro HTTP 5xx   | <= 1%          | Alta        | Sim           |
| Sucesso na Emissão NF-e | >= 99,5%       | Alta        | Não           |

### Error Budget
| Indicador            | Valor   |
| -------------------- | ------- |
| Disponibilidade alvo | 99,9%   |
| Error Budget mensal  | 43m 49s |

### Fonte dos Indicadores
| Métrica         | Fonte                |
| --------------- | -------------------- |
| Disponibilidade | Grafana              |
| Latência        | Prometheus           |
| Taxa de Erro    | Application Insights |

## 3. Health Checks
**Objetivo:** Informar os endpoints utilizados pela plataforma para validar a saúde da aplicação. Esses endpoints são fundamentais para balanceadores, Kubernetes e automações de monitoramento.

| Tipo      | Endpoint          | Obrigatório |
| --------- | ----------------- | ----------- |
| Health    | /api/health       | Sim         |
| Readiness | /api/health/ready | Sim         |
| Liveness  | /api/health/live  | Sim         |

### Saída Esperada
```json
{
  "status": "Healthy"
}
```

## 4. Observabilidade
**Objetivo:** Centralizar informações sobre métricas, dashboards, tracing e monitoramento. Esta seção deve permitir que uma equipe identifique rapidamente o estado atual do sistema.

### Ferramentas
| Tipo       | Ferramenta    |
| ---------- | ------------- |
| Logs       | Elastic       |
| Métricas   | Prometheus    |
| Traces     | Grafana Tempo |
| Dashboards | Grafana       |

### Dashboards
| Dashboard      | URL                                    |
| -------------- | -------------------------------------- |
| Aplicação      | https://grafana.company.com/d/app      |
| Infraestrutura | https://grafana.company.com/d/infra    |
| Negócio        | https://grafana.company.com/d/business |

### Métricas Técnicas
| Métrica        | Limite   |
| -------------- | -------- |
| CPU            | < 80%    |
| Memória        | < 85%    |
| Erros HTTP 5xx | < 1%     |
| Latência P95   | < 500 ms |

### Métricas de Negócio
| Métrica         | Valor Esperado |
| --------------- | -------------- |
| Notas Emitidas  | Monitorar      |
| Boletos Gerados | Monitorar      |
| Rejeições SEFAZ | < 2%           |

### Distributed Tracing
| Item       | Valor             |
| ---------- | ----------------- |
| Ferramenta | Grafana Tempo     |
| Propagação | W3C Trace Context |
| Header     | traceparent       |
| Correlação | correlationId     |

## 5. Logs
**Objetivo:** Documentar onde os logs são armazenados, quais campos são relevantes para investigação e quais consultas são mais utilizadas durante troubleshooting.

### Destino
| Tipo           | Ferramenta    |
| -------------- | ------------- |
| Logs Aplicação | Elastic       |
| Logs Infra     | Azure Monitor |
| Traces         | Grafana Tempo |

### Campos Obrigatórios
| Campo         | Descrição  |
| ------------- | ---------- |
| timestamp     | Data/Hora  |
| correlationId | Correlação |
| traceId       | Tracing    |
| customerId    | Cliente    |
| environment   | Ambiente   |
| serviceName   | Serviço    |

### Consultas úteis
#### Consulta por erro

#### Consulta por correlationId

## 6. Alertas
**Objetivo:** Definir os alertas operacionais do sistema, seus limiares e as ações esperadas para cada severidade. Deve orientar a tomada de decisão durante incidentes.

| Severidade | Evento                 | Ação                     |
| ---------- | ---------------------- | ------------------------ |
| P1         | Aplicação indisponível | Acionar On-Call          |
| P1         | Banco indisponível     | Escalar Plataforma       |
| P2         | CPU > 85%              | Verificar Escalabilidade |
| P2         | Memória > 90%          | Verificar Consumo        |
| P2         | RabbitMQ acumulando    | Validar Workers          |
| P3         | Latência > 2s          | Investigar               |

## 7. Troubleshooting
**Objetivo:** Fornecer procedimentos padronizados para diagnóstico dos problemas mais comuns. Esta seção deve reduzir o tempo de investigação e resposta durante incidentes.

### Aplicação não inicia
| Verificação   | Comando              |
| ------------- | -------------------- |
| Status do Pod | kubectl get pods     |
| Eventos       | kubectl describe pod |
| Logs          | kubectl logs         |
| Secrets       | kubectl get secrets  |

### Falha de Banco
| Verificação | Ação                 |
| ----------- | -------------------- |
| DNS         | Validar resolução    |
| Firewall    | Validar acesso       |
| Conexão     | Testar conectividade |
| Pool        | Verificar saturação  |

### Alto Volume de Erros HTTP 500
| Passo | Ação                        |
| ----- | --------------------------- |
| 1     | Abrir dashboard             |
| 2     | Verificar deploy recente    |
| 3     | Filtrar logs ERROR          |
| 4     | Identificar correlationId   |
| 5     | Localizar trace distribuído |

## 8. Dependências e Impactos
**Objetivo:** Relacionar todos os sistemas, serviços e componentes externos necessários para o funcionamento da aplicação. Esta seção auxilia na análise de impacto durante incidentes e mudanças.

### Dependências Internas
Sistemas, serviços ou APIs **internos** necessários para o funcionamento desta aplicação.

| Serviço          | Variável de<br>configuração | Criticidade |
| ---------------- | --------------------------- | ----------- |
| Identity API     | URL_IDENTITY_API            | Alta        |
| Notification API | URL_NOTIFICATION_API        | Média       |
| Customer API     | URL_CUSTOMER_API            | Alta        |

### Dependências Externas
Sistemas, serviços ou APIs **externos** necessários para o funcionamento desta aplicação.

| Serviço         | Variável de<br>configuração | Criticidade |
| --------------- | --------------------------- | ----------- |
| SEFAZ           | URL_SISTEMA_SEFAZ           | Alta        |
| Receita Federal | URL_SISTEMA_RECEITA         | Média       |
| Azure Key Vault | URL_AZURE_KEYVAULT          | Alta        |

### Sistemas Impactados
Quais sistemas, serviços ou APIs utilizam essa aplicação? Quais sistemas são impactados quando da indisponibilidade dessa aplicação?

| Sistema             | Criticidade |
| ------------------- | ----------- |
| Portal Financeiro   | Alta        |
| Mobile Financeiro   | Média       |
| Sistema de Cobrança | Alta        |

## 9. Arquitetura
**Objetivo:** Apresentar os componentes que compõem a solução e onde localizar os diagramas oficiais. Deve permitir que a equipe operacional entenda rapidamente quais tecnologias, bancos, filas e integrações estão envolvidas.

| Componente      | Tecnologia    |
| --------------- | ------------- |
| Frontend        | Angular 18    |
| Backend         | .NET 9        |
| Banco de Dados  | PostgreSQL 16 |
| Cache           | Redis         |
| Mensageria      | RabbitMQ      |
| Observabilidade | OpenTelemetry |
| Orquestração    | Kubernetes    |

| Artefato             | Local                                    |
| -------------------- | ---------------------------------------- |
| Diagrama Lógico      | /docs/architecture/logical.drawio        |
| Diagrama Físico      | /docs/architecture/infrastructure.drawio |
| Fluxo de Integrações | /docs/architecture/integrations.drawio   |

## 10. Segurança
**Objetivo:** Descrever os mecanismos de autenticação, autorização, gestão de certificados e requisitos de segurança relevantes para operação do sistema.

| Item                    | Valor      |
| ----------------------- | ---------- |
| Autenticação            | OAuth2     |
| Autorização             | RBAC       |
| Provedor de Identidade  | Entra ID   |
| Rotação de Certificados | Automática |

### Perfis
| Perfil     | Permissões      |
| ---------- | --------------- |
| Admin      | Total           |
| Financeiro | Operação        |
| Auditor    | Somente Leitura |

## 11. Deploy
**Objetivo:** Explicar como a aplicação é implantada, quais pipelines executam o processo e quais critérios são utilizados para rollback. Deve permitir que a equipe operacional compreenda todo o fluxo de entrega.

| Item                | Valor          |
| ------------------- | -------------- |
| Estratégia          | Rolling Update |
| Ferramenta          | GitHub Actions |
| Container Registry  | Azure ACR      |
| Pipeline            | deploy.yml     |
| Rollback Automático | Sim            |

### Fluxo
| Ordem | Etapa             |
| ----- | ----------------- |
| 1     | Build             |
| 2     | Testes            |
| 3     | SonarQube         |
| 4     | Security Scan     |
| 5     | Build Docker      |
| 6     | Push Registry     |
| 7     | Deploy Kubernetes |

## 12. Configuração
**Objetivo:** Documentar todas as configurações necessárias para a execução da aplicação. Nunca registrar valores de segredos, apenas seus significados, origem e forma de gerenciamento.

### Variáveis de Ambiente
| Variável               | Obrigatória | Descrição       |
| ---------------------- | ----------- | --------------- |
| ASPNETCORE_ENVIRONMENT | Sim         | Ambiente        |
| DB_HOST                | Sim         | Host PostgreSQL |
| DB_NAME                | Sim         | Nome Banco      |
| DB_USER                | Sim         | Usuário         |
| DB_PASSWORD            | Sim         | Segredo         |
| REDIS_CONNECTION       | Sim         | Cache           |
| KEYVAULT_URI           | Sim         | Key Vault       |

### Origem dos Segredos
| Tipo         | Local           |
| ------------ | --------------- |
| Senhas       | Azure Key Vault |
| Certificados | Azure Key Vault |
| Tokens       | Azure Key Vault |

## 13. Provisionamento
**Objetivo:** Definir os requisitos mínimos de infraestrutura necessários para a execução da aplicação. Deve servir como referência para criação de novos ambientes e para planejamento de capacidade.

### Aplicação (backend e frontend)
| Ambiente | CPU    | Memória | Réplicas |
| -------- | ------ | ------- | -------- |
| DEV      | 1 vCPU | 2 GB    | 1        |
| HML      | 2 vCPU | 4 GB    | 2        |
| PRD      | 4 vCPU | 16 GB   | 3        |

### Banco de Dados
| Ambiente | Tipo          | Tamanho |
| -------- | ------------- | ------- |
| DEV      | PostgreSQL    | Small   |
| HML      | PostgreSQL    | Medium  |
| PRD      | PostgreSQL HA | Large   |

### Storage
| Ambiente | Tipo          | Observação            |
| -------- | ------------- | --------------------- |
| DEV      | Azure Storage | Local                 |
| HML      | Azure Storage | Compartilhado         |
| PRD      | Azure Storage | Replicação Habilitada |

## 14. Capacidade
**Objetivo:** Registrar limites conhecidos da aplicação, resultados de testes de carga e parâmetros de escalabilidade. Estas informações auxiliam planejamento de crescimento e análise de desempenho.

| Item              | Valor                        |
| ----------------- | ---------------------------- |
| Throughput Máximo | 500 req/s                    |
| Testado em        | 2026-10-15                   |
| Ferramenta        | k6                           |
| Relatório         | /docs/performance/report.pdf |

## 15. FinOps
**Objetivo:** Definir os padrões de identificação financeira da aplicação, permitindo rastreabilidade de custos, governança de recursos, chargeback, showback e análises de otimização. Esta seção não deve registrar custos monetários, mas sim os metadados necessários para que os custos possam ser corretamente atribuídos e analisados.

> [!important] Atenção
> Todos os recursos provisionados para esta aplicação devem possuir as tags definidas nesta seção.

### Inventário Esperado de Recursos
Esta seção deve listar os principais recursos utilizados pela aplicação para auxiliar processos de FinOps, auditoria, governança e identificação de recursos órfãos.

| Nome Lógico     | Tipo      | Ambiente | Responsável      |
| --------------- | --------- | -------- | ---------------- |
| billing-api     | compute   | prd      | billing-platform |
| billing-db      | database  | prd      | billing-platform |
| billing-redis   | cache     | prd      | billing-platform |
| billing-rabbit  | messaging | prd      | billing-platform |
| billing-storage | storage   | prd      | billing-platform |

### Padrão Corporativo de Tags
| Tag                 | Descrição                                   | Exemplo                     | Obrigatória |
| ------------------- | ------------------------------------------- | --------------------------- | ----------- |
| cost-center         | Centro de custo proprietário                | CC-1234                     | Sim         |
| owner-team          | Equipe responsável pela aplicação           | billing-platform            | Sim         |
| system              | Identificador único da aplicação ou produto | billing-api                 | Sim         |
| environment         | Ambiente do recurso                         | dev, hml, prd               | Sim         |
| resource-type       | Categoria funcional do recurso              | compute, database, storage  | Sim         |
| business-unit       | Unidade de negócio responsável              | financeiro                  | Sim         |
| criticality         | Criticidade do sistema                      | low, medium, high, critical | Sim         |
| managed-by          | Equipe responsável pela infraestrutura      | platform-team               | Sim         |
| project             | Projeto relacionado                         | faturamento-2026            | Não         |
| product             | Produto de negócio                          | faturamento                 | Não         |
| repository          | Repositório principal                       | billing-api                 | Não         |
| sla-tier            | Categoria de SLA                            | tier-1                      | Não         |
| data-classification | Classificação dos dados                     | internal                    | Não         |

| resource-type | Descrição                           |
| ------------- | ----------------------------------- |
| compute       | Recursos de processamento           |
| database      | Bancos de dados relacionais e NoSQL |
| storage       | Armazenamento persistente           |
| cache         | Soluções de cache                   |
| messaging     | Filas e mensageria                  |
| network       | Componentes de rede                 |
| security      | Cofres, certificados e segredos     |
| observability | Ferramentas de monitoramento        |
| integration   | Gateways e integrações              |
| ai            | Serviços de IA e Machine Learning   |

### Conformidade
A aplicação é considerada aderente aos padrões FinOps quando:
- 100% dos recursos possuem a tag `cost-center`;
- Todos os recursos podem ser atribuídos a um centro de custo válido.
- Não existem recursos produtivos sem identificação de proprietário (`owner-team`);
- 100% dos recursos possuem a tag `system`;
- 100% dos recursos possuem a tag `environment`;
- 100% dos recursos possuem a tag `resource-type`;

## 16. Continuidade
**Objetivo:** Documentar informações relacionadas à recuperação de desastre e continuidade operacional. Deve fornecer os parâmetros necessários para restabelecimento do serviço em situações críticas.

| Item              | Valor        |
| ----------------- | ------------ |
| RTO               | 30 min       |
| RPO               | 15 min       |
| Região Primária   | Brazil South |
| Região Secundária | East US      |
| Disaster Recovery | Habilitado   |
### Referências de Recuperação de Desastre
| Documento              | Local |
| ---------------------- | ----- |
| Disaster Recovery Plan | ...   |
| Backup Strategy        | ...   |
| Runbook DR             | ...   |

## 17. Matriz de Acessos
**Objetivo:** Documentar os grupos e perfis necessários para acesso aos recursos utilizados pela aplicação. Esta seção reduz dependências de conhecimento informal e facilita auditorias e onboarding de equipes operacionais.

### Acessos Operacionais
| Recurso            | Permissão     | Grupo                 | Aprovação |
| ------------------ | ------------- | --------------------- | --------- |
| Kubernetes         | Leitura       | APP-BILLING-K8S-READ  |           |
| Kubernetes         | Administração | APP-BILLING-K8S-ADMIN |           |
| Grafana            | Leitura       | APP-BILLING-GRAFANA   |           |
| Elastic            | Consulta      | APP-BILLING-LOGS      |           |
| Azure Subscription | Contributor   | APP-BILLING-CLOUD     |           |
| Banco Produção     | Read Only     | APP-BILLING-DBA       |           |

### Acessos de Deploy
| Recurso            | Grupo              |
| ------------------ | ------------------ |
| Azure DevOps       | APP-BILLING-DEVOPS |
| GitHub             | APP-BILLING-GITHUB |
| Container Registry | APP-BILLING-ACR    |

### Aprovação
| Tipo de Acesso | Aprovador                |
| -------------- | ------------------------ |
| Produção       | Product Owner + Platform |
| Banco          | DBA Team                 |
| Kubernetes     | Platform Team            |

## 18. Histórico de Alterações
**Objetivo:** Registrar mudanças relevantes na documentação para permitir auditoria, rastreabilidade e controle da evolução operacional da aplicação.

| Data       | Versão | Autor        | Alteração       | Ticket  |
| ---------- | ------ | ------------ | --------------- | ------- |
| 2026-05-10 | 1.2    | Pedro Santos | Runbook         | OPS-103 |
| 2026-02-20 | 1.1    | Maria Souza  | Observabilidade | OPS-102 |
| 2026-01-10 | 1.0    | João Silva   | Criação         | OPS-101 |
