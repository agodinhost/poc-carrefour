# Exemplo de Artefato: Arquitetura de Aplicações e Dados (Fase C)

> **Projeto**: Plataforma Digital de Onboarding e Pagamentos (PayFlex)  
> **Versão**: v1.0  
> **Status**: Aprovado pelo Arquiteto de Soluções e Arquiteto de Dados  
> **Mapeamento arc42**: Seção 5 (Visão de Blocos) & Seção 6 (Visão de Runtime)

---

## 1. Visão de Contêineres de Aplicação (C4 Model - Nível 2)

O diagrama de contêineres descreve a arquitetura lógica de software, destacando a separação entre a camada de apresentação mobile, o gateway de entrada, os microsserviços de domínio e os repositórios de persistência.

```plantuml
@startuml C4_Containers_PayFlex
!include https://raw.githubusercontent.com/plantuml-stdlib/C4-PlantUML/master/C4_Container.puml

TITLE C4 Nível 2 - Visão de Contêineres da Plataforma PayFlex

Person(cliente, "Cliente Final", "Acessa via aplicativo Android/iOS")

System_Boundary(payflex_boundary, "Plataforma PayFlex") {
    Container(mobile_app, "PayFlex App", "React Native / Flutter", "Interface mobile para onboarding e movimentação de conta")
    Container(api_gateway, "API Gateway & Auth", "Kong Gateway / Spring Cloud", "Autenticação OAuth2/OIDC, Rate Limiting e Roteamento")
    
    Container(onboarding_service, "Onboarding Service", "Node.js / TypeScript", "Gerencia o estado e o fluxo do cadastro de novos clientes")
    Container(risk_service, "Risk & Antifraud Service", "Python / FastAPI", "Executa modelos de ML para score de risco e biometria")
    Container(account_service, "Account Service", "Java / Spring Boot", "Gerencia contas de pagamento, saldos e chaves")
    
    ContainerDb(db_onboarding, "Onboarding DB", "PostgreSQL", "Armazena dados cadastrais temporários e documentos")
    ContainerDb(db_accounts, "Core Accounts DB", "PostgreSQL (Multi-Region)", "Armazena dados de contas ativas e registros contábeis")
    ContainerDb(cache_redis, "Session Cache", "Redis Cluster", "Cache de tokens JWT, sessões ativas e limites cadastrais")
    
    Container(event_bus, "Event Bus", "Apache Kafka", "Barramento de eventos assíncronos de onboarding e pagamentos")
}

System_Ext(biometria_saas, "Provedor Biométrico SaaS", "Validação de Liveness e OCR")

Rel(cliente, mobile_app, "Interage com", "HTTPS")
Rel(mobile_app, api_gateway, "Consome APIs REST", "HTTPS / JSON")

Rel(api_gateway, onboarding_service, "Roteia requisições de cadastro", "HTTP / gRPC")
Rel(api_gateway, account_service, "Roteia requisições financeiras", "HTTP / gRPC")

Rel(onboarding_service, risk_service, "Solicita avaliação de score", "gRPC")
Rel(risk_service, biometria_saas, "Envia payload biométrico", "REST / TLS")

Rel(onboarding_service, db_onboarding, "Lê/Escreve cadastros", "SQL")
Rel(account_service, db_accounts, "Lê/Escreve contas e lançamentos", "SQL")
Rel(api_gateway, cache_redis, "Valida sessões e tokens", "RESP")

Rel(onboarding_service, event_bus, "Publica evento 'ClienteAprovado'", "Kafka Protocol")
Rel(account_service, event_bus, "Consome evento e cria conta", "Kafka Protocol")

@uml
```

---

## 2. Visão Dinâmica de Runtime (UML Sequence Diagram)

O diagrama de sequência UML especifica o fluxo dinâmico assíncrono durante a aprovação de cadastro e criação automática de conta.

```plantuml
@startuml UML_Sequence_Onboarding
autonumber
actor Cliente
participant "Mobile App" as App
participant "API Gateway" as GW
participant "Onboarding Service" as Onb
participant "Risk Service" as Risk
participant "Kafka Event Bus" as Bus
participant "Account Service" as Acc

Cliente -> App: Submete CNH e Selfie
App -> GW: POST /v1/onboarding/documentos
GW -> Onb: ValidarENotificar(payload)
Onb -> Risk: AvaliarRiscoEBiometria(biometriaData)
Risk --> Onb: ScoreAprovado (Score: 92)

Onb -> Onb: AtualizarStatus("APROVADO")
Onb -> Bus: PublicarEvento("ClienteCadastradoEvent")
Onb --> GW: 202 Accepted (Em Processamento)
GW --> App: Exibir "Sua conta está sendo criada!"

Bus -> Acc: Consumir("ClienteCadastradoEvent")
Acc -> Acc: CriarContaBancariaEChavePix()
Acc -> Bus: PublicarEvento("ContaCriadaEvent")

Bus -> App: Push Notification ("Conta Pronta para Uso!")
@enduml
```

---

## 3. Arquitetura de Dados e Modelo de Domínio (DDD Aggregates)

### 3.1 Agregados do Domínio de Onboarding e Contas

```text
[ Agregado: PropostaOnboarding ]
├── PropostaID (UUID - PK)
├── CPF (String - Unique)
├── NomeCompleto (String)
├── StatusProposta (Enum: EM_ANALISE, APROVADA, REJEITADA)
├── ScoreRisco (Decimal)
└── Documentos (List<Documento>)
    ├── TipoDocumento (Enum: CNH, RG)
    └── UrlBucketS3 (String)

[ Agregado: ContaPagamento ]
├── ContaID (UUID - PK)
├── ClienteID (UUID - FK)
├── NumeroConta (String)
├── Agencia (String)
├── SaldoAtual (Decimal)
└── DataAbertura (Timestamp)
```

---

✍️ **Aprovadores**:
- **Arquiteto de Soluções**: Carlos Eduardo — *05/12/2026*
- **Arquiteto de Dados**: Patricia Ramos — *05/12/2026*
