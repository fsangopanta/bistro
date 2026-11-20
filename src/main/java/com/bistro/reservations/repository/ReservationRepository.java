package com.bistro.reservations.repository;

import com.bistro.reservations.domain.Reservation;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    Optional<Reservation> findByCode(String code);

    boolean existsByCode(String code);
}
