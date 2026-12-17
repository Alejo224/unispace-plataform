package com.microservice.booking_service.dto;

import java.time.LocalDateTime;

public record AvailabilityResponse(Long resourceId, LocalDateTime from, LocalDateTime to, boolean available) {}
