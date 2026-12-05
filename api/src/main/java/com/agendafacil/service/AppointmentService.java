package com.agendafacil.service;

import com.agendafacil.domain.Appointment;
import com.agendafacil.domain.AppointmentStatus;
import com.agendafacil.domain.BusinessHours;
import com.agendafacil.domain.ServiceOffering;
import com.agendafacil.domain.TimeSlot;
import com.agendafacil.exception.BusinessException;
import com.agendafacil.exception.ErrorCode;
import com.agendafacil.repository.AppointmentRepository;
import com.agendafacil.repository.ServiceOfferingRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** RF02, RF03 e RF04. */
@Service
public class AppointmentService {

    private final AppointmentRepository appointments;
    private final ServiceOfferingRepository services;
    private final ConflictChecker conflicts;
    private final Clock clock;

    public AppointmentService(AppointmentRepository appointments, ServiceOfferingRepository services,
                              ConflictChecker conflicts, Clock clock) {
        this.appointments = appointments;
        this.services = services;
        this.conflicts = conflicts;
        this.clock = clock;
    }

    /**
     * A ordem das validações segue o contrato (seção 4.3); RN01 é verificada antes, no controller.
     * Limitação conhecida: duas requisições simultâneas podem passar juntas pela verificação de conflito.
     */
    @Transactional
    public Appointment create(String customerName, String customerContact, Long serviceId, LocalDateTime startTime) {
        ServiceOffering service = services.findById(serviceId)
                .orElseThrow(() -> new BusinessException(ErrorCode.SERVICE_NOT_FOUND));
        if (!startTime.isAfter(LocalDateTime.now(clock))) {
            throw new BusinessException(ErrorCode.PAST_DATE);
        }
        if (!BusinessHours.allows(startTime, service.getDurationMinutes())) {
            throw new BusinessException(ErrorCode.OUTSIDE_BUSINESS_HOURS);
        }
        TimeSlot slot = TimeSlot.of(startTime, service.getDurationMinutes());
        if (conflicts.isTaken(slot)) {
            throw new BusinessException(ErrorCode.TIME_CONFLICT);
        }
        return appointments.save(Appointment.confirmed(customerName, customerContact, service, slot));
    }

    @Transactional(readOnly = true)
    public List<Appointment> list(AppointmentStatus status, LocalDate date) {
        List<Specification<Appointment>> filters = new ArrayList<>();
        if (status != null) {
            filters.add((root, query, cb) -> cb.equal(root.get("status"), status));
        }
        if (date != null) {
            filters.add((root, query, cb) -> cb.and(
                    cb.greaterThanOrEqualTo(root.get("startTime"), date.atStartOfDay()),
                    cb.lessThan(root.get("startTime"), date.plusDays(1).atStartOfDay())));
        }
        return appointments.findAll(Specification.allOf(filters), Sort.by("startTime", "id"));
    }

    @Transactional(readOnly = true)
    public Appointment get(Long id) {
        return find(id);
    }

    /** RN05 e RN06. */
    @Transactional
    public Appointment cancel(Long id) {
        Appointment appointment = find(id);
        if (appointment.isCancelled()) {
            throw new BusinessException(ErrorCode.ALREADY_CANCELLED);
        }
        appointment.cancel();
        return appointments.save(appointment);
    }

    private Appointment find(Long id) {
        return appointments.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.APPOINTMENT_NOT_FOUND));
    }
}
