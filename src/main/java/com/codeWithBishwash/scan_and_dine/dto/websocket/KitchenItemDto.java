package com.codeWithBishwash.scan_and_dine.dto.websocket;

import com.codeWithBishwash.scan_and_dine.enums.order.KitchenStatus;
import lombok.*;
import java.util.UUID;

@Getter @Builder @AllArgsConstructor
public class KitchenItemDto {
    private UUID orderItemId;
    private String name;
    private String variantName;
    private Integer qty;
    private KitchenStatus kitchenStatus;
}