package com.codeWithBishwash.scan_and_dine.dto.TableService;
import com.codeWithBishwash.scan_and_dine.enums.tableservice.ServiceRequestType;
import lombok.Data;

import java.util.UUID;

// Guest-facing create request (QR/public endpoint)
@Data
public class ServiceRequestCreateDto {
    private UUID tableId;
    private ServiceRequestType requestType; // CALL_WAITER, WATER, COMPLAINT, CUSTOM_REQUEST, BILL, ITEM_CANCEL
    private String note;

    //  when requestType is BILL or ITEM_CANCEL
    private UUID orderId;
    private String orderRef;
    private String kotItemKey;
    private String itemName;
    private Integer qty;
}