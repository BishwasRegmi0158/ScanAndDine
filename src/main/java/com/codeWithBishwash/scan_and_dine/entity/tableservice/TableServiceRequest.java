package com.codeWithBishwash.scan_and_dine.entity.tableservice;


import com.codeWithBishwash.scan_and_dine.entity.restaurant.Restaurant;
import com.codeWithBishwash.scan_and_dine.enums.order.LocationStatus;
import com.codeWithBishwash.scan_and_dine.enums.tableservice.ServiceRequestStatus;
import com.codeWithBishwash.scan_and_dine.enums.tableservice.ServiceRequestType;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "table_service_requests")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TableServiceRequest {

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "restaurant_id", nullable = false)
    private Restaurant restaurant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "table_id", nullable = false)
    private RestaurantTable table;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ServiceRequestType requestType;


    @Column(columnDefinition = "TEXT")
    private String note; // e.g., "Bring extra chutney water"

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private ServiceRequestStatus status = ServiceRequestStatus.PENDING; // PENDING, ACKNOWLEDGED, RESOLVED

    @Enumerated(EnumType.STRING)
    @Column(name = "location_status", length = 20)
    private LocationStatus locationStatus;

    @Column(name = "distance_from_restaurant_meters")
    private Integer distanceFromRestaurantMeters;

    @Column(name = "order_id")
    private UUID orderId;

    @Column(name = "order_item_id")
    private UUID orderItemId;

    @Column(name = "order_ref", length = 30)
    private String orderRef;

    @Column(name = "kot_item_key", length = 64)
    private String kotItemKey;
    @Column(name = "item_name", length = 120)
    private String itemName;
    private Integer qty;

    @Column(name = "bill_number", length = 30)
    private String billNumber; // BILL: set once a bill is generated for this request

    @Column(name = "handled_by_staff_id")
    private UUID handledByStaffId;

    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TableServiceRequest that)) return false;
        return id != null && id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}