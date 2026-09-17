package com.codeWithBishwash.scan_and_dine.dto.order;

import com.codeWithBishwash.scan_and_dine.enums.order.KitchenStatus;
import com.codeWithBishwash.scan_and_dine.enums.order.KotKind;
import lombok.*;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderItemResponseDto {

    private UUID id;
    private UUID menuItemId;
    private String name;              // item name (e.g., "Chicken Steam Momo")

    private String variantName;       // e.g., "Full Plate"

    private List<String> selectedAddOnNames; // e.g., ["Extra Cheese", "Spice Level: Hot"]

    private Integer qty;
    private Long price;               // (basePrice/variantPrice + addOn extras) x qty
    private String kotItemKey;
    private KitchenStatus kitchenStatus;
    private String note;
    private KotKind kotKind;
}