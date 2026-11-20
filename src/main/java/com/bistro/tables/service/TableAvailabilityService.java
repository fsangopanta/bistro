package com.bistro.tables.service;

import com.bistro.tables.domain.RestaurantTable;
import com.bistro.tables.domain.TableOccupancy;
import com.bistro.tables.publicapi.AvailableTable;
import com.bistro.tables.publicapi.TableAvailabilityPort;
import com.bistro.tables.repository.RestaurantTableRepository;
import com.bistro.tables.repository.TableOccupancyRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TableAvailabilityService implements TableAvailabilityPort {

    private static final Logger log = LoggerFactory.getLogger(TableAvailabilityService.class);

    private final RestaurantTableRepository tableRepository;
    private final TableOccupancyRepository occupancyRepository;

    public TableAvailabilityService(
            RestaurantTableRepository tableRepository, TableOccupancyRepository occupancyRepository) {
        this.tableRepository = tableRepository;
        this.occupancyRepository = occupancyRepository;
    }

    @Override
    @Transactional
    public Optional<AvailableTable> findAndHoldAvailableTable(
            LocalDateTime slot, int partySize, String reservationCode) {
        for (RestaurantTable table : tableRepository.findCandidatesForUpdate(partySize)) {
            if (!occupancyRepository.existsByTableIdAndSlot(table.getId(), slot)) {
                occupancyRepository.saveAndFlush(new TableOccupancy(table.getId(), slot, reservationCode));
                log.info("Mesa {} asignada a la franja {}", table.getId(), slot);
                return Optional.of(
                        new AvailableTable(table.getId(), table.getCapacity(), table.getLabel()));
            }
        }
        log.info("Sin mesas disponibles para {} comensales en la franja {}", partySize, slot);
        return Optional.empty();
    }
}
