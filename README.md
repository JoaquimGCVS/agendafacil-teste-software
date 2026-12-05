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

### Notas para os desafios

- **BDD:** as dependências do Cucumber e do RestAssured ainda precisam ser adicionadas ao `api/pom.xml`.
- **Fault Injection:** pontos naturais de injeção são `AppointmentRepository.save` (criação e cancelamento),
  `ConflictChecker.isTaken` e `ConflictChecker.occupiedWithin` (disponibilidade). Há um exemplo com
  `@MockitoSpyBean` em `ErrorHandlingApiTest`.
- **Desempenho:** para repetir os experimentos nas mesmas condições, recrie o banco com
  `docker compose down -v` e carregue a mesma massa de dados antes de cada execução.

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
