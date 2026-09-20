package com.codeWithBishwash.scan_and_dine.mapper.order;

import com.codeWithBishwash.scan_and_dine.dto.order.*;
import com.codeWithBishwash.scan_and_dine.entity.menu.MenuItem;
import com.codeWithBishwash.scan_and_dine.entity.order.Order;
import com.codeWithBishwash.scan_and_dine.entity.order.OrderItem;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.Restaurant;
import com.codeWithBishwash.scan_and_dine.entity.tableservice.RestaurantTable;
import com.codeWithBishwash.scan_and_dine.enums.order.KotKind;
import com.codeWithBishwash.scan_and_dine.enums.order.OrderSource;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
public class OrderMapper {

    public Order toEntity(CreateOrderRequestDto dto, Restaurant restaurant,
                          RestaurantTable table, OrderSource source, String orderRef) {
        return Order.builder()
                .orderRef(orderRef)
                .restaurant(restaurant)
                .table(table)
                .orderType(dto.getOrderType())
                .deliveryAddress(dto.getDeliveryAddress())
                .deliveryPhone(dto.getDeliveryPhone())
                .source(source)
                .note(dto.getNote())
                .build();
    }

    public OrderItem toItemEntity(OrderItemRequestDto dto, MenuItem menuItem,
                                  Order order, KotKind kotKind,
                                  String variantName, List<String> selectedAddOns, Long totalUnitPrice) {
        return OrderItem.builder()
                .order(order)
                .menuItem(menuItem)
                .name(menuItem.getName())
                .variantName(variantName)
                .selectedAddOns(selectedAddOns != null ? selectedAddOns : List.of())
                .note(dto.getNote())
                .price(totalUnitPrice * dto.getQty())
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
                .tableLabel(table != null ? table.getTableNumber() : null)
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
                .locationStatus(order.getLocationStatus())
                .distanceFromRestaurantMeters(order.getDistanceFromRestaurantMeters())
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
                .variantName(item.getVariantName())
                .selectedAddOnNames(item.getSelectedAddOns())
                .note(item.getNote())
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