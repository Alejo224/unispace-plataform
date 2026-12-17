package com.microservice.booking_service.service;

import com.microservice.booking_service.dto.*;
import java.time.LocalDateTime;
import java.util.List;

public interface BookingService {
    BookingResponse create(CreateBookingRequest request);
    List<BookingResponse> findAll();
    BookingResponse findById(Long id);
    BookingResponse update(Long id, UpdateBookingRequest request);
    void cancel(Long id);
    BookingResponse pickup(Long id);
    BookingResponse returnBooking(Long id);
    AvailabilityResponse availability(Long resourceId, LocalDateTime from, LocalDateTime to);
}
