package com.bistro.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bistro.reservations.domain.Reservation;
import com.bistro.reservations.domain.ReservationStatus;
import com.bistro.reservations.repository.ReservationRepository;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class ReservationCreationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ReservationRepository reservationRepository;

    @Test
    void createsAndPersistsTerminalReservationWithUniqueCode() throws Exception {
        LocalDateTime slot = LocalDateTime.now().plusDays(30).withSecond(0).withNano(0);

        MvcResult result = mockMvc.perform(post("/api/v1/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request(slot, 4)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location",
                        org.hamcrest.Matchers.matchesPattern("/api/v1/reservations/[0-9A-HJKMNP-TV-Z]{12}")))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.assignedTableId").isNumber())
                .andReturn();

        String code = JsonPath.read(result.getResponse().getContentAsString(), "$.reservationCode");
        assertThat(code).hasSize(12);

        Reservation persisted = reservationRepository.findByCode(code).orElseThrow();
        assertThat(persisted.getStatus()).isEqualTo(ReservationStatus.CONFIRMED);
        assertThat(persisted.getStatus()).isNotEqualTo(ReservationStatus.PENDING);
        assertThat(persisted.getAssignedTableId()).isNotNull();
    }

    @Test
    void generatesDifferentCodesForDifferentRequests() throws Exception {
        String firstCode = createAndReadCode(LocalDateTime.now().plusDays(31).withSecond(0).withNano(0));
        String secondCode = createAndReadCode(LocalDateTime.now().plusDays(32).withSecond(0).withNano(0));

        assertThat(firstCode).isNotEqualTo(secondCode);
        assertThat(reservationRepository.findByCode(firstCode)).isPresent();
        assertThat(reservationRepository.findByCode(secondCode)).isPresent();
    }

    private String createAndReadCode(LocalDateTime slot) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request(slot, 2)))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.reservationCode");
    }

    private String request(LocalDateTime reservationTime, int partySize) {
        return """
                {"customerName":"Ana García","customerEmail":"ana@example.com",
                 "reservationTime":"%s","partySize":%d}
                """.formatted(reservationTime, partySize);
    }
}
