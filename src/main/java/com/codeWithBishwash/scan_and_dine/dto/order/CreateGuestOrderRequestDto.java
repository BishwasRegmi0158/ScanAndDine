package com.codeWithBishwash.scan_and_dine.dto.order;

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
public class CreateGuestOrderRequestDto {

    @NotNull(message = "tableId is required")
    private UUID tableId;

    private String note;

    @NotEmpty(message = "order must contain at least one item")
    @Valid
    private List<OrderItemRequestDto> items;
}