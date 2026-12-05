package com.agendafacil.unit;

import static org.assertj.core.api.Assertions.assertThat;

import com.agendafacil.domain.BusinessHours;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BusinessHoursTest {

    @ParameterizedTest(name = "início {0}, {1} min: aceito = {2}")
    @CsvSource({
            "08:00, 30, true",
            "17:30, 30, true",
            "16:30, 90, true",
            "07:30, 30, false",
            "17:30, 60, false",
            "18:00, 30, false",
            "23:30, 60, false",
            "10:10, 30, false",
            "10:00:01, 30, false"
    })
    void fits(String start, int minutes, boolean expected) {
        assertThat(BusinessHours.allows(LocalDateTime.parse("2026-12-10T" + start), minutes)).isEqualTo(expected);
    }

    @Test
    void startsRespectTheEndOfTheDay() {
        var starts = BusinessHours.startsFor(LocalDate.of(2026, 12, 10), 90);

        assertThat(starts).hasSize(18);
        assertThat(starts.getFirst()).isEqualTo(LocalDateTime.parse("2026-12-10T08:00"));
        assertThat(starts.getLast()).isEqualTo(LocalDateTime.parse("2026-12-10T16:30"));
    }
}
