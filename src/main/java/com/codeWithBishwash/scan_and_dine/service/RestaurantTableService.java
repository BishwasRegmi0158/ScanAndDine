package com.codeWithBishwash.scan_and_dine.service;

import com.codeWithBishwash.scan_and_dine.dto.table.*;
import com.codeWithBishwash.scan_and_dine.entity.Restaurant;
import com.codeWithBishwash.scan_and_dine.entity.RestaurantTable;
import com.codeWithBishwash.scan_and_dine.enums.TableZone;
import com.codeWithBishwash.scan_and_dine.exception.DuplicateResourceException;
import com.codeWithBishwash.scan_and_dine.exception.InvalidStaffOperationException;
import com.codeWithBishwash.scan_and_dine.exception.ResourceNotFoundException;
import com.codeWithBishwash.scan_and_dine.mapper.RestaurantTableMapper;
import com.codeWithBishwash.scan_and_dine.repository.RestaurantRepository;
import com.codeWithBishwash.scan_and_dine.repository.RestaurantTableRepository;
import com.codeWithBishwash.scan_and_dine.repository.TableAssignmentRepository;
import com.codeWithBishwash.scan_and_dine.utils.TableQrGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RestaurantTableService {

    private final RestaurantTableRepository restaurantTableRepository;
    private final RestaurantRepository restaurantRepository;
    private final RestaurantTableMapper restaurantTableMapper;
    private final TableQrGenerator tableQrGenerator;
    private final TableAssignmentRepository tableAssignmentRepository;

    public TableResponseDto createTable(UUID restaurantId, CreateTableRequestDto dto) {

        if (restaurantTableRepository.existsByRestaurantIdAndTableNumber(restaurantId, dto.getTableNumber())) {
            throw new DuplicateResourceException(
                    "Table number " + dto.getTableNumber() + " already exists for this restaurant"
            );
        }

        Restaurant restaurant = restaurantRepository.getReferenceById(restaurantId);

        String qrToken = tableQrGenerator.generateToken();
        String qrCodeUrl = tableQrGenerator.buildQrCodeUrl(qrToken);

        RestaurantTable table = restaurantTableMapper.toEntity(dto, restaurant, qrToken, qrCodeUrl);
        RestaurantTable saved = restaurantTableRepository.save(table);

        return restaurantTableMapper.toResponseDto(saved);
    }


    public TableResponseDto getTable(UUID restaurantId, UUID tableId) {
        RestaurantTable table = restaurantTableRepository.findByIdAndRestaurantId(tableId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Table not found"));
        return restaurantTableMapper.toResponseDto(table);
    }

    public TableResponseDto updateTable(UUID restaurantId, UUID tableId, UpdateTableRequestDto dto) {
        RestaurantTable table = restaurantTableRepository.findByIdAndRestaurantId(tableId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Table not found"));

        restaurantTableMapper.updateEntity(table, dto);
        RestaurantTable saved = restaurantTableRepository.save(table);

        return restaurantTableMapper.toResponseDto(saved);
    }

    public TableResponseDto updateTableStatus(UUID restaurantId, UUID tableId, UpdateTableStatusRequestDto dto) {
        RestaurantTable table = restaurantTableRepository.findByIdAndRestaurantId(tableId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Table not found"));

        table.setStatus(dto.getStatus());
        RestaurantTable saved = restaurantTableRepository.save(table);

        // WebSocket broadcast to /topic/restaurant/{restaurantId}/tables goes here once wired up

        return restaurantTableMapper.toResponseDto(saved);
    }

    public void deleteTable(UUID restaurantId, UUID tableId) {
        RestaurantTable table = restaurantTableRepository.findByIdAndRestaurantId(tableId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Table not found"));

        boolean hasActiveAssignment = tableAssignmentRepository
                .findByTableAndUnassignedAtIsNull(table)
                .isPresent();

        if (hasActiveAssignment) {
            throw new InvalidStaffOperationException(
                    "Cannot delete table " + table.getTableNumber() + " while a staff member is actively assigned to it"
            );
        }

        table.setIsActive(false);
        restaurantTableRepository.save(table);
    }

    public List<TableResponseDto> getTables(UUID restaurantId, TableZone zone) {
        List<RestaurantTable> tables = (zone != null)
                ? restaurantTableRepository.findByRestaurantIdAndZoneAndIsActiveTrue(restaurantId, zone)
                : restaurantTableRepository.findByRestaurantIdAndIsActiveTrue(restaurantId);

        return tables.stream()
                .map(restaurantTableMapper::toResponseDto)
                .toList();
    }

    public TableQrResolveResponseDto resolveByQrToken(String qrToken) {
        RestaurantTable table = restaurantTableRepository.findByQrToken(qrToken)
                .orElseThrow(() -> new ResourceNotFoundException("Table not found"));

        if (!table.getIsActive()) {
            throw new ResourceNotFoundException("Table not found");
        }

        return restaurantTableMapper.toQrResolveResponseDto(table);
    }

    public TableResponseDto regenerateQrToken(UUID restaurantId, UUID tableId) {

        RestaurantTable table = restaurantTableRepository.findByIdAndRestaurantId(tableId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Table not found"));

        String newToken = tableQrGenerator.generateToken();
        String newQrCodeUrl = tableQrGenerator.buildQrCodeUrl(newToken);

        table.setQrToken(newToken);
        table.setQrCodeUrl(newQrCodeUrl);

        RestaurantTable saved = restaurantTableRepository.save(table);

        return restaurantTableMapper.toResponseDto(saved);
    }
}