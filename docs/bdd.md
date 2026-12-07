# Desafio 1: BDD

Especificação e automação do comportamento esperado do AgendaFácil com BDD. Os cenários seguem o
contrato definido nas [decisões da Fase 0](00-decisoes-fase0.md) e as regras descritas em
[funcionalidades e regras](funcionalidades-e-regras.md).

## Ferramentas e abordagem

| Item | Escolha | Motivo |
|---|---|---|
| Linguagem dos cenários | Gherkin em português (`# language: pt`) | Lido por qualquer pessoa da equipe, sem conhecer o código |
| Execução | Cucumber-JVM 7 sobre JUnit Platform (`junit-platform-suite`) | Roda junto com `mvn test`, sem configuração extra |
| Chamadas à API | RestAssured, por HTTP real | O teste age como um cliente: passa pelo controller, pela validação, pelo service e pelo banco |
| Aplicação sob teste | `@SpringBootTest(webEnvironment = RANDOM_PORT)` com H2 em memória | Ambiente completo, sem Docker nem PostgreSQL |
| Relógio | `Clock` controlável, definido no passo `Dado que agora é "..."` | Torna a RN03 (data passada) determinística, independente do dia em que o teste roda |
| Isolamento | Hook `@Before` apaga os agendamentos antes de cada cenário | Cada cenário começa do mesmo estado, com só os 4 serviços da carga inicial |

## Arquivos

| Arquivo | Conteúdo |
|---|---|
| `api/src/test/resources/features/agendamento.feature` | Cenários de criação de agendamento (RF02, RF05) |
| `api/src/test/resources/features/cancelamento.feature` | Cenários de cancelamento (RF03, RF04, RF05) |
| `api/src/test/java/com/agendafacil/bdd/CucumberBddTest.java` | Classe executora (suíte JUnit Platform) e configuração dos relatórios |
| `api/src/test/java/com/agendafacil/bdd/CucumberSpringConfiguration.java` | Sobe a aplicação em porta aleatória e define o relógio controlável |
| `api/src/test/java/com/agendafacil/bdd/AgendamentoSteps.java` | Step definitions (Dado, Quando, Então) |

## Cenários implementados

São **9 cenários**, sendo um deles um esquema com 3 exemplos, o que dá **11 execuções e 52 passos**.
O enunciado exige no mínimo 3 cenários: um de sucesso, um de falha e um que envolva regra de negócio.

| # | Cenário | Tipo | Regras | Resultado esperado |
|---|---|---|---|---|
| 1 | Agendamento realizado com sucesso | Sucesso | RF02, RF05, RN07 | 201, `CONFIRMED`, término calculado pela duração, horário sai da disponibilidade |
| 2 | Impedir agendamento em horário ocupado, considerando a duração | Regra de negócio / falha | RN04 | 409 `TIME_CONFLICT`, "Horário indisponível", nada novo é salvo |
| 3 | Agendamentos encostados não conflitam | Regra de negócio / sucesso | RN04 | 201 para um serviço que começa quando o outro termina |
| 4 | Rejeitar serviço não cadastrado | Falha | RN02 | 404 `SERVICE_NOT_FOUND`, nada é salvo |
| 5 | Rejeitar data passada | Falha | RN03 | 422 `PAST_DATE`, nada é salvo |
| 6 | Rejeitar sem dados obrigatórios do cliente (esquema: sem nome, sem contato, sem ambos) | Falha | RN01 | 400 `VALIDATION_ERROR`, nada é salvo |
| 7 | Cancelar agendamento libera o horário | Sucesso / regra de negócio | RF04, RN05, RN06 | 200, `CANCELLED`, horário volta à disponibilidade e outro cliente consegue agendá-lo |
| 8 | Não cancelar agendamento já cancelado | Falha | RN05 | 409 `ALREADY_CANCELLED`, status continua `CANCELLED` |
| 9 | Não cancelar agendamento inexistente | Falha | RN05 | 404 `APPOINTMENT_NOT_FOUND` |

Os cenários usam tags (`@sucesso`, `@falha`, `@regra-de-negocio`, `@RN01` a `@RN07`) que permitem
rodar só um grupo (veja abaixo).

### Exemplos em Gherkin

**Sucesso**

```gherkin
Cenário: Agendamento realizado com sucesso
  Dado que existe o serviço "Corte + Barba" cadastrado
  E que o horário "14:00" do dia "2026-12-11" está disponível para "Corte + Barba"
  Quando o cliente "Maria Silva" com contato "maria@email.com" solicita "Corte + Barba" para "2026-12-11T14:00:00"
  Então o sistema deve confirmar o agendamento
  E o agendamento deve terminar em "2026-12-11T15:00:00"
  E o horário "14:00" do dia "2026-12-11" não deve mais estar disponível para "Corte de cabelo"
```

**Regra de negócio (RN04, conflito considerando a duração)**

O agendamento existente de "Corte + Barba" (60 min) ocupa das 14:00 às 15:00. Um "Corte de cabelo"
às 14:30 começa dentro desse intervalo, então precisa ser recusado mesmo não começando no mesmo horário.

```gherkin
Cenário: Impedir agendamento em horário ocupado, considerando a duração do serviço
  Dado que existe um agendamento ativo de "Corte + Barba" para "2026-12-11T14:00:00"
  Quando o cliente "João Souza" com contato "joao@email.com" solicita "Corte de cabelo" para "2026-12-11T14:30:00"
  Então o sistema deve rejeitar a solicitação com status 409 e código "TIME_CONFLICT"
  E deve informar a mensagem "Horário indisponível"
  E deve existir apenas 1 agendamento cadastrado
```

**Regra de negócio (RN05 e RN06, cancelamento libera o horário)**

```gherkin
Cenário: Cancelar agendamento libera o horário
  Dado que existe um agendamento ativo de "Corte de cabelo" para "2026-12-11T14:00:00"
  Quando o cliente solicita o cancelamento desse agendamento
  Então o sistema deve atualizar o status do agendamento para "CANCELLED"
  E o horário "14:00" do dia "2026-12-11" deve estar disponível para "Corte de cabelo"
  E um novo cliente "Ana Lima" com contato "ana@email.com" consegue agendar "Corte de cabelo" para "2026-12-11T14:00:00"
```

Todos os cenários começam com `Dado que agora é "2026-12-10T10:00:00"` (no bloco `Contexto`), então
"2026-12-11" é sempre amanhã e "2026-12-09" é sempre passado.

## Como executar

Na pasta `api`:

```bash
mvn test "-Dtest=com.agendafacil.bdd.**"
```

Apenas um grupo de cenários, por tag:

```bash
mvn test "-Dtest=com.agendafacil.bdd.**" "-Dcucumber.filter.tags=@RN04"
mvn test "-Dtest=com.agendafacil.bdd.**" "-Dcucumber.filter.tags=@falha"
```

Os relatórios são gerados em:

| Relatório | Local |
|---|---|
| HTML (abrir no navegador) | `api/target/cucumber-report.html` |
| JSON | `api/target/cucumber-report.json` |
| Console (formato `pretty`) | saída do Maven |

## Evidências

Execução de 07/12/2026, guardada em [`evidencias/bdd`](evidencias/bdd):

| Arquivo | Conteúdo |
|---|---|
| `maven-test.log` | Saída completa do Maven, com cada passo e o resumo final |
| `cucumber-report.html` | Relatório HTML do Cucumber (abrir no navegador) |
| `cucumber-report.json` | Mesmo resultado em JSON |

Resumo da execução:

```
11 Scenarios (11 passed)
52 Steps (52 passed)
[INFO] BUILD SUCCESS
```

## Observações e limitações

- Os cenários usam H2 em memória, não o PostgreSQL do Docker. O comportamento das regras é o mesmo,
  pois ambos passam pelas mesmas migrações do Flyway.
- A concorrência (dois clientes pedindo o mesmo horário no mesmo instante) não é coberta pelo BDD,
  porque os passos são sequenciais. Ela está registrada como limitação conhecida nas decisões da Fase 0.
- Os passos buscam o serviço pelo nome via `GET /services`. Por isso, se a carga inicial mudar de nome,
  os cenários acusam o problema na hora, com a mensagem "Serviço não cadastrado".
