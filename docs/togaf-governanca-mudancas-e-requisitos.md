# Artefato TOGAF ADM — Fases G, H & Gerenciamento de Requisitos
## Governança da Implementação, Avaliações de Conformidade, Pedidos de Mudança e Matriz de Rastreabilidade

## Informações Gerais do Artefato

| Campo | Preenchimento |
| :--- | :--- |
| **Nome do Projeto** | API de Lançamentos da POC do Banco Carrefour |
| **Artefato TOGAF ADM** | Implementation Governance, Change Management & Requirements Matrix (Fases G, H & Requisitos) |
| **Mecanismos de Governança** | Quality Gates k6 em CI/CD GitHub Actions & Architecture Compliance Reviews |
| **Data de Emissão** | 08/12/2026 |
| **Versão** | `v3.0.0` |

## 1. Fase G: Governança da Implementação (Implementation Governance)

### 1.1 Processo de Avaliação de Conformidade Arquitetural (Architecture Compliance)
A governança de arquitetura é executada em dois níveis:
1. **Governança Automatizada (Shift-Left em CI/CD)**:
   * Validação de dependências entre camadas via **ArchUnit** nos testes unitários Java.
   * Validação de latência e vazão no Pull Request via **k6 Load Test** (exigido p(95) < 50ms em 50 req/s).
   * Verificação de parâmetros de infraestrutura via código (IaC Terraform/Bicep), garantindo que os containers Cosmos DB nasçam com TTL ativado.
2. **Governança Manual (Architecture Review Board - ARB)**:
   * Reuniões periódicas para auditoria de contratos de API, políticas de segurança mTLS/OAuth2 e alinhamento com os princípios corporativos.

### 1.2 Registro de Avaliações de Conformidade Realizadas

| Data da Revisão | Módulo / Componente | Nível de Conformidade | Desvios Identificados | Ação Corretiva Exigida |
| :---: | :--- | :---: | :--- | :--- |
| **06/12/2026** | `api-lancamentos` (Write) | *Conforme* | Atende imutabilidade, idempotência, gravação em < 10ms e TTL = 365d. | Nenhuma. |
| **06/12/2026** | `api-lancamentos` (Read) | *Conforme* | Atende 50 req/s com p(95) < 50ms via Point Reads NoSQL. | Nenhuma. |
| **06/12/2026** | Pipeline de DLM (Cold Tier) | *Conforme* | Synapse Link configurado para ADLS Gen2 Parquet com Synapse SQL. | Nenhuma. |
| **08/12/2026** | Política de Expurgo LGPD | *Conforme* | Adicionada regra automática de expurgo no ADLS Gen2 pós-10 anos. | Nenhuma. |

## 2. Fase H: Gerenciamento de Mudanças na Arquitetura (Architecture Change Management)

### 2.1 Fluxo de Solicitação de Mudança (Change Request - CR)
Mudanças na arquitetura aprovada são classificadas como:
* **Simplificadas (Minor Change)**: Alterações em componentes internos ou adição de novas filas sem quebrar contratos existentes.
* **Substanciais (Major Change)**: Mudanças que alteram princípios de arquitetura, contratos REST vigentes ou exigem revisões de conformidade regulatória.

### 2.2 Registro de Mudanças Arquiteturais Avaliadas

| ID Mudança | Origem da Demanda | Descrição da Mudança Arquitetural | Classificação | Decisão Arquitetural e Ações |
| :---: | :--- | :--- | :---: | :--- |
| **CHG-01** | Negócio / Evolutivo | Inclusão de módulo de inteligência artificial para detecção de fraudes em transações. | *Simplificada* | Aprovada. Criada nova Subscription no Service Bus Topic para consumo assíncrono do `LancamentoRealizadoEvent`. |
| **CHG-02** | Regulatória / Bacen | Extensão do prazo de guarda fiscal de dados transacionais para 10 anos. | *Simplificada* | Aprovada. Ajustada a Lifecycle Management Policy do ADLS Gen2 para deletar/anonimizar arquivos Parquet após 3.650 dias. |
| **CHG-03** | Engenharia / Simplificação | Unificação da exposição REST no microsserviço `api-lancamentos` (CQRS Lógico). | *Simplificada* | Aprovada (ADR-001). Reduz a complexidade da esteira de deploy mantendo a segregação de comandos e banco NoSQL. |

## 3. Gerenciamento Contínuo de Requisitos (Requirements Management)

### 3.1 Matriz Geral de Rastreabilidade de Requisitos

| ID Requisito | Tipo de Requisito | Descrição Resumida do Requisito | Fase Origem ADM | Status da Implementação |
| :---: | :--- | :--- | :---: | :---: |
| **REQ-01** | Resiliência / RNF | Gravação de lançamentos isolada de falhas na consolidação/mensageria. | Fase A | **Aprovado** (`api-lancamentos` + Cosmos DB < 10ms) |
| **REQ-02** | Desempenho / RNF | Suportar 50 req/s em saldos consolidados com latência < 10ms e perda < 5%. | Fase A / D | **Aprovado** (Cosmos DB Point Read + Testes k6) |
| **REQ-03** | Segurança / RNF | Arquitetura Zero Trust (OAuth2, JWT, mTLS, APIM WAF, Key Vault). | Fase E | **Aprovado** (Azure APIM Layer 7 + Entra ID) |
| **REQ-04** | Integridade / RF | Idempotência estrita em lançamentos via `Idempotency-Key`. | Fase B / C | **Aprovado** (Chave de Partição Cosmos DB `id`) |
| **REQ-05** | Governança / DLM | Engenharia de custos NoSQL via TTL e retenção em Data Lake por 10 anos. | Fase C / D | **Aprovado** (TTL + ADLS Gen2 + Parquet + Synapse SQL) |

## 4. Histórico de Alterações

| Data | Versão | Autor | Alteração | Ticket |
| ---- | ------ | ----- | --------- | ------ |
| 2026-12-08 | 1.0 | Equipe de Arquitetura de Soluções | revisão final | OPS-101 |