package com.codeWithBishwash.scan_and_dine.entity;

import com.codeWithBishwash.scan_and_dine.enums.KitchenStatus;
import com.codeWithBishwash.scan_and_dine.enums.KotKind;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "order_items")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderItem {

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "menu_item_id", nullable = false)
    private MenuItem menuItem;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false)
    @Builder.Default
    private Integer qty = 1;

    private Long price;

    @Column(name = "kot_item_key", length = 64)
    private String kotItemKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "kitchen_status", nullable = false)
    @Builder.Default
    private KitchenStatus kitchenStatus = KitchenStatus.QUEUED;


    @Enumerated(EnumType.STRING)
    @Column(name = "kot_kind", nullable = false)
    @Builder.Default
    private KotKind kotKind = KotKind.NEW;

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