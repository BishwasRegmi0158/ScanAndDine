package com.codeWithBishwash.scan_and_dine.service.restaurant;

import com.codeWithBishwash.scan_and_dine.dto.staff.InviteStaffRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.staff.InviteStaffResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.staff.StaffListItemDto;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.Restaurant;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.RestaurantStaff;
import com.codeWithBishwash.scan_and_dine.enums.restaurant.StaffRole;
import com.codeWithBishwash.scan_and_dine.enums.restaurant.StaffStatus;
import com.codeWithBishwash.scan_and_dine.enums.auth.TokenType;
import com.codeWithBishwash.scan_and_dine.exception.DuplicateResourceException;
import com.codeWithBishwash.scan_and_dine.exception.InvalidStaffOperationException;
import com.codeWithBishwash.scan_and_dine.exception.ResourceNotFoundException;
import com.codeWithBishwash.scan_and_dine.exception.StaffOperationForbiddenException;
import com.codeWithBishwash.scan_and_dine.mapper.restaurant.RestaurantStaffMapper;
import com.codeWithBishwash.scan_and_dine.repository.restaurant.RestaurantRepository;
import com.codeWithBishwash.scan_and_dine.repository.restaurant.RestaurantStaffRepository;
import com.codeWithBishwash.scan_and_dine.service.notification.EmailMessageFactoryService;
import com.codeWithBishwash.scan_and_dine.service.notification.EmailService;
import com.codeWithBishwash.scan_and_dine.service.auth.TokenPolicy;
import com.codeWithBishwash.scan_and_dine.service.auth.VerificationTokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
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
    private final TokenPolicy tokenPolicy;

    @Transactional
    public InviteStaffResponseDto inviteStaff(InviteStaffRequestDto dto, StaffRole actingRole, UUID restaurantId) {

        if (rankOf(actingRole) < rankOf(dto.getRole())) {
            throw new StaffOperationForbiddenException("You cannot invite a staff member with a higher role than your own");
        }

        if (staffRepository.existsByEmail(dto.getEmail())) {
            throw new DuplicateResourceException("A staff account with this email already exists");
        }

        Restaurant restaurant = restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant not found"));

        try {
            RestaurantStaff staff = staffRepository.save(
                    restaurantStaffMapper.toInviteEntity(dto, restaurant));

            String rawToken = tokenService.issueToken(staff, TokenType.INVITE, tokenPolicy.getInviteTtl());

            EmailMessageFactoryService.EmailMessage email = emailMessageFactory.inviteMessage(rawToken);
            emailService.sendEmail(staff.getEmail(), email.subject(), email.body());

            return restaurantStaffMapper.toInviteStaffResponseDto(staff);

        } catch (DataIntegrityViolationException e) {
            throw new DuplicateResourceException("A staff account with this email already exists");
        }
    }

    @Transactional
    public InviteStaffResponseDto resendInvite(UUID targetStaffId, UUID restaurantId) {
        RestaurantStaff target = staffRepository.findById(targetStaffId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff not found"));

        if (!target.getRestaurant().getId().equals(restaurantId)) {
            throw new ResourceNotFoundException("Staff not found");
        }

        if (target.getStatus() != StaffStatus.PENDING) {
            throw new InvalidStaffOperationException("Invite can only be resent to staff with a pending invite");
        }

        String rawToken = tokenService.issueToken(target, TokenType.INVITE, tokenPolicy.getInviteTtl());

        EmailMessageFactoryService.EmailMessage email = emailMessageFactory.inviteMessage(rawToken);
        emailService.sendEmail(target.getEmail(), email.subject(), email.body());

        return restaurantStaffMapper.toInviteStaffResponseDto(target);
    }

    @Transactional(readOnly = true)
    public List<StaffListItemDto> listStaff(UUID restaurantId) {
        return staffRepository.findByRestaurantId(restaurantId).stream()
                .map(restaurantStaffMapper::toStaffListItemDto)
                .toList();
    }

    @Transactional
    public void deactivateStaff(UUID targetStaffId, UUID actingStaffId, StaffRole actingRole, UUID restaurantId) {
        RestaurantStaff target = staffRepository.findById(targetStaffId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff not found"));

        if (!target.getRestaurant().getId().equals(restaurantId)) {
            throw new ResourceNotFoundException("Staff not found");
        }

        if (target.getId().equals(actingStaffId)) {
            throw new StaffOperationForbiddenException("You cannot deactivate your own account");
        }

        if (rankOf(actingRole) < rankOf(target.getRole())) {
            throw new StaffOperationForbiddenException("You do not have permission to deactivate this staff member");
        }

        if (target.getStatus() != StaffStatus.ACTIVE) {
            throw new InvalidStaffOperationException("Only active staff can be deactivated");
        }

        target.setStatus(StaffStatus.DEACTIVATED);
        staffRepository.save(target);

        EmailMessageFactoryService.EmailMessage email = emailMessageFactory.staffDeactivatedMessage(target.getName());
        emailService.sendEmail(target.getEmail(), email.subject(), email.body());
    }

    @Transactional
    public void reactivateStaff(UUID targetStaffId, StaffRole actingRole, UUID restaurantId) {
        RestaurantStaff target = staffRepository.findById(targetStaffId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff not found"));

        if (!target.getRestaurant().getId().equals(restaurantId)) {
            throw new ResourceNotFoundException("Staff not found");
        }

        if (rankOf(actingRole) < rankOf(target.getRole())) {
            throw new StaffOperationForbiddenException("You do not have permission to reactivate this staff member");
        }

        if (target.getStatus() != StaffStatus.DEACTIVATED) {
            throw new InvalidStaffOperationException("Only deactivated staff can be reactivated");
        }

        target.setStatus(StaffStatus.ACTIVE);
        staffRepository.save(target);

        EmailMessageFactoryService.EmailMessage email = emailMessageFactory.staffReactivatedMessage(target.getName());
        emailService.sendEmail(target.getEmail(), email.subject(), email.body());
    }

    private int rankOf(StaffRole role) {
        return switch (role) {
            case OWNER -> 5;
            case MANAGER -> 4;
            case FINANCE -> 3;
            case STORE_KEEPER, KITCHEN, WAITER -> 2;
            case VIEWER -> 1;
        };
    }
}