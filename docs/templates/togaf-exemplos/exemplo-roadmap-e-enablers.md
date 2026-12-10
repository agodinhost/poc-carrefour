# Exemplo de Artefato: Roadmap de Arquitetura & Enablers (Fases E & F)

> **Projeto**: Plataforma Digital de Onboarding e Pagamentos (PayFlex)  
> **Versão**: v1.0  
> **Status**: Aprovado pelo PMO e Arquiteto Corporativo  
> **Mapeamento arc42**: Seção 8 (Conceitos Transversais) & Seção 11 (Riscos e Dívida Técnica)

---

## 1. Backlog de Arquitetura (Architecture Enablers)

A tabela abaixo apresenta os **Architecture Enablers** (Epics de infraestrutura e capacitação técnica) necessários para sustentar as funcionalidades de negócio nas Sprints.

| ID Enabler | Nome do Pacote / Epic | Descrição Técnica do Entregável | Janela Estimada | Gaps Atendidos |
| :--- | :--- | :--- | :--- | :--- |
| **ENBL-01** | **Setup da Infraestrutura Cloud Base** | Provisionar VPC, Cluster EKS Multi-AZ, bancos RDS PostgreSQL e MSK Kafka via Terraform. | Sprint 1 a 2 | **GAP-D01** (Infraestrutura Nuvem) |
| **ENBL-02** | **Barramento de Mensageria & Schemas** | Configurar o cluster Kafka, Schema Registry (Avro) e tópicos de publicação de eventos. | Sprint 3 | **GAP-C02** (Comunicação Assíncrona) |
| **ENBL-03** | **Integração com Provedor Biométrico** | Desenvolver o conector de integração com a API SaaS de biometria facial e OCR. | Sprint 4 | **GAP-B02** (Validação Biométrica) |
| **ENBL-04** | **Observabilidade & Tracing Distribuído** | Implantar agentes OpenTelemetry, Prometheus, Grafana e dashboards de saúde de APIs. | Sprint 5 | **GAP-D02** (Monitoramento) |

---

## 2. Roadmap de Arquitetura (Cronograma de Ondas de Entrega)

```text
[ Onda 1: Fundação & Infra ] ────────> [ Onda 2: Onboarding MVP ] ────────> [ Onda 3: Integração & Pix ]
    (Sprints 1 - 3)                         (Sprints 4 - 6)                      (Sprints 7 - 8)
 • Provisionamento Cloud                 • Motor de OCR & Biometria          • Emissão de Chaves Pix
 • Setup EKS & Kafka                     • Fluxo Digital de Onboarding       • Integração Core Bancário
 • Identity Gateway (OAuth2)             • Aprovação Automática              • Lançamentos em Tempo Real
```

### 2.1 Marcos Principais por Onda

* **Onda 1 (Fundação)**: Conclusão do ambiente de nuvem seguro e esteiras de CI/CD operacionais.
* **Onda 2 (MVP)**: Liberação do onboarding digital para 10% da base de testes com OCR e biometria facial ativa.
* **Onda 3 (Escala)**: Liberação pública para 100% dos clientes e integração direta com Pix e liquidação no Bacen.

---

## 3. Matriz de Débitos Técnicos e Riscos Conhecidos (arc42 Seção 11)

A matriz abaixo rastreia os débitos técnicos aceitos temporariamente para garantir o time-to-market do MVP, bem como seus respectivos planos de mitigação.

| ID Débito | Descrição do Débito / Risco | Impacto Estimado | Plano de Mitigação / Resolução | Prazo Limite |
| :--- | :--- | :--- | :--- | :--- |
| **DEB-01** | Uso de banco relacional único compartilhado entre Onboarding e Contas durante o MVP. | Risco de acoplamento de dados e gargalo de gravação em alta escala. | Separar os bancos de dados fisicamente por serviço (*Database per Service*) na Onda 3. | Sprint 7 |
| **DEB-02** | Ausência de cache local Redis na primeira versão da API de Risco. | Aumento de latência na reavaliação de propostas pendentes em até 80ms. | Implantar cache Redis clusterizado para consultas repetidas de biometria. | Sprint 6 |
| **DEB-03** | Falta de testes automatizados de carga de estresse (Load Testing). | Risco de degradação não prevista em picos acima de 5.000 req/min. | Executar suíte de testes de estresse automatizados com k6 na esteira CI/CD. | Sprint 5 |

---

✍️ **Aprovadores**:
- **Arquiteto Corporativo**: Roberto Silva — *05/12/2026*
- **PMO / Delivery Lead**: Cláudia Mendes — *05/12/2026*
