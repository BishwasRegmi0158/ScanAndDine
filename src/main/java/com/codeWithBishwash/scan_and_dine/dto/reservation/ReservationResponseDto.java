package com.codeWithBishwash.scan_and_dine.dto.reservation;

import com.codeWithBishwash.scan_and_dine.enums.reservation.ReservationScope;
import com.codeWithBishwash.scan_and_dine.enums.reservation.ReservationStatus;
import com.codeWithBishwash.scan_and_dine.enums.tableservice.TableZone;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReservationResponseDto {
    private UUID id;
    private UUID restaurantId;
    private ReservationScope scope;
    private UUID tableId;
    private String tableNumber;
    private TableZone zone;
    private UUID floorId;
    private String customerName;
    private String customerPhone;
    private Integer partySize;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private ReservationStatus status;
    private String note;
}