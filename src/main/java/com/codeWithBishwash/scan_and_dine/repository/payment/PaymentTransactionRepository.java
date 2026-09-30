package com.codeWithBishwash.scan_and_dine.repository.payment;

import com.codeWithBishwash.scan_and_dine.entity.payment.PaymentTransaction;
import com.codeWithBishwash.scan_and_dine.enums.payment.PaymentTransactionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, UUID> {

    Optional<PaymentTransaction> findByPidx(String pidx);

    Optional<PaymentTransaction> findByBillIdAndStatus(UUID billId, PaymentTransactionStatus status);

    Optional<PaymentTransaction> findFirstByBillIdOrderByInitiatedAtDesc(UUID billId);

    boolean existsByBillIdAndStatus(UUID billId, PaymentTransactionStatus status);

    // Returns only the bill id (not the entity) so the caller can lock the bill row FIRST and load the
    // attempt afterwards - that keeps the lock order bill -> attempt everywhere and avoids stale reads.
    @Query("select t.bill.id from PaymentTransaction t where t.pidx = :pidx")
    Optional<UUID> findBillIdByPidx(@Param("pidx") String pidx);
}