package com.agendafacil.service;

import com.agendafacil.domain.BusinessHours;
import com.agendafacil.domain.ServiceOffering;
import com.agendafacil.domain.TimeSlot;
import com.agendafacil.exception.BusinessException;
import com.agendafacil.exception.ErrorCode;
import com.agendafacil.repository.ServiceOfferingRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** RF05. */
@Service
public class AvailabilityService {

    private final ServiceOfferingRepository services;
    private final ConflictChecker conflicts;
    private final Clock clock;

    public AvailabilityService(ServiceOfferingRepository services, ConflictChecker conflicts, Clock clock) {
        this.services = services;
        this.conflicts = conflicts;
        this.clock = clock;
    }

    /** Horários de início futuros em que o serviço cabe no expediente sem conflito. */
    @Transactional(readOnly = true)
    public List<LocalTime> availableStarts(Long serviceId, LocalDate date) {
        ServiceOffering service = services.findById(serviceId)
                .orElseThrow(() -> new BusinessException(ErrorCode.SERVICE_NOT_FOUND));
        List<TimeSlot> occupied = conflicts.occupiedWithin(new TimeSlot(
                date.atTime(BusinessHours.OPENING), date.atTime(BusinessHours.CLOSING)));
        LocalDateTime now = LocalDateTime.now(clock);
        return BusinessHours.startsFor(date, service.getDurationMinutes()).stream()
                .filter(start -> start.isAfter(now))
                .filter(start -> occupied.stream()
                        .noneMatch(TimeSlot.of(start, service.getDurationMinutes())::overlaps))
                .map(LocalDateTime::toLocalTime)
                .toList();
    }
}
