package com.codeWithBishwash.scan_and_dine.mapper;

import com.codeWithBishwash.scan_and_dine.dto.table.CreateTableRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.table.TableQrResolveResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.table.TableResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.table.UpdateTableRequestDto;
import com.codeWithBishwash.scan_and_dine.entity.Restaurant;
import com.codeWithBishwash.scan_and_dine.entity.RestaurantTable;
import com.codeWithBishwash.scan_and_dine.enums.TableStatus;
import org.springframework.stereotype.Component;

@Component
public class RestaurantTableMapper {

    // DTO -> Entity (used during table creation, before saving)
    public RestaurantTable toEntity(CreateTableRequestDto dto, Restaurant restaurant, String qrToken, String qrCodeUrl) {
        return RestaurantTable.builder()
                .restaurant(restaurant)
                .tableNumber(dto.getTableNumber())
                .zone(dto.getZone())
                .status(TableStatus.AVAILABLE)
                .capacity(dto.getCapacity())
                .hasCandleLight(dto.getHasCandleLight())
                .hasTv(dto.getHasTv())
                .qrToken(qrToken)
                .qrCodeUrl(qrCodeUrl)
                .isActive(true)
                .build();
    }

    // Entity -> DTO (used in create/get responses)
    public TableResponseDto toResponseDto(RestaurantTable table) {
        return TableResponseDto.builder()
                .id(table.getId())
                .tableNumber(table.getTableNumber())
                .zone(table.getZone())
                .status(table.getStatus())
                .capacity(table.getCapacity())
                .hasCandleLight(table.getHasCandleLight())
                .hasTv(table.getHasTv())
                .qrCodeUrl(table.getQrCodeUrl())
                .build();
    }

    // Applies metadata changes onto an existing entity (PUT-style, full replace of editable fields)
    public void updateEntity(RestaurantTable table, UpdateTableRequestDto dto) {
        table.setTableNumber(dto.getTableNumber());
        table.setZone(dto.getZone());
        table.setCapacity(dto.getCapacity());
        table.setHasCandleLight(dto.getHasCandleLight());
        table.setHasTv(dto.getHasTv());
    }

    public TableQrResolveResponseDto toQrResolveResponseDto(RestaurantTable table) {
        return TableQrResolveResponseDto.builder()
                .tableId(table.getId())
                .tableNumber(table.getTableNumber())
                .zone(table.getZone())
                .restaurantId(table.getRestaurant().getId())
                .restaurantName(table.getRestaurant().getName())
                .status(table.getStatus())
                .build();
    }
}