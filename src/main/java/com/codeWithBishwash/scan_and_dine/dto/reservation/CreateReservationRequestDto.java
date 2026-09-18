package com.codeWithBishwash.scan_and_dine.dto.reservation;

import com.codeWithBishwash.scan_and_dine.enums.reservation.ReservationScope;
import com.codeWithBishwash.scan_and_dine.enums.tableservice.TableZone;
import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateReservationRequestDto {

    @NotNull(message = "scope is required")
    private ReservationScope scope;

    private UUID tableId;
    private TableZone zone;
    private UUID floorId;

    @NotBlank(message = "customerName is required")
    private String customerName;

    @NotBlank(message = "customerPhone is required")
    private String customerPhone;

    @NotNull
    @Min(value = 1)
    private Integer partySize;

    @NotNull(message = "startTime is required")
    @Future(message = "startTime must be in the future")
    private LocalDateTime startTime;

    @NotNull(message = "endTime is required")
    private LocalDateTime endTime;

    private String note;
}