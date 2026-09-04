package com.codeWithBishwash.scan_and_dine.dto.password;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ResetTokenInfoResponseDto {
    private String email;
    private boolean valid;
}