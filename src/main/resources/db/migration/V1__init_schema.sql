
CREATE TABLE restaurant (
                            id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                            name         VARCHAR(150) NOT NULL,
                            address      VARCHAR(255),
                            status       VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
                            phone        VARCHAR(20),
                            has_wifi     BOOLEAN      NOT NULL DEFAULT FALSE,
                            has_parking  BOOLEAN      NOT NULL DEFAULT FALSE,
                            created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
                            updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE restaurant_staff (
                                  id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                  restaurant_id  UUID         NOT NULL REFERENCES restaurant(id) ON DELETE CASCADE,
                                  name           VARCHAR(255),
                                  email          VARCHAR(255) NOT NULL UNIQUE,
                                  password       VARCHAR(255),
                                  role           VARCHAR(50)  NOT NULL,
                                  status         VARCHAR(50)  NOT NULL DEFAULT 'PENDING',
                                  created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
                                  updated_at     TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_staff_restaurant_id ON restaurant_staff(restaurant_id);

CREATE TABLE restaurant_settings (
                                     restaurant_id           UUID PRIMARY KEY REFERENCES restaurant(id) ON DELETE CASCADE,
                                     pan_vat_number          VARCHAR(20),
                                     service_charge_rate     NUMERIC(5,2) NOT NULL DEFAULT 10.00,
                                     currency_code           VARCHAR(3)   NOT NULL DEFAULT 'NPR',
                                     is_ird_approved         BOOLEAN      NOT NULL DEFAULT FALSE,
                                     thermal_paper_size      VARCHAR(10)  NOT NULL DEFAULT 'MM_80',
                                     latitude                DOUBLE PRECISION,
                                     longitude               DOUBLE PRECISION,
                                     geofence_radius_meters  INT          DEFAULT 150,
                                     open_time               TIME         NOT NULL DEFAULT '06:00:00',
                                     close_time              TIME         NOT NULL DEFAULT '22:00:00',
                                     created_at              TIMESTAMPTZ  NOT NULL DEFAULT now(),
                                     updated_at              TIMESTAMPTZ  NOT NULL DEFAULT now()
);




CREATE TABLE verification_token (
                                    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                    token_hash  VARCHAR(255) NOT NULL UNIQUE,
                                    type        VARCHAR(50)  NOT NULL,
                                    staff_id    UUID         NOT NULL REFERENCES restaurant_staff(id) ON DELETE CASCADE,
                                    expires_at  TIMESTAMP    NOT NULL,
                                    used        BOOLEAN      NOT NULL DEFAULT FALSE,
                                    created_at  TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE INDEX idx_verification_token_staff_type ON verification_token(staff_id, type);

CREATE TABLE refresh_token (
                               id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                               token_hash  VARCHAR(512) NOT NULL UNIQUE,
                               staff_id    UUID         NOT NULL REFERENCES restaurant_staff(id) ON DELETE CASCADE,
                               expires_at  TIMESTAMP    NOT NULL,
                               revoked     BOOLEAN      NOT NULL DEFAULT FALSE,
                               created_at  TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE INDEX idx_refresh_token_staff_id ON refresh_token(staff_id);




CREATE TABLE floors (
                        id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                        restaurant_id  UUID         NOT NULL REFERENCES restaurant(id),
                        name           VARCHAR(100) NOT NULL,
                        is_active      BOOLEAN      NOT NULL DEFAULT TRUE,
                        created_at     TIMESTAMP    NOT NULL DEFAULT now(),
                        updated_at     TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE INDEX idx_floors_restaurant_id ON floors(restaurant_id);

CREATE TABLE restaurant_tables (
                                   id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                   restaurant_id     UUID         NOT NULL REFERENCES restaurant(id),
                                   floor_id          UUID         NOT NULL REFERENCES floors(id),
                                   table_number      VARCHAR(20)  NOT NULL,
                                   label             VARCHAR(100),
                                   zone              VARCHAR(20)  NOT NULL,
                                   status            VARCHAR(20)  NOT NULL DEFAULT 'AVAILABLE',
                                   capacity          INT          NOT NULL DEFAULT 2,
                                   qr_token          VARCHAR(64)  NOT NULL UNIQUE,
                                   qr_code_url       TEXT,
                                   has_candle_light  BOOLEAN      NOT NULL DEFAULT FALSE,
                                   has_tv            BOOLEAN      NOT NULL DEFAULT FALSE,
                                   is_active         BOOLEAN      NOT NULL DEFAULT TRUE,
                                   created_at        TIMESTAMP    NOT NULL DEFAULT now(),
                                   updated_at        TIMESTAMP    NOT NULL DEFAULT now(),

                                   CONSTRAINT uq_restaurant_table_number UNIQUE (restaurant_id, table_number),
                                   CONSTRAINT chk_table_zone
                                       CHECK (zone IN ('HALL', 'CABIN', 'PRIVATE_ROOM', 'SOFA', 'BAR_COUNTER', 'OUTDOOR')),
    CONSTRAINT chk_table_status
        CHECK (status IN ('AVAILABLE', 'OCCUPIED', 'RESERVED', 'NEEDS_CLEARING'))
);

CREATE INDEX idx_restaurant_tables_restaurant_id   ON restaurant_tables(restaurant_id);
CREATE INDEX idx_restaurant_tables_restaurant_zone ON restaurant_tables(restaurant_id, zone);
CREATE INDEX idx_restaurant_tables_floor_id        ON restaurant_tables(floor_id);

CREATE TABLE table_assignments (
                                   id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                   restaurant_id  UUID      NOT NULL REFERENCES restaurant(id),
                                   table_id       UUID      NOT NULL REFERENCES restaurant_tables(id),
                                   staff_id       UUID      NOT NULL REFERENCES restaurant_staff(id),
                                   assigned_at    TIMESTAMP NOT NULL DEFAULT now(),
                                   unassigned_at  TIMESTAMP
);


CREATE UNIQUE INDEX uq_active_assignment_per_table
    ON table_assignments(table_id)
    WHERE unassigned_at IS NULL;

CREATE INDEX idx_table_assignments_staff_active
    ON table_assignments(staff_id)
    WHERE unassigned_at IS NULL;

CREATE INDEX idx_table_assignments_restaurant_active
    ON table_assignments(restaurant_id)
    WHERE unassigned_at IS NULL;

CREATE TABLE table_service_requests (
                                        id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                        restaurant_id       UUID         NOT NULL REFERENCES restaurant(id),
                                        table_id            UUID         NOT NULL REFERENCES restaurant_tables(id),
                                        request_type        VARCHAR(50)  NOT NULL,
                                        note                TEXT,
                                        status              VARCHAR(30)  NOT NULL DEFAULT 'PENDING',
                                        order_id            UUID,
                                        order_ref           VARCHAR(30),
                                        kot_item_key        VARCHAR(64),
                                        item_name           VARCHAR(120),
                                        qty                 INT,
                                        bill_number         VARCHAR(30),
                                        handled_by_staff_id UUID,
                                        created_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
                                        resolved_at         TIMESTAMPTZ
);

CREATE INDEX idx_table_service_requests_restaurant_status ON table_service_requests(restaurant_id, status);
CREATE INDEX idx_table_service_requests_table_id          ON table_service_requests(table_id);
CREATE INDEX idx_table_service_requests_order_id          ON table_service_requests(order_id);




CREATE TABLE menu_categories (
                                 id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                 restaurant_id       UUID         NOT NULL REFERENCES restaurant(id),
                                 parent_category_id  UUID         REFERENCES menu_categories(id),
                                 name                VARCHAR(120) NOT NULL,
                                 sort_order          INT          NOT NULL DEFAULT 1,
                                 active              BOOLEAN      NOT NULL DEFAULT TRUE,
                                 created_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
                                 updated_at          TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_menu_categories_restaurant_active ON menu_categories(restaurant_id, active);
CREATE INDEX idx_menu_categories_parent_id         ON menu_categories(parent_category_id);

CREATE TABLE menu_items (
                            id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                            category_id           UUID         NOT NULL REFERENCES menu_categories(id),
                            restaurant_id         UUID         NOT NULL REFERENCES restaurant(id),
                            name                  VARCHAR(120) NOT NULL,
                            description           TEXT,
                            base_price            BIGINT,
                            available             BOOLEAN      NOT NULL DEFAULT TRUE,
                            low_stock_flagged_at  TIMESTAMPTZ,
                            flagged_by_staff_id   UUID,
                            image_url             VARCHAR(255),
                            sort_order            INT          NOT NULL DEFAULT 0,
                            active                BOOLEAN      NOT NULL DEFAULT TRUE,
                            created_at            TIMESTAMPTZ  NOT NULL DEFAULT now(),
                            updated_at            TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_menu_items_restaurant_active ON menu_items(restaurant_id, active);
CREATE INDEX idx_menu_items_category_id       ON menu_items(category_id);

CREATE TABLE menu_item_variants (
                                    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                    menu_item_id  UUID        NOT NULL REFERENCES menu_items(id) ON DELETE CASCADE,
                                    name          VARCHAR(80) NOT NULL,
                                    price         BIGINT      NOT NULL,
                                    sort_order    INT         NOT NULL DEFAULT 0
);

CREATE INDEX idx_menu_item_variants_menu_item_id ON menu_item_variants(menu_item_id);

CREATE TABLE add_on_groups (
                               id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                               menu_item_id   UUID         NOT NULL REFERENCES menu_items(id) ON DELETE CASCADE,
                               name           VARCHAR(120) NOT NULL,
                               required       BOOLEAN      NOT NULL DEFAULT FALSE,
                               max_selections INT          NOT NULL DEFAULT 1,
                               sort_order     INT          NOT NULL DEFAULT 0
);

CREATE INDEX idx_add_on_groups_menu_item_id ON add_on_groups(menu_item_id);

CREATE TABLE add_on_options (
                                id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                add_on_group_id  UUID         NOT NULL REFERENCES add_on_groups(id) ON DELETE CASCADE,
                                name             VARCHAR(120) NOT NULL,
                                extra_price      BIGINT       NOT NULL DEFAULT 0,
                                sort_order       INT          NOT NULL DEFAULT 0
);

CREATE INDEX idx_add_on_options_group_id ON add_on_options(add_on_group_id);




CREATE TABLE orders (
                        id                              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                        order_ref                       VARCHAR(30)  NOT NULL,
                        restaurant_id                   UUID         NOT NULL REFERENCES restaurant(id),
                        table_id                        UUID         REFERENCES restaurant_tables(id),
                        order_type                      VARCHAR(20)  NOT NULL,
                        delivery_address                TEXT,
                        delivery_phone                  VARCHAR(20),
                        source                          VARCHAR(20)  NOT NULL,
                        status                          VARCHAR(20)  NOT NULL DEFAULT 'OPEN',
                        billing_status                  VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
                        total                           BIGINT       NOT NULL DEFAULT 0,
                        note                            TEXT,
                        cancellation_reason             TEXT,
                        kot_code                        VARCHAR(64),
                        pending_addon_kot               BOOLEAN      NOT NULL DEFAULT FALSE,
                        pending_addon_kot_payload       TEXT,
                        printed                         BOOLEAN      NOT NULL DEFAULT FALSE,
                        print_error                     TEXT,
                        print_method                    VARCHAR(30),
                        printer                         VARCHAR(100),
                        placed_at                       TIMESTAMPTZ  NOT NULL DEFAULT now(),
                        location_status                 VARCHAR(10),
                        distance_from_restaurant_meters INT,
                        created_at                      TIMESTAMPTZ  NOT NULL DEFAULT now(),
                        updated_at                      TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_orders_restaurant_id     ON orders(restaurant_id);
CREATE INDEX idx_orders_table_id          ON orders(table_id);
CREATE INDEX idx_orders_restaurant_status ON orders(restaurant_id, status);
CREATE INDEX idx_orders_restaurant_ref    ON orders(restaurant_id, order_ref);

CREATE TABLE order_labels (
                              order_id  UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
                              label     VARCHAR(255)
);

CREATE INDEX idx_order_labels_order_id ON order_labels(order_id);

CREATE TABLE order_items (
                             id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                             order_id        UUID         NOT NULL REFERENCES orders(id),
                             menu_item_id    UUID         NOT NULL REFERENCES menu_items(id),
                             name            VARCHAR(120) NOT NULL,
                             variant_name    VARCHAR(80),
                             qty             INT          NOT NULL DEFAULT 1,
                             price           BIGINT       NOT NULL,
                             kot_item_key    VARCHAR(64),
                             kitchen_status  VARCHAR(20)  NOT NULL DEFAULT 'QUEUED',
                             kot_kind        VARCHAR(20)  NOT NULL DEFAULT 'NEW',
                             note            VARCHAR(255),
                             created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
                             updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_order_items_order_id      ON order_items(order_id);
CREATE INDEX idx_order_items_menu_item_id  ON order_items(menu_item_id);
CREATE INDEX idx_order_items_kot_item_key  ON order_items(kot_item_key);

CREATE TABLE order_item_add_ons (
                                    order_item_id   UUID NOT NULL REFERENCES order_items(id) ON DELETE CASCADE,
                                    add_on_summary  VARCHAR(255)
);

CREATE INDEX idx_order_item_add_ons_order_item_id ON order_item_add_ons(order_item_id);

CREATE TABLE order_status_history (
                                      id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                      order_id     UUID        NOT NULL REFERENCES orders(id),
                                      from_status  VARCHAR(20),
                                      to_status    VARCHAR(20) NOT NULL,
                                      changed_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
                                      changed_by   VARCHAR(64) NOT NULL
);

CREATE INDEX idx_order_status_history_order_id ON order_status_history(order_id);


CREATE TABLE daily_order_counter (
                                     id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                     restaurant_id  UUID   NOT NULL REFERENCES restaurant(id),
                                     order_date     DATE   NOT NULL,
                                     current_count  BIGINT NOT NULL DEFAULT 0,

                                     CONSTRAINT uq_daily_order_counter_restaurant_date UNIQUE (restaurant_id, order_date)
);




CREATE TABLE reservations (
                              id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                              restaurant_id          UUID         NOT NULL REFERENCES restaurant(id),

                              scope                  VARCHAR(20)  NOT NULL,
                              table_id               UUID         REFERENCES restaurant_tables(id),
                              zone                   VARCHAR(20),
                              floor_id               UUID         REFERENCES floors(id),

                              customer_name          VARCHAR(255) NOT NULL,
                              customer_phone         VARCHAR(255) NOT NULL,
                              party_size             INT          NOT NULL,

                              start_time             TIMESTAMP    NOT NULL,
                              end_time               TIMESTAMP    NOT NULL,

                              status                 VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
                              source                 VARCHAR(20)  NOT NULL,

                              note                   VARCHAR(255),

                              approved_by_staff_id   UUID         REFERENCES restaurant_staff(id),
                              approved_at            TIMESTAMP,

                              rejected_by_staff_id   UUID         REFERENCES restaurant_staff(id),
                              rejected_at            TIMESTAMP,

                              seated_by_staff_id     UUID         REFERENCES restaurant_staff(id),
                              seated_at              TIMESTAMP,

                              completed_by_staff_id  UUID         REFERENCES restaurant_staff(id),
                              completed_at           TIMESTAMP,

                              cancelled_by_staff_id  UUID         REFERENCES restaurant_staff(id),
                              cancelled_at           TIMESTAMP,

                              CONSTRAINT chk_reservation_scope
                                  CHECK (scope IN ('TABLE', 'ZONE', 'FLOOR')),
                              CONSTRAINT chk_reservation_status
                                  CHECK (status IN ('PENDING', 'CONFIRMED', 'SEATED', 'COMPLETED', 'CANCELLED', 'NO_SHOW')),
                              CONSTRAINT chk_reservation_source
                                  CHECK (source IN ('ONLINE', 'STAFF')),
                              CONSTRAINT chk_reservation_end_after_start
                                  CHECK (end_time > start_time)
);

CREATE INDEX idx_reservations_restaurant_id      ON reservations(restaurant_id);
CREATE INDEX idx_reservations_table_id           ON reservations(table_id);
CREATE INDEX idx_reservations_floor_id           ON reservations(floor_id);
CREATE INDEX idx_reservations_overlap_lookup     ON reservations(restaurant_id, status, start_time, end_time);
CREATE INDEX idx_reservations_status_start_time  ON reservations(status, start_time);




CREATE TABLE tenants (
                         id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                         restaurant_name  VARCHAR(150) NOT NULL,
                         owner_email      VARCHAR(255) NOT NULL,
                         status           VARCHAR(20)  NOT NULL DEFAULT 'TRIAL',
                         restaurant_id    UUID UNIQUE  REFERENCES restaurant(id),
                         created_at       TIMESTAMP    NOT NULL DEFAULT now(),
                         updated_at       TIMESTAMP    NOT NULL DEFAULT now(),

                         CONSTRAINT chk_tenant_status
                             CHECK (status IN ('TRIAL', 'ACTIVE', 'SUSPENDED', 'CANCELLED'))
);

CREATE TABLE super_admins (
                              id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                              full_name      VARCHAR(255) NOT NULL,
                              email          VARCHAR(255) NOT NULL UNIQUE,
                              password_hash  VARCHAR(255) NOT NULL,
                              role           VARCHAR(20)  NOT NULL,
                              is_active      BOOLEAN      NOT NULL DEFAULT TRUE,
                              created_at     TIMESTAMP    NOT NULL DEFAULT now(),
                              updated_at     TIMESTAMP    NOT NULL DEFAULT now(),

                              CONSTRAINT chk_super_admin_role
                                  CHECK (role IN ('SUPER_ADMIN', 'BILLING_ADMIN', 'SUPPORT_AGENT'))
);

CREATE TABLE subscription_plans (
                                    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                    plan_name      VARCHAR(255)  NOT NULL UNIQUE,
                                    price_monthly  NUMERIC(10,2) NOT NULL,
                                    price_yearly   NUMERIC(10,2) NOT NULL,
                                    max_branches   INT           NOT NULL,
                                    max_tables     INT           NOT NULL
);

CREATE TABLE tenant_subscriptions (
                                      id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                      tenant_id      UUID         NOT NULL REFERENCES tenants(id),
                                      plan_id        UUID         NOT NULL REFERENCES subscription_plans(id),
                                      billing_cycle  VARCHAR(10)  NOT NULL,
                                      expires_at     TIMESTAMP    NOT NULL,
                                      status         VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
                                      created_at     TIMESTAMP    NOT NULL DEFAULT now(),
                                      updated_at     TIMESTAMP    NOT NULL DEFAULT now(),

                                      CONSTRAINT chk_subscription_billing_cycle
                                          CHECK (billing_cycle IN ('MONTHLY', 'YEARLY')),
                                      CONSTRAINT chk_subscription_status
                                          CHECK (status IN ('ACTIVE', 'PAST_DUE', 'EXPIRED'))
);

CREATE INDEX idx_tenant_subscriptions_tenant_status ON tenant_subscriptions(tenant_id, status);
CREATE INDEX idx_tenant_subscriptions_expires_at    ON tenant_subscriptions(expires_at);
CREATE INDEX idx_tenant_subscriptions_plan_id       ON tenant_subscriptions(plan_id);

CREATE TABLE platform_features (
                                   id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                   feature_key  VARCHAR(50) NOT NULL UNIQUE,
                                   description  VARCHAR(255)
);

CREATE TABLE tenant_feature_grants (
                                       id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                       tenant_id   UUID      NOT NULL REFERENCES tenants(id),
                                       feature_id  UUID      NOT NULL REFERENCES platform_features(id),
                                       is_enabled  BOOLEAN   NOT NULL DEFAULT FALSE,
                                       updated_at  TIMESTAMP NOT NULL DEFAULT now(),

                                       CONSTRAINT uq_tenant_feature UNIQUE (tenant_id, feature_id)
);

CREATE INDEX idx_tenant_feature_grants_feature_id ON tenant_feature_grants(feature_id);

CREATE TABLE platform_audit_logs (
                                     id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                     admin_id          UUID        NOT NULL REFERENCES super_admins(id),
                                     target_tenant_id  UUID        REFERENCES tenants(id),
                                     action            VARCHAR(50) NOT NULL,
                                     created_at        TIMESTAMP   NOT NULL DEFAULT now()
);

CREATE INDEX idx_audit_logs_admin  ON platform_audit_logs(admin_id, created_at DESC);
CREATE INDEX idx_audit_logs_tenant ON platform_audit_logs(target_tenant_id, created_at DESC);

CREATE TABLE saas_invoices (
                               id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                               invoice_number   VARCHAR(30)   NOT NULL UNIQUE,
                               tenant_id        UUID          NOT NULL REFERENCES tenants(id),
                               subscription_id  UUID          REFERENCES tenant_subscriptions(id),
                               amount           NUMERIC(10,2) NOT NULL,
                               issued_at        TIMESTAMP     NOT NULL,
                               due_at           TIMESTAMP,
                               status           VARCHAR(20)   NOT NULL DEFAULT 'UNPAID',
                               paid_at          TIMESTAMP,
                               notes            VARCHAR(500),
                               created_at       TIMESTAMP     NOT NULL DEFAULT now(),
                               updated_at       TIMESTAMP     NOT NULL DEFAULT now(),

                               CONSTRAINT chk_invoice_status
                                   CHECK (status IN ('UNPAID', 'PAID', 'OVERDUE', 'CANCELLED'))
);

CREATE INDEX idx_saas_invoices_tenant       ON saas_invoices(tenant_id);
CREATE INDEX idx_saas_invoices_subscription ON saas_invoices(subscription_id);