package com.codeWithBishwash.scan_and_dine.dto.bill;

import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BillItemResponseDto {
    private String itemName;
    private String variantName;
    private Integer qty;
    private Long unitPrice;
    private Long lineTotal;
}