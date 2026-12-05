package com.agendafacil.controller.dto;

import com.agendafacil.domain.Appointment;
import com.agendafacil.domain.AppointmentStatus;
import com.agendafacil.domain.ServiceOffering;
import java.time.LocalDateTime;

public record AppointmentResponse(Long id, String customerName, String customerContact, ServiceSummary service,
                                  LocalDateTime startTime, LocalDateTime endTime, AppointmentStatus status) {

    public record ServiceSummary(Long id, String name, int durationMinutes) {
    }

    public static AppointmentResponse from(Appointment appointment) {
        ServiceOffering service = appointment.getService();
        return new AppointmentResponse(
                appointment.getId(),
                appointment.getCustomerName(),
                appointment.getCustomerContact(),
                new ServiceSummary(service.getId(), service.getName(), service.getDurationMinutes()),
                appointment.getStartTime(),
                appointment.getEndTime(),
                appointment.getStatus());
    }
}
