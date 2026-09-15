package com.codeWithBishwash.scan_and_dine.controller.guest;

import com.codeWithBishwash.scan_and_dine.dto.common.ApiResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.table.TableQrResolveResponseDto;
import com.codeWithBishwash.scan_and_dine.service.restaurant.RestaurantTableService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/public/tables")
@RequiredArgsConstructor
public class PublicTableController {

    private final RestaurantTableService restaurantTableService;

    @GetMapping("/qr/{token}")
    public ResponseEntity<ApiResponseDto<TableQrResolveResponseDto>> resolveByQrToken(
            @PathVariable String token) {

        TableQrResolveResponseDto response = restaurantTableService.resolveByQrToken(token);

        return ResponseEntity.ok(ApiResponseDto.success("Table resolved successfully", response));
    }
}