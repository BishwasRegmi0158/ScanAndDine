package com.codeWithBishwash.scan_and_dine.dto.table;

import com.codeWithBishwash.scan_and_dine.enums.tableservice.TableStatus;
import com.codeWithBishwash.scan_and_dine.enums.tableservice.TableZone;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.util.UUID;

@Getter
@Builder
@AllArgsConstructor
public class TableQrResolveResponseDto {
    private UUID tableId;
    private String tableNumber;
    private TableZone zone;
    private UUID restaurantId;
    private String restaurantName;
    private TableStatus status;
}