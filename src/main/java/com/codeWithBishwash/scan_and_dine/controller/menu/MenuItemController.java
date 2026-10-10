package com.codeWithBishwash.scan_and_dine.controller.menu;

import com.codeWithBishwash.scan_and_dine.config.CustomUserDetails;
import com.codeWithBishwash.scan_and_dine.dto.common.ApiResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.menu.*;
import com.codeWithBishwash.scan_and_dine.service.menu.MenuItemService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
@Tag(name = "03 Menu")
@RestController
@RequiredArgsConstructor
public class MenuItemController {

    private final MenuItemService menuItemService;

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @PostMapping("/api/restaurants/{restaurantId}/menu-items")
    public ResponseEntity<ApiResponseDto<MenuItemResponseDto>> createItem(
            @PathVariable UUID restaurantId,
            @RequestBody MenuItemRequestDto dto,
            @AuthenticationPrincipal CustomUserDetails principal) {

        MenuItemResponseDto response = menuItemService.createItem(principal.getRestaurantId(), dto);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponseDto.success("Item created successfully", response));
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @PostMapping("/api/restaurants/{restaurantId}/menu-items/bulk")
    public ResponseEntity<ApiResponseDto<MenuItemBulkCreateResponseDto>> bulkCreateItems(
            @PathVariable UUID restaurantId,
            @RequestBody MenuItemBulkCreateRequestDto request,
            @AuthenticationPrincipal CustomUserDetails principal) {

        MenuItemBulkCreateResponseDto response = menuItemService.bulkCreate(principal.getRestaurantId(), request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponseDto.success("Items created successfully", response));
    }

    // Any authenticated staff — dashboard view, includes unavailable items (greyed out client-side)
    @GetMapping("/api/restaurants/{restaurantId}/menu-items")
    public ResponseEntity<ApiResponseDto<List<MenuItemResponseDto>>> listItems(
            @PathVariable UUID restaurantId,
            @RequestParam(required = false) UUID categoryId,
            @AuthenticationPrincipal CustomUserDetails principal) {

        List<MenuItemResponseDto> response =
                menuItemService.listItemsForStaff(principal.getRestaurantId(), categoryId);

        return ResponseEntity.ok(ApiResponseDto.success("Items fetched successfully", response));
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @PatchMapping("/api/menu-items/{itemId}")
    public ResponseEntity<ApiResponseDto<MenuItemResponseDto>> updateItem(
            @PathVariable UUID itemId,
            @RequestBody MenuItemRequestDto dto,
            @AuthenticationPrincipal CustomUserDetails principal) {

        MenuItemResponseDto response = menuItemService.updateItem(principal.getRestaurantId(), itemId, dto);

        return ResponseEntity.ok(ApiResponseDto.success("Item updated successfully", response));
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @DeleteMapping("/api/menu-items/{itemId}")
    public ResponseEntity<ApiResponseDto<Void>> deleteItem(
            @PathVariable UUID itemId,
            @AuthenticationPrincipal CustomUserDetails principal) {

        menuItemService.deleteItem(principal.getRestaurantId(), itemId);

        return ResponseEntity.ok(ApiResponseDto.success("Item deactivated successfully", null));
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER','STORE_KEEPER')")
    @PatchMapping("/api/menu-items/{itemId}/availability")
    public ResponseEntity<ApiResponseDto<MenuItemResponseDto>> updateAvailability(
            @PathVariable UUID itemId,
            @RequestBody MenuItemAvailabilityRequestDto dto,
            @AuthenticationPrincipal CustomUserDetails principal) {

        MenuItemResponseDto response =
                menuItemService.updateAvailability(principal.getRestaurantId(), itemId, dto);

        return ResponseEntity.ok(ApiResponseDto.success("Availability updated successfully", response));
    }


    @PreAuthorize("hasAnyRole('KITCHEN','STORE_KEEPER','OWNER','MANAGER')")
    @PostMapping("/api/menu-items/{itemId}/report-out-of-stock")
    public ResponseEntity<ApiResponseDto<MenuItemResponseDto>> reportOutOfStock(
            @PathVariable UUID itemId,
            @AuthenticationPrincipal CustomUserDetails principal) {

        MenuItemResponseDto response = menuItemService.reportOutOfStock(
                principal.getRestaurantId(), itemId, principal.getStaffId());

        return ResponseEntity.ok(ApiResponseDto.success("Item flagged as out of stock", response));
    }

    @PreAuthorize("hasAnyRole('STORE_KEEPER','OWNER','MANAGER')")
    @GetMapping("/api/restaurants/{restaurantId}/menu-items/low-stock-alerts")
    public ResponseEntity<ApiResponseDto<List<LowStockAlertResponseDto>>> listLowStockAlerts(
            @AuthenticationPrincipal CustomUserDetails principal) {

        List<LowStockAlertResponseDto> response = menuItemService.listLowStockAlerts(principal.getRestaurantId());

        return ResponseEntity.ok(ApiResponseDto.success("Low stock alerts fetched successfully", response));
    }
}