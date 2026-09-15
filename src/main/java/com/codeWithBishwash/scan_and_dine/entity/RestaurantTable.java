package com.codeWithBishwash.scan_and_dine.entity;
import com.codeWithBishwash.scan_and_dine.enums.TableStatus;
import com.codeWithBishwash.scan_and_dine.enums.TableZone;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "restaurant_tables",
        // Enforces uniqueness at the DB level so a race between two concurrent createTable
        // calls can't both pass the app-level existsByRestaurantIdAndTableNumber check and insert
        // duplicate table numbers for the same restaurant.
        uniqueConstraints = @UniqueConstraint(columnNames = {"restaurant_id", "table_number"})
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RestaurantTable {

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne
    @JoinColumn(name = "restaurant_id", nullable = false)
    private Restaurant restaurant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "floor_id", nullable = false)
    private Floor floor;

    @Column(name = "table_number", nullable = false, length = 20)
    private String tableNumber;

    @Column(length = 100)
    private String label;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TableZone zone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private TableStatus status = TableStatus.AVAILABLE;

    @Column(nullable = false)
    @Builder.Default
    private Integer capacity = 2;

    @Column(name = "qr_token", nullable = false, unique = true, length = 64)
    private String qrToken;

    @Column(name = "qr_code_url", columnDefinition = "TEXT")
    private String qrCodeUrl;

    @Column(name = "has_candle_light", nullable = false)
    @Builder.Default
    private Boolean hasCandleLight = false;

    @Column(name = "has_tv", nullable = false)
    @Builder.Default
    private Boolean hasTv = false;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }


}