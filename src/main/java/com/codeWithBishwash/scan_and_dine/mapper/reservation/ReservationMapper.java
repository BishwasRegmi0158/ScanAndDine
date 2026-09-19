package com.codeWithBishwash.scan_and_dine.mapper.reservation;

import com.codeWithBishwash.scan_and_dine.dto.reservation.CreateReservationRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.reservation.ReservationResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.reservation.Reservation;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.Restaurant;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.RestaurantStaff;
import com.codeWithBishwash.scan_and_dine.entity.tableservice.Floor;
import com.codeWithBishwash.scan_and_dine.entity.tableservice.RestaurantTable;
import com.codeWithBishwash.scan_and_dine.enums.reservation.ReservationSource;
import com.codeWithBishwash.scan_and_dine.enums.reservation.ReservationStatus;
import org.springframework.stereotype.Component;

@Component
public class ReservationMapper {

    public Reservation toEntity(CreateReservationRequestDto dto,
                                Restaurant restaurant,
                                RestaurantTable table,
                                Floor floor,
                                ReservationSource source) {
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
                .source(source)
                .status(source == ReservationSource.STAFF
                        ? ReservationStatus.CONFIRMED
                        : ReservationStatus.PENDING)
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
                .source(entity.getSource())
                .note(entity.getNote())

                .approvedByStaffId(staffId(entity.getApprovedByStaff()))
                .approvedByStaffName(staffName(entity.getApprovedByStaff()))
                .approvedAt(entity.getApprovedAt())

                .rejectedByStaffId(staffId(entity.getRejectedByStaff()))
                .rejectedByStaffName(staffName(entity.getRejectedByStaff()))
                .rejectedAt(entity.getRejectedAt())

                .seatedByStaffId(staffId(entity.getSeatedByStaff()))
                .seatedByStaffName(staffName(entity.getSeatedByStaff()))
                .seatedAt(entity.getSeatedAt())

                .completedByStaffId(staffId(entity.getCompletedByStaff()))
                .completedByStaffName(staffName(entity.getCompletedByStaff()))
                .completedAt(entity.getCompletedAt())

                .cancelledByStaffId(staffId(entity.getCancelledByStaff()))
                .cancelledByStaffName(staffName(entity.getCancelledByStaff()))
                .cancelledAt(entity.getCancelledAt())

                .build();
    }

    private java.util.UUID staffId(RestaurantStaff staff) {
        return staff != null ? staff.getId() : null;
    }

    private String staffName(RestaurantStaff staff) {
        return staff != null ? staff.getName() : null;
    }
}