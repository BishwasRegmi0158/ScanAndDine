package com.codeWithBishwash.scan_and_dine.mapper.kds;

import com.codeWithBishwash.scan_and_dine.dto.kds.KdsItemResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.kds.KdsTicketResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.order.Order;
import com.codeWithBishwash.scan_and_dine.entity.order.OrderItem;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class KdsMapper {

    // Builds one ticket DTO from an order and the (already-filtered) items belonging to it.
    public KdsTicketResponseDto toTicketDto(Order order, List<OrderItem> items) {
        return KdsTicketResponseDto.builder()
                .orderId(order.getId())
                .orderRef(order.getOrderRef())
                .tableNumber(order.getTable() != null ? order.getTable().getTableNumber() : null)
                .orderType(order.getOrderType())
                .placedAt(order.getPlacedAt())
                .items(items.stream().map(this::toItemDto).toList())
                .build();
    }

    public KdsItemResponseDto toItemDto(OrderItem item) {
        return KdsItemResponseDto.builder()
                .id(item.getId())
                .name(item.getName())
                .variantName(item.getVariantName())
                .selectedAddOns(item.getSelectedAddOns())
                .qty(item.getQty())
                .note(item.getNote())
                .kitchenStatus(item.getKitchenStatus())
                .kotKind(item.getKotKind())
                .kotItemKey(item.getKotItemKey())
                .build();
    }
}