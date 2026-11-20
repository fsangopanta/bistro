package com.bistro.reservations.service;

import com.bistro.reservations.mapper.ReservationMapper;
import com.bistro.reservations.repository.ReservationRepository;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ReservationQueryService {

    private final ReservationRepository reservationRepository;
    private final ReservationMapper mapper;

    public ReservationQueryService(ReservationRepository reservationRepository, ReservationMapper mapper) {
        this.reservationRepository = reservationRepository;
        this.mapper = mapper;
    }

    public Optional<ReservationSummary> findByCode(String reservationCode) {
        return reservationRepository.findByCode(reservationCode).map(mapper::toSummary);
    }
}
