package com.codeWithBishwash.scan_and_dine.repository.order;

import com.codeWithBishwash.scan_and_dine.entity.order.OrderGuestAccess;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface OrderGuestAccessRepository extends JpaRepository<OrderGuestAccess, UUID> {

    Optional<OrderGuestAccess> findByTokenHash(String tokenHash);
}