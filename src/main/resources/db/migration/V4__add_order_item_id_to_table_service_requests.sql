-- Links a guest ITEM_CANCEL request to the exact order item it is about.
ALTER TABLE table_service_requests
    ADD COLUMN order_item_id UUID;

-- Used by the "one open cancel request per item" check.
CREATE INDEX idx_tsr_order_item ON table_service_requests(order_item_id);