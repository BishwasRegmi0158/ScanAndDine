package com.codeWithBishwash.scan_and_dine.dto.table;

import com.codeWithBishwash.scan_and_dine.enums.tableservice.TableStatus;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TableLiveStatusDto {
    private UUID tableId;
    private String tableNumber;
    private Integer capacity;

    // The table's actual real-time status (AVAILABLE / OCCUPIED)
    private TableStatus currentStatus;


    private boolean upcomingReservationSoon;

    // Null unless upcomingReservationSoon is true.
    private LocalDateTime upcomingReservationStartTime;
}