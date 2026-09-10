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
        return TableAssignmentResponseDto.builder()
                .assignmentId(assignment.getId())
                .tableId(assignment.getTable().getId())
                .tableNumber(assignment.getTable().getTableNumber())
                .zone(assignment.getTable().getZone())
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