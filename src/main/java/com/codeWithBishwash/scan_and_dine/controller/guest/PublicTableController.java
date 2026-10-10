package com.codeWithBishwash.scan_and_dine.controller.guest;

import com.codeWithBishwash.scan_and_dine.dto.common.ApiResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.table.TableQrResolveResponseDto;
import com.codeWithBishwash.scan_and_dine.service.restaurant.RestaurantTableService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
@Tag(name = "05 Guest Experience")
@RestController
@RequestMapping("/api/public/tables")
@RequiredArgsConstructor
public class PublicTableController {

    private final RestaurantTableService restaurantTableService;

    @GetMapping("/qr/{qrToken}")
    public ResponseEntity<ApiResponseDto<TableQrResolveResponseDto>> resolveQrToken(
            @PathVariable String qrToken) {

        TableQrResolveResponseDto response = restaurantTableService.resolveByQrToken(qrToken);
        return ResponseEntity.ok(ApiResponseDto.success("Table resolved successfully", response));
    }
}