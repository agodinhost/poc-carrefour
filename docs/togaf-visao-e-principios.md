# Artefato TOGAF ADM — Fase Preliminar & Fase A: Visão da Arquitetura
## Documento de Visão de Arquitetura, Declaração de Trabalho e Princípios Arquiteturais

## Informações Gerais do Projeto

* **Projeto**: POC Banco Carrefour — API de Lançamentos
* **Status:** Approved / Accepted
* **Data:** 09/12/2026
* **Autores:** Arquiteto de Soluções — Anaximandro
* **Versão:** v1.0.0

* **Artefato TOGAF ADM:** Architecture Vision Document & Architecture Principles (Fase Preliminar e Fase A)
* **Arquitetos Responsáveis:** Equipe de Arquitetura de Soluções, Dados e Plataformas Financeiras
* **Sponsor Executivo:** Diretoria de Tecnologia e Engenharia de Software / Banco Carrefour

## 1. Fase Preliminar: Adaptação do Framework (Tailoring) e Princípios

### 1.1 Adaptação do Framework (Agile EA)
O TOGAF ADM foi adaptado no Banco Carrefour para funcionar em ciclos ágeis de engenharia de software (Agile Enterprise Architecture). O rigor documental é mantido através de Specs-as-Code (arc42 v3 em Markdown), modelagem visual C4 Model (Níveis 1 a 4 em PlantUML) e validação automatizada de conformidade arquitetural (Quality Gates) em esteiras de CI/CD via GitHub Actions e testes de carga k6.

### 1.2 Princípios de Arquitetura Corporativa (PR-01 a PR-05)

| ID | Nome do Princípio | Declaração do Princípio | Justificativa de Negócio | Implicações Práticas na Solução |
| :--- | :--- | :--- | :--- | :--- |
| **PR-01** | *Autonomia e Resiliência de Escrita* | O registro de movimentações financeiras deve operar de forma total e estritamente desacoplada do processamento de relatórios e consolidações. | Garantir que a operação do comerciante no PDV nunca seja interrompida por lentidão em sistemas analíticos ou de relatório. | API de Lançamentos (`api-lancamentos`) grava no Azure Cosmos DB em < 10ms e responde ao cliente sem dependências síncronas de mensageria. |
| **PR-02** | *Imutabilidade Financeira* | Registros transacionais gravados nunca podem ser alterados ou excluídos no banco operacional. | Garantir auditabilidade contábil, rastreabilidade fiscal e conformidade regulatória bancária. | Proibidas operações de UPDATE e DELETE no banco transacional NoSQL; correções exigem lançamentos compensatórios (estornos). |
| **PR-03** | *Idempotência Obrigatória na Borda* | Toda requisição de escrita deve conter uma chave única de transação e ser tratada com idempotência estrita. | Evitar cobranças ou lançamentos duplicados decorrentes de retentativas de rede pelo cliente. | Obrigatoriedade do cabeçalho `Idempotency-Key` com deduplicação nativa na chave de partição e ID do Cosmos DB. |
| **PR-04** | *Zero Trust e Defesa em Profundidade* | Nenhum componente ou conexão de rede, interna ou externa, é confiado por padrão. | Proteger dados financeiros contra vazamentos, fraudes e acessos não autorizados. | Uso obrigatório de OAuth 2.0 / JWT com escopos granulares, mTLS B2B, WAF no APIM, Private Endpoints e Key Vault com Managed Identities. |
| **PR-05** | *Gestão Eficiente do Ciclo de Vida dos Dados (DLM)* | Bases NoSQL de alta velocidade não devem reter dados históricos frios indefinidamente, e dados pessoais devem ser expurgados após o término da obrigação legal. | Controlar custos de infraestrutura no Hot Storage, otimizar buscas e cumprir a LGPD e regulamentações do Bacen. | Retenção NoSQL via TTL (365d Lançamentos / 730d Saldos), exportação contínua Parquet em ADLS Gen2 e expurgo definitivo pós-10 anos. |

## 2. Fase A: Declaração de Trabalho e Visão da Arquitetura (Architecture Vision)

### 2.1 Problema de Negócio e Declaração de Escopo
A API de Lançamentos da POC do Banco Carrefour precisa atender a milhares de comerciantes com alta resiliência na gravação de vendas no caixa e alto volume de consultas ao saldo acumulado do dia (**50 req/s**). A oportunidade de arquitetura consiste em implementar uma solução Cloud-Native na Microsoft Azure aplicando CQRS Lógico, Event-Driven Architecture (EDA) e Data Lifecycle Management (DLM) com custo mensal reduzido (~$20,50/mês no modelo Serverless).

### 2.2 Matriz de Análise de Stakeholders e Poder x Interesse

| Stakeholder / Papel | Poder / Influência | Interesse no Projeto | Preocupações Principais | Estratégia de Engajamento |
| :--- | :---: | :---: | :--- | :--- |
| **Comerciantes / PDVs** | Alto | Alto | Agilidade na gravação do caixa (< 10ms) e precisão do saldo consolidado. | Testes de usabilidade e SLA de disponibilidade > 99.95%. |
| **Sponsor Executivo / TI** | Alto | Alto | Resiliência, custos no Cosmos DB/Data Lake e paridade Docker/Cloud. | Relatórios de custos e evidências de testes k6 em CI/CD. |
| **Gerente de Segurança & Compliance** | Alto | Médio | Zero Trust, mTLS, criptografia AES-256 e conformidade fiscal de 10 anos. | Revisões formais de Architecture Compliance e logs de auditoria. |
| **Time de Engenharia & DevOps** | Médio | Alto | Clareza em C4 Model, facilidade de manutenção e esteira automatizada. | Especificação arc42 Docs-as-Code e reuniões de alinhamento técnico. |

### 2.3 Síntese da Visão da Solução
1. **API Unificada de Escrita e Leitura (`api-lancamentos`)**: Exposição RESTful segura em Azure Container Apps.
2. **Gravação Imutável de Alta Velocidade**: Inserções no Cosmos DB em menos de **10ms** com **TTL = 365 dias**.
3. **Transactional Outbox & CDC**: Cosmos DB Change Feed dispara Azure Function Trigger que publica eventos no Azure Service Bus.
4. **Consolidação Eventual (`worker-consolidacao`)**: Background process que consome eventos do Service Bus e atualiza o container `SaldosDiarios` no Cosmos DB (**TTL = 730 dias**).
5. **Point Reads Diretos para Consulta (50 req/s)**: Leitura em < 10ms consumindo 1 RU, sem necessidade de Redis.
6. **Data Lifecycle Management (DLM)**: Exportação contínua Parquet para ADLS Gen2, queries no Synapse SQL e expurgo definitivo pós-10 anos sob LGPD.

## 3. Histórico de Alterações

| Data | Versão | Autor | Alteração | Ticket |
| ---- | ------ | ----- | --------- | ------ |
| 2026-12-08 | 1.0 | Equipe de Arquitetura de Soluções | revisão final | OPS-101 |