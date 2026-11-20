package com.bistro.reservations.controller;

import com.bistro.reservations.domain.ReservationNotFoundException;
import com.bistro.reservations.dto.CreateReservationRequest;
import com.bistro.reservations.dto.ReservationResponse;
import com.bistro.reservations.mapper.ReservationMapper;
import com.bistro.reservations.service.ReservationApplicationService;
import com.bistro.reservations.service.ReservationQueryService;
import com.bistro.reservations.service.ReservationSummary;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reservations")
public class ReservationController {

    private final ReservationApplicationService applicationService;
    private final ReservationQueryService queryService;
    private final ReservationMapper mapper;

    public ReservationController(
            ReservationApplicationService applicationService,
            ReservationQueryService queryService,
            ReservationMapper mapper) {
        this.applicationService = applicationService;
        this.queryService = queryService;
        this.mapper = mapper;
    }

    @PostMapping
    public ResponseEntity<ReservationResponse> create(
            @Valid @RequestBody CreateReservationRequest request) {
        ReservationSummary summary = applicationService.create(mapper.toCommand(request));
        URI location = URI.create("/api/v1/reservations/" + summary.reservationCode());
        return ResponseEntity.created(location).body(mapper.toResponse(summary));
    }

    @GetMapping("/{reservationCode}")
    public ResponseEntity<ReservationResponse> findByCode(@PathVariable String reservationCode) {
        return queryService
                .findByCode(reservationCode)
                .map(mapper::toResponse)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new ReservationNotFoundException(reservationCode));
    }
}
