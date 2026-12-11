# ADR-POC-006 — Arquitetura de Segurança Zero Trust & Identity-Based Security

* **Projeto**: POC Banco Carrefour — API de Lançamentos
* **Status:** Approved / Accepted
* **Data:** 09/12/2026
* **Autores:** Arquiteto de Soluções — Anaximandro
* **Domínio:** Segurança da Informação, Autenticação & Autorização
* **Caso de Uso Relacionado:** UC01 a UC07 (Segurança da API e Borda)

## 1. Contexto e Declaração do Problema

Como uma plataforma de serviços financeiros bancários, a API de Lançamentos da POC do Banco Carrefour deve atender aos mais rigorosos padrões de segurança corporativa, prevenção a fraudes e conformidade com a LGPD e normas do Banco Central.

Requisitos de Segurança Exigidos:
1. **Zero Hardcoding de Credenciais:** Nenhuma senha, connection string ou chave API pode estar presente no código-fonte ou em variáveis de ambiente.
2. **Autenticação & Autorização Granular:** Garantia de que as requisições HTTP contenham tokens criptograficamente válidos, com escopos específicos por operação.
3. **Proteção de Borda e Trânsito:** Criptografia ponta a ponta (TLS 1.3), inspeção WAF L7 e autenticação mTLS no consumo B2B.

## 2. Decisão de Arquitetura

Decidimos adotar o modelo **Zero Trust Architecture (NIST SP 800-207)** estruturado nos seguintes pilares:

1. **Gestão de Identidades de Recursos via Azure Managed Identity (System-Assigned):** Comunicação entre os microsserviços ACA, Cosmos DB, Service Bus e Key Vault 100% autenticada via tokens OAuth2 do Azure Entra ID sem o uso de segredos estáticos.
2. **Proteção de Borda com Azure APIM & WAF:** Roteamento via Azure API Management validando certificados mTLS L7 e aplicando *Rate Limiting*.
3. **Autenticação de Usuários/Sistemas via OAuth2 / JWT (Entra ID):** Emissão de tokens de acesso JWT validados pela API com base em escopos RBAC.
4. **Criptografia em Repouso e Trânsito:** Dados criptografados no Cosmos DB/ADLS via Customer-Managed Keys (CMK) no Azure Key Vault e TLS 1.3 em trânsito.

## 3. Racional de Defesa Técnica

### 3.1 Eliminação Completa de Credenciais com Managed Identity
Em vez de informar chaves ou *connection strings* nos arquivos de configuração, o SDK Java utiliza a classe `DefaultAzureCredential`. O Azure Container Apps autentica-se diretamente no plano de controle do Azure Entra ID, obtendo tokens de curta duração automaticamente.

### 3.2 Isolamento de Perímetros e Escopos OAuth2
A API Spring Boot valida a assinatura das chaves públicas (JWKS) do Entra ID e intercepta os escopos no Spring Security:
* Cada endpoint exige o escopo OAuth2 correspondente (`write:lancamentos`, `read:saldos`, `read:historico`).

## 4. Comparativo de Alternativas Avaliadas

| Critério | Zero Trust & Managed Identity (Escolha) | Connection Strings / Secrets em Vars |
| :--- | :--- | :--- |
| **Gestão de Segredos** | **Zero Segredos Estáticos** | Segredos armazenados em repositório/env |
| **Risco de Vazamento** | **Eliminado (Tokens efêmeros de 1h)** | Alto (Rotatividade manual cara) |
| **Conformidade Bancária** | **Total (NIST SP 800-207 / Bacen)** | Incompatível |
| **Auditoria de Acessos** | **Nativa no Azure Entra ID Logs** | Difícil rastreabilidade |
