package com.microservice.booking_service.repository;

import com.microservice.booking_service.entity.Incident;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IncidentRepository extends JpaRepository<Incident, Long> {}
