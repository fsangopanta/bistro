package com.bistro.reservations.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "reservations")
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code", nullable = false, length = 12, unique = true)
    private String code;

    @Column(name = "customer_name", nullable = false, length = 120)
    private String customerName;

    @Column(name = "customer_email", nullable = false, length = 180)
    private String customerEmail;

    @Column(name = "reservation_time", nullable = false)
    private LocalDateTime reservationTime;

    @Column(name = "party_size", nullable = false)
    private int partySize;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ReservationStatus status;

    @Column(name = "assigned_table_id")
    private Long assignedTableId;

    protected Reservation() {
        // Constructor requerido por JPA.
    }

    public Reservation(
            String code,
            String customerName,
            String customerEmail,
            LocalDateTime reservationTime,
            int partySize) {
        this.code = Objects.requireNonNull(code, "El código de la reserva es obligatorio.");
        this.customerName = Objects.requireNonNull(customerName, "El nombre del cliente es obligatorio.");
        this.customerEmail = Objects.requireNonNull(customerEmail, "El correo electrónico es obligatorio.");
        this.reservationTime = Objects.requireNonNull(
                reservationTime, "La fecha y hora de la reserva es obligatoria.");
        this.partySize = partySize;
        this.status = ReservationStatus.PENDING;
    }

    public void confirm(Long tableId) {
        if (status != ReservationStatus.PENDING) {
            throw new IllegalStateException("Solo se puede confirmar una reserva en estado PENDING.");
        }
        if (tableId == null) {
            throw new IllegalArgumentException("La mesa asignada es obligatoria para confirmar una reserva.");
        }
        this.assignedTableId = tableId;
        this.status = ReservationStatus.CONFIRMED;
    }

    public void reject() {
        if (status != ReservationStatus.PENDING) {
            throw new IllegalStateException("Solo se puede rechazar una reserva en estado PENDING.");
        }
        if (assignedTableId != null) {
            throw new IllegalStateException("Una reserva rechazada no puede tener una mesa asignada.");
        }
        this.status = ReservationStatus.REJECTED;
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public LocalDateTime getReservationTime() {
        return reservationTime;
    }

    public int getPartySize() {
        return partySize;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public Long getAssignedTableId() {
        return assignedTableId;
    }
}
