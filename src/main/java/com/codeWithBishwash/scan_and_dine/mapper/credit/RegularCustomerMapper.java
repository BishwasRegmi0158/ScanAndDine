package com.codeWithBishwash.scan_and_dine.mapper.credit;

import com.codeWithBishwash.scan_and_dine.dto.credit.RegularCustomerResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.credit.RegularCustomer;
import org.springframework.stereotype.Component;

@Component
public class RegularCustomerMapper {

    public RegularCustomerResponseDto toResponseDto(RegularCustomer customer) {
        return RegularCustomerResponseDto.builder()
                .id(customer.getId())
                .name(customer.getName())
                .phone(customer.getPhone())
                .creditBalance(customer.getCreditBalance())
                .isActive(customer.getIsActive())
                .build();
    }
}