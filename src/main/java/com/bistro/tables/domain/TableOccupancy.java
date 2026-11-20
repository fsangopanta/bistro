package com.bistro.tables.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(
        name = "table_occupancies",
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uk_table_occupancies_table_slot",
                        columnNames = {"table_id", "slot"}))
public class TableOccupancy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "table_id", nullable = false)
    private Long tableId;

    @Column(name = "slot", nullable = false)
    private LocalDateTime slot;

    @Column(name = "reservation_code", nullable = false, length = 12)
    private String reservationCode;

    protected TableOccupancy() {
        // Constructor requerido por JPA.
    }

    public TableOccupancy(Long tableId, LocalDateTime slot, String reservationCode) {
        this.tableId = Objects.requireNonNull(tableId, "La mesa ocupada es obligatoria.");
        this.slot = Objects.requireNonNull(slot, "La franja ocupada es obligatoria.");
        this.reservationCode =
                Objects.requireNonNull(reservationCode, "El código de la reserva es obligatorio.");
    }

    public Long getId() {
        return id;
    }

    public Long getTableId() {
        return tableId;
    }

    public LocalDateTime getSlot() {
        return slot;
    }

    public String getReservationCode() {
        return reservationCode;
    }
}
