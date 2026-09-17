package com.codeWithBishwash.scan_and_dine.dto.order;

import com.codeWithBishwash.scan_and_dine.enums.order.OrderType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateOrderRequestDto {

    @NotNull(message = "orderType is required")
    private OrderType orderType;
    private UUID tableId;
    private String deliveryAddress;
    private String deliveryPhone;

    private String note;

    @NotEmpty(message = "order must contain at least one item")
    @Valid
    private List<OrderItemRequestDto> items;
}