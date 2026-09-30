package com.codeWithBishwash.scan_and_dine.mapper.bill;

import com.codeWithBishwash.scan_and_dine.dto.bill.BillItemResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.bill.BillResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.bill.GuestBillResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.bill.VoidedItemResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.bill.Bill;
import com.codeWithBishwash.scan_and_dine.entity.bill.BillItem;
import com.codeWithBishwash.scan_and_dine.entity.order.OrderItem;
import com.codeWithBishwash.scan_and_dine.enums.order.KitchenStatus;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
public class BillMapper {

    // NOTE: reads bill.getOrder().getItems() to build voidedItems, so this must be called

    public BillResponseDto toResponseDto(Bill bill) {
        return BillResponseDto.builder()
                .id(bill.getId())
                .billNumber(bill.getBillNumber())
                .orderId(bill.getOrder().getId())
                .orderRef(bill.getOrder().getOrderRef())
                .subtotal(bill.getSubtotal())
                .serviceChargeAmount(bill.getServiceChargeAmount())
                .vatAmount(bill.getVatAmount())
                .discountType(bill.getDiscountType())
                .discountValue(bill.getDiscountValue())
                .discountAmount(bill.getDiscountAmount())
                .discountReason(bill.getDiscountReason())
                .total(bill.getTotal())
                .paidAmount(bill.getPaidAmount())
                .remainingAmount(bill.getTotal() - bill.getPaidAmount())
                .paymentMethod(bill.getPaymentMethod())
                .status(bill.getStatus())
                .paymentStatus(bill.getPaymentStatus())
                .regularCustomerId(bill.getRegularCustomer() != null ? bill.getRegularCustomer().getId() : null)
                .regularCustomerName(bill.getRegularCustomer() != null ? bill.getRegularCustomer().getName() : null)
                .items(toItemDtos(bill.getItems()))
                .voidedItems(toVoidedItemDtos(bill.getOrder().getItems()))
                .generatedAt(bill.getGeneratedAt())
                .paidAt(bill.getPaidAt())
                .build();
    }

    // Used only right after a cash payment — changeDue has no lasting meaning, so it never
    public BillResponseDto toResponseDto(Bill bill, Long changeDue) {
        BillResponseDto dto = toResponseDto(bill);
        dto.setChangeDue(changeDue);
        return dto;
    }

    private List<BillItemResponseDto> toItemDtos(List<BillItem> items) {
        if (items == null) {
            return List.of();
        }
        return items.stream()
                .map(i -> BillItemResponseDto.builder()
                        .itemName(i.getItemName())
                        .variantName(i.getVariantName())
                        .qty(i.getQty())
                        .unitPrice(i.getUnitPrice())
                        .lineTotal(i.getLineTotal())
                        .build())
                .collect(Collectors.toList());
    }

    // Pulled straight from the order, filtered to cancelled — never from BillItem

    private List<VoidedItemResponseDto> toVoidedItemDtos(List<OrderItem> orderItems) {
        if (orderItems == null) {
            return List.of();
        }
        return orderItems.stream()
                .filter(item -> item.getKitchenStatus() == KitchenStatus.CANCELLED)
                .map(item -> VoidedItemResponseDto.builder()
                        .itemName(item.getName())
                        .variantName(item.getVariantName())
                        .qty(item.getQty())
                        .lineTotal(item.getPrice())
                        .build())
                .collect(Collectors.toList());
    }
    // Guest-safe view: no voidedItems, no discount reason, no staff ids.
    public GuestBillResponseDto toGuestResponseDto(Bill bill) {
        return GuestBillResponseDto.builder()
                .billNumber(bill.getBillNumber())
                .orderRef(bill.getOrder().getOrderRef())
                .items(toItemDtos(bill.getItems()))
                .subtotal(bill.getSubtotal())
                .serviceChargeAmount(bill.getServiceChargeAmount())
                .discountAmount(bill.getDiscountAmount())
                .vatAmount(bill.getVatAmount())
                .total(bill.getTotal())
                .paidAmount(bill.getPaidAmount())
                .paymentStatus(bill.getPaymentStatus())
                .generatedAt(bill.getGeneratedAt())
                .paidAt(bill.getPaidAt())
                .build();
    }
}