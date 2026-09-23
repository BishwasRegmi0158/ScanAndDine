package com.codeWithBishwash.scan_and_dine.dto.order;

import com.codeWithBishwash.scan_and_dine.enums.order.OrderStatus;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderStatusUpdateRequestDto {

    @NotNull(message = "status is required")
    private OrderStatus status;

    // Only meaningful when status == CANCELLED; ignored otherwise.
    private String cancellationReason;
    private Boolean staffApproved;
}