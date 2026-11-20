package com.bistro.reservations.controller;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bistro.reservations.domain.ReservationStatus;
import com.bistro.reservations.mapper.ReservationMapperImpl;
import com.bistro.reservations.service.CreateReservationCommand;
import com.bistro.reservations.service.ReservationApplicationService;
import com.bistro.reservations.service.ReservationQueryService;
import com.bistro.reservations.service.ReservationSummary;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ReservationController.class)
@Import(ReservationMapperImpl.class)
class ReservationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReservationApplicationService applicationService;

    @MockitoBean
    private ReservationQueryService queryService;

    @Test
    void createsReservationAndReturnsLocation() throws Exception {
        LocalDateTime requested = LocalDateTime.now().plusDays(10).withNano(0);
        ReservationSummary summary = new ReservationSummary(
                "7K3M9Q2W8ZP4", ReservationStatus.CONFIRMED, requested.withSecond(0), 4, 3L);
        when(applicationService.create(any(CreateReservationCommand.class))).thenReturn(summary);

        mockMvc.perform(post("/api/v1/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequest(requested, 4)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/reservations/7K3M9Q2W8ZP4"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.reservationCode").value("7K3M9Q2W8ZP4"))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.reservationTime").value(isoSeconds(requested.withSecond(0))))
                .andExpect(jsonPath("$.partySize").value(4))
                .andExpect(jsonPath("$.assignedTableId").value(3))
                .andExpect(jsonPath("$.customerName").doesNotExist())
                .andExpect(jsonPath("$.customerEmail").doesNotExist());
    }

    @Test
    void rejectsInvalidRequestWithoutCallingService() throws Exception {
        String invalid = """
                {"customerName":"","customerEmail":"no-es-email",
                 "reservationTime":"2020-01-01T10:00:00","partySize":0}
                """;

        mockMvc.perform(post("/api/v1/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://api.bistro.es/problems/validacion"))
                .andExpect(jsonPath("$.title").value("Solicitud inválida"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors[*].field")
                        .value(containsInAnyOrder(
                                "customerName", "customerEmail", "reservationTime", "partySize")))
                .andExpect(jsonPath("$.errors[*].message")
                        .value(hasItem("La cantidad de comensales debe ser al menos 1.")));

        verifyNoInteractions(applicationService);
    }

    private String isoSeconds(LocalDateTime value) {
        return value.format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"));
    }

    private String validRequest(LocalDateTime reservationTime, int partySize) {
        return """
                {"customerName":"Ana García","customerEmail":"ana@example.com",
                 "reservationTime":"%s","partySize":%d}
                """.formatted(reservationTime, partySize);
    }
}
