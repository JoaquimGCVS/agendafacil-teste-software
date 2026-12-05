package com.agendafacil.service;

import com.agendafacil.domain.Appointment;
import com.agendafacil.domain.AppointmentStatus;
import com.agendafacil.domain.TimeSlot;
import com.agendafacil.repository.AppointmentRepository;
import java.util.List;
import org.springframework.stereotype.Component;

/** RN04 e RN06: somente agendamentos CONFIRMED ocupam horário. */
@Component
public class ConflictChecker {

    private final AppointmentRepository appointments;

    public ConflictChecker(AppointmentRepository appointments) {
        this.appointments = appointments;
    }

    public boolean isTaken(TimeSlot slot) {
        return appointments.existsOverlapping(AppointmentStatus.CONFIRMED, slot.start(), slot.end());
    }

    /** Intervalos ocupados que tocam a janela informada, obtidos em uma única consulta. */
    public List<TimeSlot> occupiedWithin(TimeSlot window) {
        return appointments
                .findByStatusAndStartTimeLessThanAndEndTimeGreaterThan(
                        AppointmentStatus.CONFIRMED, window.end(), window.start())
                .stream()
                .map(this::slotOf)
                .toList();
    }

    private TimeSlot slotOf(Appointment appointment) {
        return new TimeSlot(appointment.getStartTime(), appointment.getEndTime());
    }
}
