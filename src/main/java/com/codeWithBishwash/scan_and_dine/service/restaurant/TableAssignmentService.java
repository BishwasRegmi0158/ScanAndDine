package com.codeWithBishwash.scan_and_dine.service.restaurant;

import com.codeWithBishwash.scan_and_dine.dto.table.AssignTableRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.table.AssignZoneRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.table.TableAssignmentResponseDto;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.RestaurantStaff;
import com.codeWithBishwash.scan_and_dine.entity.tableservice.RestaurantTable;
import com.codeWithBishwash.scan_and_dine.entity.tableservice.TableAssignment;
import com.codeWithBishwash.scan_and_dine.exception.InvalidStaffOperationException;
import com.codeWithBishwash.scan_and_dine.exception.ResourceNotFoundException;
import com.codeWithBishwash.scan_and_dine.mapper.tableservice.TableAssignmentMapper;
import com.codeWithBishwash.scan_and_dine.repository.restaurant.RestaurantStaffRepository;
import com.codeWithBishwash.scan_and_dine.repository.tableservice.RestaurantTableRepository;
import com.codeWithBishwash.scan_and_dine.repository.tableservice.TableAssignmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TableAssignmentService {

    private final TableAssignmentRepository tableAssignmentRepository;
    private final RestaurantTableRepository restaurantTableRepository;
    private final RestaurantStaffRepository restaurantStaffRepository;
    private final TableAssignmentMapper tableAssignmentMapper;

    @Transactional
    public TableAssignmentResponseDto assignTable(UUID restaurantId, UUID tableId, AssignTableRequestDto dto) {

        RestaurantTable table = restaurantTableRepository.findByIdAndRestaurantId(tableId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Table not found"));

        if (!table.getIsActive()) {
            throw new InvalidStaffOperationException("Cannot assign staff to table " + table.getTableNumber() + " because it is inactive");
        }

        RestaurantStaff staff = restaurantStaffRepository.findByIdAndRestaurantId(dto.getStaffId(), restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff not found"));

        closeActiveAssignments(table);

        TableAssignment saved = tableAssignmentRepository.save(tableAssignmentMapper.toEntity(table, staff));

        return tableAssignmentMapper.toResponseDto(saved);
    }

    @Transactional
    public List<TableAssignmentResponseDto> assignZone(UUID restaurantId, AssignZoneRequestDto dto) {

        RestaurantStaff staff = restaurantStaffRepository.findByIdAndRestaurantId(dto.getStaffId(), restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff not found"));

        List<RestaurantTable> tables = (dto.getFloorId() != null)
                ? restaurantTableRepository.findByRestaurantIdAndZoneAndFloorIdAndIsActiveTrueFetchFloor(restaurantId, dto.getZone(), dto.getFloorId())
                : restaurantTableRepository.findByRestaurantIdAndZoneAndIsActiveTrueFetchFloor(restaurantId, dto.getZone());

        if (tables.isEmpty()) {
            String scope = (dto.getFloorId() != null)
                    ? "zone " + dto.getZone() + " on the specified floor"
                    : "zone " + dto.getZone();
            throw new ResourceNotFoundException("No active tables found in " + scope);
        }

        List<TableAssignment> assignments = tables.stream().map(table -> {
            closeActiveAssignments(table);
            return tableAssignmentMapper.toEntity(table, staff);
        }).toList();

        List<TableAssignment> saved = tableAssignmentRepository.saveAll(assignments);

        return saved.stream().map(tableAssignmentMapper::toResponseDto).toList();
    }

    @Transactional(readOnly = true)
    public List<TableAssignmentResponseDto> getActiveAssignments(UUID restaurantId) {
        List<TableAssignment> assignments = tableAssignmentRepository
                .findByRestaurantIdAndUnassignedAtIsNull(restaurantId);

        return assignments.stream()
                .map(tableAssignmentMapper::toResponseDto)
                .toList();
    }

    @Transactional
    public void endShift(UUID restaurantId, UUID staffId) {

        RestaurantStaff staff = restaurantStaffRepository.findByIdAndRestaurantId(staffId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff not found"));

        List<TableAssignment> activeAssignments = tableAssignmentRepository.findByStaffIdAndUnassignedAtIsNull(staffId);

        LocalDateTime now = LocalDateTime.now();

        activeAssignments.forEach(assignment -> assignment.setUnassignedAt(now));

        tableAssignmentRepository.saveAll(activeAssignments);
    }

    // Helper method
    private void closeActiveAssignments(RestaurantTable table) {
        tableAssignmentRepository.findByTableAndUnassignedAtIsNull(table).ifPresent(existing -> {
            existing.setUnassignedAt(LocalDateTime.now());
            tableAssignmentRepository.save(existing);
        });
    }
}