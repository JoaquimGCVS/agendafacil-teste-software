package com.agendafacil.exception;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.TransactionException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Converte toda falha no formato padrão de erro, sem expor detalhes internos. */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private final Clock clock;

    public GlobalExceptionHandler(Clock clock) {
        this.clock = clock;
    }

    @ExceptionHandler(BusinessException.class)
    ResponseEntity<ApiError> business(BusinessException e, HttpServletRequest request) {
        return respond(e.getCode(), request);
    }

    /** TransactionException cobre o banco fora do ar na abertura ou no commit da transação. */
    @ExceptionHandler({DataAccessException.class, TransactionException.class})
    ResponseEntity<ApiError> dataAccess(Exception e, HttpServletRequest request) {
        log.error("Falha de acesso a dados em {}", request.getRequestURI(), e);
        return respond(ErrorCode.SERVICE_UNAVAILABLE, request);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> unexpected(Exception e, HttpServletRequest request) {
        log.error("Erro inesperado em {}", request.getRequestURI(), e);
        return respond(ErrorCode.INTERNAL_ERROR, request);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .sorted()
                .collect(Collectors.joining("; "));
        return handleExceptionInternal(e, message, headers, status, request);
    }

    /** Erros detectados pelo próprio Spring MVC (JSON malformado, rota inexistente, método errado...). */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception e, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        HttpStatus resolved = HttpStatus.valueOf(status.value());
        String code;
        String message;
        if (resolved.is5xxServerError()) {
            log.error("Erro inesperado", e);
            code = ErrorCode.INTERNAL_ERROR.name();
            message = ErrorCode.INTERNAL_ERROR.message();
        } else if (resolved == HttpStatus.BAD_REQUEST) {
            code = ErrorCode.VALIDATION_ERROR.name();
            message = body instanceof String text ? text : "Campo ausente ou com formato inválido";
        } else {
            code = resolved.name();
            message = resolved.getReasonPhrase();
        }
        String path = ((ServletWebRequest) request).getRequest().getRequestURI();
        return new ResponseEntity<>(error(resolved, code, message, path), headers, resolved);
    }

    private ResponseEntity<ApiError> respond(ErrorCode code, HttpServletRequest request) {
        return ResponseEntity.status(code.status())
                .body(error(code.status(), code.name(), code.message(), request.getRequestURI()));
    }

    private ApiError error(HttpStatus status, String code, String message, String path) {
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
        return new ApiError(now, status.value(), code, message, path);
    }
}
