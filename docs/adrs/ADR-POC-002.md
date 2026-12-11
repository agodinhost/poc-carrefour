# ADR-POC-002 — Adoção do Padrão Transactional Outbox via Cosmos DB Change Feed

* **Projeto**: POC Banco Carrefour — API de Lançamentos
* **Status:** Approved / Accepted
* **Data:** 09/12/2026
* **Autores:** Arquiteto de Soluções — Anaximandro
* **Contexto do Projeto** | API de Lançamentos da POC do Banco Carrefour |
* **Decisão Relacionada** | `ADR-POC-001` (Adoção do Azure Cosmos DB Serverless) |

## 1. Contexto e Declaração do Problema

No desenho da solução da API de Lançamentos da **POC do Banco Carrefour**, adotou-se o padrão **CQRS (Command Query Responsibility Segregation)** e **EDA (Event-Driven Architecture)** para separar o microsserviço de escrita (`api-lancamentos`) do processador de consolidação de saldo (`worker-consolidacao`).

Quando o cliente efetua uma requisição de escrita (`POST /v1/lancamentos`), o sistema precisa realizar duas ações fundamentais:
1. Persistir o lançamento de forma imutável no banco de dados operacional.
2. Publicar o evento `LancamentoRealizadoEvent` no barramento de mensageria (Azure Service Bus) para permitir a atualização assíncrona do saldo consolidado.

### O Problema da Dupla Escrita (*Dual-Write Problem*)
Se a aplicação tentar executar essas duas operações de forma sequencial e direta no código-fonte (ex: `banco.salvar()` seguido de `serviceBus.publicar()`), surgem cenários de falha catastróficos:
* **Falha no Barramento pós-Gravação:** O lançamento é gravado no banco NoSQL, mas a conexão com o Service Bus falha ou a aplicação sofre um *crash*. O evento é perdido, gerando **divergência contábil permanente** entre o diário de lançamentos e o saldo consolidado.
* **Falha no Banco pós-Publicação:** Se a ordem for invertida e a mensagem for publicada antes, mas o banco falhar, o worker acumulará um saldo de uma transação que nunca existiu.
* **Protocolos 2PC / XA:** Tentar coordenar uma transação distribuída de duas fases (*Two-Phase Commit*) entre um banco de dados NoSQL e um broker de mensageria introduz altíssima latência, reduz a disponibilidade e não é suportado nativamente em arquiteturas *Cloud-Native Serverless*.

Além disso, o Requisito Não-Funcional (RNF) mais crítico exige que **a gravação de lançamentos no PDV continue operando em < 10ms, mesmo se o barramento de mensagens ou o worker estiverem indisponíveis**.

## 2. Decisão de Arquitetura

Decidiu-se adotar o padrão arquitetural **Transactional Outbox**, implementado nativamente através do recurso de **Cosmos DB Change Feed** integrado ao **Azure Functions (Change Feed Trigger)**.

```
 [ Cliente / PDV ]
        │
        ▼ (POST /v1/lancamentos - < 10ms)
 [ api-lancamentos ]
        │
        ▼ (1. Single Point Write imutável)
 [ Azure Cosmos DB: container 'Lancamentos' ]
        │
        ▼ (2. Change Feed CDC - Log de Outbox Nativo / Zero RU)
 [ Azure Function: Change Feed Trigger (Outbox Relayer) ]
        │
        ▼ (3. Publicação AMQP com At-Least-Once Delivery)
 [ Azure Service Bus: Topic 'lancamentos-realizados' ]
        │
        ▼ (4. Consumo Assíncrono Idempotente)
 [ worker-consolidacao ]
```

### Detalhes da Implementação:
1. **Cosmos DB Change Feed como Log de Outbox Nativo:** Em vez de criar uma tabela `Outbox` separada e realizar inserções em lote, aproveita-se o log de transações nativo do Cosmos DB (*Change Feed*). Toda gravação no container `Lancamentos` é automaticamente adicionada ao Change Feed com garantia de ordenação por chave de partição (`comercianteId`).
2. **Deslocamento do Overhead de E/S:** A gravação física do documento no Cosmos DB atua simultaneamente como a gravação da entidade e o registro no Outbox, sem exigência de RUs adicionais ou tabelas auxiliares.
3. **Outbox Relayer (Azure Function Trigger):** Uma função reativa lê continuamente o Change Feed sem consumo de RUs adicionais e repassa os eventos para o tópico do Azure Service Bus.
4. **Garantia de Entrega *At-Least-Once*:** A Azure Function gerencia o ponteiro de leitura no *Lease Container*. Caso a publicação no Service Bus falhe, o ponteiro não avança e a função re-tenta o envio até obter a confirmação (ACK) do barramento.

## 3. Racional de Defesa Técnica

### 3.1 Eliminação do Dual-Write e Garantia de Zero Perda de Eventos
A gravação no Cosmos DB é a **única operação síncrona** realizada pela `api-lancamentos`. Uma vez gravado o documento, o Change Feed garante atomicidade: o evento *será* capturado e publicado, eliminando a possibilidade de transações salvas sem evento correspondente.

### 3.2 Isolamento Total contra Indisponibilidade do Barramento (Resiliência)
Se o Azure Service Bus sofrer uma indisponibilidade temporária ou manutenção:
* O microsserviço `api-lancamentos` **continua respondendo `HTTP 201 Created` aos comerciantes em < 10ms**.
* O Change Feed do Cosmos DB retém os logs com segurança.
* Quando o Service Bus restabelece a conexão, a Azure Function drena o *backlog* acumulado e entrega todos os eventos pendentes sem perda de dados.

### 3.3 Alta Performance e Custo Zero de RU no Outbox
Em bancos relacionais, o Transactional Outbox exige `INSERT` na tabela `Outbox` + `DELETE/UPDATE` pós-envio, gerando acoplamento de E/S e contenção de locks. No Cosmos DB:
* Não há tabela `Outbox` para gerenciar ou limpar.
* O Change Feed é um mecanismo de infraestrutura de leitura secundária que **não consome RUs de gravação** da aplicação.

### 3.4 Preservação da Ordenação Cronológica por Comerciante
O Change Feed garante que as alterações de uma mesma chave de partição (`partitionKey = comercianteId`) sejam entregues na ordem exata em que foram gravadas, permitindo que o `worker-consolidacao` processe o saldo acumulado de forma estritamente cronológica.

## 4. Opções Consideradas e Rejeitadas

| Abordagem Considerada | Razão para Rejeição |
| :--- | :--- |
| **Dual Write Direto no Código-Fonte** | **Alta Insegurança:** Se o Service Bus falhar após o save no banco, o dado fica inconsistente sem chance de recuperação automática. Violaria o RNF de resiliência. |
| **Two-Phase Commit (2PC / XA)** | **Alta Latência & Complexidade:** Exige locks distribuídos síncronos. Incompatível com a meta de latência < 10ms e não suportado nativamente na nuvem Serverless. |
| **Tabela Outbox SQL + Polling Job / Debezium** | **Overhead Desnecessário:** Exigiria gerenciar um processo adicional de polling ou Debezium, além de custos de armazenamento e I/O adicionais no banco. |

## 5. Teoremas e Padrões Relacionados

* **Teorema CAP / PACELC:** O Transactional Outbox é o pilar que viabiliza o modelo **AP (Alta Disponibilidade + Tolerância a Partições)** da nossa solução. Ele abre mão de consistência síncrona imediata entre escritas e leituras em prol de latência < 10ms e consistência eventual (< 100ms).
* **Consistência Eventual:** A publicação via Outbox assegura que a visão de leitura (`SaldosDiarios`) convergirá exatamente para o estado correto da visão de escrita (`Lancamentos`).

## 6. Consequências e Mitigações

* **Garantia *At-Least-Once* (Entregas Duplicadas):** Em cenários extremos de reinício da Azure Function, o mesmo evento pode ser publicado mais de uma vez no Service Bus.
  * **Mitigação:** O consumidor (`worker-consolidacao`) e a estrutura de dados aplicam **Idempotência Estrita**. A chave de consolidação `id = comercianteId:dataConsolidacao` no Cosmos DB faz com que o `Upsert` seja idempotente e seguro contra re-processamento.
* **Necessidade do Lease Container:** O Change Feed do Cosmos DB exige um container auxiliar de poucos KB (`leases`) para armazenar os marcadores de leitura (*checkpoints*).
  * **Mitigação:** Custo desprezível (frações de centavos/mês no modo Serverless).

## 7. Referências Cruzadas

* **`ARQUITETURA.md`**: Seção 4 (Estratégia da Solução) e Seção 6 (Visão de Runtime - UC01).
* **`ADR-POC-001.md`**: Decisão sobre o uso do Azure Cosmos DB Serverless.
* **`casos-de-uso-sequencia.md`**: Diagrama de Sequência do **UC01** e **UC03**.
* **Richardson, Chris (2018)**: *Microservices Patterns: With examples in Java (Transactional Outbox Pattern)*.
