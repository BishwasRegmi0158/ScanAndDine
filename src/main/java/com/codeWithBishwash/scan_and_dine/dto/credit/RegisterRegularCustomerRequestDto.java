package com.codeWithBishwash.scan_and_dine.dto.credit;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegisterRegularCustomerRequestDto {

    @NotBlank
    private String name;

    @NotBlank
    private String phone; // used as the lookup key by staff
}