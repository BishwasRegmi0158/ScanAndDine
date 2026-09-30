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
import com.codeWithBishwash.scan_and_dine.enums.payment.BillingStatus;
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

    // Fixed workflow rule: which OrderStatus values are legal to move to from each current status.
    private static final Map<OrderStatus, Set<OrderStatus>> ALLOWED_TRANSITIONS = Map.of(
            OrderStatus.OPEN, Set.of(OrderStatus.CONFIRMED, OrderStatus.CANCELLED),
            OrderStatus.CONFIRMED, Set.of(OrderStatus.PREPARING, OrderStatus.CANCELLED),
            OrderStatus.PREPARING, Set.of(OrderStatus.READY, OrderStatus.CANCELLED),
            OrderStatus.READY, Set.of(OrderStatus.COMPLETED),
            OrderStatus.COMPLETED, Set.of(),
            OrderStatus.CANCELLED, Set.of()
    );
    private static final Map<KitchenStatus, Set<KitchenStatus>> ITEM_TRANSITIONS = Map.of(
            KitchenStatus.QUEUED, Set.of(KitchenStatus.PREPARING, KitchenStatus.CANCELLED),
            KitchenStatus.PREPARING, Set.of(KitchenStatus.READY, KitchenStatus.CANCELLED),
            KitchenStatus.READY, Set.of(KitchenStatus.CANCELLED),
            KitchenStatus.CANCELLED, Set.of()
    );
    // Roles allowed to override the staff-approval gate when cancelling something already in progress/done.
    private static final Set<StaffRole> APPROVAL_ROLES = Set.of(StaffRole.OWNER, StaffRole.MANAGER, StaffRole.WAITER,
            StaffRole.KITCHEN);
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
    private GuestAccessService guestAccessService;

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
                log.info("Table {} marked OCCUPIED for restaurant {}", table.getId(), restaurantId);
            }

            Optional<Order> mergeableOrder = orderRepository.findMergeableOrderForTable(table.getId());
            if (mergeableOrder.isPresent()) {
                log.info("Merging new items into existing order {} for table {} (restaurant {})",
                        mergeableOrder.get().getId(), table.getId(), restaurantId);
                return mergeIntoExistingOrder(
                        mergeableOrder.get(), dto.getItems(), restaurantId, locationStatus, distanceFromRestaurantMeters);
            }
        }

        String orderRef = generateOrderRef(restaurantId);
        Order order = orderMapper.toEntity(dto, restaurant, table, source, orderRef);

        order.setLocationStatus(locationStatus != null ? locationStatus : LocationStatus.UNKNOWN);
        order.setDistanceFromRestaurantMeters(distanceFromRestaurantMeters);

        List<OrderItem> items = buildOrderItems(dto.getItems(), restaurantId, order, KotKind.NEW);
        assignKotItemKeys(orderRef, order.getItems().size(), items);
        order.getItems().addAll(items);
        order.setTotal(calculateTotal(order.getItems()));

        Order saved = orderRepository.save(order);

        recordStatusChange(saved, null, OrderStatus.OPEN, changedBy);

        log.info("Order {} (ref {}) created for restaurant {}: source={}, type={}, items={}, total={}, by={}",
                saved.getId(), orderRef, restaurantId, source, dto.getOrderType(),
                items.size(), saved.getTotal(), changedBy);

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
            log.warn("Guest order rejected: table {} does not belong to restaurant {}", table.getId(), restaurantId);
            throw new InvalidOrderRequestException("Table does not belong to this restaurant");
        }
        if (!Boolean.TRUE.equals(table.getIsActive())) {
            log.warn("Guest order rejected for restaurant {}: table {} is inactive", restaurantId, table.getId());
            throw new InvalidOrderRequestException("This table is not currently active");
        }

        boolean geofenceConfigured = isGeofenceConfigured(restaurantId);

        LocationStatus locationStatus = LocationStatus.UNKNOWN;
        Integer distanceMeters = null;

        if (geofenceConfigured) {

            if (guestDto.getLatitude() == null || guestDto.getLongitude() == null) {
                log.warn("Guest order rejected for restaurant {}, table {}: geofencing configured but no location supplied",
                        restaurantId, table.getId());
                throw new InvalidOrderRequestException(
                        "Location access is required to place an order here — please enable location and try again.");
            }

            GeofenceResult geofence = evaluateGeofence(restaurantId, guestDto.getLatitude(), guestDto.getLongitude());
            locationStatus = geofence.status();
            distanceMeters = geofence.distanceMeters();

            if (locationStatus == LocationStatus.OUTSIDE) {
                log.warn("Guest order rejected for restaurant {}, table {}: {}m away, outside geofence",
                        restaurantId, table.getId(), distanceMeters);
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

        OrderResponseDto response =
                createOrder(dto, restaurantId, OrderSource.QR, "GUEST", locationStatus, distanceMeters);
        // Each phone gets its own token, for new orders AND add-on merges (same transaction).
        response.setGuestAccessToken(guestAccessService.issueToken(response.getId()));
        return response;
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
            log.warn("Add items rejected for order {}: order is already {}", orderId, order.getStatus());
            throw new InvalidOrderRequestException(
                    "Cannot add items to a " + order.getStatus() + " order — place a new order instead");
        }

        log.info("Adding {} item(s) to order {} (restaurant {}) by {}",
                itemDtos.size(), orderId, restaurantId, changedBy);

        return mergeIntoExistingOrder(order, itemDtos, restaurantId, LocationStatus.UNKNOWN, null);
    }


    private OrderResponseDto mergeIntoExistingOrder(Order existingOrder,
                                                    List<OrderItemRequestDto> itemDtos,
                                                    UUID restaurantId,
                                                    LocationStatus newLocationStatus,
                                                    Integer newDistanceMeters) {

        // Safety net: a billed order is frozen. (Billing also completes the order, so a billed
        if (existingOrder.getBillingStatus() == BillingStatus.GENERATED) {
            log.warn("Items rejected for order {}: bill already generated", existingOrder.getId());
            throw new InvalidOrderRequestException(
                    "The bill for this table has already been generated, please ask a member of staff");
        }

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
        assignKotItemKeys(existingOrder.getOrderRef(), existingOrder.getItems().size(), newItems);
        existingOrder.getItems().addAll(newItems);
        existingOrder.setTotal(calculateTotal(existingOrder.getItems()));

        existingOrder.setPendingAddonKot(true);
        existingOrder.setPendingAddonKotPayload(buildAddonPayload(existingOrder, newItems));

        Order saved = orderRepository.save(existingOrder);

        log.info("Merged {} new item(s) into order {}; new total={}",
                newItems.size(), saved.getId(), saved.getTotal());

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
            log.warn("Invalid order status transition for order {}: {} -> {} (by {})",
                    orderId, fromStatus, toStatus, changedBy);
            throw new InvalidOrderRequestException(
                    "Cannot change order status from " + fromStatus + " to " + toStatus);
        }
        if (toStatus == OrderStatus.CANCELLED &&
                (dto.getCancellationReason() == null || dto.getCancellationReason().isBlank())) {
            throw new InvalidOrderRequestException("cancellationReason is required when cancelling an order");
        }

        // An order is READY only when every item that is still on it (not cancelled) is READY.
        if (toStatus == OrderStatus.READY) {
            boolean hasUnfinishedItems = order.getItems().stream()
                    .filter(i -> i.getKitchenStatus() != KitchenStatus.CANCELLED)
                    .anyMatch(i -> i.getKitchenStatus() != KitchenStatus.READY);
            if (hasUnfinishedItems) {
                log.warn("Order {} READY rejected: some items are not ready yet (by {})", orderId, changedBy);
                throw new InvalidOrderRequestException(
                        "Every item must be READY (or cancelled) before the order can be marked READY");
            }
        }

        // An order is completed only by generating its bill (see completeOrderAfterBilling),
        // so a billed order is always COMPLETED and a COMPLETED order is always billed.
        if (toStatus == OrderStatus.COMPLETED) {
            log.warn("Manual completion rejected for order {} (by {}): orders are completed by billing",
                    orderId, changedBy);
            throw new InvalidOrderRequestException(
                    "An order is completed automatically when its bill is generated");
        }

        boolean requiresApproval = toStatus == OrderStatus.CANCELLED
                && (fromStatus == OrderStatus.PREPARING || fromStatus == OrderStatus.READY || fromStatus == OrderStatus.COMPLETED);

        if (requiresApproval) {
            if (!Boolean.TRUE.equals(dto.getStaffApproved())) {
                log.warn("Order {} cancellation from {} rejected: staff approval missing (by {})",
                        orderId, fromStatus, changedBy);
                throw new InvalidOrderRequestException(
                        "Cancelling an order that's already " + fromStatus + " requires staff approval");
            }
            if (!APPROVAL_ROLES.contains(currentRole)) {
                log.warn("Order {} cancellation from {} rejected: role {} not allowed to approve (by {})",
                        orderId, fromStatus, currentRole, changedBy);
                throw new InvalidOrderRequestException(
                        "Only a authorized staff can approve cancelling an order that's already " + fromStatus);
            }
        }

        order.setStatus(toStatus);

        if (toStatus == OrderStatus.CANCELLED) {
            order.setCancellationReason(dto.getCancellationReason());
        }

        Order saved = orderRepository.save(order);

        log.info("Order {} status changed {} -> {} by {} (role {})",
                orderId, fromStatus, toStatus, changedBy, currentRole);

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

        if (toStatus == OrderStatus.COMPLETED || toStatus == OrderStatus.CANCELLED) {
            releaseTableIfIdle(saved);
        }

        recordStatusChange(saved, fromStatus, toStatus, changedBy);


        // TODO: if printing on status change becomes needed later (e.g. re-print on READY), hook PrinterService here

        return orderMapper.toResponseDto(saved, false);
    }

    // Called by BillService right after a bill is generated. Billing is what completes an order:
    @Transactional
    public void completeOrderAfterBilling(Order order, String changedBy) {
        OrderStatus fromStatus = order.getStatus();

        if (fromStatus != OrderStatus.READY) {
            throw new InvalidOrderRequestException(
                    "Only a READY order can be billed, this order is " + fromStatus);
        }

        order.setStatus(OrderStatus.COMPLETED);
        Order saved = orderRepository.save(order);

        recordStatusChange(saved, fromStatus, OrderStatus.COMPLETED, changedBy);
        orderBroadcastService.broadcastOrderStatusChange(saved, fromStatus, OrderStatus.COMPLETED);
        releaseTableIfIdle(saved);

        log.info("Order {} completed by billing (by {})", saved.getId(), changedBy);
    }

    // Staff endpoint entry point. Behavior unchanged, now delegates to the shared core below.
    @Transactional
    public OrderResponseDto updateItemStatus(UUID orderId, UUID itemId, UUID restaurantId,
                                             OrderItemStatusUpdateRequestDto dto, String changedBy,
                                             StaffRole currentRole) {
        log.debug("Staff item status update requested: order={}, item={}, target={}, by={}",
                orderId, itemId, dto.getKitchenStatus(), changedBy);
        return changeItemStatus(orderId, itemId, restaurantId,
                dto.getKitchenStatus(), dto.getStaffApproved(), currentRole);
    }

    // Called by TableServiceRequestService when staff approve a guest's ITEM_CANCEL request.
    @Transactional
    public OrderResponseDto approveItemCancellation(UUID orderId, UUID itemId, UUID restaurantId,
                                                    StaffRole currentRole) {
        log.info("Item cancellation approved via guest request: order={}, item={}, role={}",
                orderId, itemId, currentRole);
        return changeItemStatus(orderId, itemId, restaurantId,
                KitchenStatus.CANCELLED, true, currentRole);
    }

    private OrderResponseDto changeItemStatus(UUID orderId, UUID itemId, UUID restaurantId,
                                              KitchenStatus toStatus, Boolean staffApproved,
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

        if (!ITEM_TRANSITIONS.getOrDefault(fromStatus, Set.of()).contains(toStatus)) {
            log.warn("Invalid item status transition for item {} on order {}: {} -> {}",
                    itemId, orderId, fromStatus, toStatus);
            throw new InvalidOrderRequestException(
                    "Cannot change item status from " + fromStatus + " to " + toStatus);
        }

        // Once a bill exists its items are frozen, so nothing can be cancelled after billing.
        if (toStatus == KitchenStatus.CANCELLED
                && order.getBillingStatus() == BillingStatus.GENERATED) {
            log.warn("Item {} cancellation rejected on order {}: bill already generated", itemId, orderId);
            throw new InvalidOrderRequestException("Cannot cancel an item after the bill has been generated");
        }

        boolean requiresApproval = toStatus == KitchenStatus.CANCELLED
                && (fromStatus == KitchenStatus.PREPARING || fromStatus == KitchenStatus.READY);

        if (requiresApproval) {
            if (!Boolean.TRUE.equals(staffApproved)) {
                log.warn("Item {} cancellation from {} rejected on order {}: staff approval missing",
                        itemId, fromStatus, orderId);
                throw new InvalidOrderRequestException(
                        "Cancelling an item that's already " + fromStatus + " requires staff approval");
            }
            if (!APPROVAL_ROLES.contains(currentRole)) {
                log.warn("Item {} cancellation from {} rejected on order {}: role {} not allowed to approve",
                        itemId, fromStatus, orderId, currentRole);
                throw new InvalidOrderRequestException(
                        "Only authorized staff can approve cancelling an item that's already " + fromStatus);
            }
        }

        item.setKitchenStatus(toStatus);
        // Keep the order total in step with cancellations
        order.setTotal(calculateTotal(order.getItems()));
        orderRepository.save(order);

        log.info("Item {} on order {} changed {} -> {}; order total now {}",
                itemId, orderId, fromStatus, toStatus, order.getTotal());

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

    // Frees the order's table if no other active order is on it (used when an order is
    // completed by billing or cancelled).
    private void releaseTableIfIdle(Order order) {
        RestaurantTable table = order.getTable();
        if (table == null) {
            return;
        }

        boolean hasOtherActiveOrders = orderRepository.findMergeableOrderForTable(table.getId())
                .filter(o -> !o.getId().equals(order.getId()))
                .isPresent();

        if (!hasOtherActiveOrders) {
            table.setStatus(TableStatus.AVAILABLE);
            restaurantTableRepository.save(table);
            tableBroadcastService.broadcastTableStatus(table);
            log.info("Table {} released to AVAILABLE after order {} finished", table.getId(), order.getId());
        }
    }

    // Whether this restaurant has a geofence pin + radius configured at all.
    private boolean isGeofenceConfigured(UUID restaurantId) {
        RestaurantSettings settings = restaurantSettingsRepository.findById(restaurantId).orElse(null);
        return settings != null
                && settings.getLatitude() != null
                && settings.getLongitude() != null;
    }

    // Shared with TableServiceRequestService: works out whether a given point is within the
    // restaurant's configured geofence
    public GeofenceResult evaluateGeofence(UUID restaurantId, Double latitude, Double longitude) {
        RestaurantSettings settings = restaurantSettingsRepository.findById(restaurantId).orElse(null);
        boolean geofenceConfigured = settings != null
                && settings.getLatitude() != null
                && settings.getLongitude() != null;

        if (!geofenceConfigured || latitude == null || longitude == null) {
            return new GeofenceResult(LocationStatus.UNKNOWN, null);
        }

        int distanceMeters = geoDistanceCalculator.distanceInMeters(
                settings.getLatitude(), settings.getLongitude(), latitude, longitude);
        int radius = settings.getGeofenceRadiusMeters() != null ? settings.getGeofenceRadiusMeters() : 150;
        LocationStatus status = (distanceMeters <= radius) ? LocationStatus.INSIDE : LocationStatus.OUTSIDE;

        return new GeofenceResult(status, distanceMeters);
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
                        log.warn("Order rejected for restaurant {}: menu item {} is unavailable",
                                restaurantId, menuItem.getId());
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
                            log.error("Menu item {} in restaurant {} has no base price and no variants",
                                    menuItem.getId(), restaurantId);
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
                log.warn("Add-on option {} does not belong to menu item {}", optionId, menuItem.getId());
                throw new InvalidOrderRequestException(
                        "Selected add-on option does not belong to " + menuItem.getName());
            }
            selectedAddOnNames.add(option.getName());
            extraTotal += option.getExtraPrice();
        }

        return extraTotal;
    }

    // Sums the price of every non-cancelled item to produce the order's total
    private Long calculateTotal(List<OrderItem> items) {
        return items.stream()
                .filter(i -> i.getKitchenStatus() != KitchenStatus.CANCELLED)
                .mapToLong(OrderItem::getPrice)
                .sum();
    }

    private void assignKotItemKeys(String orderRef, int alreadyOnOrder, List<OrderItem> newItems) {
        int line = alreadyOnOrder + 1;
        for (OrderItem item : newItems) {
            item.setKotItemKey(orderRef + "-" + String.format("%02d", line++));
        }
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
        log.debug("Status history recorded for order {}: {} -> {} by {}",
                order.getId(), fromStatus, toStatus, changedBy);
    }

    // Generates a concurrency-safe daily sequential order reference (e.g. "A-001") using a row-locked counter.
    private String generateOrderRef(UUID restaurantId) {
        LocalDate today = referenceGeneratorService.today();

        dailyOrderCounterRepository.ensureCounterExists(UUID.randomUUID(), restaurantId, today);

        DailyOrderCounter counter = dailyOrderCounterRepository
                .findForUpdate(restaurantId, today)
                .orElseThrow(() -> {
                    log.error("Daily order counter row missing for restaurant {} on {}", restaurantId, today);
                    return new IllegalStateException("Counter row missing after ensureCounterExists");
                });

        counter.setCurrentCount(counter.getCurrentCount() + 1);
        dailyOrderCounterRepository.save(counter);

        String ref = referenceGeneratorService.generateDailyRef("A", counter.getCurrentCount());
        log.debug("Generated order ref {} for restaurant {}", ref, restaurantId);
        return ref;
    }

    // Builds a readable "2x Burger, 1x Coke" text summary of newly added items, appending to any pending KOT payload.
    private String buildAddonPayload(Order order, List<OrderItem> newItems) {
        String summary = newItems.stream()
                .map(i -> i.getQty() + "x " + i.getName())
                .collect(Collectors.joining(", "));

        String existing = order.getPendingAddonKotPayload();
        return (existing == null || existing.isBlank()) ? summary : existing + "; " + summary;
    }

    public record GeofenceResult(LocationStatus status, Integer distanceMeters) {
    }
}