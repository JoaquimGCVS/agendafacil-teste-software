package com.agendafacil.controller.dto;

import java.time.LocalDate;
import java.util.List;

public record AvailabilityResponse(LocalDate date, Long serviceId, List<String> availableSlots) {
}
