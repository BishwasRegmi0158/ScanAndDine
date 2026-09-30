package com.codeWithBishwash.scan_and_dine.service.bill;

import com.codeWithBishwash.scan_and_dine.dto.bill.GuestBillResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.bill.Bill;
import com.codeWithBishwash.scan_and_dine.exception.GuestAccessDeniedException;
import com.codeWithBishwash.scan_and_dine.exception.ResourceNotFoundException;
import com.codeWithBishwash.scan_and_dine.mapper.bill.BillMapper;
import com.codeWithBishwash.scan_and_dine.repository.bill.BillRepository;
import com.codeWithBishwash.scan_and_dine.service.order.GuestAccessService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

// Guests can only VIEW a bill here. Generating it and applying discounts stay staff-only.
@Service
@RequiredArgsConstructor
public class GuestBillService {

    private final GuestAccessService guestAccessService;
    private final BillRepository billRepository;
    private final BillMapper billMapper;

    @Transactional(readOnly = true)
    public GuestBillResponseDto getBill(UUID restaurantId, String guestToken) {
        return billMapper.toGuestResponseDto(resolveBill(restaurantId, guestToken));
    }

    @Transactional(readOnly = true)
    public UUID resolveBillId(UUID restaurantId, String guestToken) {
        return resolveBill(restaurantId, guestToken).getId();
    }

    private Bill resolveBill(UUID restaurantId, String guestToken) {
        UUID orderId = guestAccessService.resolveOrderId(guestToken);

        Bill bill = billRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Your bill hasn't been generated yet. Please ask a member of staff."));

        if (!bill.getRestaurant().getId().equals(restaurantId)) {
            throw new GuestAccessDeniedException("Invalid or expired access token");
        }
        return bill;
    }
}