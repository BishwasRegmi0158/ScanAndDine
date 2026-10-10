package com.codeWithBishwash.scan_and_dine.controller.guest;

import com.codeWithBishwash.scan_and_dine.dto.common.ApiResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.menu.MenuCategoryResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.menu.MenuItemResponseDto;
import com.codeWithBishwash.scan_and_dine.service.menu.MenuCategoryService;
import com.codeWithBishwash.scan_and_dine.service.menu.MenuItemService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
@Tag(name = "05 Guest Experience")
@RestController
@RequestMapping("/api/public/restaurants/{restaurantId}")
@RequiredArgsConstructor
public class PublicMenuController {

    private final MenuCategoryService menuCategoryService;
    private final MenuItemService menuItemService;

    @GetMapping("/menu-categories")
    public ResponseEntity<ApiResponseDto<List<MenuCategoryResponseDto>>> listCategories(
            @PathVariable UUID restaurantId) {

        // Guests never see inactive categories — includeInactive is always false here.
        List<MenuCategoryResponseDto> response = menuCategoryService.listCategories(restaurantId, false);

        return ResponseEntity.ok(ApiResponseDto.success("Categories fetched successfully", response));
    }

    @GetMapping("/menu-items")
    public ResponseEntity<ApiResponseDto<List<MenuItemResponseDto>>> listItems(
            @PathVariable UUID restaurantId,
            @RequestParam(required = false) UUID categoryId) {

        // Guests only ever see active AND available items.
        List<MenuItemResponseDto> response = menuItemService.listItemsForGuest(restaurantId, categoryId);

        return ResponseEntity.ok(ApiResponseDto.success("Items fetched successfully", response));
    }
}