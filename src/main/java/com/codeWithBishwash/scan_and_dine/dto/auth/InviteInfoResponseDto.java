package com.codeWithBishwash.scan_and_dine.dto.auth;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class InviteInfoResponseDto {
    private String email;
    private boolean valid;
}