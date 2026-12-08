# AgendaFácil

API REST de agendamento de serviços, desenvolvida para o Trabalho Final de Teste de Software.

- Escopo: RF01 a RF05 e RN01 a RN07 — ver [funcionalidades e regras](docs/funcionalidades-e-regras.md)
- Contrato e convenções: [decisões da Fase 0](docs/00-decisoes-fase0.md)
- Stack: Java 21, Spring Boot 3.5, PostgreSQL, Flyway, JUnit 5, Mockito
- Vídeo demonstrativo: [roteiro e o que mostrar em cada parte](docs/roteiro-video.md)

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
| BDD (Cucumber) | `api/src/test/java/com/agendafacil/bdd` e `api/src/test/resources/features` | Implementado; ver [cenários](docs/bdd.md) |
| Fault Injection | `api/src/test/java/com/agendafacil/faultinjection` | Implementado; ver [análise e cenários](docs/fault-injection.md) |
| Desempenho (k6) | `performance/` | Implementado; ver [resultados e análise](docs/desempenho.md) |

## Desafio 1: BDD (Cucumber)

São 9 cenários em Gherkin, escritos em português e com 11 execuções ao todo. Cobrem sucesso, falha e as regras
RN01 a RN07, e chamam a API por HTTP real (RestAssured), com H2 em memória. Consulte
[docs/bdd.md](docs/bdd.md) para a descrição dos cenários.

| Item | Local |
|---|---|
| Cenários (`.feature`) | `api/src/test/resources/features` |
| Steps, configuração e executora (`CucumberBddTest`) | `api/src/test/java/com/agendafacil/bdd` |
| Relatórios gerados | `api/target/cucumber-report.html` e `.json` |
| Evidências | `docs/evidencias/bdd` (log do Maven e relatórios) |

```bash
cd api
mvn test "-Dtest=com.agendafacil.bdd.**"                                       # todos os cenários
mvn test "-Dtest=com.agendafacil.bdd.**" "-Dcucumber.filter.tags=@RN04"        # só uma regra
```

## Desafio 2: Fault Injection

Os cenários simulam falhas ao criar e cancelar agendamentos e ao consultar disponibilidade. Eles
conferem o status HTTP, a ausência de detalhes internos e a consistência dos dados após a falha.
Consulte [docs/fault-injection.md](docs/fault-injection.md) para a descrição e análise.

```bash
cd api
mvn test -Dtest=FaultInjectionApiTest
```

Os testes usam H2 automaticamente, sem dependências adicionais. O log de execução é salvo em
`docs/evidencias/fault-injection/maven-test.log`.

## Desafio 3: Desempenho (k6)

Os experimentos A (10 usuários) e B (30 usuários), de 1 minuto cada, medem o
`GET /appointments/availability`. Consulte [docs/desempenho.md](docs/desempenho.md) para os resultados,
a comparação e as melhorias propostas.

| Métrica | A (10 VUs) | B (30 VUs) |
|---|---:|---:|
| Tempo médio | 9,42 ms | 21,52 ms |
| p95 | 23,46 ms | 51,53 ms |
| Requisições por segundo | 983,6 | 1.280,5 |
| Taxa de erros | 0,00% | 0,00% |

| Item | Local |
|---|---|
| Script | `performance/scripts/availability.js` (lê `BASE_URL`, `VUS` e `DURATION`) |
| Resumos exportados | `performance/results/experimento-a.json` e `experimento-b.json` |
| Evidências | `docs/evidencias/desempenho` (saída completa do k6) |

O `setup()` do script cria a massa de dados pela API (80 agendamentos) e se recusa a rodar se o banco já
tiver agendamentos. Por isso, zere o banco antes de cada experimento. Na raiz do repositório:

```bash
docker compose down -v
docker compose up -d --build
# aguarde http://localhost:8080/services responder

cd performance
# Experimento A: 10 usuários por 1 minuto
k6 run -e VUS=10 -e DURATION=1m --summary-export=results/experimento-a.json scripts/availability.js
```

Para o experimento B, repita todos os passos com `VUS=30` e `results/experimento-b.json`.

Sem o k6 instalado, ele roda em Docker (no Git Bash, prefixe com `MSYS_NO_PATHCONV=1`):

```bash
docker run --rm --add-host=host.docker.internal:host-gateway -v "${PWD}/performance:/perf" -w /perf grafana/k6 run -e BASE_URL=http://host.docker.internal:8080 -e VUS=10 -e DURATION=1m --summary-export=results/experimento-a.json scripts/availability.js
```

No resumo do k6, use as linhas `{ name:GET /appointments/availability }`, que excluem as requisições do
`setup()`:

| Métrica exigida | No resumo do k6 |
|---|---|
| Tempo médio de resposta | `http_req_duration` → `avg` |
| Percentil 95 | `http_req_duration` → `p(95)` |
| Requisições por segundo | `http_reqs` (valor por segundo) |
| Taxa de erros | `http_req_failed` |

Os `.json` de `performance/results` são ignorados pelo Git; para versionar um resultado, use `git add -f`.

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
