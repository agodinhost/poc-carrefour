# 🧰 Runbook TOGAF ADM Toolbox (v1-revisado)

> **Sobre este Documento**: Este Runbook é a **caixa de ferramentas unificada** do ecossistema de Arquitetura Corporativa Ágil. Ele detalha a aplicação prática de cada uma das 10 fases do **TOGAF ADM** e do template **arc42**, trazendo guias de facilitação, anti-padrões, KPIs e o catálogo mestre de ferramentas virtuais, plataformas online, métodos analíticos visuais, frameworks e práticas de engenharia associados por **IDs Únicos**.

## 📋 1. Visão Geral e Princípios da Caixa de Ferramentas

A governança de arquitetura moderna exige agilidade, pragmatismo e colaboração contínua. Em vez de depender de documentos estáticos em PDF ou planilhas isoladas, o **TOGAF ADM Toolbox** consolida um ecossistema vivo ancorado na cultura **Docs-as-Code**, na notação **C4 Model**, na modelagem **BPMN 2.0 / UML 2.5**, na orientação a domínio com **DDD** e na tomada de decisão transparente via **ADRs/RFCs no Git**.

### 🧩 As 4 Categorias de Insumos da Caixa de Ferramentas
1. **Ferramentas e Plataformas Online (`TL-XX`)**: Softwares, plataformas SaaS, orquestradores e ferramentas de pipeline.
2. **Métodos e Técnicas Analíticas & Visuais (`MT-XX`)**: Táticas de facilitação, análise de causa-raiz, priorização e solução de problemas.
3. **Notações e Frameworks Auxiliares (`FW-XX`)**: Padrões internacionais de modelagem, arquitetura e qualidade.
4. **Práticas e Convenções de Engenharia (`PR-XX`)**: Atitudes de engenharia, automações no CI/CD e padrões de migração.

## 🗺️ 2. Mapeamento Fase a Fase do TOGAF ADM

Abaixo, cada uma das **10 fases do TOGAF ADM** é detalhada com suas ferramentas e métodos referenciados diretamente por seus **IDs Únicos**, além do mapeamento com o **arc42**, erros a evitar e KPIs.

### 🏛️ 2.1 Fase Preliminar (Preliminary Phase) — Governança & Tailoring

- **Objetivo Ágil**: Definir convenções de arquitetura, repositórios Git e princípios guia antes do desenvolvimento.
- **Ferramentas & Métodos Aplicáveis**: `TL-01`, `TL-04`, `MT-09`, `FW-01`, `FW-02`, `PR-01`.
- **Cerimônias & Rituais**: Workshop de Setup de Governança e Kick-off de Princípios de Arquitetura.
- **Anti-Padrões a Evitar**:
  - ❌ *Governança de Torre de Marfim*: Processos burocráticos e manuais de 100 páginas que os desenvolvedores ignoram.
  - ✔️ *Como Evitar*: Adote `PR-01` (*Docs-as-Code*) e defina de 5 a 7 princípios claros com `FW-01`.
- **Métricas de Sucesso (KPIs)**: % de repositórios com a pasta `/docs/arc42` inicializada (`TL-01`); Tempo de onboarding de novos engenheiros.
- **Entradas & Saídas (arc42)**:
  - *Entradas*: Diretrizes estratégicas e arcabouço legal.
  - *Saídas*: Framework Tailorado e Repositório Git configurado ➔ **arc42 Seção 2** (Restrições) e **Seção 12** (Glossário).
- **Exemplo Prático**: O time realiza um workshop usando `MT-09` (PESTEL) para mapear exigências de LGPD e configura o repositório `TL-01` no GitHub com a estrutura do `FW-02` (arc42).

### 👁️ 2.2 Fase A: Visão da Arquitetura (Architecture Vision) — Escopo & Guardrails

- **Objetivo Ágil**: Alinhar o escopo da solução com os sponsors e definir o contexto de sistema e metas mensuráveis.
- **Ferramentas & Métodos Aplicáveis**: `TL-02`, `TL-04`, `MT-04`, `MT-05`, `MT-11`, `FW-03`.
- **Cerimônias & Rituais**: Session Discovery de Visão e Comitê de Alinhamento de Guardrails.
- **Anti-Padrões a Evitar**:
  - ❌ *Visão Vaga / Escopo Aberto*: Iniciar o desenvolvimento sem metas numéricas claras ou aprovação do Sponsor de Negócio.
  - ✔️ *Como Evitar*: Utilize `MT-04` (5W2H/4W) e condicione a aprovação à assinatura do *Statement of Architecture Work*.
- **Métricas de Sucesso (KPIs)**: Dias entre o pedido inicial e a aprovação do Statement; NPS de clareza dos sponsors.
- **Entradas & Saídas (arc42)**:
  - *Entradas*: Request for Architecture Work e Metas de Produto.
  - *Saídas*: Statement de Arquitetura e Diagrama de Contexto ➔ **arc42 Seção 1** (Requisitos/Metas) e **Seção 3** (Contexto C4 Nível 1).
- **Exemplo Prático**: No Miro (`TL-02`), o Arquiteto usa `MT-04` (5W2H) com o PO e desenha o diagrama `FW-03` (C4 Nível 1 - Contexto) em `TL-04` (PlantUML) para o projeto PayFlex.

### 💼 2.3 Fase B: Arquitetura de Negócio (Business Architecture) — Capacidades & Processos

- **Objetivo Ágil**: Mapear fluxos de processos de negócio, capacidades operacionais e lacunas entre o estado atual e futuro.
- **Ferramentas & Métodos Aplicáveis**: `TL-02`, `TL-05`, `MT-01`, `MT-06`, `MT-12`, `MT-13`, `FW-04`, `FW-07`.
- **Cerimônias & Rituais**: Oficina de Event Storming e Sessão de Mapeamento do Fluxo de Valor (VSM).
- **Anti-Padrões a Evitar**:
  - ❌ *Over-Modeling de Processos (BDUF)*: Tentar detalhar todas as exceções manuais legadas antes de codificar.
  - ✔️ *Como Evitar*: Limite a oficina de `MT-13` (Event Storming) a 4 horas com foco no *Happy Path* e use `MT-12` (VSM) para focar apenas nos gargalos.
- **Métricas de Sucesso (KPIs)**: Redução do Lead Time do processo (ex: de 24h para 3 min); % de etapas automatizadas.
- **Entradas & Saídas (arc42)**:
  - *Entradas*: Visão da Arquitetura (Fase A) e processos legados.
  - *Saídas*: Fluxos BPMN Target e Mapa de Capacidades ➔ **arc42 Seção 2** (Restrições) e **Seção 4** (Estratégia / Domínio DDD).
- **Exemplo Prático**: O Arquiteto facilita uma oficina de `MT-13` (Event Storming) no Miro (`TL-02`), descobre o evento *CNHCapturadaEvent*, usa `MT-12` (VSM) e exporta o fluxo Target para `TL-05` (BPMN 2.0).

### 💻 2.4 Fase C: Arquitetura de Sistemas de Informação — Aplicações & Dados

- **Objetivo Ágil**: Estruturar os microsserviços, contratos de integração, mensageria e modelos de dados do domínio.
- **Ferramentas & Métodos Aplicáveis**: `TL-01`, `TL-04`, `TL-06`, `FW-03`, `FW-05`, `FW-07`.
- **Cerimônias & Rituais**: Sessão de Refinamento de Contratos de API e Workshop de Context Mapping (DDD).
- **Anti-Padrões a Evitar**:
  - ❌ *Monólito Distribuído & Banco Compartilhado*: Microsserviços altamente acoplados síncronamente ou gravando na mesma base relacional.
  - ✔️ *Como Evitar*: Utilize `FW-07` (DDD) para isolar Bounded Contexts e adote *Database per Service* mapeado no `FW-03` (C4 Containers).
- **Métricas de Sucesso (KPIs)**: Grau de desacoplamento das APIs; % de contratos OpenAPI (`TL-06`) reutilizados.
- **Entradas & Saídas (arc42)**:
  - *Entradas*: Arquitetura de Negócio (Fase B) e inventário de dados.
  - *Saídas*: Diagramas C4 Containers/Components, Sequência UML e OpenAPI ➔ **arc42 Seção 5** (Blocos) e **Seção 6** (Runtime).
- **Exemplo Prático**: O time usa `FW-07` (DDD) para separar os domínios, especifica as rotas em `TL-06` (OpenAPI) e gera os diagramas `FW-03` (C4 Nível 2 Containers) e `FW-05` (UML Sequência) em `TL-04` (PlantUML).

### 🛠️ 2.5 Fase D: Arquitetura de Tecnologia (Technology Architecture) — Infraestrutura & NFRs

- **Objetivo Ágil**: Projetar a topologia em nuvem, orquestração de contêineres, observabilidade e garantia de NFRs.
- **Ferramentas & Métodos Aplicáveis**: `TL-04`, `TL-07`, `TL-08`, `TL-09`, `MT-14`, `MT-15`, `FW-03`, `FW-06`.
- **Cerimônias & Rituais**: Reunião de Alinhamento de SLAs/SLOs e Sessão de Review de Spike Técnico.
- **Anti-Padrões a Evitar**:
  - ❌ *Cloud Washing & Gold Plating*: Migrar VMs sem re-arquitetar para PaaS/K8s ou superdimensionar clusters gerando desperdício financeiro.
  - ✔️ *Como Evitar*: Execute `MT-14` (*Architectural Spikes*) de carga e provisione 100% via `TL-07` (Terraform).
- **Métricas de Sucesso (KPIs)**: % de conformidade com SLOs (`TL-09`); Eficiência financeira FinOps (custo de infra por transação).
- **Entradas & Saídas (arc42)**:
  - *Entradas*: Requisitos não-funcionais (`FW-06`) e C4 Containers (Fase C).
  - *Saídas*: Topologia C4 Deployment Diagram e Scripts IaC Terraform ➔ **arc42 Seção 7** (Implantação).
- **Exemplo Prático**: O Arquiteto executa uma `MT-14` (Spike) de latência no Redis, define metas do `FW-06` (ISO 25010) e gera a topologia em `TL-04` (C4 Deployment Diagram no Azure) e scripts `TL-07` (Terraform).

---

### 📦 2.6 Fase E: Oportunidades e Soluções (Opportunities & Solutions) — Pacotes & Estratégia

- **Objetivo Ágil**: Avaliar opções de mercado (Buy vs. Build) e estruturar os pacotes de trabalho e arquiteturas de transição.
- **Ferramentas & Métodos Aplicáveis**: `TL-02`, `MT-16`, `FW-02`, `PR-05`.
- **Cerimônias & Rituais**: Sessão de Planejamento de Soluções e Painel de Avaliação de Fornecedores SaaS.
- **Anti-Padrões a Evitar**:
  - ❌ *Síndrome do Não-Inventado-Aqui (NIH)*: Tentar construir internamente componentes genéricos que já existem como SaaS maduros.
  - ✔️ *Como Evitar*: Aplique a matriz `MT-16` (Buy vs. Build) e projete a transição usando `PR-05` (*Strangler Fig Pattern*).
- **Métricas de Sucesso (KPIs)**: Redução do TCO de software; Tempo para colocar a primeira arquitetura de transição em produção.
- **Entradas & Saídas (arc42)**:
  - *Entradas*: Arquiteturas Target (Fases B a D) e Gap Analysis.
  - *Saídas*: Matriz Buy vs. Build e Definição de Work Packages ➔ **arc42 Seção 4** (Estratégia) e **Seção 8** (Conceitos Transversais).
- **Exemplo Prático**: Usando `MT-16`, o time decide contratar um SaaS de biometria e cria o pacote *WP-01* utilizando o padrão `PR-05` (*Strangler Fig*) para conviver com o banco legado.

---

### 🗓️ 2.7 Fase F: Planejamento da Migração (Migration Planning) — Backlog & Roadmap

- **Objetivo Ágil**: Sequenciar pacotes de trabalho em *Architecture Enablers*, gerenciando riscos e dependências no roadmap.
- **Ferramentas & Métodos Aplicáveis**: `TL-03`, `MT-03`, `MT-07`, `MT-08`, `MT-17`, `FW-02`.
- **Cerimônias & Rituais**: Sessão de Alinhamento do Roadmap de Arquitetura e Workshop do PI Planning.
- **Anti-Padrões a Evitar**:
  - ❌ *Arquitetura Desconectada do Backlog*: Criar roadmaps no PowerPoint que nunca viram Epics ou Stories no quadro dos times.
  - ✔️ *Como Evitar*: Cadastre todas as necessidades técnicas como *Architecture Enabler Epics* em `TL-03` (Jira/Azure DevOps) usando `MT-17` (WSJF).
- **Métricas de Sucesso (KPIs)**: % de Enablers entregues por onda no prazo; Aderência ao cronograma de transição.
- **Entradas & Saídas (arc42)**:
  - *Entradas*: Work Packages (Fase E) e capacidade dos times.
  - *Saídas*: Roadmap em Ondas e Backlog de Enablers no Jira ➔ **arc42 Seção 11** (Riscos e Dívida Técnica).
- **Exemplo Prático**: O Arquiteto usa `MT-17` (WSJF) com o PMO em `TL-03` (Jira) e define que o Enabler de Infraestrutura Cloud (Terraform) é a prioridade #1 antes das funcionalidades de negócio.

---

### 🛡️ 2.8 Fase G: Governança da Implementação (Implementation Governance) — Conformance & ADRs

- **Objetivo Ágil**: Exercer supervisão ativa de arquitetura durante o desenvolvimento das Sprints via pairing, PRs e automação de testes.
- **Ferramentas & Métodos Aplicáveis**: `TL-01`, `TL-10`, `PR-01`, `PR-02`, `PR-03`, `PR-04`, `FW-02`.
- **Cerimônias & Rituais**: Comitê de Governança de Arquitetura (ARB Review) e Sessões de Pair Programming.
- **Anti-Padrões a Evitar**:
  - ❌ *Gargalo do Comitê ARB*: Exigir aprovação manual do comitê para qualquer mudança menor de código, travando o CI/CD.
  - ✔️ *Como Evitar*: Automatize regras com `TL-10` / `PR-04` (ArchUnit no CI/CD) e descentralize decisões usando `PR-02` (RFC ➔ ADR via Git PR).
- **Métricas de Sucesso (KPIs)**: Lead Time de aprovação de ADRs (`PR-02`); % de builds aprovadas de primeira nos testes do `TL-10` (ArchUnit).
- **Entradas & Saídas (arc42)**:
  - *Entradas*: Backlog de Enablers e código fonte em desenvolvimento.
  - *Saídas*: ADRs Aprovadas (`Accepted`) e Relatórios de Compliance ➔ **arc42 Seção 9** (Decisões ADRs) e **Seção 10** (Qualidade).
- **Exemplo Prático**: No GitHub (`TL-01`), o desenvolvedor abre um PR com uma nova ADR (`PR-02`). O pipeline do CI/CD executa `TL-10` (ArchUnit) e valida que as camadas de domínio estão isoladas.

---

### 🔄 2.9 Fase H: Gerenciamento de Mudanças da Arquitetura (Change Management) — Evolução & RFCs

- **Objetivo Ágil**: Monitorar a solução em produção, avaliar tendências tecnológicas e gerenciar a evolução da arquitetura.
- **Ferramentas & Métodos Aplicáveis**: `TL-01`, `TL-09`, `TL-11`, `MT-02`, `MT-10`, `PR-02`, `FW-02`.
- **Cerimônias & Rituais**: Retrospectiva de Arquitetura e Sessão de Avaliação de RFCs.
- **Anti-Padrões a Evitar**:
  - ❌ *Software Rot / Decaimento Arquitetural*: Abandonar o sistema após o go-live permitindo o acúmulo descontrolado de gambiarras.
  - ✔️ *Como Evitar*: Mantenha o `TL-11` (Tech Radar) atualizado, investigue incidentes com `MT-02` (5 Whys) e gerencie propostas com `PR-02` (RFCs).
- **Métricas de Sucesso (KPIs)**: Taxa de resolução de débitos técnicos da Seção 11 do arc42; Tempo médio de atualização de bibliotecas/plataformas.
- **Entradas & Saídas (arc42)**:
  - *Entradas*: Métricas de produção (`TL-09`) e novas demandas de mercado.
  - *Saídas*: Propostas de RFC (`Proposed`) e atualização do Tech Radar ➔ **arc42 Seção 9** (ADRs/RFCs) e **Seção 11** (Débitos Técnicos).
- **Exemplo Prático**: Após analisar a métrica de latência no `TL-09` (Datadog), o Tech Lead usa `MT-02` (5 Whys) e abre um PR no Git (`TL-01`) propondo a `PR-02` (RFC-003) para migrar a comunicação interna para gRPC.

---

### 🎯 2.10 Gerenciamento de Requisitos (Requirements Management) — Processo Contínuo

- **Objetivo Ágil**: Processo transversal permanente de captura, refinamento e rastreabilidade dos NFRs e requisitos funcionais.
- **Ferramentas & Métodos Aplicáveis**: `TL-03`, `MT-18`, `FW-02`, `FW-06`.
- **Cerimônias & Rituais**: Sessão de Refinamento de Requisitos de Arquitetura (Backlog Grooming) e Workshop de Árvore de Qualidade.
- **Anti-Padrões a Evitar**:
  - ❌ *Negligência de Requisitos Não-Funcionais (NFRs)*: Focar 100% nas telas do aplicativo e esquecer metas de latência, criptografia e auditoria.
  - ✔️ *Como Evitar*: Estruture a Árvore de Qualidade usando `FW-06` (ISO 25010) na Seção 10 do arc42 e especifique cenários com `MT-18` (Volere).
- **Métricas de Sucesso (KPIs)**: % de NFRs cobertos por testes automatizados no CI/CD; Zero incidentes de violação de compliance (LGPD/BACEN).
- **Entradas & Saídas (arc42)**:
  - *Entradas*: Demandas de stakeholders e regulamentações.
  - *Saídas*: Árvore de Qualidade e Matriz de Rastreabilidade ➔ **arc42 Seção 1** (Requisitos/Metas) e **Seção 10** (Qualidade).
- **Exemplo Prático**: No refinamento em `TL-03` (Jira), o Arquiteto de Dados usa `FW-06` (ISO 25010) e `MT-18` (Volere) para detalhar o requisito de retenção imutável de logs por 5 anos na Seção 10 do `FW-02` (arc42).

---

## 👥 3. Guia Prático de Condução das Cerimônias Indispensáveis

Para transformar o catálogo em ação, abaixo estão as pautas detalhadas e estruturadas das **4 cerimônias vitais do ciclo de arquitetura**:

### 1. Session Discovery de Visão (Fase A)
* **Duração**: 2 a 3 Horas.
* **Ferramentas Utilizadas**: `TL-02` (Miro), `TL-04` (PlantUML), `MT-04` (5W2H), `FW-03` (C4 Context Nível 1).
* **Participantes**: Sponsor Executivo, PO, Solution Architect, Tech Lead e Especialistas de Negócio.
* **Pauta Passo a Passo**:
  1. *Problema de Negócio (15 min)*: O Sponsor apresenta o desafio e justificativa estratégica.
  2. *Matriz 5W2H (`MT-04`) (45 min)*: Construção colaborativa do Why, What, Who, Where, When, How, How Much.
  3. *Atributos de Qualidade (`FW-06`) (30 min)*: Seleção das 3 metas prioritárias (ex: latência, disponibilidade, segurança).
  4. *Rascunho C4 Context (`FW-03`) (45 min)*: Desenho ao vivo no Miro (`TL-02`) das fronteiras do sistema e integrações externas.
  5. *Aprovação (15 min)*: Acordo final e formalização do *Statement of Architecture Work*.
* **Entregável**: Rascunho aprovado do Statement e código do C4 Context Nível 1 para as **Seções 1 e 3 do arc42**.

### 2. Oficina de Event Storming (Fases B e C)
* **Duração**: 4 Horas (Meio período).
* **Ferramentas Utilizadas**: `TL-02` (Miro), `TL-05` (BPMN.io), `MT-12` (VSM), `MT-13` (Event Storming), `FW-07` (DDD).
* **Participantes**: Arquiteto de Negócio/Soluções, Domain Experts (Operações, Risco), Tech Leads e Desenvolvedores.
* **Pauta Passo a Passo**:
  1. *Eventos de Domínio no Passado (60 min)*: Mapear post-its laranjas com todos os eventos do sistema (ex: `ClienteCadastrado`).
  2. *Comandos e Atores (60 min)*: Mapear post-its azuis de ações que disparam cada evento.
  3. *Bounded Contexts & Agregados (`FW-07`) (60 min)*: Agrupar eventos/comandos em fronteiras de microsserviços.
  4. *Análise de Gargalos VSM (`MT-12`) (60 min)*: Destacar com post-its vermelhos os gargalos de tempo de espera manual.
* **Entregável**: Insumos de Bounded Contexts para a **Seção 4 do arc42** e diagramas BPMN 2.0 (`FW-04`).

### 3. Comitê de Governança de Arquitetura / ARB Review (Fase G)
* **Duração**: 1 Hora (Quinzenal).
* **Ferramentas Utilizadas**: `TL-01` (Git PRs), `TL-10` (ArchUnit / SonarQube), `PR-02` (RFC/ADR).
* **Participantes**: Enterprise Architect, Solution Architects, Tech Leads e SRE/Cloud Lead.
* **Pauta Passo a Passo**:
  1. *Review de ADRs em PR (`PR-02`) (30 min)*: Análise dos Pull Requests de ADRs no status `Proposed`.
  2. *Análise de Exceções & Débitos (15 min)*: Avaliação de pedidos de dispensa temporária de padrões.
  3. *Relatórios de Compliance (`TL-10`) (15 min)*: Verificação de métricas do ArchUnit e SonarQube.
* **Entregável**: Aprovação e merge de ADRs (`Accepted`) na **Seção 9 do arc42** no repositório Git (`TL-01`).

### 4. Retrospectiva de Arquitetura (Fase H)
* **Duração**: 1.5 Hora (Ao final de cada Release/Onda).
* **Ferramentas Utilizadas**: `TL-01` (Git), `TL-09` (Datadog/Azure Monitor), `TL-11` (Tech Radar), `MT-02` (5 Whys), `MT-10` (6 Chapéus).
* **Participantes**: Arquitetos, Tech Leads, POs e Representantes de SRE/Operações.
* **Pauta Passo a Passo**:
  1. *Análise de Métricas de Produção (`TL-09`) (20 min)*: Avaliação de SLOs, incidentes e custos FinOps.
  2. *Sucessos & Aprendizados (25 min)*: Identificação de padrões técnicos que funcionaram bem.
  3. *Análise de Débitos Técnicos (`MT-02`) (25 min)*: Investigação de causa-raiz de gambiarras aceitas.
  4. *Novas RFCs & Tech Radar (`TL-11`) (20 min)*: Abertura de novas propostas de RFCs para a próxima onda.
* **Entregável**: Atualização do Backlog de Débitos Técnicos na **Seção 11 do arc42** e atualização do Tech Radar (`TL-11`).

---

## 📊 4. Matrizes de Governança, Rastreabilidade e Catálogo Mestre

### 4.1 Matriz RACI Ágil de Cerimônias e Rituais

| Cerimônia / Ritual | Fase ADM | Facilitador (R) | Participantes Obrigatórios | Aprovador Final (A) | Entregável Produzido |
| :--- | :---: | :---: | :--- | :---: | :--- |
| **Setup de Governança** | Preliminar | Enterprise Architect | Solution Architects, Tech Leads, Gerentes | Diretor de TI / ARB | Framework Tailorado & Princípios |
| **Discovery de Visão** | Fase A | Solution Architect | Sponsor, Product Owner, Tech Lead | Sponsor Executivo | Statement of Architecture Work & C4 Context |
| **Event Storming** | Fase B / C | Business/Solution Arch | Domain Experts, PO, Devs, QA | Product Owner | Bounded Contexts (DDD) & Fluxo BPMN |
| **Refinamento de APIs** | Fase C | Tech Lead | Devs Frontend/Backend, Arquiteto | Solution Architect | Contratos OpenAPI & Diagramas UML Sequência |
| **Review de Spikes (PoCs)** | Fase D | Tech Lead / Developer | Arquiteto de Tecnologia, SRE, Devs | Solution Architect | Relatório de Spike & C4 Deployment Diagram |
| **Solution Planning** | Fase E | Solution Architect | Product Managers, Tech Leads, Enterprise Arch | ARB / PMO | Matriz Buy vs. Build & Work Packages |
| **Roadmap Alignment** | Fase F | Solution Architect / PMO | PMO, POs, Tech Leads | PMO / Sponsor | Backlog de Enablers (Jira) & Roadmap |
| **Comitê ARB (Review)** | Fase G | Enterprise Architect | Arquitetos de Soluções, Tech Leads, SRE | ARB / Enterprise Arch | ADRs Aprovadas (`Accepted`) no Git |
| **Retrospectiva de Arch** | Fase H | Solution Architect | Tech Leads, Devs, SRE, PO | Solution Architect | RFCs (`Proposed`) & Atualização do arc42 Seção 11 |
| **Backlog Grooming** | Requisitos | Product Owner | Arquiteto, Tech Lead, Devs, Security | Product Owner | Matriz de Rastreabilidade de NFRs Atualizada |

---

### 4.2 Matriz Consolidada de Cruzamento: IDs por Fase e Seções do arc42

| Fase do TOGAF ADM | Ferramentas (`TL`) | Métodos & Técnicas (`MT`) | Frameworks (`FW`) | Práticas (`PR`) | Seções do arc42 Alimentadas |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **1. Fase Preliminar** | `TL-01`, `TL-04` | `MT-09` | `FW-01`, `FW-02` | `PR-01` | **Seções 2 e 12** |
| **2. Fase A: Visão** | `TL-02`, `TL-04` | `MT-04`, `MT-05`, `MT-11` | `FW-03` | `PR-01` | **Seções 1 e 3** |
| **3. Fase B: Negócio** | `TL-02`, `TL-05` | `MT-01`, `MT-06`, `MT-12`, `MT-13` | `FW-04`, `FW-07` | `PR-01` | **Seções 2 e 4** |
| **4. Fase C: SI (App/Dados)** | `TL-01`, `TL-04`, `TL-06` | — | `FW-03`, `FW-05`, `FW-07` | `PR-01`, `PR-03` | **Seções 5 e 6** |
| **5. Fase D: Tecnologia** | `TL-04`, `TL-07`, `TL-08`, `TL-09` | `MT-14`, `MT-15` | `FW-03`, `FW-06` | `PR-01` | **Seção 7** |
| **6. Fase E: Oportunidades** | `TL-02` | `MT-16` | `FW-02` | `PR-05` | **Seções 4 e 8** |
| **7. Fase F: Migração** | `TL-03` | `MT-03`, `MT-07`, `MT-08`, `MT-17` | `FW-02` | `PR-01` | **Seção 11** |
| **8. Fase G: Governança** | `TL-01`, `TL-10` | — | `FW-02` | `PR-01`, `PR-02`, `PR-03`, `PR-04` | **Seções 9 e 10** |
| **9. Fase H: Mudanças** | `TL-01`, `TL-09`, `TL-11` | `MT-02`, `MT-10` | `FW-02` | `PR-02` | **Seções 9 e 11** |
| **10. Requisitos (Contínuo)** | `TL-03` | `MT-18` | `FW-02`, `FW-06` | `PR-01` | **Seções 1 e 10** |

---

### 4.3 Catálogo Mestre de Ferramentas, Métodos, Frameworks e Práticas

Abaixo estão apresentadas as tabelas consolidadas com **todos os insumos da Caixa de Ferramentas**. Os conceitos foram ordenados **dos mais simples e mais frequentes primeiro aos mais complexos ou especializados ao final**.

#### 4.3.1 Ferramentas e Plataformas Online (`TL-XX`)

| ID Único | Nome da Ferramenta / Plataforma | Categoria de Uso | Descrição e Propósito Principal |
| :---: | :--- | :--- | :--- |
| **`TL-01`** | **Git Repositories (GitHub / GitLab / Azure Repos)** | Versionamento & Docs-as-Code | Repositório central de código-fonte e documentação técnica em Markdown, suportando revisões via Pull Request. |
| **`TL-02`** | **Miro / Mural / Whiteboard Digital** | Colaboração & Design Visual | Quadros virtuais infinitos para facilitar oficinas de Event Storming, VSM, matrizes de risco e dinâmicas visuais. |
| **`TL-03`** | **Jira / Azure DevOps / Productboard** | Gestão de Backlog & Portfólio | Gestão de histórias de usuário, acompanhamento de *Architecture Enabler Epics* e gerenciamento de Sprints. |
| **`TL-04`** | **C4-PlantUML / Structurizr / Mermaid** | Diagrams-as-Code | Ferramentas de geração de diagramas de arquitetura a partir de código-texto declarativo versionado no Git. |
| **`TL-05`** | **Camunda Modeler / Bizagi / BPMN.io** | Modelagem de Processos | Softwares especializados na criação, edição e simulação de diagramas de processos de negócio na notação BPMN 2.0. |
| **`TL-06`** | **Swagger / OpenAPI / Schema Registry** | Gestão de Contratos de API | Especificação de contratos REST (OpenAPI), gRPC (Protobuf) e versionamento de schemas Avro em barramentos de eventos. |
| **`TL-07`** | **Terraform / Bicep / CloudFormation** | Infraestrutura como Código (IaC) | Provisionamento declarativo e versionado de recursos de nuvem (redes, clusters, bancos de dados e gateways). |
| **`TL-08`** | **Kubernetes (AKS / EKS / GKE)** | Orquestração de Contêineres | Plataforma de gestão de contêineres, auto-scaling horizontal (HPA/KEDA), service mesh e alta disponibilidade. |
| **`TL-09`** | **OpenTelemetry / Prometheus / Grafana / Datadog** | Observabilidade & Telemetria | Ingestão e visualização em tempo real de logs estruturados, métricas de desempenho (SLAs/SLOs) e tracing distribuído. |
| **`TL-10`** | **ArchUnit / SonarQube** | Testes de Arquitetura & Qualidade | Automação de testes de conformidade de regras de camada no CI/CD e análise estática de débito técnico/segurança. |
| **`TL-11`** | **ThoughtWorks Tech Radar Model** | Gestão Tecnológica | Ferramenta visual para categorização de linguagens, frameworks e ferramentas nos estágios: Adopt, Trial, Assess, Hold. |

#### 4.3.2 Métodos e Técnicas Analíticas & Visuais (`MT-XX`)
*(Ordenado dos mais simples e frequentes para os mais complexos/especializados)*

| ID Único | Nome do Método / Técnica | Propósito Analítico | Descrição e Aplicação Principal |
| :---: | :--- | :--- | :--- |
| **`MT-02`** | **Técnica dos 5 Porquês (5 Whys)** | Investigação Causa-Raiz | Questionamento sequencial do motivo de uma falha até encontrar a causa estrutural e não apenas os sintomas superficiais. |
| **`MT-04`** | **Matriz 5W2H / 4W** | Alinhamento de Escopo | Framework de perguntas (What, Why, Where, When, Who, How, How Much) para delimitar projetos e pacotes de trabalho sem lacunas. |
| **`MT-11`** | **Análise SWOT (FOFA)** | Avaliação Estratégica | Mapeamento de Forças e Fraquezas (internas) com Oportunidades e Ameaças (externas). |
| **`MT-05`** | **Matriz CSD (Certezas, Suposições e Dúvidas)** | Mapeamento de Incertezas | Organização colaborativa do conhecimento do time em 3 colunas antes de iniciar descobertas ou definições de arquitetura. |
| **`MT-08`** | **Método MoSCoW** | Classificação de Escopo | Categorização clara das entregas em Must Have, Should Have, Could Have e Won't Have nesta Release. |
| **`MT-01`** | **Diagrama de Ishikawa (Espinha de Peixe / 6M)** | Diagnóstico de Causa-Raiz | Mapeamento visual das causas primárias e secundárias de gargalos operacionais ou falhas técnicas em eixos estruturados. |
| **`MT-03`** | **Diagrama de Pareto (Regra 80/20)** | Priorização de Impacto | Análise estatística para identificar os 20% das causas/módulos que geram 80% dos problemas ou custos. |
| **`MT-07`** | **Matriz GUT (Gravidade, Urgência, Tendência)** | Priorização de Problemas | Pontuação quantitativa de 1 a 5 para ranquear débitos técnicos e riscos de infraestrutura. |
| **`MT-06`** | **SIPOC (Supplier, Input, Process, Output, Customer)** | Visão Macro de Processos | Mapeamento sumarizado em 5 colunas para entender a cadeia de valor antes de detalhar fluxogramas complexos. |
| **`MT-16`** | **Matriz Buy vs. Build vs. Partner** | Decisão de Fornecimento | Estrutura de tomada de decisão para decidir entre construir internamente, contratar SaaS/PaaS ou terceirizar. |
| **`MT-09`** | **Análise PESTEL** | Análise de Macroambiente | Mapeamento de fatores Políticos, Econômicos, Sociais, Tecnológicos, Ambientais e Legais que impactam o negócio/TI. |
| **`MT-10`** | **Seis Chapéus do Pensamento (Edward de Bono)** | Tomada de Decisão Neutra | Desconstrução de vieses em reuniões forçando o time a analisar propostas sob 6 perspectivas formais (Fatos, Emoções, Riscos, Benefícios, Criatividade, Processo). |
| **`MT-12`** | **Value Stream Mapping (VSM)** | Otimização de Fluxo | Mapeamento do fluxo de valor do processo identificando tempos de processamento vs. tempos de espera (gargalos). |
| **`MT-13`** | **Event Storming** | Descoberta de Domínio | Workshop rápido com post-its para descobrir eventos de domínio no passado, comandos, agregados e riscos. |
| **`MT-17`** | **WSJF (Weighted Shortest Job First)** | Priorização de Backlog | Algoritmo do SAFe que calcula a prioridade dividindo o Custo do Atraso (Cost of Delay) pelo tamanho do trabalho. |
| **`MT-14`** | **Architectural Spikes (PoCs)** | Mitigação de Risco Técnico | Provas de conceito em código focadas em validar hipóteses de latência, integração ou tecnologia desconhecida. |
| **`MT-15`** | **ATAM (Architecture Trade-off Analysis Method)** | Avaliação de Trade-offs | Método formal de avaliação de decisões arquiteturais frente aos atributos de qualidade (ISO 25010). |
| **`MT-18`** | **Volere Requirements Specification Template** | Captura de Requisitos | Modelo padronizado para especificação rigorosa de requisitos funcionais e não-funcionais (NFRs). |

#### 4.3.3 Notações e Frameworks Auxiliares (`FW-XX`)
*(Ordenado dos mais simples e frequentes para os mais complexos/especializados)*

| ID Único | Nome do Framework / Notação | Domínio de Aplicação | Descrição e Utilidade |
| :---: | :--- | :--- | :--- |
| **`FW-03`** | **C4 Model (Níveis 1 a 4)** | Diagramação de Arquitetura | Modelo visual em 4 níveis de abstração: Contexto (1), Contêineres (2), Componentes (3) e Implantação/Código (4). |
| **`FW-04`** | **BPMN 2.0** | Modelagem de Processos | Notação padrão internacional para diagramação de fluxos operacionais e processos de negócio. |
| **`FW-05`** | **UML 2.5** | Modelagem Técnica | Notação para diagramas técnicos granulares (Sequência de mensagens, Classes/ERD, Estados). |
| **`FW-02`** | **arc42 (v8.2)** | Documentação de Software | Estrutura documental de arquitetura de software em 12 seções padronizadas mantidas em Markdown. |
| **`FW-01`** | **TOGAF ADM (10 Fases Formais)** | Governança de EA | Ciclo de vida e método de desenvolvimento de arquitetura corporativa em 10 fases iterativas. |
| **`FW-06`** | **ISO/IEC 25010** | Engenharia de Qualidade | Norma internacional que categoriza os Atributos de Qualidade / Requisitos Não-Funcionais (NFRs). |
| **`FW-07`** | **Domain-Driven Design (DDD)** | Design de Software | Filosofia de modelagem orientada ao domínio, Bounded Contexts, Linguagem Ubíqua e Agregados. |

#### 4.3.4 Práticas e Convenções de Engenharia (`PR-XX`)
*(Ordenado das mais simples e frequentes para as mais complexas/especializadas)*

| ID Único | Nome da Prática de Engenharia | Mapeamento Cultural | Descrição e Aplicação no Ciclo |
| :---: | :--- | :--- | :--- |
| **`PR-01`** | **Docs-as-Code** | Cultura & Versionamento | Manter a documentação no próprio repositório de código, formatada em Markdown, evoluída via Pull Request. |
| **`PR-02`** | **Fluxo RFC ➔ ADR via Git PR** | Governança Descentralizada | Propor decisões via RFC (`Proposed`) no PR do Git e consolidar como ADR (`Accepted`) após aprovação por pares. |
| **`PR-03`** | **Architecture Pairing** | Mentoria & Alinhamento | Prática colaborativa entre o arquiteto e os desenvolvedores/tech leads na escrita de código e diagramas. |
| **`PR-05`** | **Strangler Fig Pattern** | Estratégia de Migração | Padrão de migração gradual de sistemas legados interceptando chamadas e substituindo funcionalidades aos poucos. |
| **`PR-04`** | **Architecture-as-Code (ArchUnit)** | Automação de Compliance | Validação automatizada de regras de arquitetura (dependências de camada) em testes de unidade no CI/CD. |
