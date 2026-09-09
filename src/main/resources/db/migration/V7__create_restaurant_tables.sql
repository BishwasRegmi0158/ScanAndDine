-- V__create_restaurant_tables.sql

CREATE TABLE restaurant_tables (
                                   id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                   restaurant_id     UUID NOT NULL REFERENCES restaurants(id),
                                   table_number      VARCHAR(20) NOT NULL,
                                   zone              VARCHAR(20) NOT NULL,
                                   status            VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE',
                                   capacity          INT NOT NULL DEFAULT 2,
                                   qr_token          VARCHAR(64) NOT NULL UNIQUE,
                                   qr_code_url       TEXT,
                                   has_candle_light  BOOLEAN NOT NULL DEFAULT FALSE,
                                   has_tv            BOOLEAN NOT NULL DEFAULT FALSE,
                                   is_active         BOOLEAN NOT NULL DEFAULT TRUE,
                                   created_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                   updated_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                   CONSTRAINT chk_table_zone
                                       CHECK (zone IN ('HALL', 'CABIN', 'PRIVATE_ROOM', 'SOFA', 'BAR_COUNTER', 'OUTDOOR')),
    CONSTRAINT chk_table_status
        CHECK (status IN ('AVAILABLE', 'OCCUPIED', 'RESERVED', 'NEEDS_CLEARING')),
    CONSTRAINT uq_restaurant_table_number
        UNIQUE (restaurant_id, table_number)
);

CREATE INDEX idx_restaurant_tables_restaurant_id ON restaurant_tables(restaurant_id);
CREATE INDEX idx_restaurant_tables_restaurant_zone ON restaurant_tables(restaurant_id, zone);


CREATE TABLE table_assignments (
                                   id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                   restaurant_id   UUID NOT NULL REFERENCES restaurants(id),
                                   table_id        UUID NOT NULL REFERENCES restaurant_tables(id),
                                   staff_id        UUID NOT NULL REFERENCES restaurant_staff(id),
                                   assigned_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                   unassigned_at   TIMESTAMP NULL
);

-- The core safety constraint: a table can only have ONE active
-- (unassigned_at IS NULL) assignment at a time.
CREATE UNIQUE INDEX uq_active_assignment_per_table
    ON table_assignments (table_id)
    WHERE unassigned_at IS NULL;

CREATE INDEX idx_table_assignments_staff_active
    ON table_assignments (staff_id)
    WHERE unassigned_at IS NULL;

CREATE INDEX idx_table_assignments_restaurant_active
    ON table_assignments (restaurant_id)
    WHERE unassigned_at IS NULL;