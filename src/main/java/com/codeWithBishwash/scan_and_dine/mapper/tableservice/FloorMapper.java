package com.codeWithBishwash.scan_and_dine.mapper.tableservice;

import com.codeWithBishwash.scan_and_dine.dto.floor.CreateFloorRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.floor.FloorResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.floor.UpdateFloorRequestDto;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.Restaurant;
import com.codeWithBishwash.scan_and_dine.entity.tableservice.Floor;
import org.springframework.stereotype.Component;

@Component
public class FloorMapper {

    public Floor toEntity(CreateFloorRequestDto dto, Restaurant restaurant) {
        return Floor.builder()
                .restaurant(restaurant)
                .name(dto.getName())
                .isActive(true)
                .build();
    }

    public FloorResponseDto toResponseDto(Floor floor) {
        return FloorResponseDto.builder()
                .id(floor.getId())
                .name(floor.getName())
                .isActive(floor.getIsActive())
                .build();
    }

    public void updateEntity(Floor floor, UpdateFloorRequestDto dto) {
        if (dto.getName() != null) {
            floor.setName(dto.getName());
        }
        if (dto.getIsActive() != null) {
            floor.setIsActive(dto.getIsActive());
        }
    }
}