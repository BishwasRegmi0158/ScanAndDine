package com.codeWithBishwash.scan_and_dine.service.restaurant;

import com.codeWithBishwash.scan_and_dine.dto.table.*;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.Restaurant;
import com.codeWithBishwash.scan_and_dine.entity.tableservice.Floor;
import com.codeWithBishwash.scan_and_dine.entity.tableservice.RestaurantTable;
import com.codeWithBishwash.scan_and_dine.enums.tableservice.TableZone;
import com.codeWithBishwash.scan_and_dine.exception.DuplicateResourceException;
import com.codeWithBishwash.scan_and_dine.exception.InvalidStaffOperationException;
import com.codeWithBishwash.scan_and_dine.exception.ResourceNotFoundException;
import com.codeWithBishwash.scan_and_dine.mapper.tableservice.RestaurantTableMapper;
import com.codeWithBishwash.scan_and_dine.repository.order.OrderRepository;
import com.codeWithBishwash.scan_and_dine.repository.restaurant.RestaurantRepository;
import com.codeWithBishwash.scan_and_dine.repository.tableservice.FloorRepository;
import com.codeWithBishwash.scan_and_dine.repository.tableservice.RestaurantTableRepository;
import com.codeWithBishwash.scan_and_dine.repository.tableservice.TableAssignmentRepository;
import com.codeWithBishwash.scan_and_dine.utils.TableQrGenerator;
import com.codeWithBishwash.scan_and_dine.websocket.TableBroadcastService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RestaurantTableService {

    private final RestaurantTableRepository restaurantTableRepository;
    private final RestaurantRepository restaurantRepository;
    private final RestaurantTableMapper restaurantTableMapper;
    private final TableQrGenerator tableQrGenerator;
    private final TableAssignmentRepository tableAssignmentRepository;
    private final FloorRepository floorRepository;
    private final OrderRepository orderRepository;
    private final TableBroadcastService tableBroadcastService;

    @Transactional
    public TableResponseDto createTable(UUID restaurantId, CreateTableRequestDto dto) {
        if (restaurantTableRepository.existsByRestaurantIdAndTableNumber(restaurantId, dto.getTableNumber())) {
            throw new DuplicateResourceException(
                    "Table number " + dto.getTableNumber() + " already exists for this restaurant"
            );
        }

        Floor floor = floorRepository.findByIdAndRestaurantId(dto.getFloorId(), restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Floor not found"));

        Restaurant restaurant = restaurantRepository.getReferenceById(restaurantId);

        String qrToken = tableQrGenerator.generateToken();
        String qrCodeUrl = tableQrGenerator.buildQrCodeUrl(qrToken);

        RestaurantTable table = restaurantTableMapper.toEntity(dto, restaurant, floor, qrToken, qrCodeUrl);

        try {
            RestaurantTable saved = restaurantTableRepository.save(table);
            return restaurantTableMapper.toResponseDto(saved);
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateResourceException(
                    "Table number " + dto.getTableNumber() + " already exists for this restaurant"
            );
        }
    }

    @Transactional
    public TableResponseDto updateTable(UUID restaurantId, UUID tableId, UpdateTableRequestDto dto) {
        RestaurantTable table = restaurantTableRepository.findByIdAndRestaurantIdAndIsActiveTrue(tableId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Table not found"));

        // Validate table number uniqueness if changing table number
        if (dto.getTableNumber() != null && !Objects.equals(dto.getTableNumber(), table.getTableNumber())) {
            if (restaurantTableRepository.existsByRestaurantIdAndTableNumber(restaurantId, dto.getTableNumber())) {
                throw new DuplicateResourceException(
                        "Table number " + dto.getTableNumber() + " already exists for this restaurant"
                );
            }
        }

        Floor newFloor = null;
        if (dto.getFloorId() != null) {
            newFloor = floorRepository.findByIdAndRestaurantId(dto.getFloorId(), restaurantId)
                    .orElseThrow(() -> new ResourceNotFoundException("Floor not found"));
        }

        restaurantTableMapper.updateEntity(table, dto, newFloor);

        try {
            RestaurantTable saved = restaurantTableRepository.save(table);
            return restaurantTableMapper.toResponseDto(saved);
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateResourceException(
                    "Table number " + dto.getTableNumber() + " already exists for this restaurant"
            );
        }
    }

    @Transactional(readOnly = true)
    public TableResponseDto getTable(UUID restaurantId, UUID tableId) {
        RestaurantTable table = restaurantTableRepository.findByIdAndRestaurantIdAndIsActiveTrue(tableId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Table not found"));
        return restaurantTableMapper.toResponseDto(table);
    }

    @Transactional
    public TableResponseDto updateTableStatus(UUID restaurantId, UUID tableId, UpdateTableStatusRequestDto dto) {
        RestaurantTable table = restaurantTableRepository.findByIdAndRestaurantIdAndIsActiveTrue(tableId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Table not found"));

        table.setStatus(dto.getStatus());
        RestaurantTable saved = restaurantTableRepository.save(table);

        tableBroadcastService.broadcastTableStatus(saved);

        return restaurantTableMapper.toResponseDto(saved);
    }

    @Transactional
    public void deleteTable(UUID restaurantId, UUID tableId) {
        RestaurantTable table = restaurantTableRepository.findByIdAndRestaurantIdAndIsActiveTrue(tableId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Table not found"));

        boolean hasActiveAssignment = tableAssignmentRepository
                .findByTableAndUnassignedAtIsNull(table)
                .isPresent();

        if (hasActiveAssignment) {
            throw new InvalidStaffOperationException(
                    "Cannot delete table " + table.getTableNumber() + " while a staff member is actively assigned to it"
            );
        }

        boolean hasActiveOrder = orderRepository.findMergeableOrderForTable(table.getId()).isPresent();
        if (hasActiveOrder) {
            throw new InvalidStaffOperationException(
                    "Cannot delete table " + table.getTableNumber() + " while an active order is in progress"
            );
        }

        table.setIsActive(false);
        restaurantTableRepository.save(table);
    }

    @Transactional(readOnly = true)
    public List<TableResponseDto> getTables(UUID restaurantId, TableZone zone) {
        List<RestaurantTable> tables = (zone != null)
                ? restaurantTableRepository.findByRestaurantIdAndZoneAndIsActiveTrue(restaurantId, zone)
                : restaurantTableRepository.findByRestaurantIdAndIsActiveTrue(restaurantId);

        return tables.stream()
                .map(restaurantTableMapper::toResponseDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public TableQrResolveResponseDto resolveByQrToken(String qrToken) {
        RestaurantTable table = restaurantTableRepository.findByQrToken(qrToken)
                .orElseThrow(() -> new ResourceNotFoundException("Table not found"));

        if (!Boolean.TRUE.equals(table.getIsActive())) {
            throw new ResourceNotFoundException("Table not found");
        }

        return restaurantTableMapper.toQrResolveResponseDto(table);
    }

    @Transactional
    public TableResponseDto regenerateQrToken(UUID restaurantId, UUID tableId) {
        RestaurantTable table = restaurantTableRepository.findByIdAndRestaurantIdAndIsActiveTrue(tableId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Table not found"));

        String newToken = tableQrGenerator.generateToken();
        String newQrCodeUrl = tableQrGenerator.buildQrCodeUrl(newToken);

        table.setQrToken(newToken);
        table.setQrCodeUrl(newQrCodeUrl);

        RestaurantTable saved = restaurantTableRepository.save(table);

        return restaurantTableMapper.toResponseDto(saved);
    }
}