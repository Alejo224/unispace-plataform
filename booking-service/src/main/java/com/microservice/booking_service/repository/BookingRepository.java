package com.microservice.booking_service.repository;

import com.microservice.booking_service.entity.*;
import java.time.LocalDateTime;
import java.util.Collection;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    boolean existsByResourceIdAndStatusInAndStartDateLessThanAndEndDateGreaterThanAndIdNot(
            Long resourceId, Collection<BookingStatus> statuses,
            LocalDateTime end, LocalDateTime start, Long excludedId);
}
