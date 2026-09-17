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
public class TableResponseDto {
    private UUID id;
    private String tableNumber;
    private UUID floorId;
    private String floorName;
    private TableZone zone;
    private TableStatus status;
    private Integer capacity;
    private Boolean hasCandleLight;
    private Boolean hasTv;
    private String qrCodeUrl;
    private Boolean isActive;
}