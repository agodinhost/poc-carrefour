DRAFT, ainda não finalizei
- principais preocupações:
- precisaremos de uma segunda fila para contingência, essa fila ficará inativa.
        - não sei o custo disso, nenhuma mensagem estará trafegando mas ainda assim a fila está no ar - consumindo pacotes de keep alive e algumas sujeiras.
- nessa fila de contingência irei precisar fazer deploy da trigger de CDC.
- precisarei do worker também.
- são duas az functions, inativas, com custo ZERO.
        - apenas cuidado com o tempo de startup na primeira execução (se não estiver no plano premium é hot spot, ativada apenas sob demanda).
- esse approach me parece mais barato e simples.


# Estratégia de DRP para Arquitetura Event-Driven com Cosmos DB

## Consideração Inicial

O DRP não deve focar apenas no Cosmos DB.

Como a arquitetura é orientada a eventos (event-driven), o objetivo é garantir a sobrevivência e recuperação de todo o fluxo:

```text
API de Lançamentos
        v
CosmosDB (Lançamentos)
        v
Change Feed
        v
Service Bus
        v
Azure Function
        v
CosmosDB (Saldo Diário)
```
## Definição do Source of Truth

Considerando a arquitetura apresentada:

```text
Container Lançamentos
```

é o registro oficial (Source of Truth).

Enquanto:

```text
Container SaldoDiario
```

é uma projeção materializada (Read Model).

Portanto:

```text
Lançamentos = Fonte da Verdade
SaldoDiario = Dado Derivado
```

## Implicações para DRP

### Prioridade 1

Garantir a sobrevivência e recuperação do container de lançamentos.

### Prioridade 2

Garantir a reconstrução do saldo diário.

Como o saldo é derivado dos lançamentos, ele pode ser recalculado:

```text
Lançamentos
      v
Reprocessamento
      v
Saldo Diário
```

Assim, o saldo não precisa necessariamente receber o mesmo nível de proteção exigido para os lançamentos.

## Estratégia Recomendada

### Nível 1 - Disaster Recovery Regional

Utilizar Cosmos DB Multi-Region:
```text
Cosmos Account

Brasil South (write)
     |
East US (failover)
```

Aplicado para:
- Container de Lançamentos
- Container de Saldo Diário

Objetivo:
- Sobreviver à perda de uma região Azure.
- Minimizar indisponibilidade.

### Nível 2 - Continuous Backup

Habilitar:
```text
Continuous Backup
```

A principal ameaça normalmente não é a perda de região, mas sim:
- Exclusão acidental.
- Bug de aplicação.
- Corrupção lógica dos dados.

Exemplos:
```sql
DELETE *
```

ou

```sql
UPDATE saldo = 0
```

A replicação geográfica não protege desses eventos, pois a alteração é replicada para todas as regiões.

**Por isso o Continuous Backup é essencial.**

### Nível 3 - Proteção do Service Bus

Fluxo atual:

```text
Change Feed
      |
      v
Service Bus
      |
      v
Azure Function
```

Caso o Service Bus seja perdido:
- Mensagens podem deixar de ser processadas.
- O saldo diário pode ficar inconsistente.

Alternativas:
- Geo Disaster Recovery do Service Bus.
- Namespace secundário preparado para failover.
- Estratégia de reconstrução baseada no Change Feed.

## Pergunta Fundamental para o DRP

A principal validação arquitetural é:
> Se todas as mensagens pendentes do Service Bus forem perdidas, é possível reconstruir completamente o saldo apenas a partir dos lançamentos?

Se a resposta for: SIM
> então a arquitetura já possui um nível bom de resiliência.

## Arquitetura Recomendada para DRP

```text
REGIÃO PRIMÁRIA

API Java
    |
    v
Cosmos (Lançamentos)
    |
    +-- Change Feed
            |
            v
Service Bus
            |
            v
Azure Function
            |
            v
Cosmos (Saldo Diário)

---------------------------------------------REGIÃO SECUNDÁRIA

Cosmos DB replicado
Azure Function implantada
Service Bus DR
```

## Princípio Arquitetural

A recomendação central é:

```text
Lançamentos = Source of Truth
Saldo = Cache / Projeção
```

## Estratégia Recomendada

### RPO

```text
Próximo de zero
```

para os lançamentos.

### RTO

```text
5 a 15 minutos
```

dependendo da estratégia de failover.

### Cosmos DB

- Multi-Region
- Automatic Failover
- Continuous Backup

### Service Bus

- Geo Disaster Recovery
- Ou namespace secundário preparado

### Azure Function

- Implantada nas duas regiões
- Ativação durante o failover

### Saldo Diário

Considerado reconstruível:

```text
Replay dos lançamentos
       |
       v
Recalcular saldo
```

## Conclusão

A maior preocupação em um sistema financeiro baseado em eventos normalmente não é a perda do Cosmos DB.

O principal objetivo do DRP deve ser garantir que qualquer saldo diário possa ser integralmente reconstruído a partir do histórico de lançamentos.

Quando os lançamentos são tratados como fonte oficial da verdade e o saldo diário é apenas uma projeção derivada, a arquitetura torna-se muito mais resiliente, auditável e simples de recuperar em cenários de falha operacional, corrupção lógica de dados ou desastre regional.

## 5. Histórico de Alterações

| Data | Versão | Autor | Alteração | Ticket |
| ---- | ------ | ----- | --------- | ------ |
| 2026-12-08 | 1.0 | Equipe de Arquitetura de Soluções | revisão final | OPS-101 |