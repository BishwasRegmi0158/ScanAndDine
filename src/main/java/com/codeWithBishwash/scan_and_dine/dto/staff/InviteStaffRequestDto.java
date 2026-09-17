package com.codeWithBishwash.scan_and_dine.dto.staff;

import com.codeWithBishwash.scan_and_dine.enums.restaurant.StaffRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class InviteStaffRequestDto {

    @NotNull
    @Email
    private String email;

    @NotNull
    private StaffRole role;
}