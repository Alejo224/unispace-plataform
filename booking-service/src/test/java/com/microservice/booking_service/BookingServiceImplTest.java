package com.microservice.booking_service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.microservice.booking_service.client.ServiceClient;
import com.microservice.booking_service.dto.CreateBookingRequest;
import com.microservice.booking_service.entity.*;
import com.microservice.booking_service.exception.*;
import com.microservice.booking_service.repository.BookingRepository;
import com.microservice.booking_service.service.impl.BookingServiceImpl;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class BookingServiceImplTest {
    private final BookingRepository repository = mock(BookingRepository.class);
    private final ServiceClient client = mock(ServiceClient.class);
    private final BookingServiceImpl service = new BookingServiceImpl(repository, client);
    private final LocalDateTime start = LocalDateTime.of(2027, 1, 10, 8, 0);
    private final CreateBookingRequest request = new CreateBookingRequest(1L, 2L, start, start.plusHours(2));

    @Test
    void rejectsUnknownUser() {
        assertThrows(InvalidFieldException.class, () -> service.create(request));
        verify(repository, never()).save(any());
    }

    @Test
    void rejectsUnavailableResource() {
        when(client.userExists(1L)).thenReturn(true);
        when(client.findResource(2L))
                .thenReturn(Optional.of(new ServiceClient.ResourceData(2L, "EN_MANTENIMIENTO")));
        assertThrows(ConflictException.class, () -> service.create(request));
    }

    @Test
    void cancelsOnlyFromReserved() {
        Booking booking = new Booking();
        booking.setStatus(BookingStatus.EN_PRESTAMO);
        when(repository.findById(5L)).thenReturn(Optional.of(booking));
        assertThrows(ConflictException.class, () -> service.cancel(5L));
    }
}
