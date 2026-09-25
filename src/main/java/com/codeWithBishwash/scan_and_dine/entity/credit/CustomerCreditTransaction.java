package com.codeWithBishwash.scan_and_dine.entity.credit;

import com.codeWithBishwash.scan_and_dine.entity.bill.Bill;
import com.codeWithBishwash.scan_and_dine.enums.payment.CreditTransactionType;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

// APPEND-ONLY. Never update or delete a row here — this is the audit trail for every credit
// charge and every repayment. No scheduled cleanup job should ever touch this table.
@Entity
@Table(name = "customer_credit_transaction")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CustomerCreditTransaction {

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "regular_customer_id", nullable = false)
    private RegularCustomer customer;

    // The bill this charge came from. Null for a PAYMENT transaction that settles across
    // the running balance rather than one specific bill.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bill_id")
    private Bill bill;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CreditTransactionType type;

    @Column(nullable = false)
    private Long amount; // always positive; type determines direction

    @Column(name = "balance_after", nullable = false)
    private Long balanceAfter; // customer's creditBalance immediately after this txn

    @Column(name = "recorded_by_staff_id")
    private UUID recordedByStaffId;

    @Column(columnDefinition = "TEXT")
    private String note;

    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
    }
}