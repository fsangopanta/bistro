package com.bistro.reservations.service;

import com.bistro.reservations.domain.ReservationStatus;
import java.time.LocalDateTime;

public record ReservationSummary(
        String reservationCode,
        ReservationStatus status,
        LocalDateTime reservationTime,
        int partySize,
        Long assignedTableId) {
}
