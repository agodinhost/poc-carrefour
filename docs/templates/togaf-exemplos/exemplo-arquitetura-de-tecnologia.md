# Exemplo de Artefato: Arquitetura de Tecnologia & Infraestrutura (Fase D)

> **Projeto**: Plataforma Digital de Onboarding e Pagamentos (PayFlex)  
> **Versão**: v1.0  
> **Status**: Aprovado pelo Arquiteto de Tecnologia / Cloud Lead  
> **Mapeamento arc42**: Seção 7 (Visão de Implantação / Deployment)

---

## 1. Requisitos Não-Funcionais Críticos (SLAs, SLOs & Security)

A tabela a seguir especifica os alvos de infraestrutura e os mecanismos arquiteturais garantidores para cada atributo não-funcional.

| Categoria | Alvo Mensurável (SLO / SLA) | Mecanismo Arquitetural de Garantia |
| :--- | :--- | :--- |
| **Disponibilidade** | **SLO**: 99.9% de Uptime mensal.<br>**SLA**: 99.5% de garantia contratual. | Implantação em cluster Kubernetes (EKS) distribuído em 3 Zonas de Disponibilidade (Multi-AZ) com Auto-scaling Horizontal (HPA). |
| **Desempenho & Latência** | **p95 < 150ms** para APIs REST.<br>**p99 < 300ms** em pico de carga. | Caching de camada dupla (Cloudflare CDN para estáticos + Redis Cluster para sessões) e conexões otimizadas via gRPC internamente. |
| **Segurança & Conformidade** | **Zero-Trust & LGPD/GDPR** | Criptografia em trânsito com **mTLS** (Istio Service Mesh), criptografia de disco **AES-256** (KMS) e gerenciamento de segredos via HashiCorp Vault. |
| **Observabilidade** | **MTTD < 2 minutos** (Detecção)<br>**MTTR < 15 minutos** (Recuperação) | Tracing distribuído com **OpenTelemetry**, métricas consolidadas no **Prometheus/Grafana** e alertas centralizados no PagerDuty. |

---

## 2. Diagrama de Implantação de Infraestrutura (C4 Deployment Diagram)

O diagrama abaixo ilustra a topologia de implantação em nuvem pública (AWS) utilizando Kubernetes e serviços gerenciados de banco de dados e mensageria.

```plantuml
@startuml C4_Deployment_PayFlex
!include https://raw.githubusercontent.com/plantuml-stdlib/C4-PlantUML/master/C4_Deployment.puml

TITLE C4 Nível 2 - Topologia de Implantação em Nuvem AWS

Deployment_Node(aws, "AWS Cloud Region (sa-east-1)", "São Paulo") {
    Deployment_Node(cdn, "Cloudflare Edge", "CDN & WAF") {
        Container(waf, "WAF & DDoS Protection", "Cloudflare", "Proteção de borda contra ataques de negação de serviço")
    }

    Deployment_Node(vpc, "VPC (10.0.0.0/16)", "Virtual Private Cloud") {
        Deployment_Node(public_subnet, "Public Subnets (Multi-AZ)", "Sub-redes públicas") {
            Container(alb, "AWS Application Load Balancer", "ALB", "Ingress Controller para o Cluster EKS")
        }

        Deployment_Node(private_app_subnet, "Private App Subnets (Multi-AZ)", "Sub-redes privadas de aplicação") {
            Deployment_Node(eks, "Cluster EKS (Kubernetes)", "Managed K8s Cluster") {
                Container(pod_gateway, "Kong Gateway Pods", "Kong Container", "Auto-scaled: 3 a 10 réplicas")
                Container(pod_onboarding, "Onboarding Service Pods", "Node.js Container", "Auto-scaled: 3 a 15 réplicas")
                Container(pod_accounts, "Account Service Pods", "Java Container", "Auto-scaled: 5 a 20 réplicas")
            }
        }

        Deployment_Node(private_db_subnet, "Private Data Subnets (Multi-AZ)", "Sub-redes privadas de banco de dados") {
            ContainerDb(rds_pg, "AWS RDS PostgreSQL", "Multi-AZ Master + Read Replica", "Armazenamento relacional criptografado")
            ContainerDb(elasticache, "AWS ElastiCache Redis", "Redis Cluster Mode", "Cache de sessões em memória")
            ContainerDb(msk_kafka, "AWS MSK (Managed Kafka)", "3 Broker Nodes", "Barramento de eventos com retenção de 7 dias")
        }
    }
}

Rel(waf, alb, "Roteia tráfego limpo", "HTTPS / 443")
Rel(alb, pod_gateway, "Distribui carga", "HTTP / 8080")
Rel(pod_gateway, pod_onboarding, "Roteia requisições de cadastro", "gRPC")
Rel(pod_gateway, pod_accounts, "Roteia requisições financeiras", "gRPC")

Rel(pod_onboarding, rds_pg, "Persiste dados cadastrais", "SQL / Port 5432")
Rel(pod_accounts, rds_pg, "Persiste dados contábeis", "SQL / Port 5432")
Rel(pod_gateway, elasticache, "Consulta tokens de sessão", "RESP / Port 6379")

Rel(pod_onboarding, msk_kafka, "Publica eventos de onboarding", "Kafka TLS / Port 9094")
Rel(pod_accounts, msk_kafka, "Consome eventos de onboarding", "Kafka TLS / Port 9094")

@enduml
```

---

## 3. Estratégia de CI/CD e Infraestrutura como Código (IaC)

* **Provisionamento de Infraestrutura**: 100% da infraestrutura em nuvem é descrita em scripts **Terraform** armazenados no repositório `infra-payflex-terraform`.
* **Esteira CI/CD**: Pipelines em **GitHub Actions** executam os testes de unidade, análise estática de segurança (SAST via SonarQube) e aplicam implantações automatizadas via **ArgoCD (GitOps)**.

---

✍️ **Aprovadores**:
- **Arquiteto de Tecnologia / Cloud Lead**: Alexandre Lima — *05/12/2026*
- **DevOps / SRE Lead**: Henrique Rocha — *05/12/2026*
