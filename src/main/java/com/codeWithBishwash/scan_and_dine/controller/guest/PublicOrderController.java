package com.codeWithBishwash.scan_and_dine.controller.guest;

import com.codeWithBishwash.scan_and_dine.dto.common.ApiResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.order.CreateGuestOrderRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.order.OrderResponseDto;
import com.codeWithBishwash.scan_and_dine.service.order.OrderService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;
@Tag(name = "05 Guest Experience")
@RestController
@RequestMapping("/api/public/restaurants/{restaurantId}")
@RequiredArgsConstructor
public class PublicOrderController {

    private final OrderService orderService;

    @PostMapping("/orders")
    public ResponseEntity<ApiResponseDto<OrderResponseDto>> createGuestOrder(
            @PathVariable UUID restaurantId,
            @Valid @RequestBody CreateGuestOrderRequestDto dto) {

        OrderResponseDto response = orderService.createGuestOrder(restaurantId, dto);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponseDto.success("Order placed successfully", response));
    }
}