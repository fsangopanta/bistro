package com.bistro.tables.service;

import com.bistro.reservations.service.ReservationService;
import com.bistro.shared.utils.Topics;
import com.bistro.tables.model.TableAssigned;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class TableAssignedListener {
    private final ReservationService reservationService;

    public TableAssignedListener(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @KafkaListener(topics = Topics.TABLE_ASSIGNED, groupId = "reservations")
    public void onTableAssigned(TableAssigned event) {
        reservationService.confirm(event.reservationId(), event.tableId(), event.tableNumber());

    }
}
