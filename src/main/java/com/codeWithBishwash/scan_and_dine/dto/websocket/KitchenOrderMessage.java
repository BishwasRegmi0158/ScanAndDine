package com.codeWithBishwash.scan_and_dine.dto.websocket;

import lombok.*;
import java.util.List;
import java.util.UUID;

@Getter @Builder @AllArgsConstructor
public class KitchenOrderMessage {
    private UUID orderId;
    private String orderRef;
    private String tableLabel;
    private String eventType;
    private List<KitchenItemDto> items;
}