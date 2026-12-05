package com.agendafacil.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CreationApiTest extends ApiIntegrationTest {

    @Test
    void listsSeededServices() throws Exception {
        fetch("/services")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Corte de cabelo"))
                .andExpect(jsonPath("$[0].description").value("Corte masculino ou feminino"))
                .andExpect(jsonPath("$[0].price").value(50.0))
                .andExpect(jsonPath("$[0].durationMinutes").value(30));
    }

    @Test
    void createsConfirmedAppointment() throws Exception {
        book(3, TOMORROW + "T14:00:00")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.customerName").value("Maria Silva"))
                .andExpect(jsonPath("$.customerContact").value("maria@email.com"))
                .andExpect(jsonPath("$.service.id").value(3))
                .andExpect(jsonPath("$.service.name").value("Corte + Barba"))
                .andExpect(jsonPath("$.service.durationMinutes").value(60))
                .andExpect(jsonPath("$.startTime").value(TOMORROW + "T14:00:00"))
                .andExpect(jsonPath("$.endTime").value(TOMORROW + "T15:00:00"))
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
        assertThat(appointmentCount()).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"customerContact\":\"a@b.com\",\"serviceId\":1,\"startTime\":\"2026-12-11T14:00:00\"}",
            "{\"customerName\":\"  \",\"customerContact\":\"a@b.com\",\"serviceId\":1,\"startTime\":\"2026-12-11T14:00:00\"}",
            "{\"customerName\":\"Ana\",\"serviceId\":1,\"startTime\":\"2026-12-11T14:00:00\"}",
            "{\"customerName\":\"Ana\",\"customerContact\":\"a@b.com\",\"startTime\":\"2026-12-11T14:00:00\"}",
            "{\"customerName\":\"Ana\",\"customerContact\":\"a@b.com\",\"serviceId\":1}",
            "{\"customerName\":\"Ana\",\"customerContact\":\"a@b.com\",\"serviceId\":1.5,\"startTime\":\"2026-12-11T14:00:00\"}",
            "{\"customerName\":\"Ana\",\"customerContact\":\"a@b.com\",\"serviceId\":1,\"startTime\":\"amanhã\"}",
            "isto não é json"
    })
    void rejectsInvalidBody(String body) throws Exception {
        postAppointment(body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/appointments"))
                .andExpect(jsonPath("$.timestamp").value("2026-12-10T10:00:00"));
        assertThat(appointmentCount()).isZero();
    }

    @Test
    void rejectsTooLongName() throws Exception {
        postAppointment("""
                {"customerName":"%s","customerContact":"a@b.com","serviceId":1,"startTime":"2026-12-11T14:00:00"}
                """.formatted("a".repeat(151)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void rejectsUnknownService() throws Exception {
        book(99, TOMORROW + "T14:00:00")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("SERVICE_NOT_FOUND"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"2026-12-09T14:00:00", "2026-12-10T09:30:00", "2026-12-10T10:00:00"})
    void rejectsPastOrPresentStart(String start) throws Exception {
        book(1, start)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("PAST_DATE"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"2026-12-11T07:30:00", "2026-12-11T17:30:00", "2026-12-11T14:10:00"})
    void rejectsOutsideBusinessHours(String start) throws Exception {
        book(3, start)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("OUTSIDE_BUSINESS_HOURS"));
    }

    @Test
    void rejectsOverlapAndAcceptsAdjacent() throws Exception {
        book(3, TOMORROW + "T14:00:00").andExpect(status().isCreated());

        book(1, TOMORROW + "T14:30:00")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TIME_CONFLICT"))
                .andExpect(jsonPath("$.message").value("Horário indisponível"));
        book(1, TOMORROW + "T13:30:00").andExpect(status().isCreated());
        book(1, TOMORROW + "T15:00:00").andExpect(status().isCreated());
        assertThat(appointmentCount()).isEqualTo(3);
    }
}
