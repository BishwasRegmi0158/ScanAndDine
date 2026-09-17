package com.codeWithBishwash.scan_and_dine.entity.order;

import com.codeWithBishwash.scan_and_dine.entity.menu.MenuItem;
import com.codeWithBishwash.scan_and_dine.enums.order.KitchenStatus;
import com.codeWithBishwash.scan_and_dine.enums.order.KotKind;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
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
    private String name; // item name (e.g., "Chicken Steam Momo")

    @Column(name = "variant_name", length = 80)
    private String variantName; // variant name (e.g., "Full Plate (10 pcs)")

    @ElementCollection
    @CollectionTable(name = "order_item_add_ons", joinColumns = @JoinColumn(name = "order_item_id"))
    @Column(name = "add_on_summary")
    @Builder.Default
    private List<String> selectedAddOns = new ArrayList<>(); // e.g., ["Spice Level: Extra Hot", "Extra Cheese (+40)"]

    @Column(nullable = false)
    @Builder.Default
    private Integer qty = 1;

    @Column(nullable = false)
    private Long price; // Total calculated price = (variant price or base price + add-on prices) * qty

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

    // Item-specific instructions (e.g., "Extra chutney water")
    @Column(length = 255)
    private String note;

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