package com.codeWithBishwash.scan_and_dine.dto.TableService;

import com.codeWithBishwash.scan_and_dine.enums.tableservice.ServiceRequestStatus;
import lombok.Data;

// Staff action — acknowledge or resolve a request
@Data
public class ServiceRequestUpdateStatusDto {
    private ServiceRequestStatus status; // ACKNOWLEDGED or RESOLVED
}