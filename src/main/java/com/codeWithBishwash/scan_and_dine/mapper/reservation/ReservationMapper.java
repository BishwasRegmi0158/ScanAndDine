package com.codeWithBishwash.scan_and_dine.mapper.reservation;

import com.codeWithBishwash.scan_and_dine.dto.reservation.CreateReservationRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.reservation.ReservationResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.reservation.Reservation;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.Restaurant;
import com.codeWithBishwash.scan_and_dine.entity.tableservice.Floor;
import com.codeWithBishwash.scan_and_dine.entity.tableservice.RestaurantTable;
import com.codeWithBishwash.scan_and_dine.enums.reservation.ReservationStatus;
import org.springframework.stereotype.Component;

@Component
public class ReservationMapper {

    public Reservation toEntity(CreateReservationRequestDto dto,
                                Restaurant restaurant,
                                RestaurantTable table,
                                Floor floor) {
        if (dto == null) return null;

        return Reservation.builder()
                .restaurant(restaurant)
                .scope(dto.getScope())
                .table(table)
                .zone(dto.getZone())
                .floor(floor)
                .customerName(dto.getCustomerName())
                .customerPhone(dto.getCustomerPhone())
                .partySize(dto.getPartySize())
                .startTime(dto.getStartTime())
                .endTime(dto.getEndTime())
                .status(ReservationStatus.PENDING) // Explicitly staff approval required
                .note(dto.getNote())
                .build();
    }

    public ReservationResponseDto toResponseDto(Reservation entity) {
        if (entity == null) return null;

        return ReservationResponseDto.builder()
                .id(entity.getId())
                .restaurantId(entity.getRestaurant() != null ? entity.getRestaurant().getId() : null)
                .scope(entity.getScope())
                .tableId(entity.getTable() != null ? entity.getTable().getId() : null)
                .tableNumber(entity.getTable() != null ? entity.getTable().getTableNumber() : null)
                .zone(entity.getZone())
                .floorId(entity.getFloor() != null ? entity.getFloor().getId() : null)
                .customerName(entity.getCustomerName())
                .customerPhone(entity.getCustomerPhone())
                .partySize(entity.getPartySize())
                .startTime(entity.getStartTime())
                .endTime(entity.getEndTime())
                .status(entity.getStatus())
                .note(entity.getNote())
                .build();
    }
}