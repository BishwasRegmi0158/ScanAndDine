package com.codeWithBishwash.scan_and_dine.entity.bill;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;


@Entity
@Table(name = "bill_item")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BillItem {

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bill_id", nullable = false)
    private Bill bill;

    @Column(name = "menu_item_id")
    private UUID menuItemId;

    @Column(name = "kot_item_key", length = 64)
    private String kotItemKey;

    @Column(nullable = false, length = 120)
    private String itemName;

    @Column(name = "variant_name", length = 80)
    private String variantName;

    @Column(nullable = false)
    private Integer qty;

    @Column(name = "unit_price", nullable = false)
    private Long unitPrice; // minor units, per unit, at time of billing

    @Column(name = "line_total", nullable = false)
    private Long lineTotal; // this line's contribution to the bill's subtotal — always real
}