package com.bistro.reservations.dto;

import java.time.LocalDateTime;

public record ReservationResponse(
        String reservationCode,
        String status,
        LocalDateTime reservationTime,
        int partySize,
        Long assignedTableId) {
}
