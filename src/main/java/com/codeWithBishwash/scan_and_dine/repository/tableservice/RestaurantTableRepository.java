package com.codeWithBishwash.scan_and_dine.repository.tableservice;

import com.codeWithBishwash.scan_and_dine.entity.tableservice.RestaurantTable;
import com.codeWithBishwash.scan_and_dine.enums.tableservice.TableZone;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RestaurantTableRepository extends JpaRepository<RestaurantTable, UUID> {

    List<RestaurantTable> findByRestaurantIdAndZoneAndIsActiveTrue(UUID restaurantId, TableZone zone);

    List<RestaurantTable> findByRestaurantIdAndIsActiveTrue(UUID restaurantId);

    Optional<RestaurantTable> findByIdAndRestaurantId(UUID id, UUID restaurantId);

    // Added to fetch an active table while ensuring tenant isolation
    Optional<RestaurantTable> findByIdAndRestaurantIdAndIsActiveTrue(UUID id, UUID restaurantId);

    Optional<RestaurantTable> findByQrToken(String qrToken);

    boolean existsByRestaurantIdAndTableNumber(UUID restaurantId, String tableNumber);

    // Used to block deactivating a floor that still has active tables on it
    boolean existsByFloorIdAndIsActiveTrue(UUID floorId);

    // Used by assignZone — fetch-joins floor to avoid N+1 lazy loads when mapping to TableAssignmentResponseDto
    @Query("SELECT t FROM RestaurantTable t JOIN FETCH t.floor " +
            "WHERE t.restaurant.id = :restaurantId AND t.zone = :zone AND t.isActive = true")
    List<RestaurantTable> findByRestaurantIdAndZoneAndIsActiveTrueFetchFloor(
            @Param("restaurantId") UUID restaurantId,
            @Param("zone") TableZone zone);

    @Query("SELECT t FROM RestaurantTable t JOIN FETCH t.floor " +
            "WHERE t.restaurant.id = :restaurantId AND t.zone = :zone AND t.floor.id = :floorId AND t.isActive = true")
    List<RestaurantTable> findByRestaurantIdAndZoneAndFloorIdAndIsActiveTrueFetchFloor(
            @Param("restaurantId") UUID restaurantId,
            @Param("zone") TableZone zone,
            @Param("floorId") UUID floorId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from RestaurantTable t where t.id = :id")
    Optional<RestaurantTable> findByIdForUpdate(@Param("id") UUID id);
}