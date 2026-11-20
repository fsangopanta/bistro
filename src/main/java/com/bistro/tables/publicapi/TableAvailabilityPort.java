package com.bistro.tables.publicapi;

import java.time.LocalDateTime;
import java.util.Optional;

public interface TableAvailabilityPort {

    Optional<AvailableTable> findAndHoldAvailableTable(
            LocalDateTime slot, int partySize, String reservationCode);
}
