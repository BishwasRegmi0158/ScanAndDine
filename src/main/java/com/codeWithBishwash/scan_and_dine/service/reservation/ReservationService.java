package com.codeWithBishwash.scan_and_dine.service.reservation;

import com.codeWithBishwash.scan_and_dine.dto.reservation.CreateReservationRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.reservation.ReservationResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.reservation.TableAvailabilityDto;
import com.codeWithBishwash.scan_and_dine.entity.reservation.Reservation;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.Restaurant;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.RestaurantSettings;
import com.codeWithBishwash.scan_and_dine.entity.tableservice.Floor;
import com.codeWithBishwash.scan_and_dine.entity.tableservice.RestaurantTable;
import com.codeWithBishwash.scan_and_dine.enums.reservation.ReservationScope;
import com.codeWithBishwash.scan_and_dine.enums.reservation.ReservationStatus;
import com.codeWithBishwash.scan_and_dine.enums.tableservice.TableStatus;
import com.codeWithBishwash.scan_and_dine.exception.InvalidOrderRequestException;
import com.codeWithBishwash.scan_and_dine.exception.ResourceNotFoundException;
import com.codeWithBishwash.scan_and_dine.mapper.reservation.ReservationMapper;
import com.codeWithBishwash.scan_and_dine.repository.reservation.ReservationRepository;
import com.codeWithBishwash.scan_and_dine.repository.restaurant.RestaurantRepository;
import com.codeWithBishwash.scan_and_dine.repository.restaurant.RestaurantSettingsRepository;
import com.codeWithBishwash.scan_and_dine.repository.tableservice.FloorRepository;
import com.codeWithBishwash.scan_and_dine.repository.tableservice.RestaurantTableRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final RestaurantRepository restaurantRepository;
    private final RestaurantTableRepository restaurantTableRepository;
    private final FloorRepository floorRepository;
    private final RestaurantSettingsRepository settingsRepository;
    private final ReservationMapper reservationMapper;

    // --- 1. Check Table Availability for Slot ---
    @Transactional(readOnly = true)
    public List<TableAvailabilityDto> getTableAvailability(UUID restaurantId, LocalDateTime startTime, LocalDateTime endTime) {
        List<RestaurantTable> tables = restaurantTableRepository.findByRestaurantIdAndIsActiveTrue(restaurantId);        List<Reservation> overlapping = reservationRepository.findOverlappingReservations(restaurantId, startTime, endTime);

        Set<UUID> reservedTableIds = overlapping.stream()
                .filter(res -> res.getTable() != null)
                .map(res -> res.getTable().getId())
                .collect(Collectors.toSet());

        return tables.stream().map(t -> TableAvailabilityDto.builder()
                .tableId(t.getId())
                .tableNumber(t.getTableNumber())
                .capacity(t.getCapacity())
                .isReserved(reservedTableIds.contains(t.getId()))
                .build()).toList();
    }

    // --- 2. Create Reservation Request ---
    @Transactional
    public ReservationResponseDto createReservation(UUID restaurantId, CreateReservationRequestDto dto) {
        Restaurant restaurant = restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant not found"));

        if (!dto.getEndTime().isAfter(dto.getStartTime())) {
            throw new InvalidOrderRequestException("endTime must be after startTime");
        }

        // Validate Restaurant Operating Hours
        RestaurantSettings settings = settingsRepository.findById(restaurantId).orElse(null);
        LocalTime openTime = settings != null ? settings.getOpenTime() : LocalTime.of(6, 0);
        LocalTime closeTime = settings != null ? settings.getCloseTime() : LocalTime.of(22, 0);

        LocalTime reqStart = dto.getStartTime().toLocalTime();
        LocalTime reqEnd = dto.getEndTime().toLocalTime();

        if (reqStart.isBefore(openTime) || reqEnd.isAfter(closeTime)) {
            throw new InvalidOrderRequestException(
                    String.format("Restaurant is closed. Operating hours are %s to %s", openTime, closeTime));
        }

        // Target Resolution
        RestaurantTable table = null;
        Floor floor = null;

        if (dto.getScope() == ReservationScope.TABLE) {
            if (dto.getTableId() == null) throw new InvalidOrderRequestException("tableId is required");
            table = restaurantTableRepository.findByIdAndRestaurantId(dto.getTableId(), restaurantId)
                    .orElseThrow(() -> new ResourceNotFoundException("Table not found"));
            floor = table.getFloor();
        } else if (dto.getScope() == ReservationScope.FLOOR) {
            if (dto.getFloorId() == null) throw new InvalidOrderRequestException("floorId is required");
            floor = floorRepository.findByIdAndRestaurantId(dto.getFloorId(), restaurantId)
                    .orElseThrow(() -> new ResourceNotFoundException("Floor not found"));
        } else if (dto.getScope() == ReservationScope.ZONE && dto.getZone() == null) {
            throw new InvalidOrderRequestException("zone is required");
        }

        // Conflict Check
        validateConflicts(restaurantId, dto, table, floor);

        // Save as PENDING (Staff must manually approve)
        Reservation reservation = reservationMapper.toEntity(dto, restaurant, table, floor);
        return reservationMapper.toResponseDto(reservationRepository.save(reservation));
    }

    private void validateConflicts(UUID restaurantId, CreateReservationRequestDto dto,
                                   RestaurantTable targetTable, Floor targetFloor) {
        List<Reservation> existing = reservationRepository.findOverlappingReservations(
                restaurantId, dto.getStartTime(), dto.getEndTime());

        for (Reservation res : existing) {
            if (res.getScope() == ReservationScope.FLOOR && targetFloor != null
                    && res.getFloor() != null && res.getFloor().getId().equals(targetFloor.getId())) {
                throw new InvalidOrderRequestException("The entire floor is reserved for this time slot.");
            }
            if (res.getScope() == ReservationScope.ZONE && dto.getZone() != null && res.getZone() == dto.getZone()) {
                throw new InvalidOrderRequestException("The requested zone is reserved for this time slot.");
            }
            if (dto.getScope() == ReservationScope.TABLE && res.getTable() != null
                    && targetTable != null && res.getTable().getId().equals(targetTable.getId())) {
                throw new InvalidOrderRequestException("Table " + targetTable.getTableNumber() + " is already reserved.");
            }
        }
    }

    // --- 3. Manual Staff Actions ---
    @Transactional
    public ReservationResponseDto approveReservation(UUID reservationId) {
        Reservation reservation = getReservation(reservationId);
        reservation.setStatus(ReservationStatus.CONFIRMED);
        return reservationMapper.toResponseDto(reservationRepository.save(reservation));
    }

    @Transactional
    public ReservationResponseDto rejectReservation(UUID reservationId) {
        Reservation reservation = getReservation(reservationId);
        reservation.setStatus(ReservationStatus.CANCELLED);
        return reservationMapper.toResponseDto(reservationRepository.save(reservation));
    }

    @Transactional
    public ReservationResponseDto seatGuest(UUID reservationId) {
        Reservation reservation = getReservation(reservationId);
        reservation.setStatus(ReservationStatus.SEATED);

        if (reservation.getTable() != null) {
            reservation.getTable().setStatus(TableStatus.OCCUPIED);
            restaurantTableRepository.save(reservation.getTable());
        }

        return reservationMapper.toResponseDto(reservationRepository.save(reservation));
    }

    @Transactional
    public ReservationResponseDto extendStay(UUID reservationId, int extraMinutes) {
        Reservation reservation = getReservation(reservationId);
        LocalDateTime newEndTime = reservation.getEndTime().plusMinutes(extraMinutes);

        // Validate closing time constraint
        RestaurantSettings settings = settingsRepository.findById(reservation.getRestaurant().getId()).orElse(null);
        LocalTime closeTime = settings != null ? settings.getCloseTime() : LocalTime.of(22, 0);
        if (newEndTime.toLocalTime().isAfter(closeTime)) {
            throw new InvalidOrderRequestException("Cannot extend past closing time: " + closeTime);
        }

        reservation.setEndTime(newEndTime);
        return reservationMapper.toResponseDto(reservationRepository.save(reservation));
    }

    private Reservation getReservation(UUID reservationId) {
        return reservationRepository.findById(reservationId)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found"));
    }
}