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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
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
    private final DailyOrderCounterRepository dailyOrderCounterRepository;
    private final RestaurantSettingsRepository restaurantSettingsRepository;
    private final GeoDistanceCalculator geoDistanceCalculator;

    // Overloaded helper method for staff POS orders created without GPS coordinates.
    @Transactional
    public OrderResponseDto createOrder(CreateOrderRequestDto dto, UUID restaurantId,
                                        OrderSource source, String changedBy) {
        return createOrder(dto, restaurantId, source, changedBy, LocationStatus.UNKNOWN, null);
    }

    // Creates a new order, validates restaurant and table details, updates table status to OCCUPIED, and handles order merging if active orders exist.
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

        return orderMapper.toResponseDto(saved, false);
    }

    // Processes guest QR code scans by resolving the table token, checking GPS geofencing distance, and placing the order.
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

        LocationStatus locationStatus = LocationStatus.UNKNOWN;
        Integer distanceMeters = null;

        if (guestDto.getLatitude() != null && guestDto.getLongitude() != null) {
            RestaurantSettings settings = restaurantSettingsRepository.findById(restaurantId).orElse(null);

            if (settings != null && settings.getLatitude() != null && settings.getLongitude() != null) {
                distanceMeters = geoDistanceCalculator.distanceInMeters(
                        settings.getLatitude(), settings.getLongitude(),
                        guestDto.getLatitude(), guestDto.getLongitude());

                int radius = settings.getGeofenceRadiusMeters() != null ? settings.getGeofenceRadiusMeters() : 150;
                locationStatus = (distanceMeters <= radius) ? LocationStatus.INSIDE : LocationStatus.OUTSIDE;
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

    // Allows staff or guests to add additional items to an active order unless it is already COMPLETED or CANCELLED.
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

    // Appends new items to an active order, updates location flags if scanned remotely, and recalculates total price.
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
        return orderMapper.toResponseDto(saved, true);
    }

    // Updates order workflow status (e.g., IN_PROGRESS, COMPLETED) and automatically frees the table when closed.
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

        if (order.getTable() != null &&
                (dto.getStatus() == OrderStatus.COMPLETED || dto.getStatus() == OrderStatus.CANCELLED)) {

            boolean hasOtherActiveOrders = orderRepository.findMergeableOrderForTable(order.getTable().getId())
                    .filter(o -> !o.getId().equals(order.getId()))
                    .isPresent();

            if (!hasOtherActiveOrders) {
                RestaurantTable table = order.getTable();
                table.setStatus(TableStatus.AVAILABLE);
                restaurantTableRepository.save(table);
            }
        }

        recordStatusChange(saved, fromStatus, dto.getStatus(), changedBy);

        return orderMapper.toResponseDto(saved, false);
    }

    // Retrieves filtered lists of orders for a restaurant, optionally narrowed down by table ID or status.
    @Transactional(readOnly = true)
    public List<OrderResponseDto> getOrders(UUID restaurantId, UUID tableId, OrderStatus status) {
        List<Order> orders = orderRepository.findByRestaurantIdAndTableIdAndStatus(restaurantId, tableId, status);

        return orders.stream()
                .map(o -> orderMapper.toResponseDto(o, false))
                .collect(Collectors.toList());
    }

    // Ensures mandatory input fields exist based on whether the order is DINE_IN or DELIVERY.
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

    // Converts item request DTOs into persistent entities while fetching real-time menu prices, variants, and add-ons.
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

    // Validates add-on selection rules (min/max/required) and calculates total extra cost for selected options.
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

    // Calculates the combined sum of all order item line totals.
    private Long calculateTotal(List<OrderItem> items) {
        return items.stream()
                .mapToLong(OrderItem::getPrice)
                .sum();
    }

    // Creates an immutable audit entry in the status history table whenever an order changes state.
    private void recordStatusChange(Order order, OrderStatus fromStatus, OrderStatus toStatus, String changedBy) {
        OrderStatusHistory history = OrderStatusHistory.builder()
                .order(order)
                .fromStatus(fromStatus)
                .toStatus(toStatus)
                .changedBy(changedBy)
                .build();
        orderStatusHistoryRepository.save(history);
    }

    // Generates a daily sequential reference string (e.g., A-001) using a thread-safe database counter.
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

    // Formats a readable text summary of newly added items for kitchen order ticket (KOT) processing.
    private String buildAddonPayload(Order order, List<OrderItem> newItems) {
        String summary = newItems.stream()
                .map(i -> i.getQty() + "x " + i.getName())
                .collect(Collectors.joining(", "));

        String existing = order.getPendingAddonKotPayload();
        return (existing == null || existing.isBlank()) ? summary : existing + "; " + summary;
    }
}