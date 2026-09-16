package com.codeWithBishwash.scan_and_dine.service.order;

import com.codeWithBishwash.scan_and_dine.dto.order.*;
import com.codeWithBishwash.scan_and_dine.entity.*;
import com.codeWithBishwash.scan_and_dine.enums.*;
import com.codeWithBishwash.scan_and_dine.exception.InvalidOrderRequestException;
import com.codeWithBishwash.scan_and_dine.exception.ResourceNotFoundException;
import com.codeWithBishwash.scan_and_dine.mapper.OrderMapper;
import com.codeWithBishwash.scan_and_dine.repository.*;
import com.codeWithBishwash.scan_and_dine.service.document.ReferenceGeneratorService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final MenuItemRepository menuItemRepository;
    private final RestaurantRepository restaurantRepository;
    private final RestaurantTableRepository restaurantTableRepository;
    private final OrderStatusHistoryRepository orderStatusHistoryRepository;
    private final OrderMapper orderMapper;
    private final ReferenceGeneratorService referenceGeneratorService;

    // ORD-01: creates a new order for staff, or merges into a still-mergeable dine-in order for the same table.
    @Transactional
    public OrderResponseDto createOrder(CreateOrderRequestDto dto, UUID restaurantId,
                                        OrderSource source, String changedBy) {

        validateOrderTypeFields(dto);

        Restaurant restaurant = restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant not found"));

        RestaurantTable table = null;
        if (dto.getOrderType() == OrderType.DINE_IN) {
            table = restaurantTableRepository.findById(dto.getTableId())
                    .orElseThrow(() -> new ResourceNotFoundException("Table not found"));

            if (!table.getRestaurant().getId().equals(restaurantId)) {
                throw new InvalidOrderRequestException("Table does not belong to this restaurant");
            }

            Optional<Order> mergeableOrder =
                    orderRepository.findMergeableOrderForTable(table.getId());
            if (mergeableOrder.isPresent()) {
                return mergeIntoExistingOrder(mergeableOrder.get(), dto.getItems(), restaurantId);
            }
        }

        String orderRef = generateOrderRef(restaurantId);
        Order order = orderMapper.toEntity(dto, restaurant, table, source, orderRef);

        List<OrderItem> items = buildOrderItems(dto.getItems(), restaurantId, order, KotKind.NEW);
        order.getItems().addAll(items);
        order.setTotal(calculateTotal(order.getItems()));

        Order saved = orderRepository.save(order);

        recordStatusChange(saved, null, OrderStatus.OPEN, changedBy);

        return orderMapper.toResponseDto(saved, false);
    }

    // BR-06: guest entry point — resolves/validates tableId against restaurantId, then delegates to createOrder().
    @Transactional
    public OrderResponseDto createGuestOrder(UUID restaurantId, CreateGuestOrderRequestDto guestDto) {
        RestaurantTable table = restaurantTableRepository.findById(guestDto.getTableId())
                .orElseThrow(() -> new ResourceNotFoundException("Table not found"));

        if (!table.getRestaurant().getId().equals(restaurantId)) {
            throw new InvalidOrderRequestException("Table does not belong to this restaurant");
        }
        if (!Boolean.TRUE.equals(table.getIsActive())) {
            throw new InvalidOrderRequestException("This table is not currently active");
        }

        CreateOrderRequestDto dto = CreateOrderRequestDto.builder()
                .orderType(OrderType.DINE_IN)
                .tableId(table.getId())
                .note(guestDto.getNote())
                .items(guestDto.getItems())
                .build();

        return createOrder(dto, restaurantId, OrderSource.QR, "GUEST");
    }

    // ORD-02/BR-02: explicitly adds items to a specific existing order, refusing once it's COMPLETED/CANCELLED.
    @Transactional
    public OrderResponseDto addItemsToOrder(UUID orderId, UUID restaurantId,
                                            List<OrderItemRequestDto> itemDtos, String changedBy) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        if (!order.getRestaurant().getId().equals(restaurantId)) {
            throw new InvalidOrderRequestException("Order does not belong to this restaurant");
        }

        if (order.getStatus() == OrderStatus.COMPLETED || order.getStatus() == OrderStatus.CANCELLED) {
            throw new InvalidOrderRequestException(
                    "Cannot add items to a " + order.getStatus() + " order — place a new order instead");
        }

        return mergeIntoExistingOrder(order, itemDtos, restaurantId);
    }

    // Shared merge logic: tags new items ADDON, batches them into the pending KOT payload, recalculates total.
    private OrderResponseDto mergeIntoExistingOrder(Order existingOrder, List<OrderItemRequestDto> itemDtos,
                                                    UUID restaurantId) {
        List<OrderItem> newItems = buildOrderItems(itemDtos, restaurantId, existingOrder, KotKind.ADDON);
        existingOrder.getItems().addAll(newItems);
        existingOrder.setTotal(calculateTotal(existingOrder.getItems()));

        existingOrder.setPendingAddonKot(true);
        existingOrder.setPendingAddonKotPayload(buildAddonPayload(existingOrder, newItems));

        Order saved = orderRepository.save(existingOrder);
        return orderMapper.toResponseDto(saved, true);
    }

    // ORD-03: updates an order's status (also doubles as cancel via status:CANCELLED) and logs the transition.
    @Transactional
    public OrderResponseDto updateOrderStatus(UUID orderId, UUID restaurantId,
                                              OrderStatusUpdateRequestDto dto, String changedBy) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        if (!order.getRestaurant().getId().equals(restaurantId)) {
            throw new InvalidOrderRequestException("Order does not belong to this restaurant");
        }

        OrderStatus fromStatus = order.getStatus();
        order.setStatus(dto.getStatus());

        if (dto.getStatus() == OrderStatus.CANCELLED) {
            order.setCancellationReason(dto.getCancellationReason());
        }

        Order saved = orderRepository.save(order);

        recordStatusChange(saved, fromStatus, dto.getStatus(), changedBy);

        return orderMapper.toResponseDto(saved, false);
    }

    // ORD-04: lists a restaurant's orders, optionally filtered by table and/or status.
    @Transactional(readOnly = true)
    public List<OrderResponseDto> getOrders(UUID restaurantId, UUID tableId, OrderStatus status) {
        List<Order> orders = orderRepository.findAll().stream()
                .filter(o -> o.getRestaurant().getId().equals(restaurantId))
                .filter(o -> tableId == null || (o.getTable() != null && o.getTable().getId().equals(tableId)))
                .filter(o -> status == null || o.getStatus() == status)
                .collect(Collectors.toList());

        return orders.stream()
                .map(o -> orderMapper.toResponseDto(o, false))
                .collect(Collectors.toList());
    }

    // ---- helpers ----

    // Enforces orderType-specific required fields: tableId for DINE_IN, address/phone for DELIVERY.
    private void validateOrderTypeFields(CreateOrderRequestDto dto) {
        if (dto.getOrderType() == OrderType.DINE_IN && dto.getTableId() == null) {
            throw new InvalidOrderRequestException("tableId is required for a dine-in order");
        }
        if (dto.getOrderType() == OrderType.DELIVERY
                && (dto.getDeliveryAddress() == null || dto.getDeliveryAddress().isBlank()
                || dto.getDeliveryPhone() == null || dto.getDeliveryPhone().isBlank())) {
            throw new InvalidOrderRequestException("deliveryAddress and deliveryPhone are required for delivery");
        }
    }

    // Resolves each requested menu item and snapshots its current name/price onto a new OrderItem.
    private List<OrderItem> buildOrderItems(List<OrderItemRequestDto> itemDtos, UUID restaurantId,
                                            Order order, KotKind kotKind) {
        return itemDtos.stream()
                .map(itemDto -> {
                    MenuItem menuItem = menuItemRepository.findById(itemDto.getMenuItemId())
                            .orElseThrow(() -> new ResourceNotFoundException("Menu item not found"));

                    if (!menuItem.getRestaurant().getId().equals(restaurantId)) {
                        throw new InvalidOrderRequestException("Menu item does not belong to this restaurant");
                    }
                    if (!Boolean.TRUE.equals(menuItem.getAvailable())) {
                        throw new InvalidOrderRequestException("Menu item is not available: " + menuItem.getName());
                    }

                    return orderMapper.toItemEntity(itemDto, menuItem, order, kotKind);
                })
                .collect(Collectors.toList());
    }

    // Sums qty * snapshotted price across all items to get the order total.
    private Long calculateTotal(List<OrderItem> items) {
        return items.stream()
                .mapToLong(i -> i.getPrice() * i.getQty())
                .sum();
    }

    // Writes one append-only status-transition row; fromStatus is null only on the order's first row.
    private void recordStatusChange(Order order, OrderStatus fromStatus, OrderStatus toStatus, String changedBy) {
        OrderStatusHistory history = OrderStatusHistory.builder()
                .order(order)
                .fromStatus(fromStatus)
                .toStatus(toStatus)
                .changedBy(changedBy)
                .build();
        orderStatusHistoryRepository.save(history);
    }

    // Generates this order's short reference (e.g. "A-007") via the shared ReferenceGeneratorService.
    private String generateOrderRef(UUID restaurantId) {
        Instant[] todayRange = referenceGeneratorService.todayRangeUtc();
        long countToday = orderRepository.countByRestaurant_IdAndPlacedAtBetween(
                restaurantId, todayRange[0], todayRange[1]);
        return referenceGeneratorService.generateDailyRef("A", countToday);
    }

    // Batches newly-added addon items into the pending KOT payload text, appending if one's already waiting.
    private String buildAddonPayload(Order order, List<OrderItem> newItems) {
        String summary = newItems.stream()
                .map(i -> i.getQty() + "x " + i.getName())
                .collect(Collectors.joining(", "));

        String existing = order.getPendingAddonKotPayload();
        return (existing == null || existing.isBlank()) ? summary : existing + "; " + summary;
    }
}