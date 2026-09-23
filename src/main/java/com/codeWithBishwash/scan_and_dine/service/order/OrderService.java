package com.codeWithBishwash.scan_and_dine.service.order;

import com.codeWithBishwash.scan_and_dine.dto.order.*;
import com.codeWithBishwash.scan_and_dine.entity.menu.AddOnGroup;
import com.codeWithBishwash.scan_and_dine.entity.menu.AddOnOption;
import com.codeWithBishwash.scan_and_dine.entity.menu.MenuItem;
import com.codeWithBishwash.scan_and_dine.entity.menu.MenuItemVariant;
import com.codeWithBishwash.scan_and_dine.entity.order.DailyOrderCounter;
import com.codeWithBishwash.scan_and_dine.entity.order.Order;
import com.codeWithBishwash.scan_and_dine.entity.order.OrderItem;
import com.codeWithBishwash.scan_and_dine.entity.order.OrderStatusHistory;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.Restaurant;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.RestaurantSettings;
import com.codeWithBishwash.scan_and_dine.entity.tableservice.RestaurantTable;
import com.codeWithBishwash.scan_and_dine.enums.order.*;
import com.codeWithBishwash.scan_and_dine.enums.restaurant.StaffRole;
import com.codeWithBishwash.scan_and_dine.enums.tableservice.TableStatus;
import com.codeWithBishwash.scan_and_dine.exception.InvalidOrderRequestException;
import com.codeWithBishwash.scan_and_dine.exception.ResourceNotFoundException;
import com.codeWithBishwash.scan_and_dine.mapper.order.OrderMapper;
import com.codeWithBishwash.scan_and_dine.repository.menu.MenuItemRepository;
import com.codeWithBishwash.scan_and_dine.repository.order.DailyOrderCounterRepository;
import com.codeWithBishwash.scan_and_dine.repository.order.OrderRepository;
import com.codeWithBishwash.scan_and_dine.repository.order.OrderStatusHistoryRepository;
import com.codeWithBishwash.scan_and_dine.repository.restaurant.RestaurantRepository;
import com.codeWithBishwash.scan_and_dine.repository.restaurant.RestaurantSettingsRepository;
import com.codeWithBishwash.scan_and_dine.repository.tableservice.RestaurantTableRepository;
import com.codeWithBishwash.scan_and_dine.service.document.ReferenceGeneratorService;
import com.codeWithBishwash.scan_and_dine.utils.GeoDistanceCalculator;
import com.codeWithBishwash.scan_and_dine.websocket.OrderBroadcastService;
import com.codeWithBishwash.scan_and_dine.websocket.TableBroadcastService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private final OrderRepository orderRepository;
    private final MenuItemRepository menuItemRepository;
    private final RestaurantRepository restaurantRepository;
    private final RestaurantTableRepository restaurantTableRepository;
    private final OrderStatusHistoryRepository orderStatusHistoryRepository;
    private final OrderMapper orderMapper;
    private final ReferenceGeneratorService referenceGeneratorService;
    private final DailyOrderCounterRepository dailyOrderCounterRepository;
    private final RestaurantSettingsRepository restaurantSettingsRepository;
    private final GeoDistanceCalculator geoDistanceCalculator;
    private final OrderBroadcastService orderBroadcastService;
    private final TableBroadcastService tableBroadcastService;

    // Fixed workflow rule: which OrderStatus values are legal to move to from each current status.
    private static final Map<OrderStatus, Set<OrderStatus>> ALLOWED_TRANSITIONS = Map.of(
            OrderStatus.OPEN,       Set.of(OrderStatus.CONFIRMED, OrderStatus.CANCELLED),
            OrderStatus.CONFIRMED,  Set.of(OrderStatus.PREPARING, OrderStatus.CANCELLED),
            OrderStatus.PREPARING,  Set.of(OrderStatus.READY, OrderStatus.CANCELLED),
            OrderStatus.READY,      Set.of(OrderStatus.COMPLETED),
            OrderStatus.COMPLETED,  Set.of(),
            OrderStatus.CANCELLED,  Set.of()
    );

    private static final Map<KitchenStatus, Set<KitchenStatus>> ITEM_TRANSITIONS = Map.of(
            KitchenStatus.QUEUED,    Set.of(KitchenStatus.PREPARING, KitchenStatus.CANCELLED),
            KitchenStatus.PREPARING, Set.of(KitchenStatus.READY, KitchenStatus.CANCELLED),
            KitchenStatus.READY,     Set.of(KitchenStatus.CANCELLED),
            KitchenStatus.CANCELLED, Set.of()
    );
    // Roles allowed to override the staff-approval gate when cancelling something already in progress/done.
    private static final Set<StaffRole> APPROVAL_ROLES = Set.of(StaffRole.OWNER, StaffRole.MANAGER, StaffRole.WAITER,
            StaffRole.KITCHEN);

    // Convenience overload for staff POS orders that have no GPS coordinates to evaluate.
    @Transactional
    public OrderResponseDto createOrder(CreateOrderRequestDto dto, UUID restaurantId,
                                        OrderSource source, String changedBy) {
        return createOrder(dto, restaurantId, source, changedBy, LocationStatus.UNKNOWN, null);
    }


    @Transactional
    public OrderResponseDto createOrder(CreateOrderRequestDto dto, UUID restaurantId,
                                        OrderSource source, String changedBy,
                                        LocationStatus locationStatus, Integer distanceFromRestaurantMeters) {

        validateOrderTypeFields(dto);

        Restaurant restaurant = restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant not found"));

        RestaurantTable table = null;
        if (dto.getOrderType() == OrderType.DINE_IN) {
            table = restaurantTableRepository.findByIdForUpdate(dto.getTableId())
                    .orElseThrow(() -> new ResourceNotFoundException("Table not found"));

            if (!table.getRestaurant().getId().equals(restaurantId)) {
                throw new InvalidOrderRequestException("Table does not belong to this restaurant");
            }

            if (table.getStatus() != TableStatus.OCCUPIED) {
                table.setStatus(TableStatus.OCCUPIED);
                restaurantTableRepository.save(table);
                tableBroadcastService.broadcastTableStatus(table);
            }

            Optional<Order> mergeableOrder = orderRepository.findMergeableOrderForTable(table.getId());
            if (mergeableOrder.isPresent()) {
                return mergeIntoExistingOrder(
                        mergeableOrder.get(), dto.getItems(), restaurantId, locationStatus, distanceFromRestaurantMeters);
            }
        }

        String orderRef = generateOrderRef(restaurantId);
        Order order = orderMapper.toEntity(dto, restaurant, table, source, orderRef);

        order.setLocationStatus(locationStatus != null ? locationStatus : LocationStatus.UNKNOWN);
        order.setDistanceFromRestaurantMeters(distanceFromRestaurantMeters);

        List<OrderItem> items = buildOrderItems(dto.getItems(), restaurantId, order, KotKind.NEW);
        order.getItems().addAll(items);
        order.setTotal(calculateTotal(order.getItems()));

        Order saved = orderRepository.save(order);

        recordStatusChange(saved, null, OrderStatus.OPEN, changedBy);

        // TODO: trigger initial KOT print here once PrinterService exists
        if (source == OrderSource.POS) {
            // Staff placed this order directly — no approval gate, send straight to kitchen.
            orderBroadcastService.broadcastNewOrder(saved);
        }
        // QR (guest) orders stay silent here — a waiter must approve via updateOrderStatus


        return orderMapper.toResponseDto(saved, false);
    }

    // Resolves a guest's table via their scanned qrToken (never a client-supplied tableId), checks GPS geofencing, then places the order.
    @Transactional
    public OrderResponseDto createGuestOrder(UUID restaurantId, CreateGuestOrderRequestDto guestDto) {
        RestaurantTable table = restaurantTableRepository.findByQrToken(guestDto.getQrToken())
                .orElseThrow(() -> new ResourceNotFoundException("Table not found"));

        if (!table.getRestaurant().getId().equals(restaurantId)) {
            throw new InvalidOrderRequestException("Table does not belong to this restaurant");
        }
        if (!Boolean.TRUE.equals(table.getIsActive())) {
            throw new InvalidOrderRequestException("This table is not currently active");
        }

        RestaurantSettings settings = restaurantSettingsRepository.findById(restaurantId).orElse(null);
        boolean geofenceConfigured = settings != null
                && settings.getLatitude() != null
                && settings.getLongitude() != null;

        LocationStatus locationStatus = LocationStatus.UNKNOWN;
        Integer distanceMeters = null;

        if (geofenceConfigured) {

            if (guestDto.getLatitude() == null || guestDto.getLongitude() == null) {
                log.warn("Guest order rejected for restaurant {}, table {}: geofencing configured but no location supplied",
                        restaurantId, table.getId());
                throw new InvalidOrderRequestException(
                        "Location access is required to place an order here — please enable location and try again.");
            }

            distanceMeters = geoDistanceCalculator.distanceInMeters(
                    settings.getLatitude(), settings.getLongitude(),
                    guestDto.getLatitude(), guestDto.getLongitude());

            int radius = settings.getGeofenceRadiusMeters() != null ? settings.getGeofenceRadiusMeters() : 150;
            locationStatus = (distanceMeters <= radius) ? LocationStatus.INSIDE : LocationStatus.OUTSIDE;


            if (locationStatus == LocationStatus.OUTSIDE) {
                log.warn("Guest order rejected for restaurant {}, table {}: {}m away, outside {}m radius",
                        restaurantId, table.getId(), distanceMeters, radius);
                throw new InvalidOrderRequestException(
                        "You appear to be too far from the restaurant to place this order. " +
                                "Please make sure you're at the restaurant, or ask a staff member for help.");
            }
        }

        CreateOrderRequestDto dto = CreateOrderRequestDto.builder()
                .orderType(OrderType.DINE_IN)
                .tableId(table.getId())
                .note(guestDto.getNote())
                .items(guestDto.getItems())
                .build();

        return createOrder(dto, restaurantId, OrderSource.QR, "GUEST", locationStatus, distanceMeters);
    }

    // Adds items to an already-active order (blocked if it's COMPLETED or CANCELLED), delegating to the merge logic.
    @Transactional
    public OrderResponseDto addItemsToOrder(UUID orderId, UUID restaurantId,
                                            List<OrderItemRequestDto> itemDtos, String changedBy) {
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        if (!order.getRestaurant().getId().equals(restaurantId)) {
            throw new InvalidOrderRequestException("Order does not belong to this restaurant");
        }

        if (order.getStatus() == OrderStatus.COMPLETED || order.getStatus() == OrderStatus.CANCELLED) {
            throw new InvalidOrderRequestException(
                    "Cannot add items to a " + order.getStatus() + " order — place a new order instead");
        }

        return mergeIntoExistingOrder(order, itemDtos, restaurantId, LocationStatus.UNKNOWN, null);
    }


    private OrderResponseDto mergeIntoExistingOrder(Order existingOrder,
                                                    List<OrderItemRequestDto> itemDtos,
                                                    UUID restaurantId,
                                                    LocationStatus newLocationStatus,
                                                    Integer newDistanceMeters) {

        if (newLocationStatus == LocationStatus.OUTSIDE) {
            existingOrder.setLocationStatus(LocationStatus.OUTSIDE);
            existingOrder.setDistanceFromRestaurantMeters(newDistanceMeters);
        } else if (existingOrder.getLocationStatus() == null || existingOrder.getLocationStatus() == LocationStatus.UNKNOWN) {
            if (newLocationStatus != null) {
                existingOrder.setLocationStatus(newLocationStatus);
                existingOrder.setDistanceFromRestaurantMeters(newDistanceMeters);
            }
        }

        List<OrderItem> newItems = buildOrderItems(itemDtos, restaurantId, existingOrder, KotKind.ADDON);
        existingOrder.getItems().addAll(newItems);
        existingOrder.setTotal(calculateTotal(existingOrder.getItems()));

        existingOrder.setPendingAddonKot(true);
        existingOrder.setPendingAddonKotPayload(buildAddonPayload(existingOrder, newItems));

        Order saved = orderRepository.save(existingOrder);

        // TODO: trigger addon KOT print here once PrinterService exists
        if (saved.getStatus() != OrderStatus.OPEN) {
            orderBroadcastService.broadcastAddonOrder(saved, newItems);
        }

        return orderMapper.toResponseDto(saved, true);
    }

    // updateOrderStatus signature changes to accept the caller's role:
    @Transactional
    public OrderResponseDto updateOrderStatus(UUID orderId, UUID restaurantId,
                                              OrderStatusUpdateRequestDto dto, String changedBy,
                                              StaffRole currentRole) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        if (!order.getRestaurant().getId().equals(restaurantId)) {
            throw new InvalidOrderRequestException("Order does not belong to this restaurant");
        }

        OrderStatus fromStatus = order.getStatus();
        OrderStatus toStatus = dto.getStatus();

        if (!ALLOWED_TRANSITIONS.getOrDefault(fromStatus, Set.of()).contains(toStatus)) {
            throw new InvalidOrderRequestException(
                    "Cannot change order status from " + fromStatus + " to " + toStatus);
        }
        if (toStatus == OrderStatus.CANCELLED &&
                (dto.getCancellationReason() == null || dto.getCancellationReason().isBlank())) {
            throw new InvalidOrderRequestException("cancellationReason is required when cancelling an order");
        }

        boolean requiresApproval = toStatus == OrderStatus.CANCELLED
                && (fromStatus == OrderStatus.PREPARING || fromStatus == OrderStatus.READY || fromStatus == OrderStatus.COMPLETED);

        if (requiresApproval) {
            if (!Boolean.TRUE.equals(dto.getStaffApproved())) {
                throw new InvalidOrderRequestException(
                        "Cancelling an order that's already " + fromStatus + " requires staff approval");
            }
            if (!APPROVAL_ROLES.contains(currentRole)) {
                throw new InvalidOrderRequestException(
                        "Only a authorized staff can approve cancelling an order that's already " + fromStatus);
            }
        }

        order.setStatus(toStatus);

        if (toStatus == OrderStatus.CANCELLED) {
            order.setCancellationReason(dto.getCancellationReason());
        }

        Order saved = orderRepository.save(order);

        boolean isGuestOrderFirstApproval = fromStatus == OrderStatus.OPEN
                && toStatus == OrderStatus.CONFIRMED
                && saved.getSource() == OrderSource.QR;

        if (isGuestOrderFirstApproval) {
            orderBroadcastService.broadcastNewOrder(saved);
        } else {
            orderBroadcastService.broadcastOrderStatusChange(saved, fromStatus, toStatus);
        }

        if (toStatus == OrderStatus.CANCELLED) {
            orderBroadcastService.broadcastOrderCancelledToStations(saved);
        }

        if (order.getTable() != null &&
                (toStatus == OrderStatus.COMPLETED || toStatus == OrderStatus.CANCELLED)) {

            boolean hasOtherActiveOrders = orderRepository.findMergeableOrderForTable(order.getTable().getId())
                    .filter(o -> !o.getId().equals(order.getId()))
                    .isPresent();

            if (!hasOtherActiveOrders) {
                RestaurantTable table = order.getTable();
                table.setStatus(TableStatus.AVAILABLE);
                restaurantTableRepository.save(table);
                tableBroadcastService.broadcastTableStatus(table);
            }
        }

        recordStatusChange(saved, fromStatus, toStatus, changedBy);


        // TODO: if printing on status change becomes needed later (e.g. re-print on READY), hook PrinterService here

        return orderMapper.toResponseDto(saved, false);
    }

    // updateItemStatus signature changes to accept the caller's role:
    @Transactional
    public OrderResponseDto updateItemStatus(UUID orderId, UUID itemId, UUID restaurantId,
                                             OrderItemStatusUpdateRequestDto dto, String changedBy,
                                             StaffRole currentRole) {
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        if (!order.getRestaurant().getId().equals(restaurantId)) {
            throw new InvalidOrderRequestException("Order does not belong to this restaurant");
        }

        OrderItem item = order.getItems().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Order item not found"));

        KitchenStatus fromStatus = item.getKitchenStatus();
        KitchenStatus toStatus = dto.getKitchenStatus();

        if (!ITEM_TRANSITIONS.getOrDefault(fromStatus, Set.of()).contains(toStatus)) {
            throw new InvalidOrderRequestException(
                    "Cannot change item status from " + fromStatus + " to " + toStatus);
        }

        boolean requiresApproval = toStatus == KitchenStatus.CANCELLED
                && (fromStatus == KitchenStatus.PREPARING || fromStatus == KitchenStatus.READY);

        if (requiresApproval) {
            if (!Boolean.TRUE.equals(dto.getStaffApproved())) {
                throw new InvalidOrderRequestException(
                        "Cancelling an item that's already " + fromStatus + " requires staff approval");
            }
            if (!APPROVAL_ROLES.contains(currentRole)) {
                throw new InvalidOrderRequestException(
                        "Only authorized staff can approve cancelling an item that's already " + fromStatus);
            }
        }

        item.setKitchenStatus(toStatus);
        orderRepository.save(order);

        orderBroadcastService.broadcastItemStatusChange(item);

        return orderMapper.toResponseDto(order, false);
    }

    // Fetches orders for a restaurant, optionally filtered by table and/or status.
    @Transactional(readOnly = true)
    public List<OrderResponseDto> getOrders(UUID restaurantId, UUID tableId, OrderStatus status) {
        List<Order> orders = orderRepository.findByRestaurantIdAndTableIdAndStatus(restaurantId, tableId, status);

        return orders.stream()
                .map(o -> orderMapper.toResponseDto(o, false))
                .collect(Collectors.toList());
    }

    // Checks that DINE_IN orders have a table and DELIVERY orders have an address + phone before anything is persisted.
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

    // Converts requested item DTOs into OrderItem entities, pulling live prices/variants/add-ons from the menu.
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

    // Validates add-on group rules (required/min/max) and sums the extra cost of the selected options.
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

    // Sums the price of every item on the order to produce the order's total.
    private Long calculateTotal(List<OrderItem> items) {
        return items.stream()
                .mapToLong(OrderItem::getPrice)
                .sum();
    }

    // Writes an immutable audit row every time an order's status changes (including its very first OPEN entry).
    private void recordStatusChange(Order order, OrderStatus fromStatus, OrderStatus toStatus, String changedBy) {
        OrderStatusHistory history = OrderStatusHistory.builder()
                .order(order)
                .fromStatus(fromStatus)
                .toStatus(toStatus)
                .changedBy(changedBy)
                .build();
        orderStatusHistoryRepository.save(history);
    }

    // Generates a concurrency-safe daily sequential order reference (e.g. "A-001") using a row-locked counter.
    private String generateOrderRef(UUID restaurantId) {
        LocalDate today = referenceGeneratorService.today();

        dailyOrderCounterRepository.ensureCounterExists(UUID.randomUUID(), restaurantId, today);

        DailyOrderCounter counter = dailyOrderCounterRepository
                .findForUpdate(restaurantId, today)
                .orElseThrow(() -> new IllegalStateException("Counter row missing after ensureCounterExists"));

        counter.setCurrentCount(counter.getCurrentCount() + 1);
        dailyOrderCounterRepository.save(counter);

        return referenceGeneratorService.generateDailyRef("A", counter.getCurrentCount());
    }

    // Builds a readable "2x Burger, 1x Coke" text summary of newly added items, appending to any pending KOT payload.
    private String buildAddonPayload(Order order, List<OrderItem> newItems) {
        String summary = newItems.stream()
                .map(i -> i.getQty() + "x " + i.getName())
                .collect(Collectors.joining(", "));

        String existing = order.getPendingAddonKotPayload();
        return (existing == null || existing.isBlank()) ? summary : existing + "; " + summary;
    }
}