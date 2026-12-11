# 📖 Runbook TOGAF ADM Agile (v1-revisado)

## 🚀 1. Visão Geral da Abordagem Ágil

Este Runbook adapta o ciclo **TOGAF ADM** para equipes ágeis utilizando o padrão **Docs-as-Code**. Todas as **10 etapas formais do TOGAF ADM** (Fase Preliminar, Fases A a H e o Gerenciamento Contínuo de Requisitos) são apresentadas de forma **individualizada e transparente**, mapeadas diretamente para as **12 seções do template arc42** mantido em Markdown no repositório Git do projeto.

### 🧩 Padrões de Modelagem & Ferramental Adotados
* **arc42 (v8.2)**: Estrutura documental viva em 12 seções padronizadas.
* **C4 Model**: Visões arquiteturais em 4 níveis de abstração (Contexto, Contêineres, Componentes e Implantação).
* **BPMN 2.0**: Mapeamento de processos de negócio, fluxos de valor e *handoffs* operacionais (Fase B).
* **UML 2.5**: Diagramas técnicos granulares para visão dinâmica de runtime (Sequência) e modelos de domínio/ERD (Fase C).
* **ADRs / RFCs via Git PR**: Registro pragmático de decisões arquiteturais na Seção 9 do arc42 via Pull Requests.

## 🗺️ 2. Mapeamento Matricial TOGAF ADM ↔ Estrutura arc42 (10 Fases Separadas)

A tabela abaixo estabelece a correspondência 1:1 entre **cada fase individual do TOGAF ADM** e **as 12 seções do arc42**:

| Fase do TOGAF ADM | Objetivos Principais na Abordagem Ágil | Seção(ões) do arc42 Correspondente(s) | Artefato / Notação Recomendada |
| :--- | :--- | :--- | :--- |
| **1. Fase Preliminar** | Estabelecer governança de EA, ferramentas e convenções Docs-as-Code. | **Seção 2**: Restrições da Arquitetura<br>**Seção 12**: Glossário | Diretrizes Corporativas & Repositório Git |
| **2. Fase A: Visão da Arquitetura** | Alinhamento executivo, escopo do sistema e guardrails de qualidade. | **Seção 1**: Requisitos e Metas<br>**Seção 3**: Escopo e Contexto do Sistema | **C4 Model - Nível 1** (System Context Diagram) |
| **3. Fase B: Arquitetura de Negócio** | Mapear capacidades de negócio e processos operacionais Baseline vs. Target. | **Seção 4**: Estratégia da Solução<br>**Seção 2**: Restrições de Negócio | **BPMN 2.0** (Fluxos de Processos de Negócio) |
| **4. Fase C: Arquitetura de SI (App & Dados)** | Estruturar contêineres/microsserviços, contratos de APIs e modelo de domínio. | **Seção 5**: Visão de Blocos (Building Blocks)<br>**Seção 6**: Visão de Runtime | **C4 Model - Níveis 2 e 3** (Containers / Components)<br>**UML 2.5** (Sequência e Diagramas ERD) |
| **5. Fase D: Arquitetura de Tecnologia** | Mapear infraestrutura em nuvem, esteiras CI/CD e requisitos não-funcionais. | **Seção 7**: Visão de Implantação (Deployment View) | **C4 Deployment** / UML Deployment (Topologia Cloud) |
| **6. Fase E: Oportunidades e Soluções** | Consolidar gaps, definir pacotes de trabalho e estratégia Buy vs. Build. | **Seção 4**: Estratégia da Solução<br>**Seção 8**: Conceitos Transversais | Matriz Buy vs. Build & Definição de Work Packages |
| **7. Fase F: Planejamento da Migração** | Priorizar o backlog de *Enablers* de arquitetura e criar o roadmap em ondas. | **Seção 11**: Riscos e Dívida Técnica<br>**Seção 8**: Conceitos Transversais | Backlog de *Enablers* (Jira) & Roadmap em Ondas |
| **8. Fase G: Governança da Implementação** | Exercer supervisão ativa de arquitetura durante o desenvolvimento (Sprints). | **Seção 9**: Decisões Arquiteturais (ADRs)<br>**Seção 10**: Requisitos de Qualidade | **ADRs Aprovadas** & Testes de Arquitetura (ArchUnit) |
| **9. Fase H: Gerenciamento de Mudanças** | Avaliar a evolução da solução, novidades técnicas e re-abertura do ADM. | **Seção 9**: Decisões Arquiteturais (RFCs)<br>**Seção 11**: Riscos e Dívida Técnica | **RFCs via Pull Request** & Re-avaliação de Débitos |
| **10. Gerenciamento de Requisitos** | Processo contínuo de captura e rastreabilidade de requisitos funcionais e NFRs. | **Seção 1**: Requisitos e Metas<br>**Seção 10**: Requisitos de Qualidade | **Árvore de Qualidade (ISO 25010)** & Rastreabilidade |

## 🔄 3. Ciclo ADM Ágil Fase a Fase (Detalhamento Individual)

### 🏛️ 3.1 Fase Preliminar (Preliminary Phase) — Capacidade & Governança de EA
- **Objetivo Ágil**: Definir o *Tailoring* do framework, padrões de modelagem, ferramentas de Docs-as-Code e repositórios Git.
- **Entradas**: Diretrizes corporativas, políticas de TI e estratégia da empresa.
- **Saídas (no arc42)**:
  - **arc42 Seção 2 (Restrições da Arquitetura)**: Definição das convenções técnicas e organizacionais.
  - **arc42 Seção 12 (Glossário)**: Termos técnicos e definições padronizadas do ecossistema.

### 👁️ 3.2 Fase A: Visão da Arquitetura (Architecture Vision) — Escopo & Guardrails
- **Objetivo Ágil**: Alinhar o escopo da iniciativa com os sponsors, definir as metas de negócio e os limites do sistema.
- **Entradas**: Request for Architecture Work / Epic de Negócio.
- **Saídas (no arc42)**:
  - **arc42 Seção 1 (Requisitos e Metas)**: Tabela de expectativas dos Stakeholders e metas estratégicas.
  - **arc42 Seção 3 (Escopo e Contexto)**: Diagrama **C4 Nível 1 (System Context)** mapeando o sistema caixa-preta e atores externos.

### 💼 3.3 Fase B: Arquitetura de Negócio (Business Architecture) — Capacidades & Processos
- **Objetivo Ágil**: Decompor o domínio de negócio, mapear capacidades funcionais e desenhar os fluxos de processos futuros.
- **Entradas**: Visão da Arquitetura (Fase A) e Histórias de Usuário de Negócio.
- **Saídas (no arc42)**:
  - **arc42 Seção 4 (Estratégia da Solução)**: Decomposição do domínio orientada a *Domain-Driven Design (DDD)*.
  - **Modelos BPMN 2.0**: Diagramas de processos de negócio mapeando o fluxo funcional *Target* (ex: Onboarding, Pagamentos).

### 💻 3.4 Fase C: Arquitetura de Sistemas de Informação — Estrutura & Runtime
- **Objetivo Ágil**: Especificar os contêineres de software (APIs, bancos, microsserviços), contratos de integração e modelos de dados de domínio.
- **Entradas**: Arquitetura de Negócio (Fase B) e Requisitos de Sistemas.
- **Saídas (no arc42)**:
  - **arc42 Seção 5 (Visão de Blocos - Estrutura Estática)**: Diagramas **C4 Nível 2 (Containers)** e **C4 Nível 3 (Components)**.
  - **arc42 Seção 6 (Visão de Runtime - Comportamento Dinâmico)**: Diagramas de Sequência **UML 2.5** para cenários críticos e modelo ERD/Classes.

### 🛠️ 3.5 Fase D: Arquitetura de Tecnologia (Technology Architecture) — Infraestrutura & NFRs
- **Objetivo Ágil**: Projetar a topologia em nuvem, esteira CI/CD, observabilidade, resiliência e requisitos não-funcionais (NFRs).
- **Entradas**: Requisitos não-funcionais e Visão de Blocos (Fase C).
- **Saídas (no arc42)**:
  - **arc42 Seção 7 (Visão de Implantação - Deployment View)**: Topologia de infraestrutura utilizando **C4 Deployment Diagram** ou **UML Deployment**.

### 📦 3.6 Fase E: Oportunidades e Soluções (Opportunities & Solutions) — Pacotes & Transição
- **Objetivo Ágil**: Consolidar as análises de lacunas (Gaps), avaliar alternativas *Buy vs. Build* e definir os pacotes de trabalho (Work Packages) e arquiteturas de transição.
- **Entradas**: Análises de Gaps das Fases B, C e D.
- **Saídas (no arc42)**:
  - **arc42 Seção 4 (Estratégia da Solução)**: Justificativa de decisões estratégicas de produtos/fornecedores.
  - **arc42 Seção 8 (Conceitos Transversais)**: Definição de padrões reutilizáveis de integração e segurança.

### 🗓️ 3.7 Fase F: Planejamento da Migração (Migration Planning) — Roadmap & Priorização
- **Objetivo Ágil**: Fatiar os pacotes de trabalho em *Architecture Enablers*, sequenciando entregas em ondas no Backlog do produto (Jira/Azure).
- **Entradas**: Pacotes de trabalho (Fase E) e restrições orçamentárias/prazos.
- **Saídas (no arc42)**:
  - **arc42 Seção 11 (Riscos e Dívida Técnica)**: Mapeamento de débitos técnicos assumidos e plano de mitigação.
  - **Backlog de Enablers & Roadmap**: Cronograma de ondas de implantação alinhado com o PO.

### 🛡️ 3.8 Fase G: Governança da Implementação (Implementation Governance) — Conformance & ADRs
- **Objetivo Ágil**: Acompanhar o desenvolvimento das Sprints via *Pair Programming*, revisão de Pull Requests e verificação automatizada de conformidade.
- **Entradas**: Código fonte em desenvolvimento, testes e entregas dos times.
- **Saídas (no arc42)**:
  - **arc42 Seção 9 (Decisões Arquiteturais - ADRs)**: Registro de ADRs com status **`Accepted`**.
  - **arc42 Seção 10 (Requisitos de Qualidade)**: Relatórios de validação de qualidade e compliance arquitetural (ex: ArchUnit).

### 🔄 3.9 Fase H: Gerenciamento de Mudanças da Arquitetura — Evolução & RFCs
- **Objetivo Ágil**: Monitorar a solução em produção, avaliar novas tecnologias/regulamentações e gerenciar a abertura de novos ciclos ADM.
- **Entradas**: Métricas de observabilidade de produção, débitos técnicos e novas demandas estratégicas.
- **Saídas (no arc42)**:
  - **arc42 Seção 9 (Decisões Arquiteturais - RFCs)**: Proposta de novas decisões em status **`Proposed`** via Pull Request.
  - **arc42 Seção 11 (Riscos e Dívida Técnica)**: Re-avaliação do backlog de débitos técnicos.

### 🎯 3.10 Gerenciamento de Requisitos (Requirements Management) — Processo Contínuo
- **Objetivo Ágil**: Processo transversal permanente de captura, refinamento e rastreabilidade dos requisitos ao longo de todo o ciclo de vida.
- **Entradas**: Demandas dos stakeholders, feedback de usuários e regulamentações.
- **Saídas (no arc42)**:
  - **arc42 Seção 1 (Requisitos e Metas)**: Atualização das metas e restrições.
  - **arc42 Seção 10 (Requisitos de Qualidade)**: Detalhamento da **Árvore de Qualidade (ISO 25010)** e cenários de teste automatizáveis.

## 🛠️ 4. Fluxo Integrado: RFC via Pull Request de ADR (Seção 9 do arc42)

Para evitar burocracia excessiva, a **RFC (Request for Comments)** é o **estado de proposta (`Proposed`) no ciclo de vida de uma ADR (Architecture Decision Record)** mantido via Pull Request no Git.

### 🔄 Ciclo de Vida da Decisão (RFC ➔ ADR)

```text
[ 1. Proposta (RFC) ] ──> [ 2. Discussão no PR ] ──> [ 3. Decisão Final ] ──> [ 4. Merge na Main ]
   Cria ADR com status       Revisão por Pares &        Status alterado para     Decisão vira histórico
     `Proposed` em PR            Feedbacks                `Accepted` / `Rejected`      oficial no arc42
```

1. **Fase 1: Proposta (RFC - Fase H/G)**: O autor cria uma branch e adiciona um arquivo de ADR em `docs/arc42/09_decisoes_arquiteturais/adr-XXX-titulo.md` com status **`Proposed`** e abre um Pull Request (PR).
2. **Fase 2: Debate & Feedback (RFC)**: A discussão técnica ocorre nos comentários do PR.
3. **Fase 3: Deliberação**: O texto da ADR é atualizado e o status é alterado para **`Accepted`** (ou `Rejected`).
4. **Fase 4: Consolidação no arc42 (Fase G)**: O PR é mesclado na branch principal (`main`), alimentando a **Seção 9 do arc42**.

## 📂 5. Estrutura de Arquivos Recomendada (Docs-as-Code)

```text
meu-projeto/
├── .github/workflows/          # CI/CD para compilar documentação
├── docs/
│   ├── arc42/                  # Template arc42 em Markdown (12 Seções)
│   │   ├── 01_requisitos_e_metas.md
│   │   ├── 02_restricoes.md
│   │   ├── 03_contexto_e_escopo.md
│   │   ├── 04_estrategia_de_solucao.md
│   │   ├── 05_visao_de_blocos.md
│   │   ├── 06_visao_de_runtime.md
│   │   ├── 07_visao_de_implantacao.md
│   │   ├── 08_conceitos_transversais.md
│   │   ├── 09_decisoes_arquiteturais_adrs/
│   │   │   ├── adr-001-escolha-banco-dados.md
│   │   │   └── adr-002-uso-kafka-mensageria.md
│   │   ├── 10_qualidade.md
│   │   ├── 11_riscos_e_debito_tecnico.md
│   │   └── 12_glossario.md
│   └── diagrams/               # Diagramas como código (PlantUML / Structurizr / BPMN.io)
│       ├── c4_context.puml
│       ├── c4_containers.puml
│       ├── bpmn_onboarding.bpmn
│       └── uml_sequencia_pagamento.puml
└── src/                        # Código fonte da aplicação
```
