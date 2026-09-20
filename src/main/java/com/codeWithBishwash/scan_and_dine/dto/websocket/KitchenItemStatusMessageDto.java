package com.codeWithBishwash.scan_and_dine.dto.websocket;

import com.codeWithBishwash.scan_and_dine.enums.order.KitchenStatus;
import lombok.*;
import java.util.UUID;

@Getter @Builder @AllArgsConstructor
public class KitchenItemStatusMessageDto {
    private UUID orderId;
    private UUID orderItemId;
    private String itemName;
    private KitchenStatus kitchenStatus;
}