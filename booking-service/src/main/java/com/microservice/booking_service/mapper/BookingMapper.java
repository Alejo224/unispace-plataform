package com.microservice.booking_service.mapper;

import com.microservice.booking_service.dto.*;
import com.microservice.booking_service.entity.*;

public final class BookingMapper {
    private BookingMapper() {}

    public static BookingResponse toResponse(Booking b) {
        return new BookingResponse(b.getId(), b.getUserId(), b.getResourceId(),
                b.getStartDate(), b.getEndDate(), b.getReturnDate(), b.getStatus());
    }

    public static IncidentResponse toResponse(Incident i) {
        return new IncidentResponse(i.getId(), i.getBookingId(), i.getDamageDescription(), i.getReportDate());
    }
}
