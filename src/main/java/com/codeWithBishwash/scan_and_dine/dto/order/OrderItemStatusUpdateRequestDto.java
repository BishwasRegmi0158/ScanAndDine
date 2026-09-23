package com.codeWithBishwash.scan_and_dine.dto.order;

import com.codeWithBishwash.scan_and_dine.enums.order.KitchenStatus;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderItemStatusUpdateRequestDto {

    @NotNull(message = "kitchenStatus is required")
    private KitchenStatus kitchenStatus;

    // Only required when cancelling an item that's already PREPARING or READY. Optional otherwise.
    private Boolean staffApproved;

    // Optional free-text — mainly useful for cancellations.
    private String note;
}