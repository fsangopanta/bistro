package com.bistro.tables.repository;

import com.bistro.tables.domain.TableOccupancy;
import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TableOccupancyRepository extends JpaRepository<TableOccupancy, Long> {

    boolean existsByTableIdAndSlot(Long tableId, LocalDateTime slot);
}
