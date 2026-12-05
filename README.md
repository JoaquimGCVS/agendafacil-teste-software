# AgendaFácil

API REST de agendamento de serviços, desenvolvida para o Trabalho Final de Teste de Software.

- Escopo: RF01 a RF05 e RN01 a RN07 — ver [funcionalidades e regras](docs/funcionalidades-e-regras.md)
- Contrato e convenções: [decisões da Fase 0](docs/00-decisoes-fase0.md)
- Stack: Java 21, Spring Boot 3.5, PostgreSQL, Flyway, JUnit 5, Mockito

## Pré-requisitos

| Para | Precisa de |
|---|---|
| Rodar a aplicação | Docker com Docker Compose |
| Rodar os testes ou a API fora do Docker | JDK 21 ou superior e Maven 3.9+ |

## Rodar a aplicação

```bash
docker compose up -d --build
```

| Recurso | Endereço |
|---|---|
| API | http://localhost:8080 |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| OpenAPI (JSON) | http://localhost:8080/v3/api-docs |
| PostgreSQL | `localhost:5433` (banco, usuário e senha: `agendafacil`) |

```bash
docker compose logs -f app   # acompanhar os logs
docker compose down          # parar, mantendo os dados
docker compose down -v       # parar e apagar o banco (volta à carga inicial)
```

### Sem Docker para a aplicação (desenvolvimento)

```bash
docker compose up -d db
cd api
mvn spring-boot:run
```

### Variáveis de configuração

| Variável | Padrão | Uso |
|---|---|---|
| `APP_PORT` | `8080` | Porta da API no Docker Compose |
| `DB_PORT` | `5433` | Porta do PostgreSQL no host (Docker Compose) |
| `APP_TIMEZONE` | `America/Sao_Paulo` | Fuso que define o que é "passado" |
| `SERVER_PORT` | `8080` | Porta da API fora do Docker |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | PostgreSQL local em `5433` | Conexão fora do Docker Compose |
| `DB_CONNECTION_TIMEOUT_MS` | `5000` | Espera máxima por uma conexão antes de responder 503 |

Se mudar `DB_PORT` e rodar a API fora do Docker, ajuste também `DB_URL`.

## Endpoints

| Método | Endpoint | Descrição |
|---|---|---|
| GET | `/services` | Lista os serviços |
| POST | `/appointments` | Cria um agendamento |
| GET | `/appointments?status=&date=` | Lista agendamentos (filtros opcionais) |
| GET | `/appointments/{id}` | Consulta um agendamento |
| PATCH | `/appointments/{id}/cancel` | Cancela um agendamento |
| GET | `/appointments/availability?serviceId=&date=` | Horários livres no dia |

Exemplo (use uma data futura):

```bash
curl -X POST http://localhost:8080/appointments \
  -H "Content-Type: application/json" \
  -d '{"customerName":"Maria Silva","customerContact":"maria@email.com","serviceId":1,"startTime":"2027-03-10T14:00:00"}'
```

No PowerShell, é mais simples usar o Swagger UI.

## Testes

Os testes usam H2 em memória: não precisam de Docker nem de PostgreSQL.

```bash
cd api
mvn test                                         # todos
mvn test "-Dtest=com.agendafacil.unit.**"        # só os unitários
mvn test "-Dtest=com.agendafacil.integration.**" # só os de integração HTTP
```

| Tipo | Local | Situação |
|---|---|---|
| Unitários das regras | `api/src/test/java/com/agendafacil/unit` | Implementados |
| Integração HTTP | `api/src/test/java/com/agendafacil/integration` | Implementados |
| BDD (Cucumber) | `api/src/test/java/com/agendafacil/bdd` e `api/src/test/resources/features` | Pendente |
| Fault Injection | `api/src/test/java/com/agendafacil/faultinjection` | Pendente |
| Desempenho (k6) | `performance/` | Pendente |

## Desafio 1: BDD (Cucumber)

> **Pendente.** Ainda não há cenários no repositório. O que segue é a convenção proposta, a validar
> quando os testes forem entregues.

Antes de rodar, o `api/pom.xml` precisa receber as dependências de teste `cucumber-java`,
`cucumber-spring`, `cucumber-junit-platform-engine`, `junit-platform-suite` e `rest-assured`.

| Item | Convenção |
|---|---|
| Cenários (`.feature`) | `api/src/test/resources/features` |
| Steps e classe executora | `api/src/test/java/com/agendafacil/bdd`, com nome da executora terminado em `Test` |
| Relatório HTML | plugin `html:target/cucumber-report.html` |
| Evidências | copiar o relatório e os prints para `docs/evidencias/bdd` |

```bash
cd api
mvn test "-Dtest=com.agendafacil.bdd.**"
```

## Desafio 2: Fault Injection

> **Pendente.** Ainda não há testes no repositório. O comando abaixo só funciona depois que houver
> pelo menos um teste no pacote; antes disso o Maven falha por não encontrar testes.

```bash
cd api
mvn test "-Dtest=com.agendafacil.faultinjection.**"
```

Os testes vão em `api/src/test/java/com/agendafacil/faultinjection`, com nomes de classe terminados em
`Test`, e já usam H2 automaticamente. Não é preciso adicionar dependências: basta substituir um bean com
`@MockitoSpyBean` (há um exemplo em `integration/ErrorHandlingApiTest`).

| Cenário | Ponto de injeção | Esperado |
|---|---|---|
| Criar agendamento (RF02) | `AppointmentRepository.save` | 503 `SERVICE_UNAVAILABLE` e nenhum registro salvo |
| Cancelar agendamento (RF04) | `AppointmentRepository.save` | 503 e agendamento continua `CONFIRMED` |
| Disponibilidade (RF05) | `ConflictChecker.occupiedWithin` | 503 para `DataAccessException`, sem detalhes internos |

O status depende da exceção injetada: `DataAccessException` e `TransactionException` geram 503; qualquer
outra gera 500 `INTERNAL_ERROR`. As evidências vão em `docs/evidencias/fault-injection`.

## Desafio 3: Desempenho (k6)

> **Pendente.** Ainda não há script no repositório. O comando abaixo supõe o arquivo
> `performance/scripts/availability.js`, lendo as variáveis `BASE_URL`, `VUS` e `DURATION`.

O k6 roda em Docker, sem instalação. Na raiz do repositório, com um banco recém-criado:

```bash
docker compose down -v
docker compose up -d --build
# aguarde http://localhost:8080/services responder

# Experimento A: 10 usuários por 1 minuto
docker run --rm --add-host=host.docker.internal:host-gateway -v "${PWD}/performance:/perf" -w /perf grafana/k6 run -e BASE_URL=http://host.docker.internal:8080 -e VUS=10 -e DURATION=1m --summary-export=results/experimento-a.json scripts/availability.js
```

Para o experimento B, repita todos os passos com `VUS=30` e `results/experimento-b.json`. No Git Bash,
prefixe o `docker run` com `MSYS_NO_PATHCONV=1`.

O script deve ler as variáveis assim:

```js
export const options = { vus: Number(__ENV.VUS || 10), duration: __ENV.DURATION || '1m' };
// URL base: __ENV.BASE_URL
```

| Métrica exigida | No resumo do k6 |
|---|---|
| Tempo médio de resposta | `http_req_duration` → `avg` |
| Percentil 95 | `http_req_duration` → `p(95)` |
| Requisições por segundo | `http_reqs` (valor por segundo) |
| Taxa de erros | `http_req_failed` |

Use a mesma máquina e a mesma massa de dados nos dois experimentos. Os `.json` de `performance/results`
são ignorados pelo Git; para versionar um resultado, use `git add -f`. Prints e logs vão em
`docs/evidencias/desempenho`.

## Estrutura

```
api/                  aplicação Spring Boot e testes em Java
  src/main/java/com/agendafacil/
    config/           relógio e OpenAPI
    controller/       endpoints e DTOs
    service/          casos de uso e verificação de conflito
    domain/           entidades e regras puras (intervalo, expediente)
    repository/       acesso a dados
    exception/        códigos e tratamento global de erros
  src/main/resources/db/migration/   schema e carga inicial (Flyway)
performance/          scripts e resultados de carga
docs/                 decisões, documentos e evidências
```

## Fluxo no Git

`main` recebe mudanças somente por Pull Request com 1 aprovação. Branches:
`feat/…`, `fix/…`, `test/…`, `docs/…`. Detalhes na seção 6 das decisões da Fase 0.
