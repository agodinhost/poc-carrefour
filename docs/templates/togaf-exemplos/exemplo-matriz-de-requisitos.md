# Exemplo de Artefato: Matriz de Rastreabilidade de Requisitos (Processo Contínuo)

> **Projeto**: Plataforma Digital de Onboarding e Pagamentos (PayFlex)  
> **Versão**: v1.0  
> **Status**: Atualizado continuamente durante o ciclo ADM  
> **Mapeamento TOGAF**: Requirements Management / arc42 Seção 1 (Requisitos)

---

## 1. Matriz de Rastreabilidade de Requisitos de Arquitetura

A tabela a seguir rastreia a evolução dos requisitos de arquitetura (Negócio, Aplicação, Dados, Tecnologia e Segurança) desde sua origem até o módulo responsável pela implementação e o estado atual de validação.

| ID Requisito | Tipo de Requisito | Descrição do Requisito de Arquitetura | Fase ADM de Origem | Módulo / Serviço Responsável | Status de Implementação |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **REQ-01** | **Segurança** | Autenticação centralizada com OAuth2/OIDC e suporte a Multi-Factor Authentication (MFA). | **Fase A** | `API Gateway & Auth Service` | **Implementado (Aprovado)** |
| **REQ-02** | **Negócio / OCR** | Extração automática de dados de CNH/RG via OCR com taxa de acerto > 95%. | **Fase B** | `Onboarding Service` | **Em Desenvolvimento (Sprint 4)** |
| **REQ-03** | **Desempenho** | Processamento biométrico de prova de vida em tempo real com resposta < 3s. | **Fase C** | `Risk & Antifraud Service` | **Em Desenvolvimento (Sprint 4)** |
| **REQ-04** | **Dados / LGPD** | Anonimização e criptografia de dados pessoais sensíveis em repouso com chave AES-256. | **Fase C** | `Onboarding DB / AWS RDS` | **Implementado (Aprovado)** |
| **REQ-05** | **Tecnologia** | Tolerância a falhas com implantação em 3 Zonas de Disponibilidade (Multi-AZ) e auto-scaling. | **Fase D** | `AWS EKS Cluster` | **Implementado (Aprovado)** |
| **REQ-06** | **Mensageria** | Garantia de retenção e ordenação de eventos de cadastro por pelo menos 7 dias. | **Fase D** | `AWS MSK (Kafka)` | **Planejado (Sprint 3)** |

---

## 2. Avaliação de Impacto de Requisitos Modificados (Impact Statement)

| ID Mudança | Requisito Afetado | Descrição da Alteração de Requisito | Fases ADM Revisitadas | Ação Tomada / Decisão |
| :--- | :--- | :--- | :--- | :--- |
| **CHG-REQ-01** | **REQ-04 (Dados)** | Exigência regulatória adicional de retenção de logs de auditoria por 5 anos em ambiente imutável (WORM). | **Fase C & Fase D** | Adicionada solução de armazenamento em bucket AWS S3 Object Lock no plano de infraestrutura. |
| **CHG-REQ-02** | **REQ-03 (Desempenho)** | Aumento do limite de requisições concorrentes de 1.000 para 5.000 req/min devido à campanha de marketing. | **Fase D & Fase E** | Reajustado o tamanho dos pods no K8s e atualizada a meta de HPA (Horizontal Pod Autoscaler). |

---

✍️ **Responsável pela Atualização**:
- **Enterprise Architect / Requirements Lead**: Roberto Silva — *05/12/2026*
