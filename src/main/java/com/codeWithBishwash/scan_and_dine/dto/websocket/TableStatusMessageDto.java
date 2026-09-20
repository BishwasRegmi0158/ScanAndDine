package com.codeWithBishwash.scan_and_dine.dto.websocket;

import com.codeWithBishwash.scan_and_dine.enums.tableservice.TableStatus;
import lombok.*;
import java.util.UUID;

@Getter @Builder @AllArgsConstructor
public class TableStatusMessageDto {
    private UUID tableId;
    private String tableNumber;
    private String floorLabel;
    private TableStatus status;
}