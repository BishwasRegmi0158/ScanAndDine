package com.codeWithBishwash.scan_and_dine.entity.bill;


import com.codeWithBishwash.scan_and_dine.entity.credit.RegularCustomer;
import com.codeWithBishwash.scan_and_dine.entity.order.Order;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.Restaurant;
import com.codeWithBishwash.scan_and_dine.enums.payment.BillingStatus;
import com.codeWithBishwash.scan_and_dine.enums.payment.DiscountType;
import com.codeWithBishwash.scan_and_dine.enums.payment.PaymentMethod;
import com.codeWithBishwash.scan_and_dine.enums.payment.PaymentStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "bill")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Bill {

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "restaurant_id", nullable = false)
    private Restaurant restaurant;

    // One bill per order — order must be locked (no more addon-KOTs) once a bill exists for it
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false, unique = true)
    private Order order;

    @Column(name = "bill_number", nullable = false, unique = true, length = 30)
    private String billNumber;

    // All money fields are integer minor units (paisa), matching the rest of the system
    @Column(name = "subtotal", nullable = false)
    private Long subtotal;

    @Column(name = "vat_amount", nullable = false)
    private Long vatAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "discount_type")
    private DiscountType discountType; // what staff chose — FLAT_AMOUNT or PERCENTAGE

    @Column(name = "discount_value")
    private Long discountValue; // raw entered number: either minor units, or a percentage as e.g. 1000 = 10.00%

    @Column(name = "discount_amount", nullable = false)
    @Builder.Default
    private Long discountAmount = 0L; // resolved currency amount, frozen at apply-time — always use THIS in math

    @Column(name = "discount_reason", length = 200)
    private String discountReason;

    @Column(name = "discount_applied_by_staff_id")
    private UUID discountAppliedByStaffId;

    @Column(name = "total", nullable = false)
    private Long total; // subtotal + vatAmount - discountAmount, frozen once GENERATED

    @Column(name = "paid_amount", nullable = false)
    @Builder.Default
    private Long paidAmount = 0L; // supports partial credit settlement

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method")
    private PaymentMethod paymentMethod; // null until chosen at checkout/settlement

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private BillingStatus status = BillingStatus.PENDING; // has the bill document been generated?

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false)
    @Builder.Default
    private PaymentStatus paymentStatus = PaymentStatus.UNPAID; // has the money actually been collected?

    // Set only when paymentMethod == CREDIT
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "regular_customer_id")
    private RegularCustomer regularCustomer;

    @Column(name = "generated_by_staff_id")
    private UUID generatedByStaffId;

    @Column(name = "generated_at")
    private Instant generatedAt;

    @Column(name = "paid_at")
    private Instant paidAt;

    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
        updatedAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}