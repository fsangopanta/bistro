package com.bistro.reservations.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.bistro.reservations.domain.Reservation;
import com.bistro.reservations.domain.ReservationStatus;
import com.bistro.reservations.mapper.ReservationMapperImpl;
import com.bistro.reservations.repository.ReservationRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReservationQueryServiceTest {

    @Mock
    private ReservationRepository reservationRepository;

    private ReservationQueryService service;

    @BeforeEach
    void setUp() {
        service = new ReservationQueryService(reservationRepository, new ReservationMapperImpl());
    }

    @Test
    void returnsPersistedStatusForExistingCode() {
        Reservation reservation = new Reservation(
                "7K3M9Q2W8ZP4",
                "Ana García",
                "ana@example.com",
                LocalDateTime.of(2030, 12, 15, 19, 30),
                4);
        reservation.confirm(3L);
        when(reservationRepository.findByCode("7K3M9Q2W8ZP4")).thenReturn(Optional.of(reservation));

        Optional<ReservationSummary> result = service.findByCode("7K3M9Q2W8ZP4");

        assertThat(result).isPresent();
        assertThat(result.orElseThrow().status()).isEqualTo(ReservationStatus.CONFIRMED);
        assertThat(result.orElseThrow().assignedTableId()).isEqualTo(3L);
    }

    @Test
    void returnsEmptyForUnknownCode() {
        when(reservationRepository.findByCode("NOEXISTE00001")).thenReturn(Optional.empty());

        assertThat(service.findByCode("NOEXISTE00001")).isEmpty();
    }
}
