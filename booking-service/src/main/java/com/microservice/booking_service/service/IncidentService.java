package com.microservice.booking_service.service;

import com.microservice.booking_service.dto.*;
import java.util.List;

public interface IncidentService {
    IncidentResponse create(IncidentRequest request);
    List<IncidentResponse> findAll();
    IncidentResponse findById(Long id);
}
