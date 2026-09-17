package com.codeWithBishwash.scan_and_dine.service.auth;

import com.codeWithBishwash.scan_and_dine.config.CustomUserDetails;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.RestaurantStaff;
import com.codeWithBishwash.scan_and_dine.repository.restaurant.RestaurantStaffRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final RestaurantStaffRepository staffRepository;

    @Override
    public UserDetails loadUserByUsername(String email) {
        RestaurantStaff staff = staffRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("No staff found with email: " + email));

        List<GrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority("ROLE_" + staff.getRole().name()));

        return new CustomUserDetails(staff, authorities);
    }
}