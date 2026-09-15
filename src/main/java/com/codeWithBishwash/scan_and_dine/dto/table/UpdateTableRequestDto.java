package com.codeWithBishwash.scan_and_dine.dto.table;

import com.codeWithBishwash.scan_and_dine.enums.TableStatus;
import com.codeWithBishwash.scan_and_dine.enums.TableZone;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.util.UUID;

@Getter
@Builder
@AllArgsConstructor
public class UpdateTableRequestDto {
    private String tableNumber;
    private UUID floorId;
    private TableZone zone;
    private Integer capacity;
    private Boolean hasCandleLight;
    private Boolean hasTv;
}