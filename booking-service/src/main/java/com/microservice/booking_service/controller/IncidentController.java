package com.microservice.booking_service.controller;

import com.microservice.booking_service.dto.*;
import com.microservice.booking_service.service.IncidentService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/incidents")
@RequiredArgsConstructor
public class IncidentController {
    private final IncidentService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IncidentResponse create(@Valid @RequestBody IncidentRequest request) {
        return service.create(request);
    }

    @GetMapping
    public List<IncidentResponse> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public IncidentResponse findById(@PathVariable("id") Long id) {
        return service.findById(id);
    }
}
