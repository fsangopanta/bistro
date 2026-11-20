package com.bistro.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bistro.reservations.repository.ReservationRepository;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class ReservationQueryIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ReservationRepository reservationRepository;

    @Test
    void returnsExactlyTheStatusAssignedAtCreation() throws Exception {
        LocalDateTime slot = LocalDateTime.now().plusDays(40).withSecond(0).withNano(0);
        MvcResult creation = mockMvc.perform(post("/api/v1/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerName":"Ana García","customerEmail":"ana@example.com",
                                 "reservationTime":"%s","partySize":4}
                                """.formatted(slot)))
                .andExpect(status().isCreated())
                .andReturn();

        String body = creation.getResponse().getContentAsString();
        String code = JsonPath.read(body, "$.reservationCode");
        String status = JsonPath.read(body, "$.status");
        Integer assignedTableId = JsonPath.read(body, "$.assignedTableId");

        mockMvc.perform(get("/api/v1/reservations/" + code))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.reservationCode").value(code))
                .andExpect(jsonPath("$.status").value(status))
                .andExpect(jsonPath("$.reservationTime")
                        .value(slot.format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"))))
                .andExpect(jsonPath("$.partySize").value(4))
                .andExpect(jsonPath("$.assignedTableId").value(assignedTableId));

        assertThat(reservationRepository.findByCode(code)).isPresent();
        assertThat(reservationRepository.findByCode(code).orElseThrow().getStatus().name())
                .isEqualTo(status);
    }

    @Test
    void returnsNotFoundForUnknownCode() throws Exception {
        mockMvc.perform(get("/api/v1/reservations/NOEXISTE00001"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://api.bistro.es/problems/no-encontrado"))
                .andExpect(jsonPath("$.title").value("Reserva no encontrada"))
                .andExpect(jsonPath("$.detail")
                        .value("No existe una reserva con el código 'NOEXISTE00001'."));
    }
}
