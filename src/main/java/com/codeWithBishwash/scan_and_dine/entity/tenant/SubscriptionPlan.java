package com.codeWithBishwash.scan_and_dine.entity.tenant;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "subscription_plans")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubscriptionPlan {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "plan_name", nullable = false, unique = true)
    private String planName;

    @Column(name = "price_monthly", nullable = false)
    private BigDecimal priceMonthly;

    @Column(name = "price_yearly", nullable = false)
    private BigDecimal priceYearly;

    @Column(name = "max_branches", nullable = false)
    private Integer maxBranches;

    @Column(name = "max_tables", nullable = false)
    private Integer maxTables;
}