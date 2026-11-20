package com.bistro.reservations.mapper;

import com.bistro.reservations.domain.Reservation;
import com.bistro.reservations.dto.CreateReservationRequest;
import com.bistro.reservations.dto.ReservationResponse;
import com.bistro.reservations.service.CreateReservationCommand;
import com.bistro.reservations.service.ReservationSummary;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ReservationMapper {

    CreateReservationCommand toCommand(CreateReservationRequest request);

    @Mapping(target = "reservationCode", source = "code")
    ReservationSummary toSummary(Reservation reservation);

    ReservationResponse toResponse(ReservationSummary summary);

    @Mapping(target = "reservationCode", source = "code")
    ReservationResponse toResponse(Reservation reservation);
}
