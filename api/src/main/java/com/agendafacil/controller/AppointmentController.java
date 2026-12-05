package com.agendafacil.controller;

import com.agendafacil.controller.dto.AppointmentResponse;
import com.agendafacil.controller.dto.AvailabilityResponse;
import com.agendafacil.controller.dto.CreateAppointmentRequest;
import com.agendafacil.domain.AppointmentStatus;
import com.agendafacil.service.AppointmentService;
import com.agendafacil.service.AvailabilityService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/appointments")
public class AppointmentController {

    private static final DateTimeFormatter SLOT_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private final AppointmentService appointments;
    private final AvailabilityService availability;

    public AppointmentController(AppointmentService appointments, AvailabilityService availability) {
        this.appointments = appointments;
        this.availability = availability;
    }

    @PostMapping
    @Operation(summary = "Realiza um agendamento (RF02)")
    public ResponseEntity<AppointmentResponse> create(@Valid @RequestBody CreateAppointmentRequest request) {
        AppointmentResponse created = AppointmentResponse.from(appointments.create(
                request.customerName(), request.customerContact(), request.serviceId(), request.startTime()));
        return ResponseEntity.created(URI.create("/appointments/" + created.id())).body(created);
    }

    @GetMapping
    @Operation(summary = "Lista os agendamentos, com filtros opcionais (RF03)")
    public List<AppointmentResponse> list(
            @RequestParam(required = false) AppointmentStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate date) {
        return appointments.list(status, date).stream().map(AppointmentResponse::from).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulta um agendamento (RF03)")
    public AppointmentResponse get(@PathVariable Long id) {
        return AppointmentResponse.from(appointments.get(id));
    }

    @PatchMapping("/{id}/cancel")
    @Operation(summary = "Cancela um agendamento e libera o horário (RF04)")
    public AppointmentResponse cancel(@PathVariable Long id) {
        return AppointmentResponse.from(appointments.cancel(id));
    }

    @GetMapping("/availability")
    @Operation(summary = "Horários livres para um serviço em um dia (RF05)")
    public AvailabilityResponse availability(
            @RequestParam Long serviceId,
            @RequestParam @DateTimeFormat(iso = ISO.DATE) LocalDate date) {
        List<String> slots = availability.availableStarts(serviceId, date).stream()
                .map(SLOT_FORMAT::format)
                .toList();
        return new AvailabilityResponse(date, serviceId, slots);
    }
}
