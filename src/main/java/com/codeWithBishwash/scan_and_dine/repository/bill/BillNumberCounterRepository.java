package com.codeWithBishwash.scan_and_dine.repository.bill;

import com.codeWithBishwash.scan_and_dine.entity.bill.BillNumberCounter;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface BillNumberCounterRepository extends JpaRepository<BillNumberCounter, UUID> {

    @Modifying
    @Query(value = "INSERT INTO bill_number_counter (id, restaurant_id, year, count_so_far) " +
            "VALUES (:id, :restaurantId, :year, 0) " +
            "ON CONFLICT (restaurant_id, year) DO NOTHING",
            nativeQuery = true)
    void ensureCounterExists(@Param("id") UUID id,
                             @Param("restaurantId") UUID restaurantId,
                             @Param("year") int year);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from BillNumberCounter c where c.restaurantId = :restaurantId and c.year = :year")
    Optional<BillNumberCounter> findForUpdate(@Param("restaurantId") UUID restaurantId,
                                              @Param("year") int year);
}