-- EstimateAI Phase 1 foundation schema
CREATE EXTENSION IF NOT EXISTS "pgcrypto";
CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE companies (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name            VARCHAR(180) NOT NULL,
    legal_name      VARCHAR(255),
    gstin           VARCHAR(32),
    email           VARCHAR(255),
    phone           VARCHAR(40),
    website         VARCHAR(255),
    branding_name   VARCHAR(180),
    status          VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    deleted_at      TIMESTAMPTZ
);

CREATE INDEX idx_companies_status ON companies (status) WHERE deleted_at IS NULL;

CREATE TABLE users (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id              UUID REFERENCES companies (id),
    email                   VARCHAR(255) NOT NULL,
    password_hash           VARCHAR(255) NOT NULL,
    full_name               VARCHAR(160) NOT NULL,
    phone                   VARCHAR(40),
    email_verified_at       TIMESTAMPTZ,
    status                  VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    last_login_at           TIMESTAMPTZ,
    password_changed_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    token_version           INTEGER NOT NULL DEFAULT 0,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    deleted_at              TIMESTAMPTZ,
    CONSTRAINT uk_users_email UNIQUE (email)
);

CREATE INDEX idx_users_company ON users (company_id) WHERE deleted_at IS NULL;
CREATE INDEX idx_users_status ON users (status) WHERE deleted_at IS NULL;

CREATE TABLE roles (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code        VARCHAR(40) NOT NULL UNIQUE,
    name        VARCHAR(80) NOT NULL,
    description VARCHAR(255),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE user_roles (
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    role_id UUID NOT NULL REFERENCES roles (id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE refresh_tokens (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash      VARCHAR(128) NOT NULL UNIQUE,
    family_id       UUID NOT NULL,
    expires_at      TIMESTAMPTZ NOT NULL,
    revoked_at      TIMESTAMPTZ,
    replaced_by_id  UUID,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    ip_address      VARCHAR(64),
    user_agent      VARCHAR(512)
);

CREATE INDEX idx_refresh_tokens_user ON refresh_tokens (user_id);
CREATE INDEX idx_refresh_tokens_family ON refresh_tokens (family_id);

CREATE TABLE email_verification_tokens (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash  VARCHAR(128) NOT NULL UNIQUE,
    expires_at  TIMESTAMPTZ NOT NULL,
    consumed_at TIMESTAMPTZ,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE password_reset_tokens (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash  VARCHAR(128) NOT NULL UNIQUE,
    expires_at  TIMESTAMPTZ NOT NULL,
    consumed_at TIMESTAMPTZ,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE subscription_plans (
    id                          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code                        VARCHAR(40) NOT NULL UNIQUE,
    name                        VARCHAR(80) NOT NULL,
    description                 TEXT,
    price_monthly               NUMERIC(19, 4) NOT NULL DEFAULT 0,
    currency                    CHAR(3) NOT NULL DEFAULT 'INR',
    comparisons_per_period      INTEGER NOT NULL,
    period                      VARCHAR(16) NOT NULL,
    max_estimates_per_comparison INTEGER NOT NULL,
    advanced_analysis           BOOLEAN NOT NULL DEFAULT FALSE,
    estimate_builder            BOOLEAN NOT NULL DEFAULT FALSE,
    pdf_export                  BOOLEAN NOT NULL DEFAULT FALSE,
    excel_export                BOOLEAN NOT NULL DEFAULT FALSE,
    team_features               BOOLEAN NOT NULL DEFAULT FALSE,
    company_branding            BOOLEAN NOT NULL DEFAULT FALSE,
    advanced_analytics          BOOLEAN NOT NULL DEFAULT FALSE,
    active                      BOOLEAN NOT NULL DEFAULT TRUE,
    sort_order                  INTEGER NOT NULL DEFAULT 0,
    created_at                  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at                  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE subscriptions (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id             UUID NOT NULL REFERENCES users (id),
    company_id          UUID REFERENCES companies (id),
    plan_id             UUID NOT NULL REFERENCES subscription_plans (id),
    status              VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    current_period_start TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    current_period_end  TIMESTAMPTZ,
    cancel_at_period_end BOOLEAN NOT NULL DEFAULT FALSE,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_subscriptions_user UNIQUE (user_id)
);

CREATE INDEX idx_subscriptions_plan ON subscriptions (plan_id);
CREATE INDEX idx_subscriptions_status ON subscriptions (status);

CREATE TABLE credit_wallets (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         UUID NOT NULL UNIQUE REFERENCES users (id),
    company_id      UUID REFERENCES companies (id),
    balance         INTEGER NOT NULL DEFAULT 0 CHECK (balance >= 0),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE credit_transactions (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    wallet_id       UUID NOT NULL REFERENCES credit_wallets (id),
    user_id         UUID NOT NULL REFERENCES users (id),
    type            VARCHAR(40) NOT NULL,
    amount          INTEGER NOT NULL,
    balance_after   INTEGER NOT NULL,
    reference_type  VARCHAR(64),
    reference_id    UUID,
    notes           VARCHAR(500),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_credit_tx_wallet ON credit_transactions (wallet_id, created_at DESC);
CREATE INDEX idx_credit_tx_user ON credit_transactions (user_id, created_at DESC);

CREATE TABLE audit_logs (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_user_id   UUID REFERENCES users (id),
    company_id      UUID REFERENCES companies (id),
    action          VARCHAR(80) NOT NULL,
    resource_type   VARCHAR(80),
    resource_id     VARCHAR(80),
    ip_address      VARCHAR(64),
    user_agent      VARCHAR(512),
    metadata        JSONB,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_audit_actor ON audit_logs (actor_user_id, created_at DESC);
CREATE INDEX idx_audit_action ON audit_logs (action, created_at DESC);
CREATE INDEX idx_audit_company ON audit_logs (company_id, created_at DESC);

CREATE TABLE scoring_weight_versions (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    version_code    VARCHAR(40) NOT NULL UNIQUE,
    price_weight            NUMERIC(5, 4) NOT NULL,
    specifications_weight   NUMERIC(5, 4) NOT NULL,
    quantity_weight         NUMERIC(5, 4) NOT NULL,
    warranty_weight         NUMERIC(5, 4) NOT NULL,
    support_weight          NUMERIC(5, 4) NOT NULL,
    payment_terms_weight    NUMERIC(5, 4) NOT NULL,
    delivery_weight         NUMERIC(5, 4) NOT NULL,
    active          BOOLEAN NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
