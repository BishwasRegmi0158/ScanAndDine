package com.codeWithBishwash.scan_and_dine.dto.menu;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class MenuItemBulkCreateResponseDto {
    private List<MenuItemResponseDto> items;
}