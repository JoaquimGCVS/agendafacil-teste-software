package com.agendafacil.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class QueryCancelAvailabilityApiTest extends ApiIntegrationTest {

    @Test
    void listsOrderedByStartAndFiltersByStatusAndDate() throws Exception {
        long later = bookedId(1, "2026-12-12T09:00:00");
        long sooner = bookedId(1, TOMORROW + "T15:00:00");
        long cancelled = bookedId(1, TOMORROW + "T09:00:00");
        cancel(cancelled);

        fetch("/appointments").andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", contains((int) cancelled, (int) sooner, (int) later)));
        fetch("/appointments?status=CONFIRMED")
                .andExpect(jsonPath("$[*].id", contains((int) sooner, (int) later)));
        fetch("/appointments?date=" + TOMORROW)
                .andExpect(jsonPath("$[*].id", contains((int) cancelled, (int) sooner)));
        fetch("/appointments?status=CANCELLED&date=" + TOMORROW)
                .andExpect(jsonPath("$[*].id", contains((int) cancelled)));
        fetch("/appointments?date=2027-01-01").andExpect(jsonPath("$.length()").value(0));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/appointments?status=PENDING",
            "/appointments?date=11/12/2026",
            "/appointments/abc",
            "/appointments/availability?date=2026-12-11",
            "/appointments/availability?serviceId=1",
            "/appointments/availability?serviceId=1&date=x"
    })
    void rejectsInvalidParameters(String url) throws Exception {
        fetch(url).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void findsById() throws Exception {
        long id = bookedId(2, TOMORROW + "T09:00:00");

        fetch("/appointments/" + id).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.service.name").value("Barba"))
                .andExpect(jsonPath("$.endTime").value(TOMORROW + "T09:30:00"));
        fetch("/appointments/999999").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("APPOINTMENT_NOT_FOUND"))
                .andExpect(jsonPath("$.path").value("/appointments/999999"));
    }

    @Test
    void cancelChangesStatusAndFreesTheSlot() throws Exception {
        long id = bookedId(1, TOMORROW + "T09:00:00");

        cancel(id).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));

        fetch("/appointments/" + id).andExpect(jsonPath("$.status").value("CANCELLED"));
        book(1, TOMORROW + "T09:00:00").andExpect(status().isCreated());
        assertThat(appointmentCount()).isEqualTo(2);
    }

    @Test
    void cancelRejectsMissingAndAlreadyCancelled() throws Exception {
        cancel(999999).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("APPOINTMENT_NOT_FOUND"));

        long id = bookedId(1, TOMORROW + "T09:00:00");
        cancel(id);
        cancel(id).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ALREADY_CANCELLED"));
    }

    @Test
    void availabilitySkipsSlotsThatWouldOverlap() throws Exception {
        book(3, TOMORROW + "T09:00:00");

        fetch("/appointments/availability?serviceId=3&date=" + TOMORROW)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.date").value(TOMORROW))
                .andExpect(jsonPath("$.serviceId").value(3))
                .andExpect(jsonPath("$.availableSlots[0]").value("08:00"))
                .andExpect(jsonPath("$.availableSlots[1]").value("10:00"))
                .andExpect(jsonPath("$.availableSlots", not(hasItem("08:30"))))
                .andExpect(jsonPath("$.availableSlots", not(hasItem("09:30"))))
                .andExpect(jsonPath("$.availableSlots", hasItem("17:00")))
                .andExpect(jsonPath("$.availableSlots", not(hasItem("17:30"))));
    }

    @Test
    void availabilityIgnoresCancelled() throws Exception {
        cancel(bookedId(1, TOMORROW + "T08:00:00"));

        fetch("/appointments/availability?serviceId=1&date=" + TOMORROW)
                .andExpect(jsonPath("$.availableSlots[0]").value("08:00"))
                .andExpect(jsonPath("$.availableSlots.length()").value(20));
    }

    @Test
    void availabilityOmitsPastTimes() throws Exception {
        fetch("/appointments/availability?serviceId=1&date=" + TODAY)
                .andExpect(jsonPath("$.availableSlots[0]").value("10:30"));
        fetch("/appointments/availability?serviceId=1&date=2026-12-09")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableSlots.length()").value(0));
    }

    @Test
    void availabilityRejectsUnknownService() throws Exception {
        fetch("/appointments/availability?serviceId=99&date=" + TOMORROW)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("SERVICE_NOT_FOUND"));
    }
}
