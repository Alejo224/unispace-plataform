package com.microservice.booking_service.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.*;

@Entity
@Table(name = "bookings", schema = "bookings")
@Getter
@Setter
@NoArgsConstructor
public class Booking {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "fecha_inicio", nullable = false)
    private LocalDateTime startDate;

    @Column(name = "fecha_fin", nullable = false)
    private LocalDateTime endDate;

    @Column(name = "fecha_devolucion")
    private LocalDateTime returnDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private BookingStatus status;

    @Column(name = "fk_user_id", nullable = false)
    private Long userId;

    @Column(name = "fk_resource_id", nullable = false)
    private Long resourceId;
}
