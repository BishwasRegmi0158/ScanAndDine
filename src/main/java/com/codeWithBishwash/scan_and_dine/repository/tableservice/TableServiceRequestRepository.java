package com.codeWithBishwash.scan_and_dine.repository.tableservice;

import com.codeWithBishwash.scan_and_dine.entity.tableservice.TableServiceRequest;
import com.codeWithBishwash.scan_and_dine.enums.tableservice.ServiceRequestStatus;
import com.codeWithBishwash.scan_and_dine.enums.tableservice.ServiceRequestType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TableServiceRequestRepository extends JpaRepository<TableServiceRequest, UUID> {

    Optional<TableServiceRequest> findByIdAndRestaurantId(UUID id, UUID restaurantId);

    List<TableServiceRequest> findByRestaurantIdAndStatusOrderByCreatedAtAsc(UUID restaurantId, ServiceRequestStatus status);

    // All requests for one table (e.g. guest's own request history on the table view)
    List<TableServiceRequest> findByRestaurantIdAndTable_IdOrderByCreatedAtDesc(UUID restaurantId, UUID tableId);

    // Prevent duplicate spam — e.g. guest tapping "call waiter" 5 times in a row
    boolean existsByTable_IdAndRequestTypeAndStatus(UUID tableId, ServiceRequestType requestType, ServiceRequestStatus status);
}