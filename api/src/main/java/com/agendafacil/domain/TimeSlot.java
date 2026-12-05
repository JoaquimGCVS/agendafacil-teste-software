package com.agendafacil.domain;

import java.time.LocalDateTime;

/** Intervalo [start, end) ocupado por um atendimento. */
public record TimeSlot(LocalDateTime start, LocalDateTime end) {

    public static TimeSlot of(LocalDateTime start, int durationMinutes) {
        return new TimeSlot(start, start.plusMinutes(durationMinutes));
    }

    /** RN04: intervalos encostados (um termina quando o outro começa) não conflitam. */
    public boolean overlaps(TimeSlot other) {
        return start.isBefore(other.end) && end.isAfter(other.start);
    }
}
