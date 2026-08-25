package com.codeWithBishwash.scan_and_dine.service;
import com.codeWithBishwash.scan_and_dine.dto.RegisterRestaurantRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.RegisterRestaurantResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.Restaurant;
import com.codeWithBishwash.scan_and_dine.entity.RestaurantStaff;
import com.codeWithBishwash.scan_and_dine.exception.DuplicateResourceException;
import com.codeWithBishwash.scan_and_dine.mapper.RestaurantMapper;
import com.codeWithBishwash.scan_and_dine.mapper.RestaurantStaffMapper;
import com.codeWithBishwash.scan_and_dine.repository.RestaurantRepository;
import com.codeWithBishwash.scan_and_dine.repository.RestaurantStaffRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
@RequiredArgsConstructor
public class AuthService {

    private final RestaurantRepository restaurantRepository;
    private final RestaurantStaffRepository staffRepository;
    private final PasswordEncoder passwordEncoder;
    private final RestaurantMapper restaurantMapper;
    private final RestaurantStaffMapper staffMapper;

    @Transactional
    public RegisterRestaurantResponseDto registerRestaurant(RegisterRestaurantRequestDto request) {
        if (staffRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Email already registered: " + request.getEmail());
        }

        Restaurant restaurant = restaurantRepository.save(restaurantMapper.toEntity(request));

        String encodedPassword = passwordEncoder.encode(request.getPassword());
        RestaurantStaff owner = staffRepository.save(
                staffMapper.toOwnerEntity(request, restaurant, encodedPassword)
        );

        return staffMapper.toResponseDto(owner);
    }
}