package com.bistro.reservations.controller;

import com.bistro.reservations.model.Reservation;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-11-25T19:48:25-0500",
    comments = "version: 1.6.3, compiler: javac, environment: Java 21.0.2 (Oracle Corporation)"
)
@Component
public class ReservationMapperImpl implements ReservationMapper {

    @Override
    public Reservation toEntity(ReservationRequest request) {
        if ( request == null ) {
            return null;
        }

        Reservation.ReservationBuilder reservation = Reservation.builder();

        reservation.customerName( request.getCustomerName() );
        reservation.customerEmail( request.getCustomerEmail() );
        reservation.reservationTime( request.getReservationTime() );
        reservation.partySize( request.getPartySize() );

        return reservation.build();
    }

    @Override
    public ReservationResponse toResponse(Reservation reservation) {
        if ( reservation == null ) {
            return null;
        }

        ReservationResponse.ReservationResponseBuilder reservationResponse = ReservationResponse.builder();

        reservationResponse.reservationCode( reservation.getReservationCode() );
        reservationResponse.status( reservation.getStatus() );
        reservationResponse.assignedTableId( reservation.getAssignedTableId() );

        return reservationResponse.build();
    }

    @Override
    public ReservationStatusResponse toStatusResponse(Reservation reservation) {
        if ( reservation == null ) {
            return null;
        }

        ReservationStatusResponse.ReservationStatusResponseBuilder reservationStatusResponse = ReservationStatusResponse.builder();

        reservationStatusResponse.reservationCode( reservation.getReservationCode() );
        reservationStatusResponse.status( reservation.getStatus() );
        reservationStatusResponse.customerName( reservation.getCustomerName() );
        reservationStatusResponse.reservationTime( reservation.getReservationTime() );
        reservationStatusResponse.partySize( reservation.getPartySize() );
        reservationStatusResponse.assignedTableId( reservation.getAssignedTableId() );

        return reservationStatusResponse.build();
    }
}
