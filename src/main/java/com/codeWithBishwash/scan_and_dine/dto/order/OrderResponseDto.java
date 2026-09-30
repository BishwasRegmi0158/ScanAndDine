package com.codeWithBishwash.scan_and_dine.dto.order;

import com.codeWithBishwash.scan_and_dine.enums.payment.BillingStatus;
import com.codeWithBishwash.scan_and_dine.enums.order.LocationStatus;
import com.codeWithBishwash.scan_and_dine.enums.order.OrderSource;
import com.codeWithBishwash.scan_and_dine.enums.order.OrderStatus;
import com.codeWithBishwash.scan_and_dine.enums.order.OrderType;
import lombok.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderResponseDto {

    private UUID id;
    private String orderRef;
    private UUID restaurantId;

    private UUID tableId;
    private String tableLabel;
    private String floorLabel;

    private OrderType orderType;
    private String deliveryAddress;
    private String deliveryPhone;

    private OrderSource source;
    private OrderStatus status;
    private BillingStatus billingStatus;

    private Long total;
    private String note;
    private List<String> labels;
    private String cancellationReason;

    // Remote QR scan detection fields
    private LocationStatus locationStatus;
    private Integer distanceFromRestaurantMeters;

    private String kotCode;
    private Boolean pendingAddonKot;

    private Boolean printed;
    private String printError;

    private Instant placedAt;

    private List<OrderItemResponseDto> items;

    private Boolean merged;
    private String guestAccessToken;
}