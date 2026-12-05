package com.agendafacil.exception;

import org.springframework.http.HttpStatus;

/** Catálogo de erros do contrato (docs/00-decisoes-fase0.md, seção 4.5). */
public enum ErrorCode {
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "Requisição inválida"),
    SERVICE_NOT_FOUND(HttpStatus.NOT_FOUND, "Serviço não encontrado"),
    APPOINTMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "Agendamento não encontrado"),
    PAST_DATE(HttpStatus.UNPROCESSABLE_ENTITY, "A data e o horário devem estar no futuro"),
    OUTSIDE_BUSINESS_HOURS(HttpStatus.UNPROCESSABLE_ENTITY,
            "Fora do expediente: use inícios a cada 30 minutos, entre 08:00 e o término até 18:00"),
    TIME_CONFLICT(HttpStatus.CONFLICT, "Horário indisponível"),
    ALREADY_CANCELLED(HttpStatus.CONFLICT, "Agendamento já está cancelado"),
    SERVICE_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "Serviço temporariamente indisponível"),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno inesperado");

    private final HttpStatus status;
    private final String message;

    ErrorCode(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }

    public HttpStatus status() {
        return status;
    }

    public String message() {
        return message;
    }
}
