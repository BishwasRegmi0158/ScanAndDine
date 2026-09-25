package com.codeWithBishwash.scan_and_dine.dto.credit;

import lombok.*;

import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegularCustomerResponseDto {

    private UUID id;
    private String name;
    private String phone;
    private Long creditBalance; // what they currently owe — the number staff need at a glance
    private Boolean isActive;
}