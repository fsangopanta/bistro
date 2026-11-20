package com.bistro.reservations.service;

import com.bistro.reservations.domain.Reservation;
import com.bistro.reservations.domain.ReservationCodeGenerator;
import com.bistro.reservations.mapper.ReservationMapper;
import com.bistro.reservations.repository.ReservationRepository;
import com.bistro.tables.publicapi.TableAvailabilityPort;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReservationApplicationService {

    private static final Logger log = LoggerFactory.getLogger(ReservationApplicationService.class);
    private static final int MAX_CODE_ATTEMPTS = 5;

    private final ReservationRepository reservationRepository;
    private final ReservationCodeGenerator codeGenerator;
    private final TableAvailabilityPort tableAvailabilityPort;
    private final ReservationMapper mapper;

    public ReservationApplicationService(
            ReservationRepository reservationRepository,
            ReservationCodeGenerator codeGenerator,
            TableAvailabilityPort tableAvailabilityPort,
            ReservationMapper mapper) {
        this.reservationRepository = reservationRepository;
        this.codeGenerator = codeGenerator;
        this.tableAvailabilityPort = tableAvailabilityPort;
        this.mapper = mapper;
    }

    @Transactional
    public ReservationSummary create(CreateReservationCommand command) {
        LocalDateTime slot = command.reservationTime().truncatedTo(ChronoUnit.MINUTES);
        Reservation reservation = new Reservation(
                generateUniqueCode(),
                command.customerName(),
                command.customerEmail(),
                slot,
                command.partySize());

        reservationRepository.save(reservation);
        log.debug("Reserva {} creada en estado PENDING", reservation.getCode());

        decide(reservation, slot, command.partySize());
        reservationRepository.flush();

        log.info("Solicitud de reserva {} resuelta como {}", reservation.getCode(), reservation.getStatus());
        return mapper.toSummary(reservation);
    }

    private String generateUniqueCode() {
        for (int attempt = 1; attempt <= MAX_CODE_ATTEMPTS; attempt++) {
            String candidate = codeGenerator.generate();
            if (!reservationRepository.existsByCode(candidate)) {
                return candidate;
            }
            log.warn("Colisión de código de reserva detectada en el intento {}", attempt);
        }
        throw new IllegalStateException("No fue posible generar un código de reserva único.");
    }

    private void decide(Reservation reservation, LocalDateTime slot, int partySize) {
        tableAvailabilityPort
                .findAndHoldAvailableTable(slot, partySize, reservation.getCode())
                .ifPresentOrElse(
                        table -> {
                            reservation.confirm(table.tableId());
                            log.info(
                                    "Reserva {} confirmada con la mesa {}",
                                    reservation.getCode(),
                                    table.tableId());
                        },
                        () -> {
                            reservation.reject();
                            log.info("Reserva {} rechazada por falta de disponibilidad", reservation.getCode());
                        });
    }
}
