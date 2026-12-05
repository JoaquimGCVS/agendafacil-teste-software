# Funcionalidades e regras de negócio

Complementa as [decisões da Fase 0](00-decisoes-fase0.md), que definem o contrato da API.

## Funcionalidades escolhidas

Foram escolhidos os cinco requisitos do catálogo, para que cada desafio de teste tenha um
comportamento realista para explorar.

| ID | Funcionalidade | Endpoint |
|---|---|---|
| RF01 | Consultar serviços | `GET /services` |
| RF02 | Realizar agendamento | `POST /appointments` |
| RF03 | Consultar agendamentos | `GET /appointments`, `GET /appointments/{id}` |
| RF04 | Cancelar agendamento | `PATCH /appointments/{id}/cancel` |
| RF05 | Verificar disponibilidade | `GET /appointments/availability` |

## Regras de negócio e onde são aplicadas

| ID | Regra | Implementação | Erro |
|---|---|---|---|
| RN01 | Nome e contato obrigatórios (até 150 caracteres) | `CreateAppointmentRequest` | 400 `VALIDATION_ERROR` |
| RN02 | Só serviços cadastrados | `AppointmentService.create` | 404 `SERVICE_NOT_FOUND` |
| RN03 | Início estritamente no futuro | `AppointmentService.create` | 422 `PAST_DATE` |
| RN04 | Sem sobreposição entre agendamentos ativos | `ConflictChecker`, `TimeSlot` | 409 `TIME_CONFLICT` |
| RN05 | Só cancela o que existe e não está cancelado | `AppointmentService.cancel` | 404 `APPOINTMENT_NOT_FOUND`, 409 `ALREADY_CANCELLED` |
| RN06 | Cancelar libera o horário | Só `CONFIRMED` entra na verificação de conflito | — |
| RN07 | Confirmado somente após as validações | Transação única; criado já como `CONFIRMED` | — |

Expediente (decisão da Fase 0): 08:00 às 18:00, agenda única; violação retorna 422 `OUTSIDE_BUSINESS_HOURS`.

## Decisões complementares (pontos que o contrato não definia)

Precisam ser confirmadas pelo grupo, em especial por quem escreve os testes.

| Ponto | Decisão | Justificativa |
|---|---|---|
| Alinhamento aos slots | O início precisa ser em `:00` ou `:30`, sem segundos; senão 422 `OUTSIDE_BUSINESS_HOURS` | Mantém o `POST` coerente com a disponibilidade |
| Disponibilidade no passado | Data passada retorna lista vazia; hoje, só inícios posteriores ao momento atual | Nunca oferecer um horário que o `POST` recusaria |
| Cancelar agendamento já ocorrido | Permitido | O contrato prevê apenas os erros 404 e 409 |
| Dias de funcionamento | Todos os dias, sem feriados | O contrato não restringe |
| Fuso | `America/Sao_Paulo` (configurável) | O contêiner usa UTC por padrão, o que deslocaria a RN03 em 3 horas |
| Ordenação | Serviços por `id`; agendamentos por início | Respostas previsíveis para os testes |
| Resposta do `POST` | 201 com cabeçalho `Location` | Convenção REST |
| Falha ao abrir ou confirmar transação | 503 `SERVICE_UNAVAILABLE`, como `DataAccessException` | Banco fora do ar costuma surgir como `TransactionException` |
| Banco indisponível | Desiste da conexão após 5 s | O padrão de 30 s deixaria o cliente esperando |
| Rota, método ou tipo de conteúdo inválido | 404, 405 ou 415 com códigos `NOT_FOUND`, `METHOD_NOT_ALLOWED`, `UNSUPPORTED_MEDIA_TYPE` | Evita responder 500 a erro do cliente |

## Limitações conhecidas

- **Concorrência:** duas requisições simultâneas para o mesmo horário podem ser ambas confirmadas.
  Possíveis melhorias: lock pessimista ou constraint de exclusão no PostgreSQL. Se for usada uma
  constraint, a violação deve ser tratada como 409, pois hoje cairia em 503.
- A listagem de agendamentos não é paginada.
- Sem autenticação, múltiplos profissionais ou fuso por cliente.
