package com.codeWithBishwash.scan_and_dine.mapper.tableservice;

import com.codeWithBishwash.scan_and_dine.dto.TableService.ServiceRequestCreateDto;
import com.codeWithBishwash.scan_and_dine.dto.TableService.ServiceRequestResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.Restaurant;
import com.codeWithBishwash.scan_and_dine.entity.tableservice.RestaurantTable;
import com.codeWithBishwash.scan_and_dine.entity.tableservice.TableServiceRequest;
import com.codeWithBishwash.scan_and_dine.enums.tableservice.ServiceRequestStatus;
import org.springframework.stereotype.Component;

@Component
public class TableServiceRequestMapper {

    public TableServiceRequest toEntity(ServiceRequestCreateDto dto, Restaurant restaurant, RestaurantTable table) {
        return TableServiceRequest.builder()
                .restaurant(restaurant)
                .table(table)
                .requestType(dto.getRequestType())
                .note(dto.getNote())
                .status(ServiceRequestStatus.PENDING)
                .orderId(dto.getOrderId())
                .orderRef(dto.getOrderRef())
                .kotItemKey(dto.getKotItemKey())
                .itemName(dto.getItemName())
                .qty(dto.getQty())
                .build();
    }

    public ServiceRequestResponseDto toResponseDto(TableServiceRequest request) {
        return ServiceRequestResponseDto.builder()
                .id(request.getId())
                .tableId(request.getTable().getId())
                .tableNumber(request.getTable().getTableNumber())
                .requestType(request.getRequestType())
                .note(request.getNote())
                .status(request.getStatus())
                .orderId(request.getOrderId())
                .orderRef(request.getOrderRef())
                .kotItemKey(request.getKotItemKey())
                .itemName(request.getItemName())
                .qty(request.getQty())
                .billNumber(request.getBillNumber())
                .handledByStaffId(request.getHandledByStaffId())
                .createdAt(request.getCreatedAt())
                .resolvedAt(request.getResolvedAt())
                .build();
    }
}