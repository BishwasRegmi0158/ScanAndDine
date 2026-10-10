package com.codeWithBishwash.scan_and_dine.controller.bill;

import com.codeWithBishwash.scan_and_dine.config.CustomUserDetails;
import com.codeWithBishwash.scan_and_dine.dto.bill.ApplyDiscountRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.bill.BillResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.bill.CashPaymentRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.bill.CreateBillRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.common.ApiResponseDto;
import com.codeWithBishwash.scan_and_dine.service.bill.BillService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;
@Tag(name = "07 Billing and Payments")
@RestController
@RequestMapping("/api/bills")
@RequiredArgsConstructor
public class BillController {

    private final BillService billService;

    // Locks the order, freezes totals, snapshots items — the "request the bill" step.
    @PreAuthorize("hasAnyRole('OWNER','MANAGER','WAITER','FINANCE')")
    @PostMapping
    public ResponseEntity<ApiResponseDto<BillResponseDto>> generateBill(
            @Valid @RequestBody CreateBillRequestDto dto,
            @AuthenticationPrincipal CustomUserDetails currentUser) {

        BillResponseDto bill = billService.generateBill(
                dto, currentUser.getRestaurantId(), currentUser.getStaffId());
        return ResponseEntity.ok(ApiResponseDto.success("Bill generated successfully", bill));
    }

    // Staff adjusting/adding a discount before payment — recalculates discount+VAT+total together.
    @PreAuthorize("hasAnyRole('OWNER','MANAGER','WAITER','FINANCE')")
    @PatchMapping("/{billId}/discount")
    public ResponseEntity<ApiResponseDto<BillResponseDto>> applyDiscount(
            @PathVariable UUID billId,
            @Valid @RequestBody ApplyDiscountRequestDto dto,
            @AuthenticationPrincipal CustomUserDetails currentUser) {

        BillResponseDto bill = billService.applyDiscount(billId, dto, currentUser.getStaffId());
        return ResponseEntity.ok(ApiResponseDto.success("Discount applied successfully", bill));
    }

    // The 800/1000 scenario — validates tendered amount, marks paid, returns changeDue.
    @PreAuthorize("hasAnyRole('OWNER','MANAGER','WAITER','FINANCE')")
    @PostMapping("/{billId}/pay/cash")
    public ResponseEntity<ApiResponseDto<BillResponseDto>> payCash(
            @PathVariable UUID billId,
            @Valid @RequestBody CashPaymentRequestDto dto,
            @AuthenticationPrincipal CustomUserDetails currentUser) {

        BillResponseDto bill = billService.payCash(billId, dto, currentUser.getStaffId());
        return ResponseEntity.ok(ApiResponseDto.success("Payment recorded successfully", bill));
    }
}