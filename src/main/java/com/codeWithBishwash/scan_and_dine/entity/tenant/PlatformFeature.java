package com.codeWithBishwash.scan_and_dine.entity.tenant;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "platform_features")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlatformFeature {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "feature_key", nullable = false, unique = true, length = 50)
    private String featureKey; // e.g. "kds_screen", "qr_ordering", "fiscal_tax_sync"

    @Column(name = "description")
    private String description;
}