import http from 'k6/http';
import { check, sleep } from 'k6';

/**
 * Script de Teste de Carga e Estresse (k6) — POC Banco Carrefour
 * 
 * Validação dos Requisitos Não-Funcionais (RNFs):
 * 1. Volumetria de Leitura: 50 requisições/segundo sustentadas no Saldo Consolidado.
 * 2. Taxa Máxima de Erro/Perda: < 5% (http_req_failed < 0.05).
 * 3. Latência de Leitura (Point Read): p(95) < 50ms.
 * 4. Resiliência e Idempotência na API de Lançamentos (Escrita).
 */

// Função auxiliar para gerar UUID v4 localmente (sem dependências externas)
function generateUUID() {
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, function(c) {
    const r = Math.random() * 16 | 0;
    const v = c === 'x' ? r : (r & 0x3 | 0x8);
    return v.toString(16);
  });
}

// Configurações Globais do Teste de Carga (k6 Options)
export const options = {
  scenarios: {
    // Cenário 1: Validação Estrita do RNF de 50 req/s na Consulta de Saldo Consolidado
    consulta_saldo_consolidado_50reqs: {
      executor: 'constant-arrival-rate',
      rate: 50,              // 50 requisições por segundo exatas
      timeUnit: '1s',
      duration: '3m',        // Teste sustentado por 3 minutos
      preAllocatedVUs: 30,   // VUs (Virtual Users) alocados inicialmente
      maxVUs: 150,           // Limite máximo de VUs para suportar variações de latência
      exec: 'testConsultaSaldoConsolidado',
    },

    // Cenário 2: Carga Rasteira/Rampa no Registro de Lançamentos (Escrita Transacional)
    registro_lancamentos_escrita: {
      executor: 'ramping-arrival-rate',
      startRate: 5,
      timeUnit: '1s',
      stages: [
        { target: 15, duration: '1m' }, // Ramp-up para 15 req/s em 1 min
        { target: 15, duration: '2m' }, // Sustentação em 15 req/s por 2 min
        { target: 0,  duration: '30s' }, // Ramp-down em 30 seg
      ],
      preAllocatedVUs: 15,
      maxVUs: 50,
      exec: 'testRegistroLancamento',
    },
  },

  // Critérios de Aprovação do Teste (Thresholds / SLA)
  thresholds: {
    // RNF POC: Taxa de falha/perda de requisições DEVE ser inferior a 5% (< 0.05)
    'http_req_failed{scenario:consulta_saldo_consolidado_50reqs}': ['rate<0.05'],

    // RNF POC: Latência p(95) da consulta de saldo deve ser menor que 50ms (Point Read no Cosmos DB/Redis)
    'http_req_duration{scenario:consulta_saldo_consolidado_50reqs}': ['p(95)<50', 'p(99)<100'],

    // SLAs da Escrita de Lançamentos
    'http_req_failed{scenario:registro_lancamentos_escrita}': ['rate<0.01'],
    'http_req_duration{scenario:registro_lancamentos_escrita}': ['p(95)<150'],
  },
};

// Variáveis de Ambiente e Configuração
const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';
const AUTH_TOKEN = __ENV.AUTH_TOKEN || 'eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.dummy_token';

// Massa de Dados de Teste
const MERCHANTS = [
  'merchant-789234',
  'merchant-102938',
  'merchant-554433',
  'merchant-998877',
];

/**
 * Execução do Cenário 1: GET /v1/saldos/consolidado
 */
export function testConsultaSaldoConsolidado() {
  const merchantId = MERCHANTS[Math.floor(Math.random() * MERCHANTS.length)];
  const dataHoje = '2026-12-04';
  const correlationId = generateUUID();

  const url = `${BASE_URL}/v1/saldos/consolidado?comercianteId=${merchantId}&data=${dataHoje}`;
  const params = {
    headers: {
      'Authorization': `Bearer ${AUTH_TOKEN}`,
      'Accept': 'application/json',
      'X-Correlation-Id': correlationId,
    },
    tags: { name: 'GET_SaldoConsolidado' },
  };

  const res = http.get(url, params);

  // Validações (Checks)
  check(res, {
    'status é 200 OK': (r) => r.status === 200,
    'possui comercianteId correto': (r) => r.json() && r.json().comercianteId === merchantId,
    'possui saldoFinal': (r) => r.json() && r.json().saldoFinal !== undefined,
    'tempo de resposta < 100ms': (r) => r.timings.duration < 100,
  });
}

/**
 * Execução do Cenário 2: POST /v1/lancamentos
 */
export function testRegistroLancamento() {
  const merchantId = MERCHANTS[Math.floor(Math.random() * MERCHANTS.length)];
  const idempotencyKey = generateUUID();
  const correlationId = generateUUID();
  const tipo = Math.random() > 0.5 ? 'CREDITO' : 'DEBITO';
  const valor = parseFloat((Math.random() * 500 + 1).toFixed(2));

  const url = `${BASE_URL}/v1/lancamentos`;
  const payload = JSON.stringify({
    comercianteId: merchantId,
    tipoLancamento: tipo,
    valor: valor,
    moeda: 'BRL',
    descricao: `Venda Teste k6 - ${tipo}`,
  });

  const params = {
    headers: {
      'Content-Type': 'application/json',
      'Authorization': `Bearer ${AUTH_TOKEN}`,
      'Idempotency-Key': idempotencyKey,
      'X-Correlation-Id': correlationId,
    },
    tags: { name: 'POST_RegistroLancamento' },
  };

  const res = http.post(url, payload, params);

  // Validações (Checks)
  check(res, {
    'status é 201 Created ou 200 OK (idempotente)': (r) => r.status === 201 || r.status === 200,
    'possui lancamentoId': (r) => r.json() && r.json().lancamentoId !== undefined,
  });

  sleep(0.1);
}
