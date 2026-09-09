package com.codeWithBishwash.scan_and_dine.dto.table;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.util.UUID;

@Getter
@Builder
@AllArgsConstructor
public class AssignTableRequestDto {
    @NotNull
    private UUID staffId;
}