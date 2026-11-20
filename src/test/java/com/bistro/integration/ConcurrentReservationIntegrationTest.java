package com.bistro.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.bistro.reservations.domain.ReservationStatus;
import com.bistro.reservations.service.CreateReservationCommand;
import com.bistro.reservations.service.ReservationApplicationService;
import com.bistro.reservations.service.ReservationSummary;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class ConcurrentReservationIntegrationTest {

    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.datasource.driver-class-name", POSTGRES::getDriverClassName);
    }

    @Autowired
    private ReservationApplicationService service;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void seedTables() {
        jdbcTemplate.update("DELETE FROM table_occupancies");
        jdbcTemplate.update("DELETE FROM reservations");
        jdbcTemplate.update("DELETE FROM restaurant_tables");
        jdbcTemplate.update(
                "INSERT INTO restaurant_tables (label, capacity) VALUES (?, ?)", "Mesa 1", 2);
        jdbcTemplate.update(
                "INSERT INTO restaurant_tables (label, capacity) VALUES (?, ?)", "Mesa 2", 4);
        jdbcTemplate.update(
                "INSERT INTO restaurant_tables (label, capacity) VALUES (?, ?)", "Mesa 3", 8);
    }

    @Test
    void onlyOneOfTwoConcurrentRequestsGetsTheTable() throws Exception {
        LocalDateTime slot = LocalDateTime.now().plusDays(50).withSecond(0).withNano(0);
        CreateReservationCommand command =
                new CreateReservationCommand("Marta Ruiz", "marta@example.com", slot, 8);

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Callable<ReservationSummary> task = () -> {
                ready.countDown();
                start.await();
                return service.create(command);
            };

            Future<ReservationSummary> first = executor.submit(task);
            Future<ReservationSummary> second = executor.submit(task);

            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            List<ReservationSummary> results = List.of(
                    first.get(60, TimeUnit.SECONDS), second.get(60, TimeUnit.SECONDS));

            assertThat(results)
                    .filteredOn(summary -> summary.status() == ReservationStatus.CONFIRMED)
                    .hasSize(1);
            assertThat(results)
                    .filteredOn(summary -> summary.status() == ReservationStatus.REJECTED)
                    .hasSize(1)
                    .allSatisfy(summary -> assertThat(summary.assignedTableId()).isNull());
            assertThat(results)
                    .filteredOn(summary -> summary.status() == ReservationStatus.CONFIRMED)
                    .allSatisfy(summary -> assertThat(summary.assignedTableId()).isNotNull());

            Integer occupancies = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM table_occupancies WHERE slot = ?",
                    Integer.class,
                    slot);
            assertThat(occupancies).isEqualTo(1);
        } finally {
            executor.shutdownNow();
        }
    }
}
