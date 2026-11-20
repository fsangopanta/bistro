package com.bistro.reservations.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bistro.reservations.domain.Reservation;
import com.bistro.reservations.domain.ReservationCodeGenerator;
import com.bistro.reservations.domain.ReservationStatus;
import com.bistro.reservations.mapper.ReservationMapperImpl;
import com.bistro.reservations.repository.ReservationRepository;
import com.bistro.tables.publicapi.AvailableTable;
import com.bistro.tables.publicapi.TableAvailabilityPort;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReservationApplicationServiceTest {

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
    }

    @Test
    void createsReservationInPendingAndPersistsTerminalConfirmation() {
        LocalDateTime requested = LocalDateTime.of(2030, 12, 15, 19, 30, 45);
        LocalDateTime slot = requested.truncatedTo(ChronoUnit.MINUTES);
        when(reservationRepository.existsByCode(anyString())).thenReturn(false);
        when(tableAvailabilityPort.findAndHoldAvailableTable(eq(slot), eq(4), anyString()))
                .thenReturn(Optional.of(new AvailableTable(3L, 8, "Mesa 3")));

        ReservationSummary summary = service.create(command(requested, 4));

        assertThat(summary.status()).isEqualTo(ReservationStatus.CONFIRMED);
        assertThat(summary.assignedTableId()).isEqualTo(3L);
        assertThat(summary.reservationTime()).isEqualTo(slot);

        ArgumentCaptor<Reservation> captor = ArgumentCaptor.forClass(Reservation.class);
        verify(reservationRepository).save(captor.capture());
        Reservation persisted = captor.getValue();
        assertThat(persisted.getStatus()).isEqualTo(ReservationStatus.CONFIRMED);
        assertThat(persisted.getAssignedTableId()).isEqualTo(3L);
        assertThat(persisted.getReservationTime()).isEqualTo(slot);
        verify(tableAvailabilityPort).findAndHoldAvailableTable(slot, 4, summary.reservationCode());
        verify(reservationRepository).flush();
    }

    @Test
    void rejectsReservationWhenNoTableIsAvailable() {
        LocalDateTime requested = LocalDateTime.of(2030, 12, 15, 21, 0);
        when(reservationRepository.existsByCode(anyString())).thenReturn(false);
        when(tableAvailabilityPort.findAndHoldAvailableTable(any(), anyInt(), anyString()))
                .thenReturn(Optional.empty());

        ReservationSummary summary = service.create(command(requested, 12));

        assertThat(summary.status()).isEqualTo(ReservationStatus.REJECTED);
        assertThat(summary.assignedTableId()).isNull();
    }

    @Test
    void generatesUniqueCodesAndNeverReturnsPending() {
        LocalDateTime requested = LocalDateTime.of(2030, 12, 16, 20, 0);
        when(reservationRepository.existsByCode(anyString())).thenReturn(false);
        when(tableAvailabilityPort.findAndHoldAvailableTable(any(), anyInt(), anyString()))
                .thenReturn(Optional.empty());

        ReservationSummary first = service.create(command(requested, 2));
        ReservationSummary second = service.create(command(requested, 2));

        assertThat(List.of(first.reservationCode(), second.reservationCode())).doesNotHaveDuplicates();
        assertThat(first.reservationCode()).hasSize(12).matches("[0-9A-HJKMNP-TV-Z]{12}");
        assertThat(first.status()).isNotEqualTo(ReservationStatus.PENDING);
        assertThat(second.status()).isNotEqualTo(ReservationStatus.PENDING);
    }

    private CreateReservationCommand command(LocalDateTime reservationTime, int partySize) {
        return new CreateReservationCommand("Ana García", "ana@example.com", reservationTime, partySize);
    }
}
