# Template arc42 v3: Documentação de Arquitetura de Software (Mapeamento TOGAF ADM por Fase)

> **Sobre este Template**: O **arc42** é um padrão aberto para documentação e comunicação de arquiteturas de software (criado pelos Dr. Gernot Starke e Dr. Peter Hruschka).  
> **Versão**: v3.0 (Docs-as-Code em Markdown, 12 Seções Completas, Mapeamento Individualizado para todas as 10 Fases do TOGAF ADM)  
> **Repositório**: `[Link do Git /docs/arc42]`

---

## 📋 Informações do Documento e Sistema

| Campo | Preenchimento |
| :--- | :--- |
| **Nome do Sistema** | `[Nome do Sistema / Solução]` |
| **Autor(es)** | `[Nome dos Arquitetos / Tech Leads]` |
| **Status da Documentação** | `[Em Elaboração / Aprovado / Em Revisão]` |
| **Data da Última Atualização** | `[DD/MM/AAAA]` |
| **Versão da Arquitetura** | `v3.0.0` |

---

## 1. Introdução e Objetivos (Introduction & Goals)
*(Mapeamento TOGAF ADM: **Fase A — Visão da Arquitetura** & **Gerenciamento de Requisitos**)*

Uma visão geral dos requisitos funcionais curtos, objetivos de negócio orientadores e os principais fatores que impulsionam a solução.

### 1.1 Visão Geral dos Requisitos (Requirements Overview)
`[Resuma brevemente as principais funcionalidades do sistema, o problema de negócio que ele resolve e os principais casos de uso.]`

* **Principais Funcionalidades**:
  * `[Funcionalidade 1]`: `[Descrição breve]`
  * `[Funcionalidade 2]`: `[Descrição breve]`

### 1.2 Metas de Qualidade (Quality Goals)
Descreva as 3 a 5 principais metas de qualidade do sistema (com base na ISO/IEC 25010), ordenadas por prioridade.

| Prioridade | Meta de Qualidade | Cenário / Requisito Mensurável |
| :---: | :--- | :--- |
| 1 | **Desempenho (Latência)** | *Ex: O tempo de resposta para busca de produtos deve ser < 200ms no percentil 95.* |
| 2 | **Disponibilidade** | *Ex: O sistema deve manter 99.9% de uptime mensal (máximo 43 min de parada/mês).* |
| 3 | **Modificabilidade** | *Ex: Adicionar um novo gateway de pagamento deve levar no máximo 2 Sprints.* |

### 1.3 Matriz de Stakeholders (Stakeholders)
Mapeie as pessoas ou papéis interessados na arquitetura e o que eles esperam da documentação.

| Papel / Stakeholder | Expectativas e Interesses Principais | O que busca nesta documentação? |
| :--- | :--- | :--- |
| **Desenvolvedores / Engenheiros** | Clareza nas interfaces, padrões de código e decisões técnicas. | Visão de Blocos (Seção 5) e Conceitos (Seção 8). |
| **Product Owner (PO)** | Garantia do cumprimento dos requisitos de negócio e prazos. | Visão Geral (Seção 1) e Riscos (Seção 11). |
| **Time de Operações / SRE** | Topologia de implantação, observabilidade e alta disponibilidade. | Visão de Implantação (Seção 7). |
| **Segurança / Compliance** | Proteção de dados sensíveis e conformidade regulatória. | Conceitos Transversais de Segurança (Seção 8). |

---

## 2. Restrições da Arquitetura (Architecture Constraints)
*(Mapeamento TOGAF ADM: **Fase Preliminar** & **Fase B — Arquitetura de Negócio**)*

Qualquer condição que limita a liberdade da equipe nas decisões de arquitetura ou no processo de desenvolvimento.

### 2.1 Restrições Técnicas
* **Linguagem / Ecossistema**: `[Ex: Obrigatoriedade de uso de Java 17+ ou Node.js 20+]`
* **Nuvem / Hospedagem**: `[Ex: Infraestrutura obrigatoriamente hospedada na AWS / Azure / GCP]`
* **Persistência**: `[Ex: Uso de banco relacional PostgreSQL gerenciado em nuvem]`

### 2.2 Restrições Organizacionais e Políticas
* **Equipe**: `[Ex: Time composto por 2 squads multidisciplinares rodando Scrum]`
* **Orçamento / Custos**: `[Ex: Teto orçamentário mensal de infraestrutura de R$ X]`
* **Prazos**: `[Ex: Data limite de lançamento da versão MVP em DD/MM/AAAA]`

### 2.3 Convenções e Padrões
* **Arquitetura de Documentação**: Padrão **arc42** mantido via **Docs-as-Code** em Markdown.
* **Notações de Diagramas**: **C4 Model** (Contexto/Contêineres/Componentes) e **UML 2.5**.
* **Modelagem de Processos**: Notação **BPMN 2.0**.

---

## 3. Escopo e Contexto do Sistema (System Scope & Context)
*(Mapeamento TOGAF ADM: **Fase A — Visão da Arquitetura**)*

Delimita as fronteiras do sistema em relação a todos os atores humanos e sistemas externos conectados.

### 3.1 Contexto de Negócio (Business Context)
Descreva as interações funcionais entre o sistema e o mundo externo, sem detalhes técnicos.

```plantuml
' Cole aqui o Diagrama de Contexto de Negócio (C4 Context Diagram ou UML Use Case)
@startuml
!include https://raw.githubusercontent.com/plantuml-stdlib/C4-PlantUML/master/C4_Context.puml
Person(user, "Usuário do Sistema", "Interage com a plataforma")
System(system, "Nome do Sistema", "Visão caixa-preta da solução")
System_Ext(external, "Sistema Externo", "Integração parceira")

Rel(user, system, "Utiliza")
Rel(system, external, "Troca informações com")
@enduml
```

### 3.2 Contexto Técnico (Technical Context)
Especifica as interfaces técnicas, canais de comunicação, protocolos e formatos de dados utilizados para a comunicação externa.

| Interface Externa | Protocolo / Transporte | Formato de Dados | Garantia de Segurança |
| :--- | :--- | :--- | :--- |
| **API de Pagamentos** | HTTPS (REST) | JSON | TLS 1.3 + OAuth2 Bearer Token |
| **Barramento de Eventos** | Kafka Protocol | Apache Avro | mTLS (Autenticação Mútua) |
| **Notificação Push** | HTTPS / WebSockets | JSON | API Key criptografada no Vault |

---

## 4. Estratégia da Solução (Solution Strategy)
*(Mapeamento TOGAF ADM: **Fase B — Arquitetura de Negócio** & **Fase E — Oportunidades e Soluções**)*

Resumo executivo das decisões fundamentais de arquitetura que sustentam todo o sistema.

* **Padrão Arquitetural**: `[Ex: Arquitetura em Microsserviços Orientada a Eventos (Event-Driven Architecture)]`
* **Decomposição do Domínio**: `[Ex: Decomposição orientada a Domain-Driven Design (DDD) em Bounded Contexts]`
* **Estratégia de Persistência**: `[Ex: Database-per-service utilizando PostgreSQL para escrita e Redis para cache]`
* **Estratégia Buy vs. Build**: `[Ex: Uso de SaaS gerenciado para Identidade (Auth0/Entra ID) e construção própria das regras centrais]`

---

## 5. Visão de Blocos de Construção (Building Block View)
*(Mapeamento TOGAF ADM: **Fase C — Arquitetura de SI / Aplicações**)*

Decomposição estática da estrutura do sistema em blocos funcionais (pacotes, módulos, contêineres, microsserviços, componentes).

### 5.1 Nível 1: Decomposição Geral (Sistema como Caixa-Branca)

```plantuml
' C4 Container Diagram (Nível 2 do C4 Model)
@startuml
!include https://raw.githubusercontent.com/plantuml-stdlib/C4-PlantUML/master/C4_Container.puml
Container(web_app, "Frontend Web", "React", "Interface SPA")
Container(api_gateway, "API Gateway", "Kong / APIM", "Roteamento e Autenticação")
Container(backend_service, "Core Service", "Java / Spring", "Regras de negócio")
ContainerDb(db, "Database", "PostgreSQL", "Persistência")

Rel(web_app, api_gateway, "HTTPS / JSON")
Rel(api_gateway, backend_service, "gRPC / HTTP")
Rel(backend_service, db, "SQL")
@enduml
```

#### Descrição dos Contêineres / Módulos do Nível 1
* **`Frontend Web`**: `[Responsabilidade do bloco]`
* **`API Gateway`**: `[Responsabilidade do bloco]`
* **`Core Service`**: `[Responsabilidade do bloco]`
* **`Database`**: `[Responsabilidade do bloco]`

### 5.2 Nível 2: Detalhes dos Subsistemas Críticos
*(Decomposição interna de cada caixa preta relevante do Nível 1 - C4 Nível 3 Componentes)*

`[Insira o Diagrama C4 Nível 3 (Componentes) do subsistema mais complexo do projeto.]`

### 5.3 Nível 3: Componentes de Código Granulares (Opcional)
`[Detalhe arquivos, classes ou pacotes críticos de baixo nível quando estritamente necessário.]`

---

## 6. Visão de Runtime (Runtime View)
*(Mapeamento TOGAF ADM: **Fase C — Arquitetura de SI / Dados e Aplicações**)*

Comportamento dinâmico do sistema durante a execução dos cenários de uso mais importantes.

### 6.1 Cenário 1: `[Nome do Cenário Crítico - Ex: Checkout de Compra]`

```plantuml
' Diagrama de Sequência UML para o Cenário 1
@startuml
autonumber
actor Cliente
participant "Frontend" as Front
participant "API Gateway" as GW
participant "Order Service" as Ord
participant "Payment Service" as Pag

Cliente -> Front: Clica em "Finalizar Compra"
Front -> GW: POST /v1/orders
GW -> Ord: CreateOrder(cmd)
Ord -> Pag: ProcessPayment(payCmd)
Pag --> Ord: PaymentConfirmed
Ord --> GW: 201 Created
GW --> Front: Order Success
@enduml
```

#### Passo a Passo da Execução:
1. O usuário submete a requisição através da interface gráfica.
2. O API Gateway autentica o token de sessão e roteia o payload para o serviço de pedidos.
3. O serviço de pedidos invoca o serviço de pagamentos de forma síncrona.
4. Após o retorno positivo do pagamento, a transação é confirmada e notificada ao cliente.

### 6.2 Cenário 2: `[Outro Cenário relevante, ex: Processamento Assíncrono via Kafka]`
`[Insira outro diagrama de sequência ou texto explicativo para fluxos alternativos ou assíncronos.]`

---

## 7. Visão de Implantação (Deployment View)
*(Mapeamento TOGAF ADM: **Fase D — Arquitetura de Tecnologia**)*

Mapeamento da estrutura de software (blocos da Seção 5) nos nós e elementos físicos/virtuais de infraestrutura.

### 7.1 Topologia de Infraestrutura (Deployment Environment)

```plantuml
' Diagrama de Implantação (C4 Deployment Diagram ou UML Deployment)
@startuml
!include https://raw.githubusercontent.com/plantuml-stdlib/C4-PlantUML/master/C4_Deployment.puml

Deployment_Node(cloud, "Cloud Region", "Brazil South") {
    Deployment_Node(k8s, "Cluster Kubernetes (AKS/EKS)", "Orquestrador") {
        Container(pod1, "Pod API Gateway", "Kong / APIM", "3 Réplicas")
        Container(pod2, "Pod Core Service", "Spring Boot", "5 Réplicas")
    }
    Deployment_Node(rds, "Managed Database", "RDS / Azure Postgres") {
        ContainerDb(db_node, "PostgreSQL Master/Replica", "Postgres 15")
    }
}

Rel(pod1, pod2, "Interno Cluster K8s")
Rel(pod2, db_node, "Conexão Segura Private Link")
@enduml
```

### 7.2 Mapeamento de Recursos e Requisitos Técnicos
| Nó de Implantação | Tecnologia / Plataforma | Especificação de Hardware / Nuvem | Estratégia de Escalabilidade |
| :--- | :--- | :--- | :--- |
| **Cluster K8s (EKS/AKS)** | Kubernetes Gerenciado | Nós `t3.xlarge` / `Standard_D4s_v5` | Horizontal Pod Autoscaler (HPA / KEDA). |
| **Banco de Dados** | Managed PostgreSQL | Multi-AZ Flexible Server | Leitura via Read Replicas; Escrita no Master. |
| **Cache em Memória** | Managed Redis Cluster | Enterprise Mode P1 | Réplicas em Zonas de Disponibilidade. |

---

## 8. Conceitos Transversais (Cross-cutting Concepts)
*(Mapeamento TOGAF ADM: **Fase E — Oportunidades e Soluções**)*

Decisões globais de arquitetura que se aplicam a múltiplos blocos e camadas do sistema.

### 8.1 Segurança, Autenticação e Autorização (Zero-Trust)
* **Autenticação**: Protocolo OAuth2 / OpenID Connect (OIDC) com emissão de tokens JWT assinados com chave RSA.
* **Autorização**: Controle de acesso baseado em papéis e atributos (RBAC / ABAC).
* **Proteção de Dados**: Criptografia em trânsito com TLS 1.3 / mTLS e em repouso com AES-256 (KMS / Vault).

### 8.2 Observabilidade (Logging, Metrics & Tracing)
* **Logging**: Logs estruturados em formato JSON enviados para OpenSearch / Azure Log Analytics.
* **Métricas**: Exposição de métricas no formato Prometheus e dashboards no Grafana.
* **Tracing Distribuído**: Rastreamento de chamadas de APIs ponta a ponta com OpenTelemetry e Jaeger.

### 8.3 Resiliência e Tratamento de Erros
* **Circuit Breaker & Retry**: Uso de Resilience4j / Envoy / Istio para isolamento de falhas externas.
* **Tratamento de Exceções**: Padronização de erros HTTP conforme a RFC 7807 (Problem Details).
* **Mensagens com Falha**: Estratégia de *Dead Letter Queue* (DLQ) no Kafka com mecanismo de re-tentativa.

### 8.4 Testes e Garantia de Qualidade de Código
* **Testes de Unidade e Integração**: Cobertura mínima desejada de 80% das regras de negócio.
* **Testes de Arquitetura**: Uso do ArchUnit para validar dependências entre camadas no CI/CD.

---

## 9. Decisões Arquiteturais (Architecture Decisions - ADRs)
*(Mapeamento TOGAF ADM: **Fase G — Governança da Implementação** & **Fase H — Gerenciamento de Mudanças**)*

Coleção de registros de decisões arquiteturais significativas tomadas durante a evolução do sistema.

> **Processo RFC ➔ ADR**: Decisões são propostas na **Fase H** abrindo um Pull Request criando um arquivo em `docs/arc42/09_decisoes_arquiteturais/adr-XXX.md` com status `Proposed`. Após aprovação no PR na **Fase G**, o status muda para `Accepted`.

### Tabela Resumo de ADRs
| ID | Título da Decisão | Status | Data | PR / Referência |
| :---: | :--- | :---: | :---: | :--- |
| **ADR-001** | `[Título da Decisão]` | `Accepted` | `DD/MM/AAAA` | `[Link PR #01]` |
| **ADR-002** | `[Título da Decisão]` | `Proposed` | `DD/MM/AAAA` | `[Link PR #02]` |

---

## 10. Requisitos de Qualidade (Quality Requirements)
*(Mapeamento TOGAF ADM: **Gerenciamento de Requisitos** & **Fase G — Governança**)*

Detalhamento sistemático das metas de qualidade (Seção 1.2) através de uma Árvore de Qualidade e cenários concretos.

### 10.1 Árvore de Qualidade (Quality Tree - ISO 25010)

```text
Atributos de Qualidade (ISO 25010)
├── Desempenho (Performance)
│   ├── Latência de Leitura ─────────> [Cenário 1: Busca em < 200ms no p95]
│   └── Vazão de Ingestão ───────────> [Cenário 2: Suportar 5.000 req/min]
├── Confiabilidade (Reliability)
│   ├── Disponibilidade ─────────────> [Cenário 3: Uptime 99.9% Multi-AZ]
│   └── Recuperação (MTTR) ──────────> [Cenário 4: Failover em < 3 minutos]
└── Segurança (Security)
    └── Confidencialidade ───────────> [Cenário 5: Criptografia AES-256 e LGPD]
```

### 10.2 Cenários de Qualidade Específicos

* **Cenário Q1 (Desempenho sob Pico)**:
  * **Estímulo**: Pico imprevisível de 10.000 acessos simultâneos.
  * **Fonte do Estímulo**: Clientes externos via aplicativo mobile/web.
  * **Ambiente**: Produção (Nuvem).
  * **Resposta do Sistema**: O Auto-scaling (HPA / KEDA) adiciona réplicas de pods em menos de 60 segundos.
  * **Medida de Resposta**: O tempo de resposta p95 permanece abaixo de 300ms e erro 5xx < 0.01%.

---

## 11. Riscos e Dívida Técnica (Risks & Technical Debt)
*(Mapeamento TOGAF ADM: **Fase F — Planejamento da Migração** & **Fase H — Gerenciamento de Mudanças**)*

Mapeamento de riscos arquiteturais conhecidos, débitos técnicos aceitos temporariamente e suas respectivas estratégias de mitigação.

| ID | Descrição do Risco / Débito Técnico | Impacto no Sistema / Negócio | Estratégia de Mitigação / Resolução | Prazo Limite |
| :---: | :--- | :--- | :--- | :---: |
| **RSK-01** | Dependência de API legada com SLA não garantido pelo fornecedor. | Risco de lentidão no cadastro caso a API externa sofra indisponibilidade. | Implantar padrão Circuit Breaker + Cache local de fallback. | `DD/MM/AAAA` |
| **DEB-01** | Uso de banco relacional único para dois microsserviços no MVP. | Risco de acoplamento de dados em médio/longo prazo. | Refatorar para o padrão *Database-per-service* na Sprint X. | `DD/MM/AAAA` |

---

## 12. Glossário (Glossary)
*(Mapeamento TOGAF ADM: **Fase Preliminar** & **Gerenciamento de Requisitos**)*

Definição dos termos técnicos, siglas e conceitos do domínio de negócio essenciais para a compreensão do sistema.

| Termo / Sigla | Definição e Contexto no Sistema |
| :--- | :--- |
| **arc42** | Template padrão para documentação de arquitetura de software em 12 seções. |
| **C4 Model** | Modelo visual de diagramação de arquitetura em 4 níveis de abstração (Contexto, Contêineres, Componentes, Implantação). |
| **ADR** | *Architecture Decision Record* — Registro formal e imutável de uma decisão arquitetural aceita. |
| **mTLS** | *Mutual TLS* — Autenticação mútua de certificados criptográficos entre dois serviços. |
| **SLO / SLA** | *Service Level Objective* (meta interna) / *Service Level Agreement* (compromisso contratual). |
