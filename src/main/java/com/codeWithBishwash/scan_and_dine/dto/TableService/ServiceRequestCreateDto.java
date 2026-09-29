package com.codeWithBishwash.scan_and_dine.dto.TableService;

import com.codeWithBishwash.scan_and_dine.enums.tableservice.ServiceRequestType;
import lombok.Data;

import java.util.UUID;

@Data
public class ServiceRequestCreateDto {
    private String qrToken;
    private ServiceRequestType requestType; // CALL_WAITER, WATER, COMPLAINT, CUSTOM_REQUEST, BILL, ITEM_CANCEL
    private String note;
    private Double latitude;
    private Double longitude;

    // Required when requestType is BILL or ITEM_CANCEL
    private UUID orderId;
    private String orderRef;

    // Required for ITEM_CANCEL only: the item's id from the guest's order response (items[].id)
    private UUID orderItemId;

    private String kotItemKey;
    private String itemName;
    private Integer qty;
}