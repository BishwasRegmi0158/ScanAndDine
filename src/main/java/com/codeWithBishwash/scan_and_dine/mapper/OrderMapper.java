package com.codeWithBishwash.scan_and_dine.mapper;

import com.codeWithBishwash.scan_and_dine.dto.order.*;
import com.codeWithBishwash.scan_and_dine.entity.*;
import com.codeWithBishwash.scan_and_dine.enums.KotKind;
import com.codeWithBishwash.scan_and_dine.enums.OrderSource;
import com.codeWithBishwash.scan_and_dine.enums.OrderType;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
public class OrderMapper {

    // Builds a new Order shell from the request. Items are NOT attached here —
    // they need MenuItem lookups (for name/price snapshotting) which only the
    // service layer has access to, so items are built separately via toItemEntity()
    // and attached by the service after this returns.
    public Order toEntity(CreateOrderRequestDto dto, Restaurant restaurant,
                          RestaurantTable table, OrderSource source, String orderRef) {
        return Order.builder()
                .orderRef(orderRef)
                .restaurant(restaurant)
                .table(table) // null for TAKEAWAY/DELIVERY
                .orderType(dto.getOrderType())
                .deliveryAddress(dto.getDeliveryAddress())
                .deliveryPhone(dto.getDeliveryPhone())
                .source(source)
                .note(dto.getNote())
                .build();
    }

    // One OrderItem, with name/price snapshotted from the live MenuItem at this moment.
    public OrderItem toItemEntity(OrderItemRequestDto dto, MenuItem menuItem,
                                  Order order, KotKind kotKind) {
        return OrderItem.builder()
                .order(order)
                .menuItem(menuItem)
                .name(menuItem.getName())
                .price(menuItem.getPrice())
                .qty(dto.getQty())
                .kotKind(kotKind)
                .build();
    }

    public OrderResponseDto toResponseDto(Order order, boolean merged) {
        RestaurantTable table = order.getTable();

        return OrderResponseDto.builder()
                .id(order.getId())
                .orderRef(order.getOrderRef())
                .restaurantId(order.getRestaurant().getId())
                .tableId(table != null ? table.getId() : null)
                .tableLabel(table != null ? table.getLabel() : null)
                .floorLabel(table != null && table.getFloor() != null
                        ? table.getFloor().getName() : null)
                .orderType(order.getOrderType())
                .deliveryAddress(order.getDeliveryAddress())
                .deliveryPhone(order.getDeliveryPhone())
                .source(order.getSource())
                .status(order.getStatus())
                .billingStatus(order.getBillingStatus())
                .total(order.getTotal())
                .note(order.getNote())
                .labels(order.getLabels())
                .cancellationReason(order.getCancellationReason())
                .kotCode(order.getKotCode())
                .pendingAddonKot(order.getPendingAddonKot())
                .printed(order.getPrinted())
                .printError(order.getPrintError())
                .placedAt(order.getPlacedAt())
                .items(toItemResponseDtoList(order.getItems()))
                .merged(merged)
                .build();
    }

    public OrderItemResponseDto toItemResponseDto(OrderItem item) {
        return OrderItemResponseDto.builder()
                .id(item.getId())
                .menuItemId(item.getMenuItem().getId())
                .name(item.getName())
                .qty(item.getQty())
                .price(item.getPrice())
                .kotItemKey(item.getKotItemKey())
                .kitchenStatus(item.getKitchenStatus())
                .kotKind(item.getKotKind())
                .build();
    }

    private List<OrderItemResponseDto> toItemResponseDtoList(List<OrderItem> items) {
        if (items == null) return List.of();
        return items.stream()
                .map(this::toItemResponseDto)
                .collect(Collectors.toList());
    }
}