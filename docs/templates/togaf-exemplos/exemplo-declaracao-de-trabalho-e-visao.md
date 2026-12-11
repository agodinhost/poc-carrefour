# Exemplo de Artefato: Declaração de Trabalho & Visão da Arquitetura (Fase Preliminar & Fase A)

> **Projeto**: Plataforma Digital de Onboarding e Pagamentos (PayFlex)  
> **Versão**: v1.0  
> **Status**: Aprovado pelo ARB e Sponsor Executivo  
> **Mapeamento arc42**: Seção 1 (Requisitos e Metas) & Seção 3 (Contexto e Escopo)

---

## 1. Declaração de Trabalho de Arquitetura (Statement of Architecture Work)

### 1.1 Objetivos do Projeto e Escopo
A iniciativa **PayFlex Digital** visa substituir o processo legado de cadastramento e originação de contas de pagamento (atualmente manual e com SLA de 24h) por uma plataforma de autoatendimento mobile/web 100% automatizada, reduzindo o tempo de onboarding para menos de 3 minutos com validação de identidade em tempo real.

### 1.2 Restrições Inegociáveis (Guardrails)
* **Conformidade Regulatória**: Atendimento integral às diretrizes do Bacen e regras de LGPD/GDPR.
* **Segurança de Acesso**: Criptografia TLS 1.3 em trânsito e AES-256 em repouso; autenticação via OAuth2/OIDC com suporte a MFA.
* **Orçamento & Prazo**: MVP operacional em 4 meses (8 Sprints de 2 semanas) com teto orçamentário de R$ 1,5M.

---

## 2. Visão da Arquitetura de Alto Nível (Architecture Vision)

### 2.1 Problema Atual vs. Estado Desejado (Target)
* **Baseline (Atual)**: Formulários em papel/web legados sem validação biométrica, dependentes de retaguarda operacional humana. Taxa de abandono de 38%.
* **Target (Desejado)**: Arquitetura orientada a eventos e microsserviços em nuvem, integrando OCR de documentos, validação biométrica via API e abertura de conta instantânea.

### 2.2 Atributos de Qualidade Prioritários (ISO 25010)

| ID | Atributo de Qualidade | Cenário / Meta Mensurável | Prioridade |
| :--- | :--- | :--- | :---: |
| QL-01 | **Desempenho (Latency)** | Tempo de resposta do onboarding < 3 segundos no p95. | Alta |
| QL-02 | **Disponibilidade** | Uptime global de 99.9% (SLO) com failover multirregião. | Alta |
| QL-03 | **Modificabilidade** | Adicionar um novo parceiro de biometria via plugin em < 2 Sprints. | Média |

---

## 3. Diagrama de Contexto de Sistema (C4 Model - Nível 1)

O diagrama abaixo delimita as fronteiras da Plataforma PayFlex, identificando os atores de negócio e as integrações externas necessárias.

```plantuml
@startuml C4_Context_PayFlex
!include https://raw.githubusercontent.com/plantuml-stdlib/C4-PlantUML/master/C4_Context.puml

TITLE C4 Nível 1 - Contexto do Sistema PayFlex Digital

Person(cliente, "Cliente Final", "Pessoa física realizando onboarding ou transações via App Mobile")
Person(operador, "Operador de Backoffice", "Analista de risco e prevenção a fraudes")

System(payflex, "Plataforma PayFlex", "Ecossistema digital de abertura de contas, carteira e pagamentos")

System_Ext(biometria, "Provedor de Biometria / OCR", "Serviço SaaS externo para extração de dados e validação facial")
System_Ext(bacen, "Bacen / Sistema de Pagamentos", "Sistema de liquidação e consulta cadastral oficial")
System_Ext(crm_legado, "Core Bancário Legado", "Sistema mainframe de registros contábeis da instituição")

Rel(cliente, payflex, "Realiza cadastro e transações", "HTTPS / REST / Mobile")
Rel(operador, payflex, "Gerencia exceções e limites", "HTTPS / Dashboard Web")

Rel(payflex, biometria, "Envia imagem de CNH e Selfie para validação", "REST / JSON")
Rel(payflex, bacen, "Consulta CPF e registra chaves de pagamento", "mTLS / API")
Rel(payflex, crm_legado, "Sincroniza saldos e lançamentos contábeis", "gRPC / Mensageria")

@enduml
```

---

✍️ **Assinaturas de Homologação**:
- **Enterprise Architect**: Roberto Silva — *05/12/2026*
- **Sponsor de Negócio**: Camila Alcantara (VP de Produtos Digital) — *05/12/2026*
