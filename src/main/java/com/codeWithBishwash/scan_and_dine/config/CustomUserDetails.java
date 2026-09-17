package com.codeWithBishwash.scan_and_dine.config;

import com.codeWithBishwash.scan_and_dine.entity.restaurant.RestaurantStaff;
import com.codeWithBishwash.scan_and_dine.enums.restaurant.StaffStatus;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.UUID;

@Getter
@RequiredArgsConstructor
public class CustomUserDetails implements UserDetails {

    private final RestaurantStaff staff;
    private final Collection<? extends GrantedAuthority> authorities;

    public UUID getStaffId() {
        return staff.getId();
    }

    public UUID getRestaurantId() {
        return staff.getRestaurant().getId();
    }

    @Override
    public String getPassword() {
        return staff.getPassword();
    }

    @Override
    public String getUsername() {
        return staff.getEmail();
    }

    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isAccountNonLocked() { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled() { return staff.getStatus() == StaffStatus.ACTIVE; }
}