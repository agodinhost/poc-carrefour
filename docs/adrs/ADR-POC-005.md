# ADR-POC-005 — Estratégia de Data Lifecycle Management (DLM) com Synapse Link e Apache Parquet

* **Projeto**: POC Banco Carrefour — API de Lançamentos
* **Status:** Approved / Accepted
* **Data:** 09/12/2026
* **Autores:** Arquiteto de Soluções — Anaximandro
* **Domínio:** Arquitetura de Dados, Governança, Compliance & Cold Storage
* **Caso de Uso Relacionado:** UC06 (Descarregar Dados e TTL) e UC07 (Consultar Histórico Longo)

## 1. Contexto e Declaração do Problema

Sistemas financeiros exigem a retenção de dados históricos de lançamentos e saldos por até **10 anos** para fins de auditoria, conformidade regulatória (Bacen) e fiscal.

Contudo, manter bilhões de registros históricos em um banco NoSQL operacional de alto desempenho (*Hot Tier* NoSQL) é inviável devido a:
1. **Custo Exorbitante de Armazenamento NoSQL:** O GB/mês no Cosmos DB Hot Tier custa consideravelmente mais do que no Data Lake Storage.
2. **Impacto de Performance e RUs:** Consultas analíticas pesadas varrendo anos anteriores consomem milhares de RUs, concorrendo com as transações ativas do comércio (< 10ms).

## 2. Decisão de Arquitetura

Decidimos implementar uma **Arquitetura de Dados em Camadas (Hot/Cold Tiering - DLM)** baseada em:
1. **Hot Tier (Cosmos DB NoSQL):** Retenção temporária controlada via **TTL Nativo** (365 dias para o container `Lancamentos` e 730 dias para o container `SaldosDiarios`).
2. **Ingestão Analítica sem Custo de RU:** Espelhamento assíncrono em tempo real via **Azure Synapse Link / Change Feed Offload**.
3. **Cold Storage (Azure Data Lake Storage Gen2 - ADLS):** Armazenamento permanente em arquivos compactados **Apache Parquet**.
4. **Consultas Históricas Sob Demanda:** Consultas em dados arquivados via **Azure Synapse Serverless SQL Pool ()** (UC07).

## 3. Racional de Defesa Técnica

### 3.1 Vantagens do Formato Apache Parquet no ADLS Gen2
* **Formato Colunar Orientado a Performance:** O Apache Parquet comprime dados em até 80% comparado ao JSON bruto, permitindo que consultas SQL leiam apenas as colunas solicitadas.
* **FinOps Imbatível:** O armazenamento em ADLS Gen2 em camada Fria/Arquivo (*Cold/Archive Tier*) custa aproximadamente **$0,02 / GB / mês**.
* **Zero Impacto no Hot Tier:** O Synapse Link realiza o offload dos dados diretamente do log interno do Cosmos DB sem consumir 1 RU sequer das operações de escrita e leitura ativas.

### 3.2 Expurgo Automático via TTL sem Consumo de RUs
Após o encerramento da janela operacional (365/730 dias), o motor do Cosmos DB expurga os documentos do disco NoSQL em segundo plano sem emitir cobranças de RUs de gravação/deleção, mantendo o Hot Tier enxuto e performático.

## 4. Comparativo de Alternativas Avaliadas

| Critério | Synapse Link + ADLS Parquet (Escolha) | Expurgos via Job SQL/NoSQL | Manter Tudo no NoSQL |
| :--- | :--- | :--- | :--- |
| **Custo por GB/Mês** | **~$0,02 (Ultra Baixo)** | Médio | Alto |
| **Consumo de RUs na Exportação** | **Zero RUs (Nativo)** | Alto (Leituras/Deletes manuais) | Zero |
| **Impacto no Banco Ativo** | **Nenhum** | Risco de degradação | Risco de degradação |
| **Formato Analítico** | **Apache Parquet (Otimizado)** | JSON / CSV bruto | JSON NoSQL |
| **Consultas Históricas** | **Synapse Serverless SQL ()** | Requer re-ingestão | Query NoSQL cara |
