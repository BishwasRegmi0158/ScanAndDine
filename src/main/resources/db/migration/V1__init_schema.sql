-- ---------- restaurant ----------
CREATE TABLE restaurant (
                            id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                            name VARCHAR(150) NOT NULL,
                            address VARCHAR(255),
                            status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
                            phone VARCHAR(20),
                            has_wifi BOOLEAN NOT NULL DEFAULT FALSE,
                            has_parking BOOLEAN NOT NULL DEFAULT FALSE,
                            created_at TIMESTAMP NOT NULL DEFAULT now(),
                            updated_at TIMESTAMP NOT NULL DEFAULT now()
);

-- ---------- restaurant_staff ----------
CREATE TABLE restaurant_staff (
                                  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                  restaurant_id UUID NOT NULL REFERENCES restaurant(id) ON DELETE CASCADE,
                                  name VARCHAR(100),
                                  email VARCHAR(150) NOT NULL UNIQUE,
                                  password VARCHAR(255),
                                  role VARCHAR(20) NOT NULL,
                                  status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
                                  created_at TIMESTAMP NOT NULL DEFAULT now(),
                                  updated_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX idx_staff_restaurant_id ON restaurant_staff(restaurant_id);

-- ---------- verification_token ----------
CREATE TABLE verification_token (
                                    id UUID PRIMARY KEY,
                                    token_hash VARCHAR(255) NOT NULL UNIQUE,
                                    type VARCHAR(50) NOT NULL,
                                    staff_id UUID NOT NULL REFERENCES restaurant_staff(id) ON DELETE CASCADE,
                                    expires_at TIMESTAMP NOT NULL,
                                    used BOOLEAN NOT NULL DEFAULT FALSE,
                                    created_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX idx_verification_token_staff_type ON verification_token(staff_id, type);

-- ---------- refresh_token ----------
CREATE TABLE refresh_token (
                               id UUID PRIMARY KEY,
                               token_hash VARCHAR(512) NOT NULL UNIQUE,
                               staff_id UUID NOT NULL REFERENCES restaurant_staff(id) ON DELETE CASCADE,
                               expires_at TIMESTAMP NOT NULL,
                               revoked BOOLEAN NOT NULL DEFAULT FALSE,
                               created_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX idx_refresh_token_staff_id ON refresh_token(staff_id);

-- ---------- restaurant_settings ----------
CREATE TABLE restaurant_settings (
                                     restaurant_id UUID PRIMARY KEY REFERENCES restaurant(id),
                                     pan_vat_number VARCHAR(20),
                                     service_charge_rate NUMERIC(5,2) NOT NULL DEFAULT 10.00,
                                     currency_code VARCHAR(3) NOT NULL DEFAULT 'NPR',
                                     is_ird_approved BOOLEAN NOT NULL DEFAULT FALSE,
                                     thermal_paper_size VARCHAR(10) NOT NULL DEFAULT 'MM_80',
                                     created_at TIMESTAMP NOT NULL,
                                     updated_at TIMESTAMP NOT NULL
);

-- ---------- floors ----------
CREATE TABLE floors (
                        id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                        restaurant_id UUID NOT NULL REFERENCES restaurant(id),
                        name VARCHAR(100) NOT NULL,
                        is_active BOOLEAN NOT NULL DEFAULT TRUE,
                        created_at TIMESTAMP NOT NULL,
                        updated_at TIMESTAMP NOT NULL
);

CREATE INDEX idx_floors_restaurant_id ON floors(restaurant_id);

-- ---------- restaurant_tables ----------
CREATE TABLE restaurant_tables (
                                   id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                   restaurant_id UUID NOT NULL REFERENCES restaurant(id),
                                   floor_id UUID NOT NULL REFERENCES floors(id),
                                   table_number VARCHAR(20) NOT NULL,
                                   label VARCHAR(100),
                                   zone VARCHAR(20) NOT NULL,
                                   status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE',
                                   capacity INT NOT NULL DEFAULT 2,
                                   qr_token VARCHAR(64) NOT NULL UNIQUE,
                                   qr_code_url TEXT,
                                   has_candle_light BOOLEAN NOT NULL DEFAULT FALSE,
                                   has_tv BOOLEAN NOT NULL DEFAULT FALSE,
                                   is_active BOOLEAN NOT NULL DEFAULT TRUE,
                                   created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                   updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                   CONSTRAINT chk_table_zone
                                       CHECK (zone IN ('HALL', 'CABIN', 'PRIVATE_ROOM', 'SOFA', 'BAR_COUNTER', 'OUTDOOR')),
    CONSTRAINT chk_table_status
        CHECK (status IN ('AVAILABLE', 'OCCUPIED', 'RESERVED', 'NEEDS_CLEARING')),
    CONSTRAINT uq_restaurant_table_number
        UNIQUE (restaurant_id, table_number)
);

CREATE INDEX idx_restaurant_tables_restaurant_id ON restaurant_tables(restaurant_id);
CREATE INDEX idx_restaurant_tables_restaurant_zone ON restaurant_tables(restaurant_id, zone);
CREATE INDEX idx_restaurant_tables_floor_id ON restaurant_tables(floor_id);

-- ---------- table_assignments ----------
CREATE TABLE table_assignments (
                                   id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                   restaurant_id UUID NOT NULL REFERENCES restaurant(id),
                                   table_id UUID NOT NULL REFERENCES restaurant_tables(id),
                                   staff_id UUID NOT NULL REFERENCES restaurant_staff(id),
                                   assigned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                   unassigned_at TIMESTAMP NULL
);


CREATE UNIQUE INDEX uq_active_assignment_per_table
    ON table_assignments (table_id)
    WHERE unassigned_at IS NULL;

CREATE INDEX idx_table_assignments_staff_active
    ON table_assignments (staff_id)
    WHERE unassigned_at IS NULL;

CREATE INDEX idx_table_assignments_restaurant_active
    ON table_assignments (restaurant_id)
    WHERE unassigned_at IS NULL;

-- ---------- menu_categories ----------
CREATE TABLE menu_categories (
                                 id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                 restaurant_id UUID NOT NULL REFERENCES restaurant(id),
                                 name VARCHAR(120) NOT NULL,
                                 sort_order INT NOT NULL DEFAULT 1,
                                 active BOOLEAN NOT NULL DEFAULT TRUE,
                                 created_at TIMESTAMP,
                                 updated_at TIMESTAMP
);

CREATE INDEX idx_menu_categories_restaurant_active ON menu_categories(restaurant_id, active);

-- ---------- menu_items ----------
CREATE TABLE menu_items (
                            id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                            category_id UUID NOT NULL REFERENCES menu_categories(id),
                            restaurant_id UUID NOT NULL REFERENCES restaurant(id),
                            name VARCHAR(120) NOT NULL,
                            description TEXT,
                            price BIGINT NOT NULL,
                            available BOOLEAN NOT NULL DEFAULT TRUE,
                            low_stock_flagged_at TIMESTAMP,
                            flagged_by_staff_id UUID,
                            image_url VARCHAR(255),
                            sort_order INT NOT NULL DEFAULT 0,
                            active BOOLEAN NOT NULL DEFAULT TRUE,
                            created_at TIMESTAMP,
                            updated_at TIMESTAMP
);

CREATE INDEX idx_menu_items_restaurant_active ON menu_items(restaurant_id, active);
CREATE INDEX idx_menu_items_category_id ON menu_items(category_id);

-- ---------- tenants ----------
CREATE TABLE tenants (
                         id UUID PRIMARY KEY,
                         restaurant_name VARCHAR(150) NOT NULL,
                         owner_email VARCHAR(255) NOT NULL,
                         status VARCHAR(20) NOT NULL DEFAULT 'TRIAL'
                             CHECK (status IN ('TRIAL', 'ACTIVE', 'SUSPENDED', 'CANCELLED')),
                         restaurant_id UUID UNIQUE REFERENCES restaurant(id),
                         created_at TIMESTAMP NOT NULL,
                         updated_at TIMESTAMP NOT NULL
);

-- ---------- super_admins ----------
CREATE TABLE super_admins (
                              id UUID PRIMARY KEY,
                              full_name VARCHAR(150) NOT NULL,
                              email VARCHAR(255) NOT NULL UNIQUE,
                              password_hash VARCHAR(255) NOT NULL,
                              role VARCHAR(20) NOT NULL
                                  CHECK (role IN ('SUPER_ADMIN', 'BILLING_ADMIN', 'SUPPORT_AGENT')),
                              is_active BOOLEAN NOT NULL DEFAULT TRUE,
                              created_at TIMESTAMP NOT NULL,
                              updated_at TIMESTAMP NOT NULL
);

-- ---------- subscription_plans ----------
CREATE TABLE subscription_plans (
                                    id UUID PRIMARY KEY,
                                    plan_name VARCHAR(100) NOT NULL UNIQUE,
                                    price_monthly NUMERIC(10,2) NOT NULL,
                                    price_yearly NUMERIC(10,2) NOT NULL,
                                    max_branches INT NOT NULL,
                                    max_tables INT NOT NULL
);

-- ---------- tenant_subscriptions ----------
CREATE TABLE tenant_subscriptions (
                                      id UUID PRIMARY KEY,
                                      tenant_id UUID NOT NULL REFERENCES tenants(id),
                                      plan_id UUID NOT NULL REFERENCES subscription_plans(id),
                                      billing_cycle VARCHAR(10) NOT NULL
                                          CHECK (billing_cycle IN ('MONTHLY', 'YEARLY')),
                                      expires_at TIMESTAMP NOT NULL,
                                      status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
                                          CHECK (status IN ('ACTIVE', 'PAST_DUE', 'EXPIRED')),
                                      created_at TIMESTAMP NOT NULL,
                                      updated_at TIMESTAMP NOT NULL
);

CREATE INDEX idx_tenant_subscriptions_tenant_status ON tenant_subscriptions(tenant_id, status);
CREATE INDEX idx_tenant_subscriptions_expires_at ON tenant_subscriptions(expires_at);

-- ---------- orders ----------
CREATE TABLE orders (
                        id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                        order_ref VARCHAR(30) NOT NULL,
                        restaurant_id UUID NOT NULL REFERENCES restaurant(id),
                        table_id UUID REFERENCES restaurant_tables(id),
                        order_type VARCHAR(20) NOT NULL,
                        delivery_address TEXT,
                        delivery_phone VARCHAR(20),
                        source VARCHAR(20) NOT NULL,
                        status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
                        billing_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
                        total BIGINT NOT NULL DEFAULT 0,
                        note TEXT,
                        cancellation_reason TEXT,
                        kot_code VARCHAR(64),
                        pending_addon_kot BOOLEAN NOT NULL DEFAULT FALSE,
                        pending_addon_kot_payload TEXT,
                        printed BOOLEAN NOT NULL DEFAULT FALSE,
                        print_error TEXT,
                        print_method VARCHAR(30),
                        printer VARCHAR(100),
                        placed_at TIMESTAMP NOT NULL,
                        created_at TIMESTAMP,
                        updated_at TIMESTAMP
);

CREATE INDEX idx_orders_restaurant_id ON orders(restaurant_id);
CREATE INDEX idx_orders_table_id ON orders(table_id);
CREATE INDEX idx_orders_restaurant_status ON orders(restaurant_id, status);

-- @ElementCollection List<String> labels on Order
CREATE TABLE order_labels (
                              order_id UUID NOT NULL REFERENCES orders(id),
                              label VARCHAR(255)
);

CREATE INDEX idx_order_labels_order_id ON order_labels(order_id);

-- ---------- order_items ----------
CREATE TABLE order_items (
                             id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                             order_id UUID NOT NULL REFERENCES orders(id),
                             menu_item_id UUID NOT NULL REFERENCES menu_items(id),
                             name VARCHAR(120) NOT NULL,
                             qty INT NOT NULL DEFAULT 1,
                             price BIGINT,
                             kot_item_key VARCHAR(64),
                             kitchen_status VARCHAR(20) NOT NULL DEFAULT 'QUEUED',
                             kot_kind VARCHAR(20) NOT NULL DEFAULT 'NEW',
                             created_at TIMESTAMP,
                             updated_at TIMESTAMP
);

CREATE INDEX idx_order_items_order_id ON order_items(order_id);

-- ---------- order_status_history ----------
CREATE TABLE order_status_history (
                                      id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                      order_id UUID NOT NULL REFERENCES orders(id),
                                      from_status VARCHAR(20),
                                      to_status VARCHAR(20) NOT NULL,
                                      changed_at TIMESTAMP NOT NULL,
                                      changed_by VARCHAR(64) NOT NULL
);

CREATE INDEX idx_order_status_history_order_id ON order_status_history(order_id);

-- ---------- platform_features ----------
CREATE TABLE platform_features (
                                   id UUID PRIMARY KEY,
                                   feature_key VARCHAR(50) NOT NULL UNIQUE,
                                   description VARCHAR(255)
);

-- ---------- tenant_feature_grants ----------
CREATE TABLE tenant_feature_grants (
                                       id UUID PRIMARY KEY,
                                       tenant_id UUID NOT NULL REFERENCES tenants(id),
                                       feature_id UUID NOT NULL REFERENCES platform_features(id),
                                       is_enabled BOOLEAN NOT NULL DEFAULT FALSE,
                                       updated_at TIMESTAMP NOT NULL,
                                       CONSTRAINT uq_tenant_feature UNIQUE (tenant_id, feature_id)
);

-- ---------- platform_audit_logs ----------
CREATE TABLE platform_audit_logs (
                                     id UUID PRIMARY KEY,
                                     admin_id UUID NOT NULL REFERENCES super_admins(id),
                                     target_tenant_id UUID REFERENCES tenants(id),
                                     action VARCHAR(50) NOT NULL,
                                     created_at TIMESTAMP NOT NULL
);

CREATE INDEX idx_audit_logs_admin ON platform_audit_logs(admin_id, created_at DESC);
CREATE INDEX idx_audit_logs_tenant ON platform_audit_logs(target_tenant_id, created_at DESC);

-- ---------- saas_invoices ----------
CREATE TABLE saas_invoices (
                               id UUID PRIMARY KEY,
                               invoice_number VARCHAR(30) NOT NULL UNIQUE,
                               tenant_id UUID NOT NULL REFERENCES tenants(id),
                               subscription_id UUID REFERENCES tenant_subscriptions(id),
                               amount NUMERIC(10,2) NOT NULL,
                               issued_at TIMESTAMP NOT NULL,
                               due_at TIMESTAMP,
                               status VARCHAR(20) NOT NULL DEFAULT 'UNPAID'
                                   CHECK (status IN ('UNPAID', 'PAID', 'OVERDUE', 'CANCELLED')),
                               paid_at TIMESTAMP,
                               notes VARCHAR(500),
                               created_at TIMESTAMP NOT NULL,
                               updated_at TIMESTAMP NOT NULL
);

CREATE INDEX idx_saas_invoices_tenant ON saas_invoices(tenant_id);