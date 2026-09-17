package com.codeWithBishwash.scan_and_dine.dto.menu;

import lombok.Data;

import java.util.UUID;

@Data
public class AddOnOptionRequestDto {
    private UUID id;
    private String name;
    private Long extraPrice;
    private Integer sortOrder;
}