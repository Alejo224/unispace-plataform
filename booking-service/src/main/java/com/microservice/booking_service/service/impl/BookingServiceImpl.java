package com.microservice.booking_service.service.impl;

import com.microservice.booking_service.client.ServiceClient;
import com.microservice.booking_service.dto.*;
import com.microservice.booking_service.entity.*;
import com.microservice.booking_service.exception.*;
import com.microservice.booking_service.mapper.BookingMapper;
import com.microservice.booking_service.repository.BookingRepository;
import com.microservice.booking_service.service.BookingService;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

// Sin @Transactional: las llamadas HTTP no deben retener conexiones de base de datos
@Service
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService {
    private static final List<BookingStatus> ACTIVE =
            List.of(BookingStatus.RESERVADA, BookingStatus.EN_PRESTAMO);

    private final BookingRepository repository;
    private final ServiceClient client;

    @Override
    public BookingResponse create(CreateBookingRequest request) {
        validateRange("endDate", request.startDate(), request.endDate());
        if (!client.userExists(request.userId())) {
            throw new InvalidFieldException("userId", "El usuario no existe");
        }
        validateResource(request.resourceId(), request.startDate(), request.endDate(), -1L);
        Booking booking = new Booking();
        booking.setUserId(request.userId());
        booking.setResourceId(request.resourceId());
        booking.setStartDate(request.startDate());
        booking.setEndDate(request.endDate());
        booking.setStatus(BookingStatus.RESERVADA);
        return save(booking);
    }

    @Override
    public List<BookingResponse> findAll() {
        return repository.findAll(Sort.by("id")).stream().map(BookingMapper::toResponse).toList();
    }

    @Override
    public BookingResponse findById(Long id) {
        return BookingMapper.toResponse(get(id));
    }

    @Override
    public BookingResponse update(Long id, UpdateBookingRequest request) {
        Booking booking = getInStatus(id, BookingStatus.RESERVADA);
        validateRange("endDate", request.startDate(), request.endDate());
        validateResource(request.resourceId(), request.startDate(), request.endDate(), id);
        booking.setResourceId(request.resourceId());
        booking.setStartDate(request.startDate());
        booking.setEndDate(request.endDate());
        return save(booking);
    }

    @Override
    public void cancel(Long id) {
        Booking booking = getInStatus(id, BookingStatus.RESERVADA);
        booking.setStatus(BookingStatus.CANCELADA);
        repository.save(booking);
    }

    @Override
    public BookingResponse pickup(Long id) {
        Booking booking = getInStatus(id, BookingStatus.RESERVADA);
        booking.setStatus(BookingStatus.EN_PRESTAMO);
        return save(booking);
    }

    @Override
    public BookingResponse returnBooking(Long id) {
        Booking booking = getInStatus(id, BookingStatus.EN_PRESTAMO);
        booking.setStatus(BookingStatus.DEVUELTA);
        booking.setReturnDate(LocalDateTime.now());
        return save(booking);
    }

    @Override
    public AvailabilityResponse availability(Long resourceId, LocalDateTime from, LocalDateTime to) {
        validateRange("to", from, to);
        ServiceClient.ResourceData resource = getResource(resourceId);
        boolean available = resource.isAvailable() && !overlaps(resourceId, from, to, -1L);
        return new AvailabilityResponse(resourceId, from, to, available);
    }

    private void validateRange(String field, LocalDateTime start, LocalDateTime end) {
        if (!end.isAfter(start)) {
            throw new InvalidFieldException(field, "Debe ser posterior a la fecha inicial");
        }
    }

    private ServiceClient.ResourceData getResource(Long id) {
        return client.findResource(id)
                .orElseThrow(() -> new InvalidFieldException("resourceId", "El recurso no existe"));
    }

    private void validateResource(Long resourceId, LocalDateTime start, LocalDateTime end, Long excludedId) {
        if (!getResource(resourceId).isAvailable()) {
            throw new ConflictException("El recurso no está disponible");
        }
        if (overlaps(resourceId, start, end, excludedId)) {
            throw new ConflictException("El recurso ya está reservado en ese horario");
        }
    }

    private boolean overlaps(Long resourceId, LocalDateTime start, LocalDateTime end, Long excludedId) {
        return repository.existsByResourceIdAndStatusInAndStartDateLessThanAndEndDateGreaterThanAndIdNot(
                resourceId, ACTIVE, end, start, excludedId);
    }

    private Booking get(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Reserva no encontrada: " + id));
    }

    private Booking getInStatus(Long id, BookingStatus required) {
        Booking booking = get(id);
        if (booking.getStatus() != required) {
            throw new ConflictException("La operación requiere estado " + required
                    + "; estado actual: " + booking.getStatus());
        }
        return booking;
    }

    private BookingResponse save(Booking booking) {
        return BookingMapper.toResponse(repository.save(booking));
    }
}
