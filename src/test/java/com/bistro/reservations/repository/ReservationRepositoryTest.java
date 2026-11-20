package com.bistro.reservations.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.bistro.reservations.domain.Reservation;
import com.bistro.reservations.domain.ReservationStatus;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest
class ReservationRepositoryTest {

    @Autowired
    private ReservationRepository repository;

    @Test
    void persistsAndFindsReservationByCode() {
        Reservation saved = repository.saveAndFlush(reservation("ABCDEFGHJKMN", 19, 30));

        assertThat(saved.getId()).isNotNull();
        assertThat(repository.findByCode("ABCDEFGHJKMN"))
                .isPresent()
                .get()
                .extracting(Reservation::getStatus)
                .isEqualTo(ReservationStatus.PENDING);
    }

    @Test
    void rejectsDuplicateCodeAtDatabaseLevel() {
        repository.saveAndFlush(reservation("ABCDEFGHJKMN", 19, 30));

        assertThatThrownBy(() -> repository.saveAndFlush(reservation("ABCDEFGHJKMN", 20, 0)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private Reservation reservation(String code, int hour, int minute) {
        return new Reservation(
                code,
                "Ana García",
                "ana@example.com",
                LocalDateTime.of(2030, 12, 15, hour, minute),
                2);
    }
}
