package com.codeWithBishwash.scan_and_dine.dto.kds;

import com.codeWithBishwash.scan_and_dine.enums.order.OrderType;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Getter
@Builder
public class KdsTicketResponseDto {
    private UUID orderId;
    private String orderRef;
    private String tableNumber;
    private OrderType orderType;
    private Instant placedAt;
    private List<KdsItemResponseDto> items;
}