package com.bistro.reservations.model;

import lombok.Builder;

import java.time.LocalDateTime;

@Builder
public record ReservationConfirmed(
        Long reservationId,
        String reservationCode,
        String customerEmail,
        String tableNumber,
        LocalDateTime reservationTime,
        LocalDateTime occurredAt
) {
}
