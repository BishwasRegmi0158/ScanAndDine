-- ============ tenants ============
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

-- ============ super_admins ============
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

-- ============ subscription_plans ============
CREATE TABLE subscription_plans (
                                    id UUID PRIMARY KEY,
                                    plan_name VARCHAR(100) NOT NULL UNIQUE,
                                    price_monthly NUMERIC(10,2) NOT NULL,
                                    price_yearly NUMERIC(10,2) NOT NULL,
                                    max_branches INT NOT NULL,
                                    max_tables INT NOT NULL
);

-- ============ tenant_subscriptions ============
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

-- ============ platform_features ============
CREATE TABLE platform_features (
                                   id UUID PRIMARY KEY,
                                   feature_key VARCHAR(50) NOT NULL UNIQUE,
                                   description VARCHAR(255)
);

-- ============ tenant_feature_grants ============
CREATE TABLE tenant_feature_grants (
                                       id UUID PRIMARY KEY,
                                       tenant_id UUID NOT NULL REFERENCES tenants(id),
                                       feature_id UUID NOT NULL REFERENCES platform_features(id),
                                       is_enabled BOOLEAN NOT NULL DEFAULT FALSE,
                                       updated_at TIMESTAMP NOT NULL,
                                       CONSTRAINT uq_tenant_feature UNIQUE (tenant_id, feature_id)
);

-- ============ platform_audit_logs ============
CREATE TABLE platform_audit_logs (
                                     id UUID PRIMARY KEY,
                                     admin_id UUID NOT NULL REFERENCES super_admins(id),
                                     target_tenant_id UUID REFERENCES tenants(id),
                                     action VARCHAR(50) NOT NULL,
                                     created_at TIMESTAMP NOT NULL
);
CREATE INDEX idx_audit_logs_admin ON platform_audit_logs(admin_id, created_at DESC);
CREATE INDEX idx_audit_logs_tenant ON platform_audit_logs(target_tenant_id, created_at DESC);

-- ============ saas_invoices ============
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