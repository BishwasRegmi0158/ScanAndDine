package com.codeWithBishwash.scan_and_dine.entity.restaurant;

import com.codeWithBishwash.scan_and_dine.enums.restaurant.ThermalPaperSize;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.util.UUID;

@Entity
@Table(name = "restaurant_settings")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RestaurantSettings {

    @Id
    private UUID id;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "restaurant_id")
    private Restaurant restaurant;

    @Column(name = "pan_vat_number", length = 20)
    private String panVatNumber;

    @Column(name = "service_charge_rate", nullable = false, precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal serviceChargeRate = BigDecimal.valueOf(10.00);

    @Column(name = "currency_code", length = 3, nullable = false)
    @Builder.Default
    private String currencyCode = "NPR";

    @Column(name = "is_ird_approved", nullable = false)
    @Builder.Default
    private Boolean isIrdApproved = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "thermal_paper_size", nullable = false, length = 10)
    @Builder.Default
    private ThermalPaperSize thermalPaperSize = ThermalPaperSize.MM_80;

    @Column(name = "latitude")
    private Double latitude;

    @Column(name = "longitude")
    private Double longitude;

    @Column(name = "geofence_radius_meters")
    @Builder.Default
    private Integer geofenceRadiusMeters = 150;

    // --- Daily Operating Hours (Applies Everyday) ---
    @Column(name = "open_time", nullable = false)
    @Builder.Default
    private LocalTime openTime = LocalTime.of(6, 0); // Default 6:00 AM

    @Column(name = "close_time", nullable = false)
    @Builder.Default
    private LocalTime closeTime = LocalTime.of(22, 0); // Default 10:00 PM

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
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