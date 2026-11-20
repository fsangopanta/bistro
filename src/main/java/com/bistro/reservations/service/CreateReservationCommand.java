package com.bistro.reservations.service;

import java.time.LocalDateTime;

public record CreateReservationCommand(
        String customerName,
        String customerEmail,
        LocalDateTime reservationTime,
        int partySize) {
}
