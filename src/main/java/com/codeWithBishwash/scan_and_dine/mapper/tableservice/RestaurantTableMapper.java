package com.codeWithBishwash.scan_and_dine.mapper.tableservice;

import com.codeWithBishwash.scan_and_dine.dto.table.CreateTableRequestDto;
import com.codeWithBishwash.scan_and_dine.dto.table.TableQrResolveResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.table.TableResponseDto;
import com.codeWithBishwash.scan_and_dine.dto.table.UpdateTableRequestDto;
import com.codeWithBishwash.scan_and_dine.entity.restaurant.Restaurant;
import com.codeWithBishwash.scan_and_dine.entity.tableservice.Floor;
import com.codeWithBishwash.scan_and_dine.entity.tableservice.RestaurantTable;
import com.codeWithBishwash.scan_and_dine.enums.tableservice.TableStatus;
import org.springframework.stereotype.Component;

@Component
public class RestaurantTableMapper {

    public RestaurantTable toEntity(CreateTableRequestDto dto, Restaurant restaurant, Floor floor, String qrToken, String qrCodeUrl) {
        return RestaurantTable.builder()
                .restaurant(restaurant)
                .floor(floor)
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

    public TableResponseDto toResponseDto(RestaurantTable table) {
        return TableResponseDto.builder()
                .id(table.getId())
                .tableNumber(table.getTableNumber())
                .floorId(table.getFloor() != null ? table.getFloor().getId() : null)
                .floorName(table.getFloor() != null ? table.getFloor().getName() : null)
                .zone(table.getZone())
                .status(table.getStatus())
                .capacity(table.getCapacity())
                .hasCandleLight(table.getHasCandleLight())
                .hasTv(table.getHasTv())
                .qrCodeUrl(table.getQrCodeUrl())
                .isActive(table.getIsActive())
                .build();
    }

    public void updateEntity(RestaurantTable table, UpdateTableRequestDto dto, Floor floor) {
        if (floor != null) {
            table.setFloor(floor);
        }
        if (dto.getTableNumber() != null) {
            table.setTableNumber(dto.getTableNumber());
        }
        if (dto.getZone() != null) {
            table.setZone(dto.getZone());
        }
        if (dto.getCapacity() != null) {
            table.setCapacity(dto.getCapacity());
        }
        if (dto.getHasCandleLight() != null) {
            table.setHasCandleLight(dto.getHasCandleLight());
        }
        if (dto.getHasTv() != null) {
            table.setHasTv(dto.getHasTv());
        }
    }

    public TableQrResolveResponseDto toQrResolveResponseDto(RestaurantTable table) {
        return TableQrResolveResponseDto.builder()
                .tableId(table.getId())
                .tableNumber(table.getTableNumber())
                .zone(table.getZone())
                .restaurantId(table.getRestaurant() != null ? table.getRestaurant().getId() : null)
                .restaurantName(table.getRestaurant() != null ? table.getRestaurant().getName() : null)
                .status(table.getStatus())
                .build();
    }
}