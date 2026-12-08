// Desafio 3 – Teste de desempenho do GET /appointments/availability (RF05).
//
// Variáveis de ambiente:
//   BASE_URL  URL da API            (padrão: http://localhost:8080)
//   VUS       usuários simultâneos  (padrão: 10)
//   DURATION  duração do teste      (padrão: 1m)
//
// Experimento A: k6 run -e VUS=10 scripts/availability.js
// Experimento B: k6 run -e VUS=30 scripts/availability.js
//
// Rode cada experimento com o banco recém-criado (docker compose down -v e up -d --build):
// o setup() cria sempre a mesma massa de dados, e os dois experimentos partem do mesmo estado.

import http from 'k6/http';
import { check, fail } from 'k6';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';

export const options = {
  vus: Number(__ENV.VUS || 10),
  duration: __ENV.DURATION || '1m',
  summaryTrendStats: ['avg', 'min', 'med', 'p(90)', 'p(95)', 'p(99)', 'max'],
  setupTimeout: '2m',
  // Os limites abaixo não são metas: servem para o k6 mostrar no resumo as métricas só do endpoint
  // testado, separadas das requisições do setup().
  thresholds: {
    'http_req_duration{name:GET /appointments/availability}': ['avg>=0'],
    'http_req_failed{name:GET /appointments/availability}': ['rate>=0'],
    'http_reqs{name:GET /appointments/availability}': ['count>=0'],
  },
};

// Massa de dados: 20 dias úteis de março de 2027, cada um com 4 agendamentos que somam 4 h ocupadas.
// O dia consultado (TARGET_DATE) fica com a agenda parcialmente ocupada, e a consulta de conflitos
// precisa filtrar os agendamentos daquele dia entre os 80 cadastrados.
const TARGET_DATE = '2027-03-10';
const DAILY_BOOKINGS = [
  { serviceId: 3, time: '09:00:00' }, // Corte + Barba, 60 min
  { serviceId: 1, time: '11:00:00' }, // Corte, 30 min
  { serviceId: 4, time: '13:00:00' }, // Coloração, 90 min
  { serviceId: 2, time: '16:00:00' }, // Barba, 30 min
];
const SERVICE_IDS = [1, 2, 3, 4];

function seedDates() {
  const dates = [];
  const day = new Date(Date.UTC(2027, 2, 1));
  while (dates.length < 20) {
    const weekday = day.getUTCDay();
    if (weekday !== 0 && weekday !== 6) dates.push(day.toISOString().slice(0, 10));
    day.setUTCDate(day.getUTCDate() + 1);
  }
  return dates;
}

export function setup() {
  const params = { headers: { 'Content-Type': 'application/json' }, tags: { name: 'setup' } };
  const existing = http.get(`${BASE_URL}/appointments`, { tags: { name: 'setup' } });
  if (existing.status !== 200) fail(`API indisponível em ${BASE_URL} (status ${existing.status})`);
  if (existing.json().length > 0) {
    fail('O banco já tem agendamentos. Zere com "docker compose down -v" para condições equivalentes.');
  }

  let created = 0;
  for (const date of seedDates()) {
    for (const b of DAILY_BOOKINGS) {
      const res = http.post(`${BASE_URL}/appointments`, JSON.stringify({
        customerName: `Cliente carga ${created + 1}`,
        customerContact: `cliente${created + 1}@carga.test`,
        serviceId: b.serviceId,
        startTime: `${date}T${b.time}`,
      }), params);
      if (res.status !== 201) fail(`Falha ao criar a massa de dados: ${res.status} ${res.body}`);
      created++;
    }
  }
  return { created };
}

export default function () {
  // Cada iteração consulta um serviço diferente, para variar a duração usada no cálculo dos horários.
  const serviceId = SERVICE_IDS[(__VU + __ITER) % SERVICE_IDS.length];
  const res = http.get(`${BASE_URL}/appointments/availability?serviceId=${serviceId}&date=${TARGET_DATE}`, {
    tags: { name: 'GET /appointments/availability' },
  });
  check(res, {
    'status 200': (r) => r.status === 200,
    'lista de horários presente': (r) => r.status === 200 && Array.isArray(r.json('availableSlots')),
  });
}
