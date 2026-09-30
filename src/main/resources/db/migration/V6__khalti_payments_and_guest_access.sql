-- Guest access tokens: one row per phone that placed or added to an order.
-- Only the SHA-256 hash of the token is stored, never the token itself.
CREATE TABLE IF NOT EXISTS order_guest_access (
                                                  id          UUID PRIMARY KEY,
                                                  order_id    UUID NOT NULL REFERENCES orders (id) ON DELETE CASCADE,
    token_hash  VARCHAR(64) NOT NULL UNIQUE,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    expires_at  TIMESTAMP WITH TIME ZONE NOT NULL
                                                                                                       );

CREATE INDEX IF NOT EXISTS idx_order_guest_access_order
    ON order_guest_access (order_id);


CREATE TABLE IF NOT EXISTS payment_transaction (
                                                   id                      UUID PRIMARY KEY,
                                                   restaurant_id           UUID NOT NULL REFERENCES restaurant (id),
    bill_id                 UUID NOT NULL REFERENCES bill (id),
    payment_method          VARCHAR(20) NOT NULL,
    pidx                    VARCHAR(100) NOT NULL UNIQUE,
    amount                  BIGINT NOT NULL,
    status                  VARCHAR(20) NOT NULL,
    payment_url             VARCHAR(500) NOT NULL,
    expires_at              TIMESTAMP WITH TIME ZONE,
                                          gateway_transaction_id  VARCHAR(100),
    gateway_status          VARCHAR(30),
    review_note             VARCHAR(255),
    initiated_by_staff_id   UUID,
    initiated_at            TIMESTAMP WITH TIME ZONE NOT NULL,
    completed_at            TIMESTAMP WITH TIME ZONE,
    created_at              TIMESTAMP WITH TIME ZONE,
    updated_at              TIMESTAMP WITH TIME ZONE
                                          );

CREATE INDEX IF NOT EXISTS idx_payment_transaction_bill
    ON payment_transaction (bill_id, initiated_at DESC);


CREATE UNIQUE INDEX IF NOT EXISTS uq_one_active_attempt_per_bill
    ON payment_transaction (bill_id) WHERE status = 'INITIATED';