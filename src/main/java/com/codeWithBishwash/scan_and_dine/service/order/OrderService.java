package com.codeWithBishwash.scan_and_dine.service.order;

import com.codeWithBishwash.scan_and_dine.dto.order.*;
import com.codeWithBishwash.scan_and_dine.entity.menu.AddOnGroup;
import com.codeWithBishwash.scan_and_dine.entity.menu.AddOnOption;
import com.codeWithBishwash.scan_and_dine.entity.menu.MenuItem;
import com.codeWithBishwash.scan_and_dine.entity.menu.MenuItemVariant;
import com.codeWithBishwash.scan_and_dine.entity.order.Order;
import com.codeWithBishwash.scan_and_dine.entity.order.OrderItem;
import com.codeWithBishwash.scan_and_dine.entity.order.OrderStatusHistory;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.Restaurant;
import com.codeWithBishwash.scan_and_dine.entity.tableservice.RestaurantTable;
import com.codeWithBishwash.scan_and_dine.enums.order.KotKind;
import com.codeWithBishwash.scan_and_dine.enums.order.OrderSource;
import com.codeWithBishwash.scan_and_dine.enums.order.OrderStatus;
import com.codeWithBishwash.scan_and_dine.enums.order.OrderType;
import com.codeWithBishwash.scan_and_dine.exception.InvalidOrderRequestException;
import com.codeWithBishwash.scan_and_dine.exception.ResourceNotFoundException;
import com.codeWithBishwash.scan_and_dine.mapper.order.OrderMapper;
import com.codeWithBishwash.scan_and_dine.repository.menu.MenuItemRepository;
import com.codeWithBishwash.scan_and_dine.repository.order.OrderRepository;
import com.codeWithBishwash.scan_and_dine.repository.order.OrderStatusHistoryRepository;
import com.codeWithBishwash.scan_and_dine.repository.restaurant.RestaurantRepository;
import com.codeWithBishwash.scan_and_dine.repository.tableservice.RestaurantTableRepository;
import com.codeWithBishwash.scan_and_dine.service.document.ReferenceGeneratorService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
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

    // Resolves each requested menu item, validates/prices its variant + add-on selections,
    // and snapshots name/variantName/selectedAddOns/price onto a new OrderItem.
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

                    String variantName = null;
                    long unitPrice;

                    boolean hasVariants = menuItem.getVariants() != null && !menuItem.getVariants().isEmpty();
                    if (hasVariants) {
                        if (itemDto.getVariantId() == null) {
                            throw new InvalidOrderRequestException(
                                    "variantId is required for " + menuItem.getName());
                        }
                        MenuItemVariant variant = menuItem.getVariants().stream()
                                .filter(v -> v.getId().equals(itemDto.getVariantId()))
                                .findFirst()
                                .orElseThrow(() -> new InvalidOrderRequestException(
                                        "Selected variant does not belong to " + menuItem.getName()));
                        variantName = variant.getName();
                        unitPrice = variant.getPrice();
                    } else {
                        if (menuItem.getBasePrice() == null) {
                            throw new InvalidOrderRequestException(
                                    "Menu item has no price configured: " + menuItem.getName());
                        }
                        unitPrice = menuItem.getBasePrice();
                    }

                    List<String> selectedAddOnNames = new ArrayList<>();
                    unitPrice += resolveAddOns(menuItem, itemDto, selectedAddOnNames);

                    return orderMapper.toItemEntity(itemDto, menuItem, order, kotKind,
                            variantName, selectedAddOnNames, unitPrice);
                })
                .collect(Collectors.toList());
    }

    // Validates required groups are satisfied, maxSelections isn't exceeded, every selected
    // option actually belongs to this menu item — returns the total extra price of all selections.
    private long resolveAddOns(MenuItem menuItem, OrderItemRequestDto itemDto, List<String> selectedAddOnNames) {
        List<UUID> selectedOptionIds = itemDto.getSelectedAddOnOptionIds() != null
                ? itemDto.getSelectedAddOnOptionIds() : List.of();

        List<AddOnGroup> groups = menuItem.getAddOnGroups() != null ? menuItem.getAddOnGroups() : List.of();

        Map<UUID, AddOnOption> allOptionsById = new HashMap<>();
        groups.forEach(g -> g.getOptions().forEach(o -> allOptionsById.put(o.getId(), o)));

        long extraTotal = 0L;
        for (AddOnGroup group : groups) {
            List<UUID> groupOptionIds = group.getOptions().stream().map(AddOnOption::getId).toList();
            long selectedInGroup = selectedOptionIds.stream().filter(groupOptionIds::contains).count();

            if (Boolean.TRUE.equals(group.getRequired()) && selectedInGroup == 0) {
                throw new InvalidOrderRequestException(
                        "\"" + group.getName() + "\" is required for " + menuItem.getName());
            }
            if (selectedInGroup > group.getMaxSelections()) {
                throw new InvalidOrderRequestException(
                        "Too many selections for \"" + group.getName() + "\" (max " + group.getMaxSelections() + ")");
            }
        }

        for (UUID optionId : selectedOptionIds) {
            AddOnOption option = allOptionsById.get(optionId);
            if (option == null) {
                throw new InvalidOrderRequestException(
                        "Selected add-on option does not belong to " + menuItem.getName());
            }
            selectedAddOnNames.add(option.getName());
            extraTotal += option.getExtraPrice();
        }

        return extraTotal;
    }

    // price on OrderItem is already the LINE TOTAL (unitPrice * qty, set by the mapper) —
    // sum it directly, do not multiply by qty again here.
    private Long calculateTotal(List<OrderItem> items) {
        return items.stream()
                .mapToLong(OrderItem::getPrice)
                .sum();
    }

    private void recordStatusChange(Order order, OrderStatus fromStatus, OrderStatus toStatus, String changedBy) {
        OrderStatusHistory history = OrderStatusHistory.builder()
                .order(order)
                .fromStatus(fromStatus)
                .toStatus(toStatus)
                .changedBy(changedBy)
                .build();
        orderStatusHistoryRepository.save(history);
    }

    private String generateOrderRef(UUID restaurantId) {
        Instant[] todayRange = referenceGeneratorService.todayRangeUtc();
        long countToday = orderRepository.countByRestaurant_IdAndPlacedAtBetween(
                restaurantId, todayRange[0], todayRange[1]);
        return referenceGeneratorService.generateDailyRef("A", countToday);
    }

    private String buildAddonPayload(Order order, List<OrderItem> newItems) {
        String summary = newItems.stream()
                .map(i -> i.getQty() + "x " + i.getName())
                .collect(Collectors.joining(", "));

        String existing = order.getPendingAddonKotPayload();
        return (existing == null || existing.isBlank()) ? summary : existing + "; " + summary;
    }
}