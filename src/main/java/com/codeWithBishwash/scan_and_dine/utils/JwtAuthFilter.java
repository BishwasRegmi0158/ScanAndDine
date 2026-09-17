package com.codeWithBishwash.scan_and_dine.utils;

import com.codeWithBishwash.scan_and_dine.config.CustomUserDetails;
import com.codeWithBishwash.scan_and_dine.entity.auth.SuperAdmin;
import com.codeWithBishwash.scan_and_dine.repository.auth.SuperAdminRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;
    private final SuperAdminRepository superAdminRepository; // ← new

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(7);

        // ← new: figure out token type before doing anything else
        String type;
        try {
            type = jwtService.extractClaim(token, claims -> claims.get("type", String.class));
        } catch (JwtException | IllegalArgumentException e) {
            log.debug("Could not extract type from JWT: {}", e.getMessage());
            filterChain.doFilter(request, response);
            return;
        }

        if ("ADMIN".equals(type)) {
            authenticateAdmin(token, request);
            filterChain.doFilter(request, response);
            return;
        }

        // existing STAFF flow — unchanged below
        String email;

        try {
            email = jwtService.extractEmail(token);
        } catch (JwtException | IllegalArgumentException e) {
            log.debug("Could not extract email from JWT: {}", e.getMessage());
            filterChain.doFilter(request, response);
            return;
        }

        if (email != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            CustomUserDetails userDetails = (CustomUserDetails) userDetailsService.loadUserByUsername(email);

            if (jwtService.isTokenValid(token, userDetails) && userDetails.isEnabled()) {
                UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                        userDetails, null, userDetails.getAuthorities()
                );
                authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authToken);
            }
        }

        filterChain.doFilter(request, response);
    }

    // ← new helper
    private void authenticateAdmin(String token, HttpServletRequest request) {
        if (SecurityContextHolder.getContext().getAuthentication() != null) return;
        if (!jwtService.isAdminTokenValid(token)) return;

        UUID adminId;
        try {
            adminId = UUID.fromString(jwtService.extractClaim(token, claims -> claims.get("adminId", String.class)));
        } catch (JwtException | IllegalArgumentException e) {
            log.debug("Could not extract adminId from JWT: {}", e.getMessage());
            return;
        }

        SuperAdmin admin = superAdminRepository.findById(adminId).orElse(null);
        if (admin == null || !admin.getIsActive()) return;

        List<GrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("ROLE_" + admin.getRole().name()));
        UsernamePasswordAuthenticationToken authToken =
                new UsernamePasswordAuthenticationToken(admin, null, authorities);
        authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authToken);
    }
}