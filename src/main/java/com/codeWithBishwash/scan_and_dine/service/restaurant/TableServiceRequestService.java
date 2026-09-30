package com.codeWithBishwash.scan_and_dine.service.restaurant;

import com.codeWithBishwash.scan_and_dine.dto.TableService.ServiceRequestCreateDto;
import com.codeWithBishwash.scan_and_dine.dto.TableService.ServiceRequestResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.TableService.ServiceRequestUpdateStatusDto;
import com.codeWithBishwash.scan_and_dine.entity.bill.Bill;
import com.codeWithBishwash.scan_and_dine.entity.order.Order;
import com.codeWithBishwash.scan_and_dine.entity.order.OrderItem;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.Restaurant;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.RestaurantStaff;
import com.codeWithBishwash.scan_and_dine.entity.tableservice.RestaurantTable;
import com.codeWithBishwash.scan_and_dine.entity.tableservice.TableServiceRequest;
import com.codeWithBishwash.scan_and_dine.enums.order.KitchenStatus;
import com.codeWithBishwash.scan_and_dine.enums.order.LocationStatus;
import com.codeWithBishwash.scan_and_dine.enums.order.OrderStatus;
import com.codeWithBishwash.scan_and_dine.enums.payment.BillingStatus;
import com.codeWithBishwash.scan_and_dine.enums.tableservice.ServiceRequestStatus;
import com.codeWithBishwash.scan_and_dine.enums.tableservice.ServiceRequestType;
import com.codeWithBishwash.scan_and_dine.exception.InvalidOrderRequestException;
import com.codeWithBishwash.scan_and_dine.exception.ResourceNotFoundException;
import com.codeWithBishwash.scan_and_dine.mapper.tableservice.TableServiceRequestMapper;
import com.codeWithBishwash.scan_and_dine.repository.bill.BillRepository;
import com.codeWithBishwash.scan_and_dine.repository.order.OrderRepository;
import com.codeWithBishwash.scan_and_dine.repository.restaurant.RestaurantRepository;
import com.codeWithBishwash.scan_and_dine.repository.restaurant.RestaurantStaffRepository;
import com.codeWithBishwash.scan_and_dine.repository.tableservice.RestaurantTableRepository;
import com.codeWithBishwash.scan_and_dine.repository.tableservice.TableServiceRequestRepository;
import com.codeWithBishwash.scan_and_dine.service.order.OrderService;
import com.codeWithBishwash.scan_and_dine.websocket.GuestRequestBroadcastService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TableServiceRequestService {

    // Ambient request types where a duplicate PENDING request from the same table is just spam
    private static final Set<ServiceRequestType> SPAM_GUARDED_TYPES =
            Set.of(ServiceRequestType.CALL_WAITER, ServiceRequestType.WATER);

    private static final Set<ServiceRequestType> ORDER_LINKED_TYPES =
            Set.of(ServiceRequestType.BILL, ServiceRequestType.ITEM_CANCEL);

    // A request is "open" until staff resolve it
    private static final Set<ServiceRequestStatus> OPEN_STATUSES =
            Set.of(ServiceRequestStatus.PENDING, ServiceRequestStatus.ACKNOWLEDGED);

    // PENDING can jump straight to RESOLVED (e.g. water delivered), but nothing moves backwards.
    private static final Map<ServiceRequestStatus, Set<ServiceRequestStatus>> ALLOWED_TRANSITIONS = Map.of(
            ServiceRequestStatus.PENDING, Set.of(ServiceRequestStatus.ACKNOWLEDGED, ServiceRequestStatus.RESOLVED),
            ServiceRequestStatus.ACKNOWLEDGED, Set.of(ServiceRequestStatus.RESOLVED),
            ServiceRequestStatus.RESOLVED, Set.of()
    );

    private final TableServiceRequestRepository requestRepository;
    private final RestaurantTableRepository restaurantTableRepository;
    private final RestaurantRepository restaurantRepository;
    private final RestaurantStaffRepository staffRepository;
    private final OrderRepository orderRepository;
    private final BillRepository billRepository;
    private final OrderService orderService;
    private final GuestRequestBroadcastService guestRequestBroadcastService;
    private final TableServiceRequestMapper mapper;

    // Guest-facing: creates a new request for a table (QR flow, no auth).
    @Transactional
    public ServiceRequestResponseDto createRequest(UUID restaurantId, ServiceRequestCreateDto dto) {
        if (dto.getRequestType() == null) {
            throw new InvalidOrderRequestException("requestType is required");
        }
        if (dto.getQrToken() == null || dto.getQrToken().isBlank()) {
            throw new InvalidOrderRequestException("qrToken is required");
        }

        // The table comes from the secret token on the table's QR code, never from an id the
        // client typed in. Unknown token, inactive table and a table from another restaurant
        // all give the same "not found", so nobody can probe which tokens exist.
        RestaurantTable table = restaurantTableRepository.findByQrToken(dto.getQrToken())
                .filter(t -> Boolean.TRUE.equals(t.getIsActive()))
                .filter(t -> t.getRestaurant().getId().equals(restaurantId))
                .orElseThrow(() -> new ResourceNotFoundException("Table not found"));

        validateOrderLinkedFields(dto);

        if (SPAM_GUARDED_TYPES.contains(dto.getRequestType())
                && requestRepository.existsByTable_IdAndRequestTypeAndStatus(
                table.getId(), dto.getRequestType(), ServiceRequestStatus.PENDING)) {
            throw new InvalidOrderRequestException(
                    "A " + dto.getRequestType() + " request is already pending for this table");
        }

        Restaurant restaurant = restaurantRepository.getReferenceById(restaurantId);
        TableServiceRequest request = mapper.toEntity(dto, restaurant, table);

        // Informational only, never blocks the request — see OrderService.evaluateGeofence.
        OrderService.GeofenceResult geofence =
                orderService.evaluateGeofence(restaurantId, dto.getLatitude(), dto.getLongitude());
        request.setLocationStatus(geofence.status());
        request.setDistanceFromRestaurantMeters(geofence.distanceMeters());

        if (ORDER_LINKED_TYPES.contains(dto.getRequestType())) {
            Order order = loadGuestOrder(dto, restaurantId, table);

            // Server-side values always win over anything the client sent.
            request.setOrderId(order.getId());
            request.setOrderRef(order.getOrderRef());

            if (dto.getRequestType() == ServiceRequestType.BILL) {
                if (requestRepository.existsByOrderIdAndRequestTypeAndStatusIn(
                        order.getId(), ServiceRequestType.BILL, OPEN_STATUSES)) {
                    throw new InvalidOrderRequestException("A bill request is already open for this order");
                }
            } else {
                OrderItem item = order.getItems().stream()
                        .filter(i -> i.getId().equals(dto.getOrderItemId()))
                        .findFirst()
                        .orElseThrow(() -> new ResourceNotFoundException("Order item not found on this order"));

                if (item.getKitchenStatus() == KitchenStatus.CANCELLED) {
                    throw new InvalidOrderRequestException("This item is already cancelled");
                }
                // Guests can only ask before cooking starts. After that, staff decide.
                if (item.getKitchenStatus() != KitchenStatus.QUEUED) {
                    throw new InvalidOrderRequestException(
                            "This item is already " + item.getKitchenStatus()
                                    + " and can't be cancelled from the table, please ask a member of staff");
                }
                if (requestRepository.existsByOrderItemIdAndRequestTypeAndStatusIn(
                        item.getId(), ServiceRequestType.ITEM_CANCEL, OPEN_STATUSES)) {
                    throw new InvalidOrderRequestException("A cancel request is already open for this item");
                }

                request.setOrderItemId(item.getId());
                request.setKotItemKey(item.getKotItemKey());
                request.setItemName(item.getName());
                request.setQty(item.getQty());
            }
        }

        TableServiceRequest saved = requestRepository.save(request);
        ServiceRequestResponseDto response = mapper.toResponseDto(saved);

        guestRequestBroadcastService.broadcastCreated(restaurantId, response);
        if (saved.getLocationStatus() == LocationStatus.OUTSIDE) {
            guestRequestBroadcastService.broadcastOffSite(restaurantId, response);
        }
        return response;
    }

    // Staff-facing: live queue of requests that still need action (PENDING and ACKNOWLEDGED).
    // ACKNOWLEDGED must stay visible, otherwise staff can't find a request to resolve it.
    public List<ServiceRequestResponseDto> listPending(UUID restaurantId) {
        return requestRepository
                .findByRestaurantIdAndStatusInOrderByCreatedAtAsc(restaurantId, OPEN_STATUSES)
                .stream()
                .map(mapper::toResponseDto)
                .toList();
    }

    // Staff-facing: full history for one table (e.g. guest's own request feed on the table view).
    public List<ServiceRequestResponseDto> listForTable(UUID restaurantId, UUID tableId) {
        return requestRepository
                .findByRestaurantIdAndTable_IdOrderByCreatedAtDesc(restaurantId, tableId)
                .stream()
                .map(mapper::toResponseDto)
                .toList();
    }

    // Staff-facing: acknowledge or resolve a request.
    // Resolving an ITEM_CANCEL request approves it: the item is cancelled on the order.
    // Resolving a BILL request requires the bill to exist and stamps its number on the request.
    @Transactional
    public ServiceRequestResponseDto updateStatus(UUID restaurantId, UUID requestId,
                                                  ServiceRequestUpdateStatusDto dto, UUID staffId) {
        if (dto.getStatus() == null) {
            throw new InvalidOrderRequestException("status is required");
        }

        TableServiceRequest request = requestRepository.findByIdAndRestaurantId(requestId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Service request not found"));

        ServiceRequestStatus from = request.getStatus();
        ServiceRequestStatus to = dto.getStatus();

        if (!ALLOWED_TRANSITIONS.getOrDefault(from, Set.of()).contains(to)) {
            throw new InvalidOrderRequestException("Cannot change request status from " + from + " to " + to);
        }

        if (to == ServiceRequestStatus.RESOLVED) {
            if (request.getRequestType() == ServiceRequestType.ITEM_CANCEL) {
                approveItemCancel(request, restaurantId, staffId);
            } else if (request.getRequestType() == ServiceRequestType.BILL) {
                attachBill(request);
            }
            request.setResolvedAt(Instant.now());
        }

        request.setStatus(to);
        request.setHandledByStaffId(staffId);

        TableServiceRequest saved = requestRepository.save(request);
        ServiceRequestResponseDto response = mapper.toResponseDto(saved);

        guestRequestBroadcastService.broadcastUpdated(restaurantId, response);
        return response;
    }

    // Cancels the item on the order: it stays on the order flagged CANCELLED and is excluded
    // from the bill. If the order is already billed or the item can't be cancelled, this
    // throws and the whole transaction rolls back, leaving the request open.
    // If the item started cooking after the guest asked, the staff member's approval here is
    // the override, and OrderService applies its normal approval rules for that case.
    private void approveItemCancel(TableServiceRequest request, UUID restaurantId, UUID staffId) {
        if (request.getOrderId() == null || request.getOrderItemId() == null) {
            throw new InvalidOrderRequestException(
                    "This request has no order item attached, so it can't be approved automatically");
        }

        RestaurantStaff staff = staffRepository.findByIdAndRestaurantId(staffId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff member not found"));

        Order order = orderRepository.findByIdForUpdate(request.getOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        OrderItem item = order.getItems().stream()
                .filter(i -> i.getId().equals(request.getOrderItemId()))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Order item not found"));

        // Staff already cancelled it directly: nothing left to do except close the request.
        if (item.getKitchenStatus() == KitchenStatus.CANCELLED) {
            return;
        }

        orderService.approveItemCancellation(order.getId(), item.getId(), restaurantId, staff.getRole());
    }

    private void attachBill(TableServiceRequest request) {
        Bill bill = billRepository.findByOrderId(request.getOrderId())
                .orElseThrow(() -> new InvalidOrderRequestException(
                        "Generate the bill for this order before resolving this request"));
        request.setBillNumber(bill.getBillNumber());
    }

    // Guests must prove the order is theirs: right restaurant, right table, matching orderRef.
    // Every mismatch returns the same "not found" so order IDs can't be probed.
    // The order row is locked so a duplicate tap or a concurrent bill generation can't slip past
    // the checks below.
    private Order loadGuestOrder(ServiceRequestCreateDto dto, UUID restaurantId, RestaurantTable table) {
        Order order = orderRepository.findByIdForUpdate(dto.getOrderId())
                .filter(o -> o.getRestaurant().getId().equals(restaurantId))
                .filter(o -> o.getTable() != null && o.getTable().getId().equals(table.getId()))
                .filter(o -> o.getOrderRef().equals(dto.getOrderRef()))
                .orElseThrow(() -> new ResourceNotFoundException("Order not found for this table"));

        if (order.getStatus() == OrderStatus.COMPLETED || order.getStatus() == OrderStatus.CANCELLED) {
            throw new InvalidOrderRequestException("This order is already " + order.getStatus());
        }
        if (order.getBillingStatus() == BillingStatus.GENERATED) {
            throw new InvalidOrderRequestException(
                    "The bill for this order has already been generated, please ask a member of staff");
        }
        return order;
    }

    // BILL/ITEM_CANCEL need an order reference; ITEM_CANCEL also needs the item.
    // The ambient types (water, waiter, etc.) must not carry any of them.
    private void validateOrderLinkedFields(ServiceRequestCreateDto dto) {
        ServiceRequestType type = dto.getRequestType();
        boolean isOrderLinked = ORDER_LINKED_TYPES.contains(type);

        if (isOrderLinked && (dto.getOrderId() == null || dto.getOrderRef() == null || dto.getOrderRef().isBlank())) {
            throw new InvalidOrderRequestException(
                    "orderId and orderRef are required for a " + type + " request");
        }
        if (!isOrderLinked && (dto.getOrderId() != null || dto.getOrderRef() != null || dto.getOrderItemId() != null)) {
            throw new InvalidOrderRequestException(
                    "orderId/orderRef/orderItemId must not be set for a " + type + " request");
        }
        if (type == ServiceRequestType.ITEM_CANCEL && dto.getOrderItemId() == null) {
            throw new InvalidOrderRequestException("orderItemId is required for an ITEM_CANCEL request");
        }
        if (type == ServiceRequestType.BILL && dto.getOrderItemId() != null) {
            throw new InvalidOrderRequestException("orderItemId must not be set for a BILL request");
        }
    }
}