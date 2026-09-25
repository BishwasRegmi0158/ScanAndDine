package com.codeWithBishwash.scan_and_dine.repository.bill;

import com.codeWithBishwash.scan_and_dine.entity.bill.Bill;
import com.codeWithBishwash.scan_and_dine.enums.payment.BillingStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BillRepository extends JpaRepository<Bill, UUID> {

    Optional<Bill> findByOrderId(UUID orderId);

    Optional<Bill> findByBillNumberAndRestaurantId(String billNumber, UUID restaurantId);

    List<Bill> findByRestaurantIdAndStatus(UUID restaurantId, BillingStatus status);

    // Every credit bill tied to a given regular customer — useful for a statement/history view
    List<Bill> findByRegularCustomerIdOrderByGeneratedAtDesc(UUID regularCustomerId);
}