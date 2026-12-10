# Exemplo de Artefato: ADR / RFC (Fases G & H)

> **Caminho no Repositório**: `/docs/arc42/09_decisoes_arquiteturais/adr-001-adocao-kafka-mensageria.md`  
> **Mapeamento arc42**: Seção 9 (Decisões Arquiteturais)  
> **Status**: Accepted (Aprovado via Pull Request)

---

# ADR-001: Adoção do Apache Kafka como Barramento de Mensageria Assíncrona

* **Status**: `Accepted` *(Anteriormente `Proposed` durante a etapa de RFC)*
* **Data da Decisão**: 2026-12-03
* **Autor(es)**: Carlos Eduardo (Arquiteto de Soluções), Lucas Nogueira (Tech Lead)
* **Revisores / RFC PR**: Pull Request #15 - RFC: Escolha do Barramento de Mensageria

---

## 1. Contexto e Problema de Negócio

Durante o processo de onboarding e criação de contas da plataforma **PayFlex**, diversas etapas exigem execução assíncrona desacoplada — como a notificação de aprovação cadastral, a criação da conta bancária no core legado e a geração de chaves de pagamento.

O modelo síncrono HTTP/REST direto entre os microsserviços causava alto acoplamento, aumentando o tempo de resposta percebido pelo aplicativo mobile para mais de 12 segundos e gerando falhas em cascata quando o core bancário estava sob alta carga.

---

## 2. Opções / Alternativas Consideradas

### Opção 1: Apache Kafka
* **Prós**: Alta vazão, retenção durável de eventos (*event replay*), ordenação garantida por partição, ecossistema maduro para arquiteturas orientadas a eventos.
* **Contras**: Maior complexidade operacional e custo fixo de infraestrutura.

### Opção 2: RabbitMQ
* **Prós**: Simplicidade de configuração, roteamento flexível por chaves, baixo consumo de recursos para volumes menores.
* **Contras**: Dificuldade na retenção e reprocessamento histórico de eventos em massa (*event replay*).

---

## 3. Decisão Escolhida

Decidimos adotar o **Apache Kafka** como o barramento oficial de eventos assíncronos da plataforma PayFlex.

### Justificativa da Escolha:
1. **Capacidade de Event Replay**: Em caso de indisponibilidade do core bancário legado, os eventos de `ClienteCadastradoEvent` permanecem retidos no Kafka e podem ser reprocessados sem perda de dados.
2. **Desacoplamento de Domínios**: Novos serviços leitores (ex: Notificações Push, Motor de Analytics) podem consumir os eventos publicados sem impactar o serviço de Onboarding.
3. **Padronização**: Alinhamento com a diretriz corporativa de arquitetura orientada a eventos.

---

## 4. Consequências e Trade-Offs

### Positivas (+):
* Redução do tempo de resposta da API de onboarding de 12s para **< 800ms** (processamento assíncrono).
* Garantia de entrega e capacidade de reprocessamento histórico de eventos por até 7 dias.
* Isolamento total contra falhas de microsserviços a montante.

### Negativas / Riscos (-):
* Complexidade adicional na gestão de filas de mensagens com erro (*Dead Letter Queues*).
* Necessidade de treinamento dos desenvolvedores na escrita de consumidores idempotentes.

---

## 5. Histórico da RFC & Discussão do Pull Request

* **2026-12-01**: RFC aberta no Pull Request #15 como `Proposed`.
* **2026-12-02**: Questionamento da equipe de segurança sobre criptografia em trânsito — resolvido adicionando exigência de mTLS nos brokers Kafka.
* **2026-12-03**: Aprovado por 4 revisores técnicos e mesclado na branch principal como `Accepted`.
