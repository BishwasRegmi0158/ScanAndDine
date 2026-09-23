package com.codeWithBishwash.scan_and_dine.service.reservation;

import com.codeWithBishwash.scan_and_dine.dto.reservation.CreateReservationRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.reservation.ReservationResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.reservation.TableAvailabilityDto;
import com.codeWithBishwash.scan_and_dine.dto.table.TableLiveStatusDto;
import com.codeWithBishwash.scan_and_dine.entity.reservation.Reservation;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.Restaurant;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.RestaurantSettings;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.RestaurantStaff;
import com.codeWithBishwash.scan_and_dine.entity.tableservice.Floor;
import com.codeWithBishwash.scan_and_dine.entity.tableservice.RestaurantTable;
import com.codeWithBishwash.scan_and_dine.enums.reservation.ReservationScope;
import com.codeWithBishwash.scan_and_dine.enums.reservation.ReservationSource;
import com.codeWithBishwash.scan_and_dine.enums.reservation.ReservationStatus;
import com.codeWithBishwash.scan_and_dine.enums.tableservice.TableStatus;
import com.codeWithBishwash.scan_and_dine.exception.InvalidOrderRequestException;
import com.codeWithBishwash.scan_and_dine.exception.InvalidReservationStateException;
import com.codeWithBishwash.scan_and_dine.exception.ResourceNotFoundException;
import com.codeWithBishwash.scan_and_dine.mapper.reservation.ReservationMapper;
import com.codeWithBishwash.scan_and_dine.repository.reservation.ReservationRepository;
import com.codeWithBishwash.scan_and_dine.repository.restaurant.RestaurantRepository;
import com.codeWithBishwash.scan_and_dine.repository.restaurant.RestaurantSettingsRepository;
import com.codeWithBishwash.scan_and_dine.repository.tableservice.FloorRepository;
import com.codeWithBishwash.scan_and_dine.repository.tableservice.RestaurantTableRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final RestaurantRepository restaurantRepository;
    private final RestaurantTableRepository restaurantTableRepository;
    private final FloorRepository floorRepository;
    private final RestaurantSettingsRepository settingsRepository;
    private final ReservationMapper reservationMapper;


    private static final int SEATING_BUFFER_MINUTES = 40;

    // Returns every active table with a flag showing whether it's already reserved in the given time window.
    @Transactional(readOnly = true)
    public List<TableAvailabilityDto> getTableAvailability(UUID restaurantId, LocalDateTime startTime, LocalDateTime endTime) {
        List<RestaurantTable> tables = restaurantTableRepository.findByRestaurantIdAndIsActiveTrue(restaurantId);
        List<Reservation> overlapping = reservationRepository.findOverlappingReservations(restaurantId, startTime, endTime);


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

    // Live front-desk view: for each active table, shows its real current status (AVAILABLE/OCCUPIED)

    @Transactional(readOnly = true)
    public List<TableLiveStatusDto> getLiveTableStatus(UUID restaurantId) {
        List<RestaurantTable> tables = restaurantTableRepository.findByRestaurantIdAndIsActiveTrue(restaurantId);

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime bufferEnd = now.plusMinutes(SEATING_BUFFER_MINUTES);

        return tables.stream().map(table -> {
            // NOTE: this only looks at TABLE-scope reservations for this specific table.
            // A FLOOR- or ZONE-scope reservation covering this table isn't reflected here yet —
            // same gap flagged earlier on getTableAvailability's isReserved calculation.
            Optional<Reservation> upcoming = reservationRepository
                    .findFirstByTable_IdAndStatusInAndStartTimeBetweenOrderByStartTimeAsc(
                            table.getId(),
                            List.of(ReservationStatus.PENDING, ReservationStatus.CONFIRMED),
                            now, bufferEnd);

            return TableLiveStatusDto.builder()
                    .tableId(table.getId())
                    .tableNumber(table.getTableNumber())
                    .capacity(table.getCapacity())
                    .currentStatus(table.getStatus())
                    .upcomingReservationSoon(upcoming.isPresent())
                    .upcomingReservationStartTime(upcoming.map(Reservation::getStartTime).orElse(null))
                    .build();
        }).toList();
    }

    // Validates operating hours and conflicts, then creates a reservation (auto-confirmed if staff-entered).
    @Transactional
    public ReservationResponseDto createReservation(UUID restaurantId, CreateReservationRequestDto dto,
                                                    ReservationSource source, RestaurantStaff actingStaff) {
        Restaurant restaurant = restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant not found"));

        if (!dto.getEndTime().isAfter(dto.getStartTime())) {
            throw new InvalidOrderRequestException("endTime must be after startTime");
        }

        RestaurantSettings settings = settingsRepository.findById(restaurantId).orElse(null);
        LocalTime openTime = settings != null ? settings.getOpenTime() : LocalTime.of(6, 0);
        LocalTime closeTime = settings != null ? settings.getCloseTime() : LocalTime.of(22, 0);

        LocalTime reqStart = dto.getStartTime().toLocalTime();
        LocalTime reqEnd = dto.getEndTime().toLocalTime();

        if (reqStart.isBefore(openTime) || reqEnd.isAfter(closeTime)) {
            throw new InvalidOrderRequestException(
                    String.format("Restaurant is closed. Operating hours are %s to %s", openTime, closeTime));
        }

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
        } else if (dto.getScope() == ReservationScope.ZONE) {
            if (dto.getZone() == null) throw new InvalidOrderRequestException("zone is required");
        } else {
            throw new InvalidOrderRequestException("Unsupported reservation scope");
        }

        validateConflicts(restaurantId, dto, table, floor);

        Reservation reservation = reservationMapper.toEntity(dto, restaurant, table, floor, source);


        if (source == ReservationSource.STAFF && actingStaff != null) {
            reservation.setStatus(ReservationStatus.CONFIRMED);
            reservation.setApprovedByStaff(actingStaff);
            reservation.setApprovedAt(LocalDateTime.now());
        }

        Reservation saved = reservationRepository.save(reservation);

        if (source == ReservationSource.STAFF) {
            log.info("Reservation {} created and auto-confirmed by staff {} for restaurant {}",
                    saved.getId(), actingStaff != null ? actingStaff.getId() : "unknown", restaurantId);
        } else {
            log.info("Reservation {} created via {} for restaurant {}, awaiting approval",
                    saved.getId(), source, restaurantId);
        }

        return reservationMapper.toResponseDto(saved);
    }

    // Checks the new reservation's table/floor/zone against every existing reservation that overlaps its time window.
    private void validateConflicts(UUID restaurantId, CreateReservationRequestDto dto,
                                   RestaurantTable targetTable, Floor targetFloor) {
        List<Reservation> existing = reservationRepository.findOverlappingReservations(
                restaurantId, dto.getStartTime(), dto.getEndTime());

        for (Reservation res : existing) {
            if (res.getScope() == ReservationScope.FLOOR && targetFloor != null
                    && res.getFloor() != null && res.getFloor().getId().equals(targetFloor.getId())) {
                log.warn("Reservation request rejected for restaurant {}: floor {} already reserved by reservation {} for the overlapping window",
                        restaurantId, targetFloor.getId(), res.getId());
                throw new InvalidOrderRequestException("The entire floor is reserved for this time slot.");
            }
            if (res.getScope() == ReservationScope.ZONE && dto.getZone() != null && res.getZone() == dto.getZone()) {
                log.warn("Reservation request rejected for restaurant {}: zone {} already reserved by reservation {} for the overlapping window",
                        restaurantId, dto.getZone(), res.getId());
                throw new InvalidOrderRequestException("The requested zone is reserved for this time slot.");
            }
            if (dto.getScope() == ReservationScope.TABLE && res.getTable() != null
                    && targetTable != null && res.getTable().getId().equals(targetTable.getId())) {
                log.warn("Reservation request rejected for restaurant {}: table {} already reserved by reservation {} for the overlapping window",
                        restaurantId, targetTable.getId(), res.getId());
                throw new InvalidOrderRequestException("Table " + targetTable.getTableNumber() + " is already reserved.");
            }


            if (dto.getScope() == ReservationScope.FLOOR && targetFloor != null
                    && res.getTable() != null && res.getTable().getFloor() != null
                    && res.getTable().getFloor().getId().equals(targetFloor.getId())) {
                log.warn("Reservation request rejected for restaurant {}: floor {} request conflicts with existing table reservation {} on that floor",
                        restaurantId, targetFloor.getId(), res.getId());
                throw new InvalidOrderRequestException(
                        "Table " + res.getTable().getTableNumber()
                                + " on this floor is already reserved for this time slot.");
            }
        }
    }

    // Moves a PENDING reservation to CONFIRMED and records which staff member approved it.
    @Transactional
    public ReservationResponseDto approveReservation(UUID reservationId, RestaurantStaff actingStaff) {
        Reservation reservation = getReservation(reservationId);
        requireStatus(reservation, ReservationStatus.PENDING, "approve");

        reservation.setStatus(ReservationStatus.CONFIRMED);
        reservation.setApprovedByStaff(actingStaff);
        reservation.setApprovedAt(LocalDateTime.now());

        log.info("Reservation {} approved by staff {}", reservationId, actingStaff.getId());

        return reservationMapper.toResponseDto(reservationRepository.save(reservation));
    }

    // Moves a PENDING reservation to CANCELLED (as a rejection) and records which staff member rejected it.
    @Transactional
    public ReservationResponseDto rejectReservation(UUID reservationId, RestaurantStaff actingStaff) {
        Reservation reservation = getReservation(reservationId);
        requireStatus(reservation, ReservationStatus.PENDING, "reject");

        reservation.setStatus(ReservationStatus.CANCELLED);
        reservation.setRejectedByStaff(actingStaff);
        reservation.setRejectedAt(LocalDateTime.now());
        freeTable(reservation);

        log.info("Reservation {} rejected by staff {}", reservationId, actingStaff.getId());

        return reservationMapper.toResponseDto(reservationRepository.save(reservation));
    }

    // Moves a CONFIRMED reservation to SEATED and marks its table OCCUPIED.
    @Transactional
    public ReservationResponseDto seatGuest(UUID reservationId, RestaurantStaff actingStaff) {
        Reservation reservation = getReservation(reservationId);
        requireStatus(reservation, ReservationStatus.CONFIRMED, "seat");

        reservation.setStatus(ReservationStatus.SEATED);
        reservation.setSeatedByStaff(actingStaff);
        reservation.setSeatedAt(LocalDateTime.now());

        if (reservation.getTable() != null) {
            reservation.getTable().setStatus(TableStatus.OCCUPIED);
            restaurantTableRepository.save(reservation.getTable());
        }

        log.info("Reservation {} seated by staff {} — table {} marked OCCUPIED",
                reservationId, actingStaff.getId(),
                reservation.getTable() != null ? reservation.getTable().getId() : "N/A");

        return reservationMapper.toResponseDto(reservationRepository.save(reservation));
    }

    // Moves a SEATED reservation to COMPLETED and frees its table.
    @Transactional
    public ReservationResponseDto completeReservation(UUID reservationId, RestaurantStaff actingStaff) {
        Reservation reservation = getReservation(reservationId);
        requireStatus(reservation, ReservationStatus.SEATED, "complete");

        reservation.setStatus(ReservationStatus.COMPLETED);
        reservation.setCompletedByStaff(actingStaff);
        reservation.setCompletedAt(LocalDateTime.now());
        freeTable(reservation);

        log.info("Reservation {} completed by staff {}", reservationId, actingStaff.getId());

        return reservationMapper.toResponseDto(reservationRepository.save(reservation));
    }

    // Cancels a reservation at any point before it's COMPLETED or already CANCELLED, and frees its table.
    @Transactional
    public ReservationResponseDto cancelReservation(UUID reservationId, RestaurantStaff actingStaff) {
        Reservation reservation = getReservation(reservationId);

        if (reservation.getStatus() == ReservationStatus.COMPLETED
                || reservation.getStatus() == ReservationStatus.CANCELLED) {
            throw new InvalidReservationStateException("Reservation is already " + reservation.getStatus());
        }

        reservation.setStatus(ReservationStatus.CANCELLED);
        reservation.setCancelledByStaff(actingStaff);
        reservation.setCancelledAt(LocalDateTime.now());
        freeTable(reservation);

        log.info("Reservation {} cancelled by staff {}", reservationId, actingStaff.getId());

        return reservationMapper.toResponseDto(reservationRepository.save(reservation));
    }

    // Manual override: frees a reservation's table immediately, regardless of its current status.
    @Transactional
    public ReservationResponseDto markTableAvailable(UUID reservationId, RestaurantStaff actingStaff) {
        Reservation reservation = getReservation(reservationId);


        if (reservation.getStatus() != ReservationStatus.COMPLETED
                && reservation.getStatus() != ReservationStatus.CANCELLED
                && reservation.getStatus() != ReservationStatus.NO_SHOW) {
            log.warn("Reservation {} force-cancelled via markTableAvailable override by staff {} (was {})",
                    reservationId, actingStaff.getId(), reservation.getStatus());
            reservation.setStatus(ReservationStatus.CANCELLED);
        } else {
            log.info("markTableAvailable called on reservation {} by staff {} — already {}, table freed without status change",
                    reservationId, actingStaff.getId(), reservation.getStatus());
        }
        reservation.setCancelledByStaff(actingStaff);
        reservation.setCancelledAt(LocalDateTime.now());
        freeTable(reservation);

        return reservationMapper.toResponseDto(reservationRepository.save(reservation));
    }

    // Sets a reservation's linked table back to AVAILABLE, if it has one.
    private void freeTable(Reservation reservation) {
        if (reservation.getTable() != null) {
            reservation.getTable().setStatus(TableStatus.AVAILABLE);
            restaurantTableRepository.save(reservation.getTable());
        }
    }

    // Throws if the reservation isn't currently in the status required for the requested action.
    private void requireStatus(Reservation reservation, ReservationStatus required, String action) {
        if (reservation.getStatus() != required) {
            throw new InvalidReservationStateException(
                    String.format("Cannot %s a reservation with status %s (expected %s)",
                            action, reservation.getStatus(), required));
        }
    }

    // Fetches a reservation by id or throws if it doesn't exist.
    private Reservation getReservation(UUID reservationId) {
        return reservationRepository.findById(reservationId)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found"));
    }
}