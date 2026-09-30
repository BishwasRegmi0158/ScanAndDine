package com.codeWithBishwash.scan_and_dine.service.auth;

import com.codeWithBishwash.scan_and_dine.config.CustomUserDetails;
import com.codeWithBishwash.scan_and_dine.config.ratelimit.RateLimitProperties;
import com.codeWithBishwash.scan_and_dine.config.ratelimit.RateLimiterService;
import com.codeWithBishwash.scan_and_dine.dto.auth.*;
import com.codeWithBishwash.scan_and_dine.dto.password.ForgotPasswordRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.password.ResetPasswordRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.password.ResetTokenInfoResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.restaurant.RegisterRestaurantRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.restaurant.RegisterRestaurantResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.Restaurant;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.RestaurantSettings;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.RestaurantStaff;
import com.codeWithBishwash.scan_and_dine.entity.tenant.Tenant;
import com.codeWithBishwash.scan_and_dine.entity.auth.VerificationToken;
import com.codeWithBishwash.scan_and_dine.enums.restaurant.StaffStatus;
import com.codeWithBishwash.scan_and_dine.enums.tenant.TenantStatus;
import com.codeWithBishwash.scan_and_dine.enums.auth.TokenType;
import com.codeWithBishwash.scan_and_dine.exception.DuplicateResourceException;
import com.codeWithBishwash.scan_and_dine.exception.InvalidCredentialsException;
import com.codeWithBishwash.scan_and_dine.mapper.restaurant.RestaurantMapper;
import com.codeWithBishwash.scan_and_dine.mapper.restaurant.RestaurantStaffMapper;
import com.codeWithBishwash.scan_and_dine.repository.restaurant.RestaurantRepository;
import com.codeWithBishwash.scan_and_dine.repository.restaurant.RestaurantSettingsRepository;
import com.codeWithBishwash.scan_and_dine.repository.restaurant.RestaurantStaffRepository;
import com.codeWithBishwash.scan_and_dine.repository.tenant.TenantRepository;
import com.codeWithBishwash.scan_and_dine.service.notification.EmailMessageFactoryService;
import com.codeWithBishwash.scan_and_dine.service.notification.EmailService;
import com.codeWithBishwash.scan_and_dine.utils.JwtService;
import com.codeWithBishwash.scan_and_dine.utils.TokenPolicy;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final RestaurantRepository restaurantRepository;
    private final RestaurantSettingsRepository restaurantSettingsRepository;
    private final RestaurantStaffRepository staffRepository;
    private final PasswordEncoder passwordEncoder;
    private final RestaurantMapper restaurantMapper;
    private final RestaurantStaffMapper staffMapper;
    private final VerificationTokenService tokenService;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final RestaurantStaffMapper restaurantStaffMapper;
    private final RateLimiterService rateLimiterService;
    private final EmailService emailService;
    private final EmailMessageFactoryService emailMessageFactoryService;
    private final RateLimitProperties rateLimitProperties;
    private final TokenPolicy tokenPolicy;
    private final RefreshTokenService refreshTokenService;
    private final TenantRepository tenantRepository;

    @Transactional
    public RegisterRestaurantResponseDto registerRestaurant(RegisterRestaurantRequestDto request) {
        if (staffRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Email already registered: " + request.getEmail());
        }

        try {
            Restaurant restaurant = restaurantRepository.save(restaurantMapper.toEntity(request));

            RestaurantSettings settings = RestaurantSettings.builder()
                    .restaurant(restaurant)
                    .latitude(request.getLatitude())
                    .longitude(request.getLongitude())
                    .build();
            restaurantSettingsRepository.save(settings);

            String encodedPassword = passwordEncoder.encode(request.getPassword());
            RestaurantStaff owner = staffRepository.save(
                    staffMapper.toOwnerEntity(request, restaurant, encodedPassword)
            );

            return staffMapper.toResponseDto(owner);

        } catch (DataIntegrityViolationException e) {
            throw new DuplicateResourceException("Email already registered: " + request.getEmail());
        }
    }

    @Transactional(readOnly = true)
    public LoginResponseDto login(LoginRequestDto dto) {
        RateLimitProperties.Endpoint config = rateLimitProperties.get("login");
        String emailKey = "rl:email:login:" + dto.getEmail().toLowerCase();
        rateLimiterService.enforce(emailKey, config.getMaxAttemptsPerAccount(),
                Duration.ofMinutes(config.getWindowMinutes()), "Too many login attempts.");

        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(dto.getEmail(), dto.getPassword()));
        } catch (BadCredentialsException e) {
            throw new InvalidCredentialsException("Invalid email or password");
        }
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();

        if (userDetails.getStaff().getStatus() != StaffStatus.ACTIVE) {
            throw new InvalidCredentialsException("Account is not active");
        }
        Tenant tenant = tenantRepository.findByRestaurantId(userDetails.getRestaurantId()).orElse(null);
        if (tenant != null &&
                (tenant.getStatus() == TenantStatus.SUSPENDED || tenant.getStatus() == TenantStatus.CANCELLED)) {
            throw new InvalidCredentialsException("This restaurant's account is currently inactive");
        }

        rateLimiterService.reset(emailKey);

        String accessToken = jwtService.generateToken(userDetails);
        String refreshToken = refreshTokenService.issueRefreshToken(userDetails.getStaff(), tokenPolicy.getRefreshTtl());

        return restaurantStaffMapper.toLoginResponseDto(userDetails.getStaff(), accessToken, refreshToken);
    }

    public void forgotPassword(ForgotPasswordRequestDto request) {
        RateLimitProperties.Endpoint config = rateLimitProperties.get("forgot-password");
        String emailKey = "rl:email:forgot-password:" + request.getEmail().toLowerCase();
        rateLimiterService.enforce(emailKey, config.getMaxAttemptsPerAccount(),
                Duration.ofMinutes(config.getWindowMinutes()), "Too many reset requests.");

        staffRepository.findByEmail(request.getEmail())
                .filter(staff -> staff.getStatus() == StaffStatus.ACTIVE)
                .ifPresent(staff -> {
                    String rawToken = tokenService.issueToken(staff, TokenType.PASSWORD_RESET, tokenPolicy.getPasswordResetTtl());
                    EmailMessageFactoryService.EmailMessage email = emailMessageFactoryService.passwordResetMessage(rawToken);
                    emailService.sendEmail(staff.getEmail(), email.subject(), email.body());
                });
    }

    @Transactional(readOnly = true)
    public ResetTokenInfoResponseDto validateResetToken(String rawToken) {
        VerificationToken token = tokenService.getValidToken(rawToken, TokenType.PASSWORD_RESET);
        return ResetTokenInfoResponseDto.builder()
                .email(token.getStaff().getEmail())
                .valid(true)
                .build();
    }

    @Transactional
    public void resetPassword(ResetPasswordRequestDto dto) {
        VerificationToken token = tokenService.getValidToken(dto.getToken(), TokenType.PASSWORD_RESET);

        RestaurantStaff staff = token.getStaff();

        if (staff.getStatus() != StaffStatus.ACTIVE) {
            throw new InvalidCredentialsException("Account is not active");
        }

        staff.setPassword(passwordEncoder.encode(dto.getNewPassword()));
        staffRepository.save(staff);

        tokenService.markUsed(token);
    }

    @Transactional(readOnly = true)
    public InviteInfoResponseDto validateInviteToken(String rawToken) {
        VerificationToken token = tokenService.getValidToken(rawToken, TokenType.INVITE);
        return InviteInfoResponseDto.builder()
                .email(token.getStaff().getEmail())
                .valid(true)
                .build();
    }

    @Transactional
    public void acceptInvite(AcceptInviteRequestDto dto) {
        VerificationToken token = tokenService.getValidToken(dto.getToken(), TokenType.INVITE);

        RestaurantStaff staff = token.getStaff();
        staff.setName(dto.getName());
        staff.setPassword(passwordEncoder.encode(dto.getNewPassword()));
        staff.setStatus(StaffStatus.ACTIVE);
        staffRepository.save(staff);

        tokenService.markUsed(token);
    }

    @Transactional
    public RefreshTokenResponseDto refreshAccessToken(RefreshTokenRequestDto dto) {
        RefreshTokenService.RotatedRefreshToken rotated =
                refreshTokenService.validateAndRotate(dto.getRefreshToken(), tokenPolicy.getRefreshTtl());

        List<GrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority("ROLE_" + rotated.staff().getRole().name()));

        CustomUserDetails userDetails = new CustomUserDetails(rotated.staff(), authorities);
        String newAccessToken = jwtService.generateToken(userDetails);

        return RefreshTokenResponseDto.builder()
                .accessToken(newAccessToken)
                .refreshToken(rotated.rawToken())
                .build();
    }

    //Logout
    public void logout(RefreshTokenRequestDto dto) {
        refreshTokenService.revokeToken(dto.getRefreshToken());
    }
}