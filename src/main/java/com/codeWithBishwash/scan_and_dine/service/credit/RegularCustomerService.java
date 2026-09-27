package com.codeWithBishwash.scan_and_dine.service.credit;

import com.codeWithBishwash.scan_and_dine.dto.credit.RegisterRegularCustomerRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.credit.RegularCustomerResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.credit.SettleCreditRequestDto;
import com.codeWithBishwash.scan_and_dine.entity.bill.Bill;
import com.codeWithBishwash.scan_and_dine.entity.credit.CustomerCreditTransaction;
import com.codeWithBishwash.scan_and_dine.entity.credit.RegularCustomer;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.Restaurant;
import com.codeWithBishwash.scan_and_dine.enums.payment.CreditTransactionType;
import com.codeWithBishwash.scan_and_dine.exception.InvalidOrderRequestException;
import com.codeWithBishwash.scan_and_dine.exception.ResourceNotFoundException;
import com.codeWithBishwash.scan_and_dine.mapper.credit.RegularCustomerMapper;
import com.codeWithBishwash.scan_and_dine.repository.credit.CustomerCreditTransactionRepository;
import com.codeWithBishwash.scan_and_dine.repository.credit.RegularCustomerRepository;
import com.codeWithBishwash.scan_and_dine.repository.restaurant.RestaurantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RegularCustomerService {

    private final RegularCustomerRepository regularCustomerRepository;
    private final CustomerCreditTransactionRepository customerCreditTransactionRepository;
    private final RestaurantRepository restaurantRepository;
    private final RegularCustomerMapper regularCustomerMapper;

    @Transactional
    public RegularCustomerResponseDto register(RegisterRegularCustomerRequestDto dto, UUID restaurantId) {
        Restaurant restaurant = restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant not found"));

        regularCustomerRepository.findByRestaurantIdAndPhone(restaurantId, dto.getPhone())
                .ifPresent(existing -> {
                    throw new InvalidOrderRequestException("A customer with this phone number is already registered");
                });

        RegularCustomer customer = RegularCustomer.builder()
                .restaurant(restaurant)
                .name(dto.getName())
                .phone(dto.getPhone())
                .build();

        return regularCustomerMapper.toResponseDto(regularCustomerRepository.save(customer));
    }

    public RegularCustomerResponseDto findByPhone(UUID restaurantId, String phone) {
        RegularCustomer customer = regularCustomerRepository.findByRestaurantIdAndPhone(restaurantId, phone)
                .orElseThrow(() -> new ResourceNotFoundException("No regular customer found with this phone number"));
        return regularCustomerMapper.toResponseDto(customer);
    }

    @Transactional
    public RegularCustomer chargeCredit(UUID customerId, UUID restaurantId, Long amount, Bill bill, UUID staffId) {
        RegularCustomer customer = regularCustomerRepository.findByIdForUpdate(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Regular customer not found"));

        if (!customer.getRestaurant().getId().equals(restaurantId)) {
            throw new InvalidOrderRequestException("Customer does not belong to this restaurant");
        }

        customer.setCreditBalance(customer.getCreditBalance() + amount);
        RegularCustomer saved = regularCustomerRepository.save(customer);

        CustomerCreditTransaction txn = CustomerCreditTransaction.builder()
                .customer(saved)
                .bill(bill)
                .type(CreditTransactionType.CHARGE)
                .amount(amount)
                .balanceAfter(saved.getCreditBalance())
                .recordedByStaffId(staffId)
                .build();
        customerCreditTransactionRepository.save(txn);

        return saved;
    }

    @Transactional
    public RegularCustomerResponseDto settleCredit(UUID customerId, SettleCreditRequestDto dto, UUID staffId) {
        RegularCustomer customer = regularCustomerRepository.findByIdForUpdate(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Regular customer not found"));

        if (dto.getAmountPaid() > customer.getCreditBalance()) {
            throw new InvalidOrderRequestException("Amount paid exceeds the outstanding balance");
        }

        customer.setCreditBalance(customer.getCreditBalance() - dto.getAmountPaid());
        RegularCustomer saved = regularCustomerRepository.save(customer);

        CustomerCreditTransaction txn = CustomerCreditTransaction.builder()
                .customer(saved)
                .bill(null)
                .type(CreditTransactionType.PAYMENT)
                .amount(dto.getAmountPaid())
                .balanceAfter(saved.getCreditBalance())
                .recordedByStaffId(staffId)
                .build();
        customerCreditTransactionRepository.save(txn);

        return regularCustomerMapper.toResponseDto(saved);
    }
}