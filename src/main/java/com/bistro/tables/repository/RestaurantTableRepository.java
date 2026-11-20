package com.bistro.tables.repository;

import com.bistro.tables.domain.RestaurantTable;
import jakarta.persistence.LockModeType;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RestaurantTableRepository extends JpaRepository<RestaurantTable, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from RestaurantTable t where t.capacity >= :partySize order by t.id")
    List<RestaurantTable> findCandidatesForUpdate(@Param("partySize") int partySize);
}
