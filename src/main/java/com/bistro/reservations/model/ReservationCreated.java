package com.bistro.reservations.model;

import java.time.LocalDateTime;

public record ReservationCreated(Long reservationID,
                                 Integer partySize,
                                 LocalDateTime occurredAt) {
}
