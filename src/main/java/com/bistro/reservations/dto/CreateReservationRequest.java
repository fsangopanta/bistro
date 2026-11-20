package com.bistro.reservations.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public record CreateReservationRequest(
        @NotBlank(message = "El nombre del cliente es obligatorio.") String customerName,
        @NotBlank(message = "El correo electrónico es obligatorio.")
                @Email(message = "El correo electrónico debe tener un formato válido.")
                String customerEmail,
        @NotNull(message = "La fecha y hora de la reserva es obligatoria.")
                @Future(message = "La fecha y hora de la reserva debe ser futura.")
                LocalDateTime reservationTime,
        @NotNull(message = "La cantidad de comensales es obligatoria.")
                @Min(value = 1, message = "La cantidad de comensales debe ser al menos 1.")
                Integer partySize) {

    @Override
    public String customerName() {
        return customerName == null ? null : customerName.trim();
    }

    @Override
    public String customerEmail() {
        return customerEmail == null ? null : customerEmail.trim();
    }
}
