package com.microservice.booking_service.controller;

import com.microservice.booking_service.dto.*;
import com.microservice.booking_service.service.BookingService;
import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {
    private final BookingService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse create(@Valid @RequestBody CreateBookingRequest request) {
        return service.create(request);
    }

    @GetMapping
    public List<BookingResponse> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public BookingResponse findById(@PathVariable("id") Long id) {
        return service.findById(id);
    }

    @PutMapping("/{id}")
    public BookingResponse update(@PathVariable("id") Long id,
            @Valid @RequestBody UpdateBookingRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@PathVariable("id") Long id) {
        service.cancel(id);
    }

    @PatchMapping("/{id}/pickup")
    public BookingResponse pickup(@PathVariable("id") Long id) {
        return service.pickup(id);
    }

    @PatchMapping("/{id}/return")
    public BookingResponse returnBooking(@PathVariable("id") Long id) {
        return service.returnBooking(id);
    }

    @GetMapping("/availability")
    public AvailabilityResponse availability(@RequestParam("resourceId") Long resourceId,
            @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
        return service.availability(resourceId, from, to);
    }
}
