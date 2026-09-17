package com.codeWithBishwash.scan_and_dine.service.restaurant;


import com.codeWithBishwash.scan_and_dine.dto.TableService.ServiceRequestCreateDto;
import com.codeWithBishwash.scan_and_dine.dto.TableService.ServiceRequestResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.TableService.ServiceRequestUpdateStatusDto;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.Restaurant;
import com.codeWithBishwash.scan_and_dine.entity.tableservice.RestaurantTable;
import com.codeWithBishwash.scan_and_dine.entity.tableservice.TableServiceRequest;
import com.codeWithBishwash.scan_and_dine.enums.tableservice.ServiceRequestStatus;
import com.codeWithBishwash.scan_and_dine.enums.tableservice.ServiceRequestType;
import com.codeWithBishwash.scan_and_dine.exception.InvalidOrderRequestException;
import com.codeWithBishwash.scan_and_dine.exception.ResourceNotFoundException;
import com.codeWithBishwash.scan_and_dine.mapper.tableservice.TableServiceRequestMapper;
import com.codeWithBishwash.scan_and_dine.repository.restaurant.RestaurantRepository;
import com.codeWithBishwash.scan_and_dine.repository.tableservice.RestaurantTableRepository;
import com.codeWithBishwash.scan_and_dine.repository.tableservice.TableServiceRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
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

    private final TableServiceRequestRepository requestRepository;
    private final RestaurantTableRepository restaurantTableRepository;
    private final RestaurantRepository restaurantRepository;
    private final TableServiceRequestMapper mapper;

    // Guest-facing: creates a new request for a table (QR flow, no auth).
    @Transactional
    public ServiceRequestResponseDto createRequest(UUID restaurantId, ServiceRequestCreateDto dto) {
        if (dto.getRequestType() == null) {
            throw new InvalidOrderRequestException("requestType is required");
        }
        if (dto.getTableId() == null) {
            throw new InvalidOrderRequestException("tableId is required");
        }

        RestaurantTable table = restaurantTableRepository.findById(dto.getTableId())
                .orElseThrow(() -> new ResourceNotFoundException("Table not found"));
        if (!table.getRestaurant().getId().equals(restaurantId)) {
            throw new InvalidOrderRequestException("Table does not belong to this restaurant");
        }

        validateOrderLinkedFields(dto.getRequestType(), dto.getOrderId(), dto.getOrderRef());

        if (SPAM_GUARDED_TYPES.contains(dto.getRequestType())
                && requestRepository.existsByTable_IdAndRequestTypeAndStatus(
                table.getId(), dto.getRequestType(), ServiceRequestStatus.PENDING)) {
            throw new InvalidOrderRequestException(
                    "A " + dto.getRequestType() + " request is already pending for this table");
        }

        Restaurant restaurant = restaurantRepository.getReferenceById(restaurantId);
        TableServiceRequest request = mapper.toEntity(dto, restaurant, table);
        TableServiceRequest saved = requestRepository.save(request);

        return mapper.toResponseDto(saved);
    }

    // Staff-facing: live queue of unresolved requests.
    public List<ServiceRequestResponseDto> listPending(UUID restaurantId) {
        return requestRepository
                .findByRestaurantIdAndStatusOrderByCreatedAtAsc(restaurantId, ServiceRequestStatus.PENDING)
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
    @Transactional
    public ServiceRequestResponseDto updateStatus(UUID restaurantId, UUID requestId,
                                                  ServiceRequestUpdateStatusDto dto, UUID staffId) {
        if (dto.getStatus() == null) {
            throw new InvalidOrderRequestException("status is required");
        }

        TableServiceRequest request = requestRepository.findByIdAndRestaurantId(requestId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Service request not found"));

        request.setStatus(dto.getStatus());
        request.setHandledByStaffId(staffId);

        if (dto.getStatus() == ServiceRequestStatus.RESOLVED) {
            request.setResolvedAt(Instant.now());
        }

        TableServiceRequest saved = requestRepository.save(request);
        return mapper.toResponseDto(saved);
    }

    // BILL/ITEM_CANCEL need an order reference; the ambient types (water, waiter, etc.) must not carry one.
    private void validateOrderLinkedFields(ServiceRequestType type, UUID orderId, String orderRef) {
        boolean isOrderLinked = ORDER_LINKED_TYPES.contains(type);

        if (isOrderLinked && (orderId == null || orderRef == null || orderRef.isBlank())) {
            throw new InvalidOrderRequestException(
                    "orderId and orderRef are required for a " + type + " request");
        }
        if (!isOrderLinked && (orderId != null || orderRef != null)) {
            throw new InvalidOrderRequestException(
                    "orderId/orderRef must not be set for a " + type + " request");
        }
    }
}