package com.codeWithBishwash.scan_and_dine.entity.order;

import com.codeWithBishwash.scan_and_dine.entity.restaurant.Restaurant;
import com.codeWithBishwash.scan_and_dine.entity.tableservice.RestaurantTable;
import com.codeWithBishwash.scan_and_dine.enums.order.*;
import com.codeWithBishwash.scan_and_dine.enums.payment.BillingStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "orders")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Order {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "order_ref", nullable = false, length = 30)
    private String orderRef;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "restaurant_id", nullable = false)
    private Restaurant restaurant;


    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "table_id")
    private RestaurantTable table;

    @Enumerated(EnumType.STRING)
    @Column(name = "order_type", nullable = false)
    private OrderType orderType;

    // Required only when orderType == DELIVERY.
    @Column(name = "delivery_address", columnDefinition = "TEXT")
    private String deliveryAddress;

    @Column(name = "delivery_phone", length = 20)
    private String deliveryPhone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderSource source;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private OrderStatus status = OrderStatus.OPEN;


    @Enumerated(EnumType.STRING)
    @Column(name = "billing_status", nullable = false)
    @Builder.Default
    private BillingStatus billingStatus = BillingStatus.PENDING;


    @Column(nullable = false)
    @Builder.Default
    private Long total = 0L;

    @Column(columnDefinition = "TEXT")
    private String note;


    @ElementCollection
    @CollectionTable(name = "order_labels", joinColumns = @JoinColumn(name = "order_id"))
    @Column(name = "label")
    @Builder.Default
    private List<String> labels = new ArrayList<>();

    @Column(name = "cancellation_reason", columnDefinition = "TEXT")
    private String cancellationReason;

    // scan code for this order's KOT ticket (kitchen-facing scan)
    @Column(name = "kot_code", length = 64)
    private String kotCode;


    // Flag indicating mid-meal item additions are waiting to be sent to the kitchen
    @Column(name = "pending_addon_kot", nullable = false)
    @Builder.Default
    private Boolean pendingAddonKot = false;

    // Temporary JSON store for pending add-on items before generating the new KOT
    @Column(name = "pending_addon_kot_payload", columnDefinition = "TEXT")
    private String pendingAddonKotPayload;

    @Column(nullable = false)
    @Builder.Default
    private Boolean printed = false;

    @Column(name = "print_error", columnDefinition = "TEXT")
    private String printError;

    @Column(name = "print_method", length = 30)
    private String printMethod;

    @Column(length = 100)
    private String printer;

    @Column(name = "placed_at", nullable = false)
    private Instant placedAt;

    @OneToMany(mappedBy = "order", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<OrderItem> items = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(name = "location_status", length = 10)
    private LocationStatus locationStatus;

    // Rounded distance in meters from the restaurant. Never the guest's raw coordinates.
    @Column(name = "distance_from_restaurant_meters")
    private Integer distanceFromRestaurantMeters;

    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
        updatedAt = Instant.now();
        if (placedAt == null) {
            placedAt = Instant.now();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}