package com.bistro.reservations.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bistro.reservations.domain.ReservationStatus;
import com.bistro.reservations.mapper.ReservationMapperImpl;
import com.bistro.reservations.service.ReservationApplicationService;
import com.bistro.reservations.service.ReservationQueryService;
import com.bistro.reservations.service.ReservationSummary;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ReservationController.class)
@Import(ReservationMapperImpl.class)
class ReservationQueryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReservationApplicationService applicationService;

    @MockitoBean
    private ReservationQueryService queryService;

    @Test
    void returnsReservationByCode() throws Exception {
        LocalDateTime requested = LocalDateTime.of(2030, 12, 15, 19, 30);
        when(queryService.findByCode("7K3M9Q2W8ZP4"))
                .thenReturn(Optional.of(new ReservationSummary(
                        "7K3M9Q2W8ZP4", ReservationStatus.CONFIRMED, requested, 4, 3L)));

        mockMvc.perform(get("/api/v1/reservations/7K3M9Q2W8ZP4"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.reservationCode").value("7K3M9Q2W8ZP4"))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.assignedTableId").value(3));
    }

    @Test
    void returnsNotFoundProblemDetail() throws Exception {
        when(queryService.findByCode("NOEXISTE00001")).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/reservations/NOEXISTE00001"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://api.bistro.es/problems/no-encontrado"))
                .andExpect(jsonPath("$.title").value("Reserva no encontrada"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("No existe una reserva con el código 'NOEXISTE00001'."));
    }
}
