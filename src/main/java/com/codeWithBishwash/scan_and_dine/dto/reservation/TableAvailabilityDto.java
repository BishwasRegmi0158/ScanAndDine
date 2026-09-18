package com.codeWithBishwash.scan_and_dine.dto.reservation;

import lombok.*;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TableAvailabilityDto {
    private UUID tableId;
    private String tableNumber;
    private Integer capacity;
    private Boolean isReserved;
}