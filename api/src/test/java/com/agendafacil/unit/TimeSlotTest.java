package com.agendafacil.unit;

import static org.assertj.core.api.Assertions.assertThat;

import com.agendafacil.domain.TimeSlot;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TimeSlotTest {

    private static final TimeSlot EXISTING = slot("10:00", "11:00");

    @ParameterizedTest(name = "{0}-{1} conflita com 10:00-11:00: {2}")
    @CsvSource({
            "10:00, 11:00, true",
            "09:30, 10:30, true",
            "10:30, 11:30, true",
            "10:15, 10:45, true",
            "09:00, 12:00, true",
            "09:00, 10:00, false",
            "11:00, 12:00, false",
            "08:00, 09:00, false"
    })
    @DisplayName("RN04: conflito considera a duração; horários encostados não conflitam")
    void overlap(String start, String end, boolean expected) {
        assertThat(slot(start, end).overlaps(EXISTING)).isEqualTo(expected);
        assertThat(EXISTING.overlaps(slot(start, end))).isEqualTo(expected);
    }

    private static TimeSlot slot(String start, String end) {
        return new TimeSlot(LocalDateTime.parse("2026-12-10T" + start), LocalDateTime.parse("2026-12-10T" + end));
    }
}
