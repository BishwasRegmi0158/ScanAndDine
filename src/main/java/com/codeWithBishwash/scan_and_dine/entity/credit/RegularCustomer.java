package com.codeWithBishwash.scan_and_dine.entity.credit;

import com.codeWithBishwash.scan_and_dine.entity.restaurant.Restaurant;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

// This is the durable "account profile" for a regular customer — never deleted, only soft-disabled.
// Staff look this up by phone number at the counter; no guest login is required.
@Entity
@Table(name = "regular_customer",
        uniqueConstraints = @UniqueConstraint(columnNames = {"restaurant_id", "phone"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RegularCustomer {

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "restaurant_id", nullable = false)
    private Restaurant restaurant;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 20)
    private String phone; // primary lookup key

    // Running total the customer currently owes, in minor units. This is the single number
    // staff need at a glance — updated only through CustomerCreditTransaction, never edited directly.
    @Column(name = "credit_balance", nullable = false)
    @Builder.Default
    private Long creditBalance = 0L;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true; // soft-disable only — row itself is permanent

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