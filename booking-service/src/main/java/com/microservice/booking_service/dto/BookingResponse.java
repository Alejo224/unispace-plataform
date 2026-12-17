package com.microservice.booking_service.dto;

import com.microservice.booking_service.entity.BookingStatus;
import java.time.LocalDateTime;

public record BookingResponse(Long id, Long userId, Long resourceId, LocalDateTime startDate,
        LocalDateTime endDate, LocalDateTime returnDate, BookingStatus status) {}
