package com.codeWithBishwash.scan_and_dine.dto.websocket;

import com.codeWithBishwash.scan_and_dine.enums.order.OrderStatus;
import lombok.*;
import java.util.UUID;

@Getter @Builder @AllArgsConstructor
public class OrderStatusMessageDto {
    private UUID orderId;
    private String orderRef;
    private String tableLabel;
    private OrderStatus fromStatus;
    private OrderStatus toStatus;
}