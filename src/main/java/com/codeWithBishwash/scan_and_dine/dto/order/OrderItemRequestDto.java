package com.codeWithBishwash.scan_and_dine.dto.order;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderItemRequestDto {

    @NotNull(message = "menuItemId is required")
    private UUID menuItemId;

    // Selected variant ID (e.g., Half/Full)
    private UUID variantId;

    // List of selected AddOnOption IDs (e.g., Extra Cheese, Spicy Level)
    private List<UUID> selectedAddOnOptionIds;

    // Item-specific instructions (e.g., "Extra chutney water")
    private String note;

    @NotNull(message = "qty is required")
    @Min(value = 1, message = "qty must be at least 1")
    private Integer qty;
}