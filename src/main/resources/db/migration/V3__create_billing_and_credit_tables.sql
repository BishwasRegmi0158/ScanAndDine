
CREATE TABLE regular_customer (
                                  id                  UUID PRIMARY KEY,
                                  restaurant_id       UUID NOT NULL REFERENCES restaurant(id),
                                  name                VARCHAR(100) NOT NULL,
                                  phone               VARCHAR(20) NOT NULL,
                                  credit_balance      BIGINT NOT NULL DEFAULT 0,
                                  is_active           BOOLEAN NOT NULL DEFAULT TRUE,
                                  created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
                                  updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),

                                  CONSTRAINT uq_regular_customer_restaurant_phone UNIQUE (restaurant_id, phone)
);

CREATE INDEX idx_regular_customer_restaurant ON regular_customer(restaurant_id);


CREATE TABLE bill (
                      id                              UUID PRIMARY KEY,
                      restaurant_id                   UUID NOT NULL REFERENCES restaurant(id),
                      order_id                        UUID NOT NULL UNIQUE REFERENCES orders(id),
                      bill_number                     VARCHAR(30) NOT NULL UNIQUE,

                      subtotal                        BIGINT NOT NULL,
                      service_charge_amount           BIGINT NOT NULL DEFAULT 0,
                      vat_amount                      BIGINT NOT NULL,

                      discount_type                   VARCHAR(20),
                      discount_value                  BIGINT,
                      discount_amount                 BIGINT NOT NULL DEFAULT 0,
                      discount_reason                 VARCHAR(200),
                      discount_applied_by_staff_id    UUID,

                      total                           BIGINT NOT NULL,
                      paid_amount                     BIGINT NOT NULL DEFAULT 0,

                      payment_method                  VARCHAR(20),
                      status                          VARCHAR(20) NOT NULL DEFAULT 'PENDING',
                      payment_status                  VARCHAR(20) NOT NULL DEFAULT 'UNPAID',

                      regular_customer_id             UUID REFERENCES regular_customer(id),

                      generated_by_staff_id           UUID,
                      generated_at                    TIMESTAMPTZ,
                      paid_at                         TIMESTAMPTZ,

                      created_at                      TIMESTAMPTZ NOT NULL DEFAULT now(),
                      updated_at                      TIMESTAMPTZ NOT NULL DEFAULT now(),

                      CONSTRAINT chk_bill_discount_type    CHECK (discount_type IS NULL OR discount_type IN ('FLAT_AMOUNT', 'PERCENTAGE')),
                      CONSTRAINT chk_bill_payment_method   CHECK (payment_method IS NULL OR payment_method IN ('CASH', 'ESEWA', 'CREDIT')),
                      CONSTRAINT chk_bill_status           CHECK (status IN ('PENDING', 'GENERATED')),
                      CONSTRAINT chk_bill_payment_status   CHECK (payment_status IN ('PAID', 'UNPAID', 'FAILED'))
);

CREATE INDEX idx_bill_restaurant_status ON bill(restaurant_id, status);
CREATE INDEX idx_bill_regular_customer  ON bill(regular_customer_id);


CREATE TABLE bill_item (
                           id              UUID PRIMARY KEY,
                           bill_id         UUID NOT NULL REFERENCES bill(id) ON DELETE CASCADE,
                           menu_item_id    UUID,
                           kot_item_key    VARCHAR(64),
                           item_name       VARCHAR(120) NOT NULL,
                           variant_name    VARCHAR(80),
                           qty             INTEGER NOT NULL,
                           unit_price      BIGINT NOT NULL,
                           line_total      BIGINT NOT NULL
);

CREATE INDEX idx_bill_item_bill ON bill_item(bill_id);


CREATE TABLE bill_number_counter (
                                     id              UUID PRIMARY KEY,
                                     restaurant_id   UUID NOT NULL REFERENCES restaurant(id),
                                     year            INTEGER NOT NULL,
                                     count_so_far    BIGINT NOT NULL DEFAULT 0,

                                     CONSTRAINT uq_bill_number_counter_restaurant_year UNIQUE (restaurant_id, year)
);

CREATE TABLE customer_credit_transaction (
                                             id                      UUID PRIMARY KEY,
                                             regular_customer_id     UUID NOT NULL REFERENCES regular_customer(id),
                                             bill_id                 UUID REFERENCES bill(id), -- null for a PAYMENT not tied to one bill
                                             type                    VARCHAR(20) NOT NULL,
                                             amount                  BIGINT NOT NULL,
                                             balance_after           BIGINT NOT NULL,
                                             recorded_by_staff_id    UUID,
                                             note                    TEXT,
                                             created_at              TIMESTAMPTZ NOT NULL DEFAULT now(),

                                             CONSTRAINT chk_credit_txn_type CHECK (type IN ('CHARGE', 'PAYMENT'))
);

CREATE INDEX idx_credit_txn_customer ON customer_credit_transaction(regular_customer_id, created_at DESC);
CREATE INDEX idx_credit_txn_bill     ON customer_credit_transaction(bill_id);