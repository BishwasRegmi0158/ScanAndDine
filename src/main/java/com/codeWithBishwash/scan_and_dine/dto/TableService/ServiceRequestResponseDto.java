package com.codeWithBishwash.scan_and_dine.dto.TableService;


import com.codeWithBishwash.scan_and_dine.enums.order.LocationStatus;
import com.codeWithBishwash.scan_and_dine.enums.tableservice.ServiceRequestStatus;
import com.codeWithBishwash.scan_and_dine.enums.tableservice.ServiceRequestType;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
public class ServiceRequestResponseDto {
    private UUID id;
    private UUID tableId;
    private String tableNumber; // denormalized for staff dashboard display, filled by mapper
    private ServiceRequestType requestType;
    private String note;
    private ServiceRequestStatus status;
    private LocationStatus locationStatus;
    private Integer distanceFromRestaurantMeters;

    private UUID orderId;
    private String orderRef;
    private String kotItemKey;
    private String itemName;
    private Integer qty;
    private String billNumber;

    private UUID handledByStaffId;
    private Instant createdAt;
    private Instant resolvedAt;
}