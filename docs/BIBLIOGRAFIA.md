# Bibliografia Consolidada da Arquitetura — POC Banco Carrefour

Este documento reúne as **referências bibliográficas clássicas, consolidadas e reconhecidas internacionalmente pela indústria e academia** que fundamentam as decisões de arquitetura, padrões de design, modelos de governança, estratégias de integração, engenharia de dados e infraestrutura adotados na Prova de Conceito (POC) do **Banco Carrefour (API de Lançamentos)**.

## 1. Arquitetura Empresarial, Governança & Padrões Bancários

### 1.1 TOGAF® (The Open Group Architecture Framework)
* **The Open Group.** (2022). *The TOGAF® Standard, 10th Edition / Version 9.2*. The Open Group.
  * **Aplicação no Projeto:** Estruturação do ciclo de vida da arquitetura via **Architecture Development Method (ADM)** — Fases Preliminar e A a H, governança de requisitos, matrizes de partes interessadas e planejamento da migração.

### 1.2 BIAN (Banking Industry Architecture Network)
* **BIAN e.V.** (2021). *BIAN Service Landscape v10.0 / v11.0 Specification*. Banking Industry Architecture Network.
  * **Aplicação no Projeto:** Mapeamento dos Domínios de Serviço (*Service Domains*) bancários padronizados:
    * **Position Keeping**: Registro imutável do diário de lançamentos (`UC01`, `UC02`).
    * **Financial Accounting**: Apuração e consulta de saldos consolidados diários (`UC03`, `UC04`).
    * **Historical Archiving**: Guarda histórica e descarregamento para Cold Storage (`UC06`, `UC07`).

### 1.3 Padrões ISO (International Organization for Standardization)
* **ISO 20022.** (2013). *Financial Services — Universal Financial Industry Message Scheme*. International Organization for Standardization.
  * **Aplicação no Projeto:** Dicionário de dados financeiro internacional — indicador de tipo de transação `CreditDebitIndicator` (`CRDT`/`DBIT` -> `"CREDITO"`/`"DEBITO"`) e representação de valores `ActiveCurrencyAndAmount`.
* **ISO 4217.** (2015). *Codes for the Representation of Currencies*. ISO.
  * **Aplicação no Projeto:** Padronização de códigos de moedas de 3 letras (`BRL`, `USD`).
* **ISO/IEC 25010.** (2011/2023). *Systems and Software Engineering — Systems and Software Quality Requirements and Evaluation (SQuaRE) — System and Software Quality Models*. ISO/IEC.
  * **Aplicação no Projeto:** Definição da Árvore de Qualidade e Requisitos Não-Funcionais (RNFs) mensuráveis (Eficiência de Desempenho, Confiabilidade, Segurança e Manutenibilidade).

## 2. Modelagem de Domínio & Padrões de Arquitetura de Software

### 2.1 DDD (Domain-Driven Design)
* **Evans, E.** (2003). *Domain-Driven Design: Tackling Complexity in the Heart of Software*. Addison-Wesley Professional.
  * **Aplicação no Projeto:** Conceitos fundamentais de Linguagem Ubíqua, *Bounded Contexts*, Agregados (`FluxoDeCaixa`, `SaldoDiarioConsolidado`), Entidades, *Value Objects* (`Valor`, `TipoLancamento`) e Invariantes de Negócio.
* **Vernon, V.** (2013). *Implementing Domain-Driven Design*. Addison-Wesley Professional.
  * **Aplicação no Projeto:** Implementação prática de agregados isolados, persistência NoSQL orientada a documentos e tratamento de concorrência.

### 2.2 Documentação de Arquitetura & Notação Visual
* **Starke, G., & Hruschka, P.** (2015). *arc42 in Practice: Software Architecture Documentation and Communication*. Carl Hanser Verlag / Leanpub.
  * **Aplicação no Projeto:** Estruturação completa do Documento de Arquitetura de Software (DAS) em 12 seções padronizadas (`ARQUITETURA.md`).
* **Brown, S.** (2018). *Software Architecture for Developers: Visualise, Document and Explore Your Software Architecture*. C4 Media.
  * **Aplicação no Projeto:** Diagramação visual em 4 níveis de abstração (C4 Model: Contexto, Contêineres, Componentes e Implantação) em PlantUML.

## 3. Padrões Distribuídos, CQRS, EDA & Migração de Legado

### 3.1 CQRS & EDA (Event-Driven Architecture)
* **Fowler, M.** (2002). *Patterns of Enterprise Application Architecture*. Addison-Wesley Professional.
  * **Aplicação no Projeto:** Separação entre o modelo de escrita (*Command*) e leitura (*Query*), garantindo autonomia e alta disponibilidade no PDV.
* **Young, G.** (2010). *CQRS Documents & Event-Driven Architecture*. Domain-Driven Design Community.
  * **Aplicação no Projeto:** Arquitetura desacoplada onde a escrita grava no Cosmos DB e a leitura é projetada assincronamente via eventos.

### 3.2 Transactional Outbox, CDC e Migração de Legado
* **Richardson, C.** (2018). *Microservices Patterns: With Examples in Java*. Manning Publications.
  * **Aplicação no Projeto:** Implementação do padrão **Transactional Outbox / CDC** utilizando o *Cosmos DB Change Feed* nativo com Azure Functions, e o padrão **Strangler Fig (Estrangulamento do Legado)** para migração gradual com Canary Release.
* **Fowler, M.** (2004). *Strangler Fig Application*. Martinfowler.com.
  * **Aplicação no Projeto:** Estratégia de migração sem parada (Platôs de Arquitetura 1, 2 e 3).

## 4. Engenharia de Dados, Nuvem & Sistemas Distribuídos

### 4.1 Fundamentos de Dados e Escalabilidade
* **Kleppmann, M.** (2017). *Designing Data-Intensive Applications: The Big Ideas Behind Reliable, Scalable, and Maintainable Systems*. O'Reilly Media.
  * **Aplicação no Projeto:** Referência unificadora para modelagem NoSQL, particionamento de dados (`partitionKey = comercianteId`), consistência eventual, consumo de RUs, ordenação por Change Feed CDC, formatos colunares compactados (*Apache Parquet*) e motor de consulta analítica (*Azure Synapse Serverless SQL*).

### 4.2 Arquitetura Nuvem (Microsoft Azure & Cloud Native)
* **Microsoft Azure Architecture Center.** (2023). *Azure Cloud Design Patterns*. Microsoft Docs.
  * **Aplicação no Projeto:** Aplicação dos padrões *Point Read* (1 RU, < 10ms), *Scale-to-Zero* com Azure Container Apps / KEDA, e armazenamento em camadas (Data Lifecycle Management - DLM / Hot vs. Cold Storage).
* **Burns, B.** (2018). *Designing Distributed Systems: Patterns and Paradigms for Scalable, Reliable Services*. O'Reilly Media.
  * **Aplicação no Projeto:** Padrões de contêineres e resiliência em microsserviços.

## 5. Segurança, Protocolos Web & Padrões RFC

### 5.1 Arquitetura Zero Trust & Protocolos de Identidade
* **NIST (National Institute of Standards and Technology).** (2020). *Zero Trust Architecture* (NIST Special Publication 800-207). U.S. Department of Commerce.
  * **Aplicação no Projeto:** Princípios de controle de acesso estrito, mTLS (Mutual TLS B2B), inspeção L7 no WAF, e segredos gerenciados via Managed Identities no Azure Key Vault.
* **RFC 6749.** (2012). *The OAuth 2.0 Authorization Framework*. IETF.
  * **Aplicação no Projeto:** Delegação de acesso baseada em escopos OAuth 2.0 (`write:lancamentos`, `read:saldos`, `read:historico`) via Azure Entra ID.
* **RFC 7519.** (2015). *JSON Web Signature (JWT)*. IETF.
  * **Aplicação no Projeto:** Estrutura e validação de tokens de acesso assinados.

### 5.2 Formatação de Dados e Erros HTTP
* **RFC 7807.** (2016). *Problem Details for HTTP APIs*. IETF.
  * **Aplicação no Projeto:** Padronização do payload de erro HTTP (`application/problem+json`).
* **RFC 8259.** (2017). *The JavaScript Object Notation (JSON) Data Interchange Format*. IETF.
  * **Aplicação no Projeto:** Regra estrita de representação de números numéricos com ponto decimal.

## 6. Engenharia de Confiabilidade (SRE), Observabilidade & Processos

### 6.1 Site Reliability Engineering (SRE) & Observabilidade
* **Beyer, B., Jones, C., Petoff, J., & Murphy, N. R.** (2016). *Site Reliability Engineering: How Google Runs Production Systems*. O'Reilly Media.
  * **Aplicação no Projeto:** Definição dos indicadores **SLI/SLO**, cálculo de **Error Budget**, rastreabilidade distribuída (W3C `traceparent` / `X-Correlation-Id`), Runbooks operacionais (`OPERACOES.md`) e alertas de sustentação.

### 6.2 Processos de Engenharia de Software (GitFlow, SemVer, Gradle & Podman)
* **Driessen, V.** (2010). *A Successful Git Branching Model (GitFlow)*. NVIE.
  * **Aplicação no Projeto:** Estratégia de ramificação e fluxo de desenvolvimento (`main`, `develop`, `feature/*`, `release/*`, `hotfix/*`).
* **Preston-Werner, T.** (2013). *Semantic Versioning 2.0.0 (SemVer)*. Semver.org.
  * **Aplicação no Projeto:** Padronização de versões da aplicação (`MAJOR.MINOR.PATCH`).
* **Gradle Project.** (2023). *Gradle User Manual*. Gradle Inc.
  * **Aplicação no Projeto:** Automação de builds reprodutíveis via Gradle Wrapper (`./gradlew`).
* **Containers/Podman Project.** (2023). *Podman: A Tool for Managing OCI Containers and Pods*. Red Hat / Podman.io.
  * **Aplicação no Projeto:** Execução local *rootless* de contêineres OCI e emuladores Azure via Podman Compose (`DESENVOLVIMENTO.md`).

## 7. Histórico de Alterações

| Data | Versão | Autor | Alteração | Ticket |
| ---- | ------ | ----- | --------- | ------ |
| 2026-12-08 | 1.0 | Equipe de Arquitetura de Soluções | atualização da bibliografia da POC | OPS-101 |