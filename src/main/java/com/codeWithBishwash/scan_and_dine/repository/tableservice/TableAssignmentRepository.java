package com.codeWithBishwash.scan_and_dine.repository.tableservice;

import com.codeWithBishwash.scan_and_dine.entity.tableservice.RestaurantTable;
import com.codeWithBishwash.scan_and_dine.entity.tableservice.TableAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TableAssignmentRepository extends JpaRepository<TableAssignment, UUID> {

    List<TableAssignment> findByTableInAndUnassignedAtIsNull(List<RestaurantTable> tables); // all active assignments for the table

    Optional<TableAssignment> findByTableAndUnassignedAtIsNull(RestaurantTable table); // find to whom this table is assign to

    List<TableAssignment> findByStaffIdAndUnassignedAtIsNull(UUID staffId); // find the tables covered by staff

    List<TableAssignment> findByRestaurantIdAndUnassignedAtIsNull(UUID restaurantId); // find the assignment of every table of the restaurent
}