package com.codeWithBishwash.scan_and_dine.dto.websocket;

import com.codeWithBishwash.scan_and_dine.enums.restaurant.PrepStation;
import lombok.*;
import java.util.List;
import java.util.UUID;

@Getter @Builder @AllArgsConstructor
public class StationTicketMessageDto {
    private UUID orderId;
    private String orderRef;
    private String tableLabel;
    private String eventType;
    private PrepStation station;
    private List<KitchenItemDto> items;
}