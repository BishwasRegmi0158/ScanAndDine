package com.codeWithBishwash.scan_and_dine.mapper;

import com.codeWithBishwash.scan_and_dine.dto.table.TableAssignmentResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.RestaurantStaff;
import com.codeWithBishwash.scan_and_dine.entity.RestaurantTable;
import com.codeWithBishwash.scan_and_dine.entity.TableAssignment;
import org.springframework.stereotype.Component;

@Component
public class TableAssignmentMapper {

    // Entity -> DTO (used in assign/list responses)
    public TableAssignmentResponseDto toResponseDto(TableAssignment assignment) {
        RestaurantTable table = assignment.getTable();

        return TableAssignmentResponseDto.builder()
                .assignmentId(assignment.getId())
                .tableId(table.getId())
                .tableNumber(table.getTableNumber())
                .floorId(table.getFloor().getId())
                .floorName(table.getFloor().getName())
                .zone(table.getZone())
                .staffId(assignment.getStaff().getId())
                .staffName(assignment.getStaff().getName())
                .assignedAt(assignment.getAssignedAt())
                .build();
    }


    // DTO -> Entity (used during table assignment, before saving)
    public TableAssignment toEntity(RestaurantTable table, RestaurantStaff staff) {
        return TableAssignment.builder()
                .restaurant(table.getRestaurant())
                .table(table)
                .staff(staff)
                .build();
    }
}