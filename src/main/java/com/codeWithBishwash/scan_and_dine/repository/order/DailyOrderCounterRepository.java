package com.codeWithBishwash.scan_and_dine.repository.order;

import com.codeWithBishwash.scan_and_dine.entity.order.DailyOrderCounter;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface DailyOrderCounterRepository extends JpaRepository<DailyOrderCounter, UUID> {

    // Creates today's counter row if it doesn't exist yet. ON CONFLICT DO NOTHING means
    // two concurrent "first order of the day" requests can't both try to insert and fail —
    // one wins, the other silently no-ops, and both then proceed to lock the same row below.
    @Modifying
    @Query(value = "INSERT INTO daily_order_counter (id, restaurant_id, order_date, current_count) " +
            "VALUES (:id, :restaurantId, :orderDate, 0) " +
            "ON CONFLICT (restaurant_id, order_date) DO NOTHING",
            nativeQuery = true)
    void ensureCounterExists(@Param("id") UUID id,
                             @Param("restaurantId") UUID restaurantId,
                             @Param("orderDate") LocalDate orderDate);

    // Locks the row for the rest of the caller's transaction, so a second concurrent order
    // in the same restaurant/day blocks here until the first one commits its increment.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from DailyOrderCounter c where c.restaurantId = :restaurantId and c.orderDate = :orderDate")
    Optional<DailyOrderCounter> findForUpdate(@Param("restaurantId") UUID restaurantId,
                                              @Param("orderDate") LocalDate orderDate);
}