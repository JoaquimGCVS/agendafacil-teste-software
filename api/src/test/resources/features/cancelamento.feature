# language: pt
@cancelamento
Funcionalidade: Cancelar agendamento (RF04)
  Como cliente do AgendaFácil
  Quero cancelar um agendamento que não vou mais usar
  Para que o horário fique livre para outra pessoa

  Contexto:
    Dado que agora é "2026-12-10T10:00:00"

  @sucesso @regra-de-negocio @RN05 @RN06
  Cenário: Cancelar agendamento libera o horário
    Dado que existe um agendamento ativo de "Corte de cabelo" para "2026-12-11T14:00:00"
    Quando o cliente solicita o cancelamento desse agendamento
    Então o sistema deve atualizar o status do agendamento para "CANCELLED"
    E o horário "14:00" do dia "2026-12-11" deve estar disponível para "Corte de cabelo"
    E um novo cliente "Ana Lima" com contato "ana@email.com" consegue agendar "Corte de cabelo" para "2026-12-11T14:00:00"

  @falha @RN05
  Cenário: Não permitir cancelar um agendamento já cancelado
    Dado que existe um agendamento cancelado de "Corte de cabelo" para "2026-12-11T14:00:00"
    Quando o cliente solicita o cancelamento desse agendamento
    Então o sistema deve rejeitar a solicitação com status 409 e código "ALREADY_CANCELLED"
    E o agendamento deve continuar com status "CANCELLED"

  @falha @RN05
  Cenário: Não permitir cancelar um agendamento inexistente
    Quando o cliente solicita o cancelamento do agendamento de id 9999
    Então o sistema deve rejeitar a solicitação com status 404 e código "APPOINTMENT_NOT_FOUND"
