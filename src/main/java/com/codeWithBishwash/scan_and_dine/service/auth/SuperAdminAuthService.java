package com.codeWithBishwash.scan_and_dine.service.auth;

import com.codeWithBishwash.scan_and_dine.dto.superAdmin.SuperAdminLoginRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.superAdmin.SuperAdminLoginResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.auth.SuperAdmin;
import com.codeWithBishwash.scan_and_dine.exception.InvalidCredentialsException;
import com.codeWithBishwash.scan_and_dine.repository.auth.SuperAdminRepository;
import com.codeWithBishwash.scan_and_dine.utils.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SuperAdminAuthService {

    private final SuperAdminRepository superAdminRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional(readOnly = true)
    public SuperAdminLoginResponseDto login(SuperAdminLoginRequestDto request) {
        SuperAdmin admin = superAdminRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new InvalidCredentialsException("Invalid email or password"));

        if (!admin.getIsActive()) {
            throw new InvalidCredentialsException("Account is not active");
        }

        if (!passwordEncoder.matches(request.getPassword(), admin.getPasswordHash())) {
            throw new InvalidCredentialsException("Invalid email or password");
        }

        String token = jwtService.generateAdminToken(admin);

        return SuperAdminLoginResponseDto.builder()
                .token(token)
                .fullName(admin.getFullName())
                .role(admin.getRole().name())
                .build();
    }
}