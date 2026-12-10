# Exemplo de Artefato: Arquitetura de Negócio & Processos (Fase B)

> **Projeto**: Plataforma Digital de Onboarding e Pagamentos (PayFlex)  
> **Versão**: v1.0  
> **Status**: Aprovado pelo Arquiteto de Negócio e PO  
> **Mapeamento arc42**: Seção 2 (Restrições) & Seção 4 (Estratégia de Solução)

---

## 1. Mapeamento de Capacidades de Negócio (Baseline vs. Target)

A tabela abaixo compara o estado atual das capacidades operacionais do negócio com o estado futuro desejado, mapeando as lacunas funcionais (*Gaps*).

| ID | Capacidade de Negócio | Estado Atual (Baseline) | Estado Futuro (Target) | Gap de Negócio Identificado |
| :--- | :--- | :--- | :--- | :--- |
| **CAP-01** | **Captura de Documentos** | Upload de PDF estático sem validação automática. | Extração inteligente via OCR com detecção de fraude de imagem em tempo real. | **GAP-B01**: Ausência de motor de OCR e análise antifraude na esteira. |
| **CAP-02** | **Validação de Identidade** | Análise humana manual com SLA de 24 horas. | Biometria facial dinâmica (Liveness Detection) com decisão em < 5 segundos. | **GAP-B02**: Inexistência de integração com provedores de prova de vida. |
| **CAP-03** | **Abertura de Conta** | Digitação de dados no core bancário via operador de backoffice. | Abertura automática de conta e emissão instantânea de chave de pagamento. | **GAP-B03**: Falta de orquestração de APIs automatizada de ponta a ponta. |

---

## 2. Análise de Lacunas de Negócio (Gap Analysis Summary)

```text
       [ ESTADO BASELINE ]                    [ ANÁLISE DE GAPS ]                   [ ESTADO TARGET ]
┌───────────────────────────────┐     ┌───────────────────────────────────┐     ┌───────────────────────────────┐
│ • Preenchimento Manual        │ ──> │ GAP-B01: OCR & Antifraude         │ ──> │ • Onboarding 100% Digital     │
│ • SLA de Aprovacao: 24 Horas  │ ──> │ GAP-B02: Biometria Facial (SaaS)  │ ──> │ • Decisao em < 5 Segundos     │
│ • Taxa de Abandono de 38%     │ ──> │ GAP-B03: Orquestracao de APIs     │ ──> │ • Taxa de Abandono < 8%       │
└───────────────────────────────┘     └───────────────────────────────────┘     └───────────────────────────────┘
```

---

## 3. Modelagem de Processos de Negócio (BPMN 2.0 Target)

O fluxo BPMN abaixo especifica o novo processo digital de onboarding, destacando as raias do cliente, do sistema PayFlex e do motor de inteligência de risco.

```text
[Raia 1: Cliente]
(Início) ──> [Preencher Telefone/CPF] ──> [Capturar Foto CNH] ──> [Realizar Selfie] ──> (Aguardar 5s) ──> [Conta Pronta!] (Fim)

[Raia 2: Sistema PayFlex]
                  │                          │                       │                        ▲
                  ▼                          ▼                       ▼                        │
          [Validar CPF/SMS]          [Processar OCR]        [Executar Biometria]              │
                  │                          │                       │                        │
                  └──────────────────────────┴───────────┬───────────┘                        │
                                                         │                                    │
                                                         ▼                                    │
[Raia 3: Motor de Risco / Antifraude]             [Avaliar Score] ──(Aprovado)─────────┼────────┘
                                                         │                                    │
                                                     (Reprovado)                              │
                                                         │                                    │
                                                         ▼                                    │
                                              [Encaminhar para Mesa] ─────────────────────────┘
                                                de Análise Manual
```

### 3.1 Especificação das Etapas BPMN

1. **Validação de Contato**: O cliente informa o número de telefone e recebe uma chave OTP via WhatsApp/SMS para confirmação de posse do dispositivo.
2. **Leitura OCR do Documento**: A foto do documento (CNH/RG) é processada para extrair Nome, Data de Nascimento, Filiação e CPF sem necessidade de digitação pelo usuário.
3. **Biometria Facial (Liveness)**: O algoritmo desafia o usuário a piscar/sorrir para garantir presença física e compara o vetor facial com a foto do documento capturado.
4. **Decisão Automática**:
   - **Score de Risco > 85**: Conta criada instantaneamente e notificação push enviada.
   - **Score de Risco entre 50 e 84**: Encaminhamento para a mesa de análise de exceções do backoffice.
   - **Score de Risco < 50**: Abertura negada com mensagem instrutiva ao cliente.

---

✍️ **Aprovadores**:
- **Arquiteto de Negócio**: Mariana Costa — *05/12/2026*
- **Líder de Processos / PO**: Fernando Dias — *05/12/2026*
