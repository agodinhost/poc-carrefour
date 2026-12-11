# ADR-POC-003 — Escolha do Azure Service Bus como Enterprise Message Broker

* **Projeto**: POC Banco Carrefour — API de Lançamentos
* **Status:** Approved / Accepted
* **Data:** 09/12/2026
* **Autores:** Arquiteto de Soluções — Anaximandro
* **Domínio:** Arquitetura de Mensageria e Integração Assíncrona (EDA / CQRS)
* **Caso de Uso Relacionado:** UC01 (Disparo de Evento), UC03 (Consolidação de Saldo) e UC05 (Reconciliação DLQ)

## 1. Contexto e Declaração do Problema

No desenho da API de Lançamentos da **POC do Banco Carrefour**, adotamos o padrão **CQRS (Command Query Responsibility Segregation)** e **EDA (Event-Driven Architecture)** para desacoplar a gravação imutável de lançamentos (*Write Side*) do processamento de saldos consolidados (*Read Side*).

Para garantir o funcionamento resiliente dessa arquitetura assíncrona, necessitamos de um componente de mensageria intermediário que atenda aos seguintes requisitos críticos:

1. **Garantia de Entrega e Processamento (*At-Least-Once Delivery*):** Nenhuma transação financeira publicada pelo Change Feed pode ser perdida.
2. **Suporte Nativo a Dead Letter Queue (DLQ):** Mensagens que apresentarem falhas de processamento recorrentes devem ser isoladas em uma fila de exceção para batimento e reconciliação contábil (**UC05**).
3. **Mecanismo de *Competing Consumers* e Reconhecimento Granular:** Múltiplas instâncias do `worker-consolidacao` devem consumir mensagens concorrentemente com suporte a confirmações individuais (*Complete*, *Abandon* e *Dead-Letter*).
4. **Integração com Autoscaling KEDA:** Capacidade de escalar o `worker-consolidacao` de 0 a N réplicas com base no tamanho do *backlog* da fila.
5. **Simplicidade Operacional e FinOps (PaaS Gerenciado):** Eliminar o overhead de gestão de infraestrutura de clusters sem custos mínimos proibitivos.

## 2. Decisão de Arquitetura

Decidimos adotar o **Azure Service Bus (Tópico e Assinaturas / Tópicos & Subscriptions)** como o barramento corporativo de mensageria (*Message Broker*) oficial da solução.

## 3. Racional de Defesa Técnica

### 3.1 Por que Message Broker (Service Bus) e não Event Streaming (Kafka / Event Hubs)?
* **Nível de Confirmação por Mensagem:** Em sistemas de streaming como Kafka ou Azure Event Hubs, a confirmação de leitura ocorre por *Offset* da partição. Se a mensagem #10 falha, não é possível dar NACK isoladamente para ela sem travar o processamento ou reprocessar o bloco inteiro. No Azure Service Bus, a confirmação é **individual por mensagem** (*Complete*, *Abandon* e *Dead-Letter*).
* **Dead Letter Queue (DLQ) Nativa:** O Service Bus possui suporte nativo a DLQs com *Poison Message Handling* automático após N tentativas (configurado para 5). No Kafka, a implementação de DLQ exige tópicos customizados e lógica complexa no consumidor.
* **Semântica de Negócio:** O volume alvo da POC é de 50 req/s de leitura e picos operacionais de escrita. O Service Bus é otimizado para transações e comandos de negócios distribuídos, enquanto Kafka/Event Hubs são voltados para volumetria massiva de telemetria/logs (milhões de eventos/segundo).

### 3.2 Suporte Completo à Reconciliação Contábil (UC05)
O **UC05 (Reconciliação e Reprocessamento de Pendências)** exige que mensagens com falha fiquem retidas com preservação do conteúdo e do motivo da falha (*Dead-Letter Reason*). O Azure Service Bus armazena esses metadados nativamente, permitindo que o job de auditoria faça o batimento contra o container `Lancamentos` e re-injete os saldos corrigidos sem perda de dados.

### 3.3 Protocolo Padrão AMQP 1.0 & Zero Lock-in
O Service Bus utiliza o protocolo padrão de mercado **AMQP 1.0** (*Advanced Message Queuing Protocol*). No ambiente local com **Podman**, utilizamos o emulador `servicebus-emulator` rodando sobre AMQP, garantindo que o código em Java (Spring Cloud Azure) funcione de forma idêntica em desenvolvimento local e na nuvem Azure.

## 4. Comparativo de Alternativas Avaliadas

| Critério | Azure Service Bus (Escolha) | Azure Event Hubs / Kafka | RabbitMQ (IaaS/Container) | Redis Pub/Sub |
| :--- | :--- | :--- | :--- | :--- |
| **Tipo de Mensageria** | Enterprise Message Broker | Event Streaming Platform | AMQP Message Broker | In-Memory Pub/Sub |
| **Confirmação Por Mensagem** | **Sim (ACK/NACK por item)** | Não (Por Partition Offset) | Sim (Basic ACK/NACK) | Não (Fire and forget) |
| **Dead Letter Queue (DLQ)** | **Nativa (Zero Código)** | Requer Tópico Customizado | Nativa (DLX / DLQ) | Não possui |
| **Persistência / Resiliência** | **Gravada em Disco (Durable)** | Gravada em Log (Durable) | Configurável (Disk/Memory) | Volátil (Memória RAM) |
| **Gestão Operacional (SRE)** | **100% PaaS Gerenciado** | 100% PaaS Gerenciado | Requer Gestão de Cluster | Requer Gestão de Cluster |
| **Autoscaling com KEDA** | **Nativo (Queue Length)** | Nativo (Partition Unprocessed) | Nativo (Queue Length) | Limitado |
| **Custo Inicial / FinOps** | **Baixo (Standard / Serverless)**| Alto (Dedicated, a partir de ~$3.000/mês) | Médio (Custo de VMs) | Médio (Custo de Redis) |

## 5. Teoremas e Garantias Arquiteturais

* **Garantia de Entrega:** *At-Least-Once Delivery*. O consumidor deve ser idempotente (checado no worker).
* **Preservação de Contexto:** Propagação nativa do cabeçalho `X-Correlation-Id` nas propriedades da mensagem de lançamento, mantendo a rastreabilidade E2E exigida pelo SRE.

## 6. Consequências e Compromissos (*Trade-Offs*)

* **Pontos Positivos:**
  * Desacoplamento perfeito entre escrita e consolidação.
  * Suporte nativo ao **UC05** (DLQ e Reconciliação).
  * Autoscaling de 0 a N instâncias via KEDA no Azure Container Apps.
  * Baixo custo FinOps para a volumetria da POC.
* **Pontos de Atenção & Mitigações:**
  * *Risco de Mensagens Duplicadas:* Mitigado pela chave de idempotência injetada nos lançamentos gravados no Cosmos DB.
  * *Tamanho Máximo da Mensagem:* Limitado a 256 KB (Standard) ou 100 MB (Premium). Mitigado, pois o evento transporta apenas os atributos essenciais (JSON < 2 KB).
