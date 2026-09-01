package com.codeWithBishwash.scan_and_dine.service;

import com.codeWithBishwash.scan_and_dine.dto.staff.InviteStaffRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.staff.InviteStaffResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.Restaurant;
import com.codeWithBishwash.scan_and_dine.entity.RestaurantStaff;
import com.codeWithBishwash.scan_and_dine.enums.StaffStatus;
import com.codeWithBishwash.scan_and_dine.enums.TokenType;
import com.codeWithBishwash.scan_and_dine.exception.DuplicateResourceException;
import com.codeWithBishwash.scan_and_dine.exception.ResourceNotFoundException;
import com.codeWithBishwash.scan_and_dine.mapper.RestaurantStaffMapper;
import com.codeWithBishwash.scan_and_dine.repository.RestaurantRepository;
import com.codeWithBishwash.scan_and_dine.repository.RestaurantStaffRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StaffService {

    private final RestaurantStaffRepository staffRepository;
    private final VerificationTokenService tokenService;
    private final EmailService emailService;
    private final EmailMessageFactoryService emailMessageFactory;
    private final RestaurantStaffMapper restaurantStaffMapper;
    private final RestaurantRepository restaurantRepository;

    @Transactional
    public InviteStaffResponseDto inviteStaff(InviteStaffRequestDto dto, UUID restaurantId) {

        if (staffRepository.existsByEmail(dto.getEmail())) {
            throw new DuplicateResourceException("A staff account with this email already exists");
        }

        Restaurant restaurant = restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant not found"));

        try {
            RestaurantStaff staff = staffRepository.save(
                    restaurantStaffMapper.toInviteEntity(dto, restaurant));

            String rawToken = tokenService.issueToken(staff, TokenType.INVITE, TokenPolicy.INVITE_TTL);

            EmailMessageFactoryService.EmailMessage email = emailMessageFactory.inviteMessage(rawToken);
            emailService.sendEmail(staff.getEmail(), email.subject(), email.body());

            return restaurantStaffMapper.toInviteStaffResponseDto(staff);

        } catch (DataIntegrityViolationException e) {
            throw new DuplicateResourceException("A staff account with this email already exists");
        }
    }
}