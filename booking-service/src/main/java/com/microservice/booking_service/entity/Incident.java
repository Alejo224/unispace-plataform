package com.microservice.booking_service.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.*;

@Entity
@Table(name = "incidents", schema = "bookings")
@Getter
@Setter
@NoArgsConstructor
public class Incident {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "descripcion_dano", nullable = false, columnDefinition = "text")
    private String damageDescription;

    @Column(name = "fecha_reporte", nullable = false)
    private LocalDateTime reportDate;

    @Column(name = "fk_booking_id", nullable = false)
    private Long bookingId;
}
