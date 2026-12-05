# Decisões da Fase 0 — AgendaFácil

> Documento de registro das decisões tomadas na Fase 0 (alinhamento inicial) do Trabalho Final de Teste de Software.
> Autor: Arthur · Data: 05/12/2026 · Status: aprovado pelo grupo

Este documento é a **fonte da verdade** para o contrato da API, o escopo e as convenções do projeto. Qualquer mudança nele deve ser feita via Pull Request e comunicada ao grupo, pois afeta quem escreve os testes (BDD, Fault Injection e Desempenho).

---

## 1. Stack tecnológica

| Camada | Decisão | Justificativa |
|---|---|---|
| Backend | Java 21 + Spring Boot 3.x + Maven | Domínio do grupo; ecossistema de testes maduro |
| Persistência (execução normal) | PostgreSQL via Docker | Banco real torna o teste de carga mais representativo |
| Persistência (testes automatizados) | H2 em memória | BDD e Fault Injection rápidos e sem dependência externa |
| Migração e carga inicial | Flyway | Schema versionado e mesma massa de dados para todos, essencial para comparar os experimentos A e B |
| Documentação da API | springdoc-openapi (Swagger UI) | Integração direta com Spring |
| Testes unitários | JUnit 5 + Mockito | Já conhecidos pelo grupo |
| BDD | Cucumber-JVM + JUnit Platform + RestAssured | Steps chamam a API real com `@SpringBootTest(webEnvironment = RANDOM_PORT)` |
| Fault Injection | Spy/Mock de beans do Spring (`@MockitoSpyBean` ou `@SpyBean`, conforme a versão) | Permite falhar um único ponto e depois consultar o banco para verificar a consistência |
| Teste de desempenho | k6 | Script simples em JS; o resumo traz média, p95, RPS e taxa de erros; 10 e 30 VUs por 1 min são parametrizáveis; roda em Docker |
| Infraestrutura | Docker Compose (app + Postgres) | Ambiente idêntico para todos |

**Pacote base Java:** `com.agendafacil`

---

## 2. Escopo

Serão implementados **todos os requisitos funcionais** e **todas as regras de negócio** sugeridas no enunciado.

| ID | Requisito funcional |
|---|---|
| RF01 | Consultar serviços disponíveis |
| RF02 | Realizar agendamento |
| RF03 | Consultar agendamentos |
| RF04 | Cancelar agendamento |
| RF05 | Verificar disponibilidade de horários |

| ID | Regra de negócio |
|---|---|
| RN01 | Todo agendamento deve possuir nome e contato do cliente |
| RN02 | Somente serviços previamente cadastrados podem ser agendados |
| RN03 | Não são permitidos agendamentos para datas passadas |
| RN04 | Não podem existir dois agendamentos ativos no mesmo horário, considerando a duração dos serviços |
| RN05 | Somente agendamentos existentes e ainda não cancelados podem ser cancelados |
| RN06 | O cancelamento libera o horário correspondente |
| RN07 | Um agendamento só é confirmado após a conclusão das validações |

---

## 3. Decisões de interpretação das regras

Estas decisões complementam o enunciado e valem para toda a equipe.

1. **Agenda única.** Existe um único recurso agendável (um profissional). O conflito é global e independe do serviço escolhido.
2. **Cálculo de conflito (RN04).** Só agendamentos com status `CONFIRMED` entram na verificação. Há conflito quando:
   `novoInicio < fimExistente && novoFim > inicioExistente`, onde `fim = início + duração do serviço`.
   Agendamentos encostados (um termina exatamente quando o outro começa) **não** conflitam.
3. **Status.** Apenas `CONFIRMED` e `CANCELLED`.
4. **RN07.** Não existe estado pendente. O agendamento é criado diretamente como `CONFIRMED`, dentro de uma **transação**, somente depois de passar por todas as validações. Se qualquer etapa falhar, nada é persistido.
5. **RN03.** `startTime` deve ser estritamente posterior ao momento atual.
6. **Horário de funcionamento.** 08:00 às 18:00, com slots de 30 minutos. Um agendamento precisa terminar até as 18:00. Usado na validação do `POST` e no endpoint de disponibilidade.
7. **Datas.** `LocalDateTime` sem fuso horário, no formato ISO-8601 (`2026-12-10T14:00:00`).
8. **Concorrência.** Duas requisições simultâneas para o mesmo horário podem gerar *race condition* na v1. Fica registrado como **limitação conhecida** e como ponto de melhoria a ser analisado nos desafios de Fault Injection e Desempenho (ex.: lock pessimista, constraint no banco).

---

## 4. Contrato da API

### 4.1 Endpoints

| Método | Endpoint | Descrição | Sucesso | Erros |
|---|---|---|---|---|
| GET | `/services` | Lista os serviços (RF01) | 200 | 503 |
| POST | `/appointments` | Cria agendamento (RF02) | 201 | 400, 404, 409, 422, 503 |
| GET | `/appointments?status=&date=` | Lista agendamentos, filtros opcionais (RF03) | 200 | 400, 503 |
| GET | `/appointments/{id}` | Consulta um agendamento (RF03) | 200 | 404, 503 |
| PATCH | `/appointments/{id}/cancel` | Cancela agendamento (RF04) | 200 | 404, 409, 503 |
| GET | `/appointments/availability?serviceId=&date=` | Horários livres no dia (RF05) | 200 | 400, 404, 503 |

### 4.2 Modelos

**Serviço**
```json
{
  "id": 1,
  "name": "Corte de cabelo",
  "description": "Corte masculino ou feminino",
  "price": 50.00,
  "durationMinutes": 30
}
```

**Requisição `POST /appointments`**
```json
{
  "customerName": "Maria Silva",
  "customerContact": "maria@email.com",
  "serviceId": 1,
  "startTime": "2026-12-10T14:00:00"
}
```

**Agendamento (resposta)**
```json
{
  "id": 10,
  "customerName": "Maria Silva",
  "customerContact": "maria@email.com",
  "service": { "id": 1, "name": "Corte de cabelo", "durationMinutes": 30 },
  "startTime": "2026-12-10T14:00:00",
  "endTime": "2026-12-10T14:30:00",
  "status": "CONFIRMED"
}
```

**Disponibilidade `GET /appointments/availability?serviceId=1&date=2026-12-10`**
```json
{
  "date": "2026-12-10",
  "serviceId": 1,
  "availableSlots": ["08:00", "08:30", "09:00", "09:30"]
}
```
Cada slot representa um horário de início possível em que o serviço informado caberia sem conflito e sem ultrapassar o fim do expediente.

### 4.3 Regras de validação por endpoint

**`POST /appointments`** (ordem de validação)

| Ordem | Validação | Regra | Status | Código |
|---|---|---|---|---|
| 1 | Campos obrigatórios (nome, contato, serviceId, startTime) | RN01 | 400 | `VALIDATION_ERROR` |
| 2 | Serviço existe | RN02 | 404 | `SERVICE_NOT_FOUND` |
| 3 | Data no futuro | RN03 | 422 | `PAST_DATE` |
| 4 | Dentro do horário de funcionamento | Decisão §3.6 | 422 | `OUTSIDE_BUSINESS_HOURS` |
| 5 | Sem conflito com agendamentos ativos | RN04 | 409 | `TIME_CONFLICT` |
| 6 | Persistir como `CONFIRMED` | RN07 | 201 | — |

**`PATCH /appointments/{id}/cancel`**

| Situação | Regra | Status | Código |
|---|---|---|---|
| Agendamento não existe | RN05 | 404 | `APPOINTMENT_NOT_FOUND` |
| Já está cancelado | RN05 | 409 | `ALREADY_CANCELLED` |
| Cancelamento válido (status → `CANCELLED`, horário liberado) | RN06 | 200 | — |

### 4.4 Formato padrão de erro

Todas as respostas de erro seguem este formato:

```json
{
  "timestamp": "2026-12-05T10:15:30",
  "status": 409,
  "code": "TIME_CONFLICT",
  "message": "Horário indisponível",
  "path": "/appointments"
}
```

### 4.5 Catálogo de códigos de erro

| Código | HTTP | Quando ocorre |
|---|---|---|
| `VALIDATION_ERROR` | 400 | Campo obrigatório ausente ou formato inválido |
| `SERVICE_NOT_FOUND` | 404 | Serviço informado não existe |
| `APPOINTMENT_NOT_FOUND` | 404 | Agendamento informado não existe |
| `PAST_DATE` | 422 | Data/hora no passado |
| `OUTSIDE_BUSINESS_HOURS` | 422 | Fora do expediente ou terminando após 18:00 |
| `TIME_CONFLICT` | 409 | Conflito com agendamento ativo |
| `ALREADY_CANCELLED` | 409 | Cancelamento de agendamento já cancelado |
| `SERVICE_UNAVAILABLE` | 503 | Falha de acesso a dados (`DataAccessException`) |
| `INTERNAL_ERROR` | 500 | Qualquer outra exceção inesperada |

### 4.6 Tratamento de falhas inesperadas

Definido aqui para que o P4 (Fault Injection) tenha um comportamento esperado claro:

- `DataAccessException` → **503** com `SERVICE_UNAVAILABLE`.
- Qualquer outra exceção não tratada → **500** com `INTERNAL_ERROR`.
- Nenhum stack trace ou detalhe interno é exposto no corpo da resposta.
- Em falhas durante `POST /appointments` ou `PATCH .../cancel`, a transação deve ser revertida: **nenhum dado pode ficar parcialmente salvo**.

### 4.7 Dados iniciais (seed via Flyway)

Serviços cadastrados na carga inicial (ajustável pelo P1):

| id | Nome | Duração (min) | Preço |
|---|---|---|---|
| 1 | Corte de cabelo | 30 | 50,00 |
| 2 | Barba | 30 | 35,00 |
| 3 | Corte + Barba | 60 | 80,00 |
| 4 | Coloração | 90 | 150,00 |

---

## 5. Estrutura do repositório

```
agendafacil-teste-software/
├── README.md
├── docker-compose.yml
├── .gitignore
├── api/                                  # único módulo Maven
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/com/agendafacil/
│   │       │   ├── controller/
│   │       │   ├── service/
│   │       │   ├── repository/
│   │       │   ├── domain/
│   │       │   └── exception/
│   │       └── resources/
│   │           ├── application.yml
│   │           └── db/migration/         # Flyway (schema + seed)
│   └── src/test/
│       ├── java/com/agendafacil/
│       │   ├── unit/                     # P2
│       │   ├── bdd/                      # P3 (steps + runner)
│       │   └── faultinjection/           # P4
│       └── resources/
│           └── features/                 # P3 (.feature)
├── performance/                          # P5
│   ├── scripts/                          # k6
│   └── results/
└── docs/
    ├── 00-decisoes-fase0.md              # este documento
    ├── funcionalidades-e-regras.md       # P1
    ├── bdd.md                            # P3
    ├── fault-injection.md                # P4
    ├── desempenho.md                     # P5
    └── evidencias/
        ├── bdd/
        ├── fault-injection/
        └── desempenho/
```

**Por que BDD e Fault Injection ficam dentro de `api/src/test`:** ambos precisam do contexto Spring (beans, banco, transações). Apenas o k6 fica fora, pois só se comunica por HTTP.

---

## 6. Fluxo de trabalho no Git

| Item | Decisão |
|---|---|
| Branch principal | `main`, protegida; só recebe merge via Pull Request |
| Aprovação | 1 aprovação obrigatória; o P2 é o revisor/integrador |
| Nome de branches | `feat/<area>-<descricao>`, `fix/<area>-<descricao>`, `test/<area>-<descricao>`, `docs/<descricao>` (ex.: `feat/api-rf02`, `test/bdd-cancelamento`) |
| Commits | Curtos, no padrão `feat:`, `fix:`, `test:`, `docs:`, `chore:` |
| Pull Requests | Pequenos e frequentes; descrição indicando o que muda e como testar |

**Marco combinado:** a API deve estar rodando na `main` com pelo menos **RF01 e RF02** o quanto antes, para destravar P3, P4 e P5.

---

## 7. Responsabilidades

| Pessoa | Frente | Entregas principais |
|---|---|---|
| P1 | API: base e agendamento | Modelagem, persistência, seed, RF01, RF02, RN01/02/03/07, tratamento global de erros, Swagger, `funcionalidades-e-regras.md` |
| P2 | API: consulta, cancelamento, disponibilidade e infraestrutura | RF03, RF04, RF05, RN04/05/06, testes unitários, Docker, README, integração e revisão de PRs |
| P3 | Desafio 1: BDD | `.feature`, steps, relatório, evidências, `bdd.md` |
| P4 | Desafio 2: Fault Injection | Mínimo de 2 pontos de injeção, verificação de resposta e banco, análise, `fault-injection.md` |
| P5 | Desafio 3: Desempenho | Scripts k6, experimentos A (10 VUs) e B (30 VUs) de 1 min, comparação, `desempenho.md` |

---

## 8. Sugestões já alinhadas para os desafios

**Fault Injection (P4)**
- Exceção ao persistir o agendamento (RF02): esperado 503 e nenhum registro salvo.
- Falha ao atualizar o status no cancelamento (RF04): esperado 503, agendamento permanece `CONFIRMED` e horário não fica inconsistente.
- Extra: falha ou timeout na consulta de disponibilidade (RF05).

**Desempenho (P5)**
- Endpoint sugerido: `GET /appointments/availability`, por envolver verificação de conflitos e gerar análise mais rica. `GET /services` é a alternativa mais simples.
- Mesmas condições nos dois experimentos: mesma máquina, mesmo banco e mesma massa de dados.
- Métricas obrigatórias: tempo médio, p95, RPS e taxa de erros.

---

## 9. Limitações conhecidas (v1)

- Concorrência sem controle explícito (race condition possível em agendamentos simultâneos para o mesmo horário).
- Sem autenticação, pagamento, notificações ou integrações externas (fora do escopo do enunciado).
- Agenda única, sem múltiplos profissionais.
- Sem fuso horário.
