package com.agendafacil.faultinjection;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agendafacil.domain.Appointment;
import com.agendafacil.domain.TimeSlot;
import com.agendafacil.service.ConflictChecker;
import com.agendafacil.repository.AppointmentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import com.agendafacil.integration.ApiIntegrationTest;

class FaultInjectionApiTest extends ApiIntegrationTest {

    @MockitoSpyBean
    AppointmentRepository appointments;

    @MockitoSpyBean
    ConflictChecker conflicts;

    @Test
    void databaseFailureWhileCreatingReturns503AndPersistsNothing() throws Exception {
        doThrow(new DataAccessResourceFailureException("falha simulada ao salvar"))
                .when(appointments).save(any(Appointment.class));

        book(1, TOMORROW + "T14:00:00")
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("SERVICE_UNAVAILABLE"))
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.path").value("/appointments"))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("falha simulada"))));

        assertThat(appointmentCount()).isZero();
    }

    @Test
    void databaseFailureWhileCancellingReturns503AndKeepsAppointmentConfirmed() throws Exception {
        long id = bookedId(1, TOMORROW + "T14:00:00");
        doThrow(new DataAccessResourceFailureException("falha simulada ao cancelar"))
                .when(appointments).save(any(Appointment.class));

        cancel(id)
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("SERVICE_UNAVAILABLE"))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("falha simulada"))));

        assertThat(jdbc.queryForObject("SELECT status FROM appointments WHERE id = ?", String.class, id))
                .isEqualTo("CONFIRMED");
        fetch("/appointments/availability?serviceId=1&date=" + TOMORROW)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableSlots", org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.hasItem("14:00"))));
    }

    @Test
    void unexpectedFailureCheckingAvailabilityReturns500WithoutInternalDetails() throws Exception {
        doThrow(new IllegalStateException("detalhe interno simulado"))
                .when(conflicts).occupiedWithin(any(TimeSlot.class));

        fetch("/appointments/availability?serviceId=1&date=" + TOMORROW)
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("detalhe interno simulado"))));
    }
}
