package com.codeWithBishwash.scan_and_dine.dto.table;

import com.codeWithBishwash.scan_and_dine.enums.tableservice.TableZone;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.util.UUID;

@Getter
@Builder
@AllArgsConstructor
public class AssignZoneRequestDto {
    @NotNull
    private TableZone zone;

    private UUID floorId;

    @NotNull
    private UUID staffId;
}