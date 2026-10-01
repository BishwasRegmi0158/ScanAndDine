package com.codeWithBishwash.scan_and_dine.config;

import com.codeWithBishwash.scan_and_dine.entity.auth.SuperAdmin;
import com.codeWithBishwash.scan_and_dine.enums.auth.SuperAdminRole;
import com.codeWithBishwash.scan_and_dine.repository.auth.SuperAdminRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class SuperAdminSeeder implements ApplicationRunner {

    private final SuperAdminRepository superAdminRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.bootstrap-admin.email:}")
    private String email;

    @Value("${app.bootstrap-admin.password:}")
    private String password;

    @Value("${app.bootstrap-admin.full-name:Super Admin}")
    private String fullName;

    @Override
    public void run(ApplicationArguments args) {
        if (email.isBlank() || password.isBlank()) {
            log.debug("Bootstrap admin not configured, skipping seeding");
            return;
        }

        // Only bootstrap when the platform has no admins at all
        if (superAdminRepository.count() > 0) {
            log.debug("Super admins already exist, skipping bootstrap");
            return;
        }

        SuperAdmin admin = SuperAdmin.builder()
                .fullName(fullName)
                .email(email.trim().toLowerCase())
                .passwordHash(passwordEncoder.encode(password))
                .role(SuperAdminRole.SUPER_ADMIN)
                .build();

        superAdminRepository.save(admin);
        log.info("Bootstrap super admin created");
    }
}