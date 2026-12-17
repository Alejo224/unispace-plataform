package com.microservice.booking_service.dto;

import java.time.LocalDateTime;

public record IncidentResponse(Long id, Long bookingId, String damageDescription, LocalDateTime reportDate) {}
