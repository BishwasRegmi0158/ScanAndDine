package com.codeWithBishwash.scan_and_dine.dto.table;

import com.codeWithBishwash.scan_and_dine.enums.tableservice.TableZone;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Builder
@AllArgsConstructor
public class TableAssignmentResponseDto {
    private UUID assignmentId;
    private UUID tableId;
    private String tableNumber;
    private UUID floorId;
    private String floorName;
    private TableZone zone;
    private UUID staffId;
    private String staffName;
    private LocalDateTime assignedAt;
}