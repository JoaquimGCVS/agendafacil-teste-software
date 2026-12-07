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

## Evidências

O log da execução da suíte fica em `docs/evidencias/fault-injection/maven-test.log`.
