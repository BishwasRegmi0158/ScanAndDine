package com.codeWithBishwash.scan_and_dine.dto.menu;

import lombok.Data;

import java.util.List;

@Data
public class MenuItemBulkCreateRequestDto {
    private List<MenuItemRequestDto> items;
}