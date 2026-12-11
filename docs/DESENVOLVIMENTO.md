# Guia do Desenvolvedor — POC Banco Carrefour (`poc-banco-carrefour`)

Este repositório contém a implementação da **API de Lançamentos da POC do Banco Carrefour**. Este documento é o guia prático para engenheiros de software e desenvolvedores configurarem o ambiente local, executarem builds, rodarem testes e contribuírem utilizando as convenções da equipe.

## 1. Visão Rápida da Aplicação

* **Linguagem / Framework**: Java 17+ / Spring Boot 3.x
* **Gerenciador de Build**: **Gradle** (via `./gradlew` Wrapper)
* **Contêineres / Emuladores**: **Podman** e **Podman Compose**
* **Arquitetura**: CQRS Lógico + Event-Driven Architecture (EDA)
* **Microsserviço de API**: `api-lancamentos` (Porta `8080`)
* **Worker Assíncrono**: `worker-consolidacao` (Background Service)
* **Estratégia de Branches**: **GitFlow**
* **Versionamento**: **SemVer (Semantic Versioning 2.0.0)**

## 2. Pré-requisitos do Ambiente Local

Antes de começar, certifique-se de ter instalado em sua estação de trabalho:

* **JDK 17** ou superior (`java -version`)
* **Podman** (v4.5+) e **Podman Compose** (`podman compose version` / `podman --version`)
* **k6 v0.45+** (Opcional, para testes de carga locais — `k6 version`)
* **IDE Recomendada**: IntelliJ IDEA / VS Code com plugins para Spring Boot e Lombok.

> **Nota sobre Podman**: Não é necessário ter o Docker ou Docker Desktop instalado. Usamos o **Podman** de forma rootless para execução segura de contêineres e dos emuladores Azure.

## 3. Execução do Ambiente Local (Quick Start)

Para subir o ambiente completo (API + Worker + Emulador Azure Cosmos DB + Emulador Azure Service Bus + Storage Local):

### Passo 1: Subir os Contêineres de Infraestrutura via Podman Compose
```bash
# Sobe os emuladores da Azure e infraestrutura local em background
podman compose up -d

# Verificar se os contêineres estão rodando
podman ps
```

> **Atenção**: O emulador do Azure Cosmos DB (`azure-cosmos-emulator`) leva cerca de 45 a 60 segundos para inicializar a porta `8081` e disponibilizar a base NoSQL `FluxoDeCaixaDB`.

### Passo 2: Executar a Aplicação com Gradle Wrapper
```bash
# Executar a aplicação Spring Boot no perfil 'local'
./gradlew bootRun --args='--spring.profiles.active=local'
```

### Passo 3: Validar a Aplicação
* **Health Check (Actuator)**: `http://localhost:8080/actuator/health`
* **Registrar Lançamento (POST)**: `http://localhost:8080/v1/lancamentos`
* **Consultar Saldo Consolidado (GET)**: `http://localhost:8080/v1/saldos/consolidado?comercianteId=merchant-123&data=2026-12-08`

## 4. Instruções Mais Comuns de Build e Testes (Gradle)

Utilizamos o Gradle Wrapper (`./gradlew`) para garantir paridade total entre a máquina do desenvolvedor e o CI/CD no GitHub Actions.

### 4.1 Comandos Principais do Gradle

| Operação | Comando Gradle | Descrição |
| :--- | :--- | :--- |
| **Limpar Build** | `./gradlew clean` | Remove a pasta `build/` e artefatos anteriores. |
| **Compilar** | `./gradlew classes` | Compila o código-fonte das classes principais. |
| **Build Completo** | `./gradlew build` | Limpa, compila, executa a suíte de testes e gera o JAR. |
| **Gerar JAR da Aplicação** | `./gradlew bootJar` | Cria o artefato executável Spring Boot em `build/libs/`. |
| **Rodar Aplicação Local** | `./gradlew bootRun` | Sobe a aplicação em modo de desenvolvimento. |

### 4.2 Execução de Testes Automatizados

| Tipo de Teste | Comando Gradle | Finalidade |
| :--- | :--- | :--- |
| **Todos os Testes** | `./gradlew test` | Executa toda a suíte de testes de unidade e integração. |
| **Testes de Unidade** | `./gradlew test --tests "*UnitTest*"` | Roda apenas os testes unitários de agregados DDD (`BigDecimal`). |
| **Testes de Arquitetura** | `./gradlew test --tests "*ArchitectureCompliance*"` | Valida com **ArchUnit** se as regras de CQRS e DDD estão preservadas. |
| **Relatório de Cobertura** | `./gradlew jacocoTestReport` | Gera o relatório de cobertura Jacoco em `build/reports/jacoco/`. |

### 4.3 Testes de Carga com k6 (Quality Gate: 50 req/s)
Para simular a carga exigida de **50 req/s** no saldo consolidado com latência < 50ms:
```bash
# Executar o teste de carga k6 contra a aplicação local
k6 run script-teste-carga-k6.js
```

## 5. Convenção de Branches e GitFlow

Adotamos estritamente o modelo de fluxo de ramificação **GitFlow**.

```text
  main (v1.0.0) ───────────────●───────────────────────────● (v1.1.0)
                                ▲                           ▲
  release/v1.1.0 ───────────────┼─────────────●─────────────┘
                                │             │
  develop ──────●───────────────┴──●──────────┼──────────────►
                │                  │          │
  feature/* ────└─●─────────●──────┘          │
                    (feature/FLX-01)          │
  hotfix/* ───────────────────────────────────┴──●──────────► (v1.0.1)
```

### Estrutura de Branches
* **`main`**: Código em produção ou pronto para release. Cada commit gera uma **tag SemVer**.
* **`develop`**: Branch de integração contínua para próximas entregas.
* **`feature/<id>-descricao`**: Funcionalidades novas partindo de `develop` (ex: `feature/FLX-101-idempotencia`).
* **`release/v<X.Y.Z>`**: Preparação para publicação em produção partindo de `develop`.
* **`hotfix/v<X.Y.Z>`**: Correções emergenciais em produção partindo de `main`.

### Fluxo de Trabalho do Desenvolvedor
1. Crie sua branch a partir de `develop`:
   ```bash
   git checkout develop
   git pull origin develop
   git checkout -b feature/FLX-102-api-lancamentos
   ```
2. Desenvolva e execute os testes locais (`./gradlew test`).
3. Commit seguindo a convenção **Conventional Commits**:
   * `feat: adiciona validação de idempotência no endpoint de lançamentos`
   * `fix: corrige cálculo de saldo negativo em BigDecimal`
   * `test: adiciona teste de arquitetura ArchUnit para agregados`
4. Abra um **Pull Request (PR)** apontando para a branch `develop`.
5. O PR aciona o GitHub Actions que roda `./gradlew check` + `k6 load test`.

## 6. Padrão de Versionamento (SemVer)

O versionamento segue o padrão **Semantic Versioning 2.0.0 (`MAJOR.MINOR.PATCH`)**:

$$\text{Versão} = \mathbf{MAJOR}.\mathbf{MINOR}.\mathbf{PATCH}$$

* **`MAJOR` (ex: `2.0.0`)**: Mudanças incompatíveis na API REST ou quebras de contrato (Breaking Changes).
* **`MINOR` (ex: `1.1.0`)**: Adição de novas funcionalidades compatíveis com versões anteriores.
* **`PATCH` (ex: `1.0.1`)**: Correção de bugs em produção de forma transparente.

*Exemplo de Tags Git*: `v1.0.0`, `v1.1.0-RC1`, `v1.0.1`.

## 7. Variáveis de Ambiente Locais (`application-local.yml`)

As variáveis para execução local em desenvolvimento estão pré-configuradas para os emuladores Podman:

| Variável | Valor Padrão Local | Descrição |
| :--- | :--- | :--- |
| `SPRING_PROFILES_ACTIVE` | `local` | Ativa as configurações para o ambiente de desenvolvimento. |
| `COSMOS_ENDPOINT` | `https://localhost:8081` | Endpoint do `azure-cosmos-emulator`. |
| `SERVICEBUS_NAMESPACE` | `localhost:5672` | Endpoint AMQP do `servicebus-emulator`. |
| `KEYVAULT_URI` | *Desativado em Dev* | Desativa busca remota no Key Vault (usa mocks locais). |

## 8. Comandos Úteis com Podman

```bash
# Visualizar logs da infraestrutura em tempo real
podman compose logs -f

# Reiniciar um contêiner específico
podman compose restart azure-cosmos-emulator

# Parar o ambiente local
podman compose down

# Limpar volumes e contêineres locais
podman compose down -v
```

## 9. Histórico de Alterações

| Data | Versão | Autor | Alteração | Ticket |
| ---- | ------ | ----- | --------- | ------ |
| 2026-12-08 | 1.0 | Equipe de Arquitetura de Soluções | atualização da stack | OPS-101 |