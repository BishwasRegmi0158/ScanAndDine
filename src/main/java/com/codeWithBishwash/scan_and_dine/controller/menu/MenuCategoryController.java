package com.codeWithBishwash.scan_and_dine.controller.menu;

import com.codeWithBishwash.scan_and_dine.config.CustomUserDetails;
import com.codeWithBishwash.scan_and_dine.dto.common.ApiResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.menu.MenuCategoryRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.menu.MenuCategoryResponseDto;
import com.codeWithBishwash.scan_and_dine.service.menu.MenuCategoryService;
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
public class MenuCategoryController {

    private final MenuCategoryService menuCategoryService;

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @PostMapping("/api/restaurants/{restaurantId}/menu-categories")
    public ResponseEntity<ApiResponseDto<MenuCategoryResponseDto>> createCategory(
            @PathVariable UUID restaurantId,
            @RequestBody MenuCategoryRequestDto dto,
            @AuthenticationPrincipal CustomUserDetails principal) {

        UUID actualRestaurantId = principal.getRestaurantId();
        MenuCategoryResponseDto response = menuCategoryService.createCategory(actualRestaurantId, dto);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponseDto.success("Category created successfully", response));
    }

    // Any authenticated staff can list categories.
    @GetMapping("/api/restaurants/{restaurantId}/menu-categories")
    public ResponseEntity<ApiResponseDto<List<MenuCategoryResponseDto>>> listCategories(
            @PathVariable UUID restaurantId,
            @RequestParam(defaultValue = "false") boolean includeInactive,
            @AuthenticationPrincipal CustomUserDetails principal) {

        UUID actualRestaurantId = principal.getRestaurantId();
        List<MenuCategoryResponseDto> response =
                menuCategoryService.listCategories(actualRestaurantId, includeInactive);

        return ResponseEntity.ok(ApiResponseDto.success("Categories fetched successfully", response));
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @PatchMapping("/api/menu-categories/{categoryId}")
    public ResponseEntity<ApiResponseDto<MenuCategoryResponseDto>> updateCategory(
            @PathVariable UUID categoryId,
            @RequestBody MenuCategoryRequestDto dto,
            @AuthenticationPrincipal CustomUserDetails principal) {

        UUID restaurantId = principal.getRestaurantId();
        MenuCategoryResponseDto response = menuCategoryService.updateCategory(restaurantId, categoryId, dto);

        return ResponseEntity.ok(ApiResponseDto.success("Category updated successfully", response));
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @DeleteMapping("/api/menu-categories/{categoryId}")
    public ResponseEntity<ApiResponseDto<Void>> deleteCategory(
            @PathVariable UUID categoryId,
            @AuthenticationPrincipal CustomUserDetails principal) {

        UUID restaurantId = principal.getRestaurantId();
        menuCategoryService.deleteCategory(restaurantId, categoryId);

        return ResponseEntity.ok(ApiResponseDto.success("Category deactivated successfully", null));
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @PatchMapping("/api/restaurants/{restaurantId}/menu-categories/{categoryId}/items/deactivate-all")
    public ResponseEntity<ApiResponseDto<Integer>> deactivateAllItems(
            @PathVariable UUID restaurantId,
            @PathVariable UUID categoryId,
            @AuthenticationPrincipal CustomUserDetails principal) {

        UUID actualRestaurantId = principal.getRestaurantId();
        int count = menuCategoryService.deactivateAllItemsInCategory(actualRestaurantId, categoryId);

        return ResponseEntity.ok(ApiResponseDto.success(count + " items deactivated", count));
    }
}