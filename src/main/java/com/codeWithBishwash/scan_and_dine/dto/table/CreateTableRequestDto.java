package com.codeWithBishwash.scan_and_dine.dto.table;

import com.codeWithBishwash.scan_and_dine.enums.tableservice.TableZone;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.util.UUID;

@Getter
@Builder
@AllArgsConstructor
public class CreateTableRequestDto {
    @NotBlank
    private String tableNumber;

    @NotNull
    private UUID floorId;

    @NotNull
    private TableZone zone;

    @NotNull
    @Min(1)
    private Integer capacity;

    private Boolean hasCandleLight;
    private Boolean hasTv;
}