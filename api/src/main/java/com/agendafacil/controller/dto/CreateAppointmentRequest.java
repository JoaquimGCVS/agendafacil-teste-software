package com.agendafacil.controller.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

/** RN01: nome e contato do cliente são obrigatórios. */
public record CreateAppointmentRequest(
        @Schema(example = "Maria Silva")
        @NotBlank(message = "é obrigatório") @Size(max = 150, message = "máximo de 150 caracteres")
        String customerName,

        @Schema(example = "maria@email.com")
        @NotBlank(message = "é obrigatório") @Size(max = 150, message = "máximo de 150 caracteres")
        String customerContact,

        @Schema(example = "1")
        @NotNull(message = "é obrigatório")
        Long serviceId,

        @Schema(example = "2027-03-10T14:00:00")
        @NotNull(message = "é obrigatório")
        LocalDateTime startTime) {
}
