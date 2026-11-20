package com.bistro.reservations.domain;

public class ReservationNotFoundException extends RuntimeException {

    public ReservationNotFoundException(String reservationCode) {
        super("No existe una reserva con el código '" + reservationCode + "'.");
    }
}
