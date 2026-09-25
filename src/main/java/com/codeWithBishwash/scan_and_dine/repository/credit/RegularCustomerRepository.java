package com.codeWithBishwash.scan_and_dine.repository.credit;

import com.codeWithBishwash.scan_and_dine.entity.credit.RegularCustomer;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RegularCustomerRepository extends JpaRepository<RegularCustomer, UUID> {

    // Staff's normal lookup — search by phone at the counter
    Optional<RegularCustomer> findByRestaurantIdAndPhone(UUID restaurantId, String phone);

    List<RegularCustomer> findByRestaurantIdAndCreditBalanceGreaterThan(UUID restaurantId, Long amount);

    // Row-locked fetch — always use this (not the plain findById) before charging or settling
    // credit, so two simultaneous requests can't both read/write creditBalance at once.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from RegularCustomer c where c.id = :id")
    Optional<RegularCustomer> findByIdForUpdate(@Param("id") UUID id);
}