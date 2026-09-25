package com.codeWithBishwash.scan_and_dine.service.restaurant;

import com.codeWithBishwash.scan_and_dine.dto.floor.CreateFloorRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.floor.FloorResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.floor.UpdateFloorRequestDto;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.Restaurant;
import com.codeWithBishwash.scan_and_dine.entity.tableservice.Floor;
import com.codeWithBishwash.scan_and_dine.exception.FloorNotEmptyException;
import com.codeWithBishwash.scan_and_dine.exception.ResourceNotFoundException;
import com.codeWithBishwash.scan_and_dine.mapper.tableservice.FloorMapper;
import com.codeWithBishwash.scan_and_dine.repository.restaurant.RestaurantRepository;
import com.codeWithBishwash.scan_and_dine.repository.tableservice.FloorRepository;
import com.codeWithBishwash.scan_and_dine.repository.tableservice.RestaurantTableRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class FloorService {

    private final FloorRepository floorRepository;
    private final RestaurantTableRepository restaurantTableRepository;
    private final RestaurantRepository restaurantRepository;
    private final FloorMapper floorMapper;

    public FloorResponseDto createFloor(UUID restaurantId, CreateFloorRequestDto dto) {
        Restaurant restaurant = restaurantRepository.getReferenceById(restaurantId);
        Floor floor = floorMapper.toEntity(dto, restaurant);
        Floor saved = floorRepository.save(floor);
        return floorMapper.toResponseDto(saved);
    }

    @Transactional(readOnly = true)
    public List<FloorResponseDto> getFloors(UUID restaurantId, boolean includeInactive) {
        List<Floor> floors = includeInactive
                ? floorRepository.findByRestaurantId(restaurantId)
                : floorRepository.findByRestaurantIdAndIsActiveTrue(restaurantId);

        return floors.stream()
                .map(floorMapper::toResponseDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public FloorResponseDto getFloor(UUID restaurantId, UUID floorId) {
        Floor floor = findFloorOrThrow(restaurantId, floorId);
        return floorMapper.toResponseDto(floor);
    }

    public FloorResponseDto updateFloor(UUID restaurantId, UUID floorId, UpdateFloorRequestDto dto) {
        Floor floor = findFloorOrThrow(restaurantId, floorId);
        floorMapper.updateEntity(floor, dto);
        return floorMapper.toResponseDto(floor);
    }

    public void deactivateFloor(UUID restaurantId, UUID floorId) {
        Floor floor = findFloorOrThrow(restaurantId, floorId);

        boolean hasActiveTables = restaurantTableRepository.existsByFloorIdAndIsActiveTrue(floorId);
        if (hasActiveTables) {
            throw new FloorNotEmptyException(
                    "Cannot deactivate floor with active tables. Deactivate or reassign its tables first.");
        }

        floor.setIsActive(false);
    }

    private Floor findFloorOrThrow(UUID restaurantId, UUID floorId) {
        return floorRepository.findByIdAndRestaurantId(floorId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Floor not found"));
    }
}