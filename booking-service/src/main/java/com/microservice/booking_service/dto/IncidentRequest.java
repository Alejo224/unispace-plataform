package com.microservice.booking_service.dto;

import jakarta.validation.constraints.*;

public record IncidentRequest(@NotNull Long bookingId, @NotBlank String damageDescription) {}
