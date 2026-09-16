package com.codeWithBishwash.scan_and_dine.dto.order;

import com.codeWithBishwash.scan_and_dine.enums.KitchenStatus;
import com.codeWithBishwash.scan_and_dine.enums.KotKind;
import lombok.*;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderItemResponseDto {

    private UUID id;
    private UUID menuItemId;
    private String name;      // snapshotted name, not live from MenuItem
    private Integer qty;
    private Long price;       // snapshotted price, minor units
    private String kotItemKey;
    private KitchenStatus kitchenStatus;
    private KotKind kotKind;
}