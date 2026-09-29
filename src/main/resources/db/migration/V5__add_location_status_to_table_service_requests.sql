ALTER TABLE table_service_requests
    ADD COLUMN location_status VARCHAR(20),
    ADD COLUMN distance_from_restaurant_meters INT;