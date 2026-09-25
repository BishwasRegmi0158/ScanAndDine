package com.codeWithBishwash.scan_and_dine.repository.credit;

import com.codeWithBishwash.scan_and_dine.entity.credit.CustomerCreditTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CustomerCreditTransactionRepository extends JpaRepository<CustomerCreditTransaction, UUID> {

    // Full statement/history for a customer, newest first
    List<CustomerCreditTransaction> findByCustomerIdOrderByCreatedAtDesc(UUID customerId);

    List<CustomerCreditTransaction> findByBillId(UUID billId);
}