package com.agendafacil.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.agendafacil.domain.Appointment;
import com.agendafacil.domain.AppointmentStatus;
import com.agendafacil.domain.ServiceOffering;
import com.agendafacil.domain.TimeSlot;
import com.agendafacil.exception.BusinessException;
import com.agendafacil.exception.ErrorCode;
import com.agendafacil.repository.AppointmentRepository;
import com.agendafacil.repository.ServiceOfferingRepository;
import com.agendafacil.service.AppointmentService;
import com.agendafacil.service.ConflictChecker;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

    private static final LocalDateTime TOMORROW_2PM = LocalDateTime.parse("2026-12-11T14:00:00");
    private static final ServiceOffering HAIRCUT =
            new ServiceOffering(1L, "Corte", "Corte", new BigDecimal("50.00"), 30);

    @Mock
    AppointmentRepository appointments;

    @Mock
    ServiceOfferingRepository services;

    AppointmentService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-10T10:00:00Z"), ZoneOffset.UTC);
        service = new AppointmentService(appointments, services, new ConflictChecker(appointments), clock);
    }

    @Test
    void conflictingBookingIsNotSaved() {
        when(services.findById(1L)).thenReturn(Optional.of(HAIRCUT));
        when(appointments.existsOverlapping(AppointmentStatus.CONFIRMED, TOMORROW_2PM, TOMORROW_2PM.plusMinutes(30)))
                .thenReturn(true);

        assertThatThrownBy(() -> service.create("Ana", "a@b.com", 1L, TOMORROW_2PM))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getCode()).isEqualTo(ErrorCode.TIME_CONFLICT));
        verify(appointments, never()).save(any());
    }

    @Test
    void cancellingTwiceIsRejected() {
        Appointment appointment = Appointment.confirmed("Ana", "a@b.com", HAIRCUT, TimeSlot.of(TOMORROW_2PM, 30));
        appointment.cancel();
        when(appointments.findById(7L)).thenReturn(Optional.of(appointment));

        assertThatThrownBy(() -> service.cancel(7L))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getCode()).isEqualTo(ErrorCode.ALREADY_CANCELLED));
        verify(appointments, never()).save(any());
    }

    @Test
    void cancellingPersistsTheNewStatus() {
        Appointment appointment = Appointment.confirmed("Ana", "a@b.com", HAIRCUT, TimeSlot.of(TOMORROW_2PM, 30));
        when(appointments.findById(7L)).thenReturn(Optional.of(appointment));
        when(appointments.save(appointment)).thenReturn(appointment);

        assertThat(service.cancel(7L).getStatus()).isEqualTo(AppointmentStatus.CANCELLED);
        verify(appointments).save(appointment);
    }

    @Test
    void cancellingUnknownAppointmentIsRejected() {
        when(appointments.findById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.cancel(7L))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getCode()).isEqualTo(ErrorCode.APPOINTMENT_NOT_FOUND));
    }
}
