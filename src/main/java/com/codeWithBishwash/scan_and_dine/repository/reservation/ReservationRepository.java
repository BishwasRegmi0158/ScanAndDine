package com.codeWithBishwash.scan_and_dine.repository.reservation;

import com.codeWithBishwash.scan_and_dine.entity.reservation.Reservation;
import com.codeWithBishwash.scan_and_dine.enums.reservation.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, UUID> {

    @Query("SELECT r FROM Reservation r WHERE r.restaurant.id = :restaurantId " +
            "AND r.status IN ('PENDING', 'CONFIRMED', 'SEATED') " +
            "AND r.startTime < :endTime AND r.endTime > :startTime")
    List<Reservation> findOverlappingReservations(
            @Param("restaurantId") UUID restaurantId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );

    // Used by scheduler: reservations never seated, past the no-show grace period
    List<Reservation> findByStatusInAndStartTimeBefore(
            List<ReservationStatus> statuses, LocalDateTime cutoff);

    // used by the live front-desk view (getLiveTableStatus): finds the soonest upcoming

    Optional<Reservation> findFirstByTable_IdAndStatusInAndStartTimeBetweenOrderByStartTimeAsc(
            UUID tableId, List<ReservationStatus> statuses, LocalDateTime from, LocalDateTime to);
}