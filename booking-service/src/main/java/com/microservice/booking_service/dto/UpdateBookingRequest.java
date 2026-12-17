package com.microservice.booking_service.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

public record UpdateBookingRequest(@NotNull Long resourceId,
        @NotNull LocalDateTime startDate, @NotNull LocalDateTime endDate) {}
