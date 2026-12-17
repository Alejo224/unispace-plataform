package com.microservice.booking_service.service.impl;

import com.microservice.booking_service.dto.*;
import com.microservice.booking_service.entity.Incident;
import com.microservice.booking_service.exception.*;
import com.microservice.booking_service.mapper.BookingMapper;
import com.microservice.booking_service.repository.*;
import com.microservice.booking_service.service.IncidentService;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class IncidentServiceImpl implements IncidentService {
    private final IncidentRepository repository;
    private final BookingRepository bookings;

    @Override
    public IncidentResponse create(IncidentRequest request) {
        if (!bookings.existsById(request.bookingId())) {
            throw new InvalidFieldException("bookingId", "La reserva no existe");
        }
        Incident incident = new Incident();
        incident.setBookingId(request.bookingId());
        incident.setDamageDescription(request.damageDescription().trim());
        incident.setReportDate(LocalDateTime.now());
        return BookingMapper.toResponse(repository.save(incident));
    }

    @Override
    public List<IncidentResponse> findAll() {
        return repository.findAll(Sort.by("id")).stream().map(BookingMapper::toResponse).toList();
    }

    @Override
    public IncidentResponse findById(Long id) {
        return repository.findById(id).map(BookingMapper::toResponse)
                .orElseThrow(() -> new NotFoundException("Incidente no encontrado: " + id));
    }
}
