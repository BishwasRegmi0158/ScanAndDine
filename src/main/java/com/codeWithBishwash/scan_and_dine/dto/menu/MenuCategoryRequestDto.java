package com.codeWithBishwash.scan_and_dine.dto.menu;

import com.codeWithBishwash.scan_and_dine.enums.restaurant.PrepStation;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class MenuCategoryRequestDto {
    private String name;
    @NotNull(message = "prepStation is required")
    private PrepStation prepStation;
    private UUID parentCategoryId;
    private Integer sortOrder;
    private Boolean active;
}