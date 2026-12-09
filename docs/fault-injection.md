# Desafio 2 — Fault Injection

Os testes simulam falhas em componentes internos da API, usando spies do Mockito sobre o contexto Spring e H2. A suíte automatizada está em `api/src/test/java/com/agendafacil/faultinjection/FaultInjectionApiTest.java`.

## Cenários e resultados esperados

| Funcionalidade | Ponto de injeção | Falha simulada | Resposta esperada | Verificação de consistência |
|---|---|---|---|---|
| Criar agendamento (RF02) | `AppointmentRepository.save` | `DataAccessResourceFailureException` | 503 `SERVICE_UNAVAILABLE`, sem detalhes internos | Nenhum agendamento persistido |
| Cancelar agendamento (RF04) | `AppointmentRepository.save` | `DataAccessResourceFailureException` | 503 `SERVICE_UNAVAILABLE`, sem detalhes internos | Status continua `CONFIRMED`; o horário permanece ocupado |
| Consultar disponibilidade (RF05) | `ConflictChecker.occupiedWithin` | `IllegalStateException` inesperada | 500 `INTERNAL_ERROR`, sem detalhes internos | A falha não altera dados |

Os dois primeiros cenários exercitam falhas de acesso a dados nas operações transacionais. O terceiro cobre a resposta genérica para uma falha não prevista durante a consulta.

## Execução

Na pasta `api`:

```bash
mvn test -Dtest=FaultInjectionApiTest
```

## Análise

O tratamento global converte falhas de persistência em 503 e falhas inesperadas em 500 sem incluir a mensagem interna na resposta. Na criação, a falha antes de concluir `save` deixa a tabela sem registro. No cancelamento, a exceção provoca rollback da transação: o status permanece `CONFIRMED` e a disponibilidade continua excluindo o horário.

Os testes validam falhas simuladas em pontos específicos e a consistência observável no banco H2. Eles não simulam queda real do PostgreSQL, perda de rede nem falha física durante o commit. A limitação conhecida de concorrência no agendamento também não é coberta por estes cenários.

## Possíveis melhorias

### Por cenário

| Cenário | Observação | Melhoria proposta |
|---|---|---|
| Criar agendamento (RF02) | O cliente recebe 503, mas não sabe se pode tentar de novo nem quando | Enviar o header `Retry-After` no 503 e documentar no Swagger que a criação pode ser repetida com segurança |
| Criar agendamento (RF02) | A falha acontece antes de `save` gravar qualquer coisa, então o teste não prova o rollback de uma escrita já feita | Novo cenário com falha depois do `save` (por exemplo, no `flush` ou no commit), para confirmar que nada fica salvo pela metade |
| Cancelar agendamento (RF04) | O rollback mantém o estado correto, mas uma falha passageira do banco vira erro para o cliente | Retry com backoff exponencial e poucas tentativas para falhas transitórias de acesso a dados, só em operações idempotentes como o cancelamento |
| Consultar disponibilidade (RF05) | A resposta 500 é genérica e não ajuda a achar a causa | Incluir um ID de correlação na resposta e no log, para ligar a reclamação do cliente à linha do erro sem expor detalhes internos |

### Gerais

1. **Timeout e circuit breaker no acesso ao banco.** Hoje só existe o timeout de 5 s para obter uma
   conexão do pool (`DB_CONNECTION_TIMEOUT_MS`). Um timeout de consulta e um circuit breaker (por
   exemplo, com Resilience4j) evitariam que um banco lento prenda todas as threads da aplicação.
2. **Trava contra agendamentos simultâneos.** A verificação de conflito e o `save` não são atômicos:
   duas requisições ao mesmo tempo podem passar pela verificação e gravar horários conflitantes. Uma
   constraint de exclusão no PostgreSQL (`EXCLUDE USING gist` sobre o intervalo dos agendamentos
   ativos) ou um lock pessimista resolveria, e um teste concorrente confirmaria.
3. **Falhas reais de infraestrutura.** Repetir os cenários contra o PostgreSQL do Docker Compose,
   derrubando o contêiner ou cortando a rede durante a requisição (por exemplo, com Testcontainers e
   Toxiproxy), para cobrir o que os spies do Mockito não simulam.
4. **Health check.** Expor o estado do banco pelo Actuator (`/actuator/health`), para que um
   orquestrador pare de mandar tráfego enquanto o banco estiver indisponível.

## Evidências

O log da execução da suíte fica em `docs/evidencias/fault-injection/maven-test.log`.
