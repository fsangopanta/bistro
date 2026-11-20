package com.bistro.reservations.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ReservationController.class)
@Import(ReservationMapperImpl.class)
class ReservationDecisionContractTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReservationApplicationService applicationService;

    @MockitoBean
    private ReservationQueryService queryService;

    @Test
    void returnsConfirmedBodyWithAssignedTable() throws Exception {
        LocalDateTime requested = LocalDateTime.now().plusDays(10).withNano(0).withSecond(0);
        when(applicationService.create(any(CreateReservationCommand.class)))
                .thenReturn(new ReservationSummary(
                        "7K3M9Q2W8ZP4", ReservationStatus.CONFIRMED, requested, 4, 3L));

        mockMvc.perform(post("/api/v1/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request(requested, 4)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/reservations/7K3M9Q2W8ZP4"))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.assignedTableId").value(3));
    }

    @Test
    void returnsRejectedBodyWithoutTable() throws Exception {
        LocalDateTime requested = LocalDateTime.now().plusDays(11).withNano(0).withSecond(0);
        when(applicationService.create(any(CreateReservationCommand.class)))
                .thenReturn(new ReservationSummary(
                        "B5T1H8N6R4Y2", ReservationStatus.REJECTED, requested, 12, null));

        mockMvc.perform(post("/api/v1/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request(requested, 12)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.assignedTableId").isEmpty());
    }

    private String request(LocalDateTime reservationTime, int partySize) {
        return """
                {"customerName":"Ana García","customerEmail":"ana@example.com",
                 "reservationTime":"%s","partySize":%d}
                """.formatted(reservationTime, partySize);
    }
}
