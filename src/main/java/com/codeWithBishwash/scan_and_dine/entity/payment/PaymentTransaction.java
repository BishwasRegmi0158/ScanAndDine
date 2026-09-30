package com.codeWithBishwash.scan_and_dine.entity.payment;

import com.codeWithBishwash.scan_and_dine.entity.bill.Bill;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.Restaurant;
import com.codeWithBishwash.scan_and_dine.enums.payment.PaymentMethod;
import com.codeWithBishwash.scan_and_dine.enums.payment.PaymentTransactionStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

// One gateway payment attempt for a bill. The bill is the invoice; this is a line on the bank statement.
@Entity
@Table(name = "payment_transaction")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentTransaction {

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "restaurant_id", nullable = false)
    private Restaurant restaurant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bill_id", nullable = false)
    private Bill bill;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 20)
    private PaymentMethod paymentMethod;

    // Khalti's ticket number for this attempt - unique, so the same payment can never be recorded twice.
    @Column(nullable = false, unique = true, length = 100)
    private String pidx;

    @Column(nullable = false)
    private Long amount; // minor units (paisa), frozen at initiate time

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private PaymentTransactionStatus status = PaymentTransactionStatus.INITIATED;

    @Column(name = "payment_url", nullable = false, length = 500)
    private String paymentUrl;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "gateway_transaction_id", length = 100)
    private String gatewayTransactionId;

    @Column(name = "gateway_status", length = 30)
    private String gatewayStatus; // last status Khalti reported, e.g. "Completed", "Pending"

    @Column(name = "review_note", length = 255)
    private String reviewNote;

    @Column(name = "initiated_by_staff_id")
    private UUID initiatedByStaffId;

    @Column(name = "initiated_at", nullable = false)
    private Instant initiatedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
        updatedAt = Instant.now();
        if (initiatedAt == null) {
            initiatedAt = Instant.now();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}