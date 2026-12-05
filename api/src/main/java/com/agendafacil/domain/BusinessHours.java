package com.agendafacil.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Stream;

/** Expediente da agenda única: 08:00 às 18:00, com inícios a cada 30 minutos. */
public final class BusinessHours {

    public static final LocalTime OPENING = LocalTime.of(8, 0);
    public static final LocalTime CLOSING = LocalTime.of(18, 0);
    public static final int SLOT_MINUTES = 30;

    private BusinessHours() {
    }

    public static boolean allows(LocalDateTime start, int durationMinutes) {
        LocalDate day = start.toLocalDate();
        boolean aligned = start.getMinute() % SLOT_MINUTES == 0 && start.getSecond() == 0 && start.getNano() == 0;
        return aligned
                && !start.isBefore(day.atTime(OPENING))
                && !start.plusMinutes(durationMinutes).isAfter(day.atTime(CLOSING));
    }

    /** Todos os inícios do dia em que um atendimento com essa duração termina dentro do expediente. */
    public static List<LocalDateTime> startsFor(LocalDate day, int durationMinutes) {
        return Stream.iterate(day.atTime(OPENING),
                        start -> start.toLocalDate().equals(day),
                        start -> start.plusMinutes(SLOT_MINUTES))
                .filter(start -> allows(start, durationMinutes))
                .toList();
    }
}
