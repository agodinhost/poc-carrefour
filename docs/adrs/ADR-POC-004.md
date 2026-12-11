# ADR-POC-004 — Escolha do Azure Container Apps (ACA) com KEDA para Computação Serverless

* **Projeto**: POC Banco Carrefour — API de Lançamentos
* **Status:** Approved / Accepted
* **Data:** 09/12/2026
* **Autores:** Arquiteto de Soluções — Anaximandro
* **Domínio:** Infraestrutura de Computação, Serverless & Scaling
* **Componentes:** API, CDC Trigger e Worker 

## 1. Contexto e Declaração do Problema

A solução necessita de uma plataforma de execução de contêineres para hospedar o microsserviço de API REST (`api-lancamentos`) e o consumidor assíncrono (`worker-consolidacao`).

Os Requisitos Não-Funcionais (RNFs) exigem:
1. **Suporte a Autoscaling Orientado a Eventos:** O worker deve escalar com base na fila do Service Bus (inclusive *Scale-to-Zero* se a fila estiver vazia em horários sem movimento).
2. **Latência de Dígito Único (< 10ms na escrita):** O ambiente de execução não pode introduzir overhead de rede ou de contenção de CPU/Memória.
3. **Gerenciamento Serverless (Low Ops):** Reduzir a complexidade de manutenção do control plane de Kubernetes.
4. **Eficiência de Custos (FinOps):** Pagamento por uso real (CPU/Memória por segundo) sem nós fixos ociosos.

## 2. Decisão de Arquitetura

Decidimos hospedar ambos os componentes no **Azure Container Apps (ACA)** gerenciado com **KEDA (Kubernetes Event-driven Autoscaling)** e **Envoy Ingress L7**.

## 3. Racional de Defesa Técnica

### 3.1 Por que Azure Container Apps (ACA) e não Azure Kubernetes Service (AKS)?
* **Baixa Complexidade Operacional:** O AKS exige gestão de *Control Plane*, atualização de versão do Kubernetes, configuração manual de *Ingress Controllers* (NGINX/Traefik) e regras de rede complexas. O ACA abstrai o Kubernetes mantendo o padrão OCI/Docker.
* **KEDA Nativo:** O ACA vem com o KEDA integrado nativamente. O `worker-consolidacao` escala de 0 a 10 réplicas medindo o número de mensagens pendentes no Azure Service Bus.
* **FinOps (Scale-to-Zero):** Em ambientes de DEV/HML ou em horários de madrugada sem transações, o ACA reduz as réplicas a zero, reduzindo o custo de computação a $0. No AKS, os nós da VM (*Node Pools*) continuam cobrando 24x7.

### 3.2 Por que ACA e não Azure App Service (Web App for Containers)?
* **Arquitetura Microsserviços e Event-Driven:** O App Service é focado em aplicações web monolíticas/HTTP. Ele não possui integração nativa com KEDA para autoscaling baseado no Service Bus.
* **Comunicação Interna Segura:** O ACA fornece suporte nativo a Dapr / Envoy Ingress privado dentro da mesma VNet Azure, facilitando o isolamento Zero Trust.

## 4. Comparativo de Alternativas Avaliadas

| Critério | Azure Container Apps (Escolha) | Azure Kubernetes Service (AKS) | Azure App Service |
| :--- | :--- | :--- | :--- |
| **Autoscaling por Fila (KEDA)** | **Nativo (Scale-to-Zero)** | Requer Instalação do KEDA Operator | Não suportado (Apenas CPU/RAM) |
| **Overhead de Gestão (SRE)** | **Muito Baixo (Serverless)** | Alto (Clusters/Node Pools/K8s) | Baixo |
| **FinOps (Custo Ocioso)** | **Próximo de zero em Scale-to-Zero** | Alto (Nós fixos rodando 24x7) | Médio (Instância Fixa) |
| **Tempo de Implantação** | **Minutos (Container Apps CLI)** | Horas (Provisionamento AKS) | Minutos |

## 5. Consequências e Mitigações

* **Cold Start no Scale-to-Zero:** Para a API de produção (`api-lancamentos`), é mantido um mínimo de 2 réplicas ativas (`minReplicas = 2`) para garantir zero cold start nas escritas (< 10ms). Para o `worker-consolidacao`, permite-se scale-to-zero em ambiente de DEV.
