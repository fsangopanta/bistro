package com.bistro.tables.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.bistro.reservations.domain.Reservation;
import com.bistro.reservations.repository.ReservationRepository;
import com.bistro.tables.domain.RestaurantTable;
import com.bistro.tables.domain.TableOccupancy;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.jdbc.Sql;

@DataJpaTest
@Sql(scripts = "/fixtures/tables.sql", executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
class TableAvailabilityRepositoryTest {

    private static final LocalDateTime SLOT = LocalDateTime.of(2030, 12, 15, 19, 30);

    @Autowired
    private RestaurantTableRepository tableRepository;

    @Autowired
    private TableOccupancyRepository occupancyRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Test
    void findsCandidatesWithEnoughCapacityOrderedById() {
        List<RestaurantTable> candidates = tableRepository.findCandidatesForUpdate(4);

        assertThat(candidates)
                .extracting(RestaurantTable::getCapacity)
                .containsExactly(4, 8);
        assertThat(candidates)
                .extracting(RestaurantTable::getId)
                .isSorted();
    }

    @Test
    void rejectsTwoOccupanciesForTheSameTableAndSlot() {
        Long tableId = firstTableId();
        occupancyRepository.saveAndFlush(new TableOccupancy(tableId, SLOT, "ABCDEFGHJKMN"));

        assertThatThrownBy(() -> occupancyRepository.saveAndFlush(
                        new TableOccupancy(tableId, SLOT, "ABCDEFGHJKM2")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void allowsTheSameSlotOnDifferentTables() {
        List<RestaurantTable> tables = tableRepository.findAll();
        occupancyRepository.saveAndFlush(new TableOccupancy(tables.get(0).getId(), SLOT, "ABCDEFGHJKMN"));
        occupancyRepository.saveAndFlush(new TableOccupancy(tables.get(1).getId(), SLOT, "ABCDEFGHJKM2"));

        assertThat(occupancyRepository.findAll()).hasSize(2);
    }

    @Test
    void rejectsTwoConfirmedReservationsForTheSameTableAndSlot() {
        Long tableId = firstTableId();
        Reservation first = confirmedReservation("ABCDEFGHJKMN", tableId);
        reservationRepository.saveAndFlush(first);

        Reservation second = confirmedReservation("ABCDEFGHJKM2", tableId);

        assertThatThrownBy(() -> reservationRepository.saveAndFlush(second))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private Long firstTableId() {
        return tableRepository.findAll().get(0).getId();
    }

    private Reservation confirmedReservation(String code, Long tableId) {
        Reservation reservation = new Reservation(
                code, "Marta Ruiz", "marta@example.com", SLOT, 2);
        reservation.confirm(tableId);
        return reservation;
    }
}
