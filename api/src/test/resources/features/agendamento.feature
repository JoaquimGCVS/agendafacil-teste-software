# language: pt
@agendamento
Funcionalidade: Realizar agendamento (RF02)
  Como cliente do AgendaFácil
  Quero agendar um serviço em uma data e horário
  Para garantir meu atendimento sem conflitar com outros clientes

  Contexto:
    Dado que agora é "2026-12-10T10:00:00"

  @sucesso @RN07
  Cenário: Agendamento realizado com sucesso
    Dado que existe o serviço "Corte + Barba" cadastrado
    E que o horário "14:00" do dia "2026-12-11" está disponível para "Corte + Barba"
    Quando o cliente "Maria Silva" com contato "maria@email.com" solicita "Corte + Barba" para "2026-12-11T14:00:00"
    Então o sistema deve confirmar o agendamento
    E o agendamento deve terminar em "2026-12-11T15:00:00"
    E o horário "14:00" do dia "2026-12-11" não deve mais estar disponível para "Corte de cabelo"

  @regra-de-negocio @RN04
  Cenário: Impedir agendamento em horário ocupado, considerando a duração do serviço
    Dado que existe um agendamento ativo de "Corte + Barba" para "2026-12-11T14:00:00"
    Quando o cliente "João Souza" com contato "joao@email.com" solicita "Corte de cabelo" para "2026-12-11T14:30:00"
    Então o sistema deve rejeitar a solicitação com status 409 e código "TIME_CONFLICT"
    E deve informar a mensagem "Horário indisponível"
    E deve existir apenas 1 agendamento cadastrado

  @regra-de-negocio @RN04
  Cenário: Agendamentos encostados não são considerados conflitantes
    Dado que existe um agendamento ativo de "Corte + Barba" para "2026-12-11T14:00:00"
    Quando o cliente "João Souza" com contato "joao@email.com" solicita "Barba" para "2026-12-11T15:00:00"
    Então o sistema deve confirmar o agendamento
    E deve existir apenas 2 agendamentos cadastrados

  @falha @RN02
  Cenário: Rejeitar agendamento de serviço não cadastrado
    Quando o cliente "Maria Silva" com contato "maria@email.com" solicita o serviço de id 99 para "2026-12-11T14:00:00"
    Então o sistema deve rejeitar a solicitação com status 404 e código "SERVICE_NOT_FOUND"
    E deve existir apenas 0 agendamentos cadastrados

  @falha @RN03
  Cenário: Rejeitar agendamento para data passada
    Quando o cliente "Maria Silva" com contato "maria@email.com" solicita "Corte de cabelo" para "2026-12-09T14:00:00"
    Então o sistema deve rejeitar a solicitação com status 422 e código "PAST_DATE"
    E deve existir apenas 0 agendamentos cadastrados

  @falha @RN01
  Esquema do Cenário: Rejeitar agendamento sem os dados obrigatórios do cliente
    Quando o cliente "<nome>" com contato "<contato>" solicita "Corte de cabelo" para "2026-12-11T14:00:00"
    Então o sistema deve rejeitar a solicitação com status 400 e código "VALIDATION_ERROR"
    E deve existir apenas 0 agendamentos cadastrados

    Exemplos:
      | nome        | contato         | situação          |
      |             | maria@email.com | sem nome          |
      | Maria Silva |                 | sem contato       |
      |             |                 | sem nome e contato |
