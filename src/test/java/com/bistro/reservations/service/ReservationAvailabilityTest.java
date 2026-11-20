package com.bistro.reservations.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import com.bistro.reservations.domain.ReservationCodeGenerator;
import com.bistro.reservations.domain.ReservationStatus;
import com.bistro.reservations.mapper.ReservationMapperImpl;
import com.bistro.reservations.repository.ReservationRepository;
import com.bistro.tables.publicapi.AvailableTable;
import com.bistro.tables.publicapi.TableAvailabilityPort;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReservationAvailabilityTest {

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private TableAvailabilityPort tableAvailabilityPort;

    private ReservationApplicationService service;

    @BeforeEach
    void setUp() {
        service = new ReservationApplicationService(
                reservationRepository,
                new ReservationCodeGenerator(),
                tableAvailabilityPort,
                new ReservationMapperImpl());
        when(reservationRepository.existsByCode(anyString())).thenReturn(false);
    }

    @Test
    void confirmsWithAssignedTableWhenCapacityIsSufficient() {
        LocalDateTime requested = LocalDateTime.of(2030, 12, 20, 19, 30);
        when(tableAvailabilityPort.findAndHoldAvailableTable(any(), anyInt(), anyString()))
                .thenReturn(Optional.of(new AvailableTable(8L, 4, "Mesa 2")));

        ReservationSummary summary = service.create(command(requested, 4));

        assertThat(summary.status()).isEqualTo(ReservationStatus.CONFIRMED);
        assertThat(summary.assignedTableId()).isEqualTo(8L);
    }

    @Test
    void rejectsWithoutTableWhenNoTableHasEnoughCapacity() {
        LocalDateTime requested = LocalDateTime.of(2030, 12, 20, 20, 0);
        when(tableAvailabilityPort.findAndHoldAvailableTable(any(), anyInt(), anyString()))
                .thenReturn(Optional.empty());

        ReservationSummary summary = service.create(command(requested, 12));

        assertThat(summary.status()).isEqualTo(ReservationStatus.REJECTED);
        assertThat(summary.assignedTableId()).isNull();
    }

    private CreateReservationCommand command(LocalDateTime reservationTime, int partySize) {
        return new CreateReservationCommand("Luis Pérez", "luis@example.com", reservationTime, partySize);
    }
}
