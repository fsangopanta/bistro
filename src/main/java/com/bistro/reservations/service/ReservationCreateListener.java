package com.bistro.reservations.service;

import com.bistro.reservations.model.ReservationCreated;
import com.bistro.shared.utils.Topics;
import com.bistro.tables.model.TableAssigned;
import com.bistro.tables.service.TableService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@Slf4j
public class ReservationCreateListener {
    private final TableService tableService;
    private final KafkaTemplate<String, TableAssigned> kafkaTemplate;

    public ReservationCreateListener(TableService tableService, KafkaTemplate<String, TableAssigned> kafkaTemplate) {
        this.tableService = tableService;
        this.kafkaTemplate = kafkaTemplate;
    }

    @KafkaListener(topics = Topics.RESERVATION_CREATED, groupId = "tables")
    public void onReservationCreated(ReservationCreated event) {
        tableService.assignTableFor(event.partySize()).ifPresentOrElse(
                table -> {
                    log.info("Received reservation created event for table {} and reservationId {}", table.getTableNumber(), event.reservationID());
                    TableAssigned tableAssigned = new TableAssigned(
                            event.reservationID(),
                            table.getId(),
                            table.getTableNumber(),
                            LocalDateTime.now()
                    );

                    this.kafkaTemplate.send(Topics.TABLE_ASSIGNED, tableAssigned);
                },
                () -> log.info(" {} reservation ID has no tables for {} people", event.reservationID(), event.partySize())
        );
    }
}
