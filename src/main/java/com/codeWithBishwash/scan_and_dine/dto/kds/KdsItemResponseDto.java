package com.codeWithBishwash.scan_and_dine.dto.kds;

import com.codeWithBishwash.scan_and_dine.enums.order.KitchenStatus;
import com.codeWithBishwash.scan_and_dine.enums.order.KotKind;
import lombok.Builder;
import lombok.Getter;

import java.util.List;
import java.util.UUID;

@Getter
@Builder
public class KdsItemResponseDto {
    private UUID id;
    private String name;
    private String variantName;
    private List<String> selectedAddOns;
    private Integer qty;
    private String note;
    private KitchenStatus kitchenStatus;
    private KotKind kotKind;
    private String kotItemKey;
}