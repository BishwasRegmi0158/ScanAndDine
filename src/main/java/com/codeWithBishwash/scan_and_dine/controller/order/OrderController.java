package com.codeWithBishwash.scan_and_dine.controller.order;

import com.codeWithBishwash.scan_and_dine.config.CustomUserDetails;
import com.codeWithBishwash.scan_and_dine.dto.common.ApiResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.order.*;
import com.codeWithBishwash.scan_and_dine.enums.order.OrderSource;
import com.codeWithBishwash.scan_and_dine.enums.order.OrderStatus;
import com.codeWithBishwash.scan_and_dine.service.order.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    // ORD-01: staff creates an order for their own restaurant, identified via JWT.
    @PostMapping
    public ResponseEntity<ApiResponseDto<OrderResponseDto>> createOrder(
            @Valid @RequestBody CreateOrderRequestDto dto,
            @AuthenticationPrincipal CustomUserDetails currentUser) {

        OrderResponseDto response = orderService.createOrder(
                dto,
                currentUser.getRestaurantId(),
                OrderSource.POS,
                currentUser.getStaffId().toString()
        );
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponseDto.success("Order created successfully", response));
    }

    // ORD-02: explicitly adds items to an existing order; blocked once the order is COMPLETED or CANCELLED.
    @PostMapping("/{orderId}/items")
    public ResponseEntity<ApiResponseDto<OrderResponseDto>> addItemsToOrder(
            @PathVariable UUID orderId,
            @Valid @RequestBody List<OrderItemRequestDto> items,
            @AuthenticationPrincipal CustomUserDetails currentUser) {

        OrderResponseDto response = orderService.addItemsToOrder(
                orderId, currentUser.getRestaurantId(), items, currentUser.getStaffId().toString());
        return ResponseEntity.ok(ApiResponseDto.success("Items added successfully", response));
    }

    // ORD-04: lists orders for the authenticated staff's restaurant, optionally filtered by table/status.
    @GetMapping
    public ResponseEntity<ApiResponseDto<List<OrderResponseDto>>> getOrders(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @RequestParam(required = false) UUID tableId,
            @RequestParam(required = false) OrderStatus status) {

        List<OrderResponseDto> orders = orderService.getOrders(
                currentUser.getRestaurantId(), tableId, status);
        return ResponseEntity.ok(ApiResponseDto.success("Orders fetched successfully", orders));
    }

    // ORD-03: updates an order's status (confirm, progress, cancel) for the authenticated staff's restaurant.
    @PatchMapping("/{orderId}")
    public ResponseEntity<ApiResponseDto<OrderResponseDto>> updateOrderStatus(
            @PathVariable UUID orderId,
            @Valid @RequestBody OrderStatusUpdateRequestDto dto,
            @AuthenticationPrincipal CustomUserDetails currentUser) {

        OrderResponseDto response = orderService.updateOrderStatus(
                orderId,
                currentUser.getRestaurantId(),
                dto,
                currentUser.getStaffId().toString()
        );
        return ResponseEntity.ok(ApiResponseDto.success("Order status updated successfully", response));
    }
}