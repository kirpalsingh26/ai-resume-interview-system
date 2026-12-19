CREATE TABLE credit_cost_configs (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    estimate_count  INTEGER NOT NULL UNIQUE,
    credits         INTEGER NOT NULL,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO credit_cost_configs (estimate_count, credits) VALUES
    (2, 5), (3, 8), (4, 12), (5, 16), (6, 20);

CREATE TABLE estimate_documents (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         UUID NOT NULL REFERENCES users (id),
    company_id      UUID REFERENCES companies (id),
    original_filename VARCHAR(255) NOT NULL,
    content_type    VARCHAR(120) NOT NULL,
    extension       VARCHAR(16) NOT NULL,
    size_bytes      BIGINT NOT NULL,
    storage_key     VARCHAR(512) NOT NULL,
    checksum_sha256 VARCHAR(64) NOT NULL,
    status          VARCHAR(32) NOT NULL DEFAULT 'STORED',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    deleted_at      TIMESTAMPTZ
);

CREATE INDEX idx_estimate_documents_user ON estimate_documents (user_id, created_at DESC);

CREATE TABLE estimates (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         UUID NOT NULL REFERENCES users (id),
    company_id      UUID REFERENCES companies (id),
    document_id     UUID REFERENCES estimate_documents (id),
    source          VARCHAR(32) NOT NULL DEFAULT 'UPLOAD',
    title           VARCHAR(255) NOT NULL,
    vendor_name     VARCHAR(255),
    estimate_number VARCHAR(80),
    currency        CHAR(3) NOT NULL DEFAULT 'INR',
    quoted_total    NUMERIC(19, 4),
    real_cost       NUMERIC(19, 4),
    payload         JSONB NOT NULL DEFAULT '{}'::jsonb,
    status          VARCHAR(32) NOT NULL DEFAULT 'DRAFT',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    deleted_at      TIMESTAMPTZ
);

CREATE INDEX idx_estimates_user ON estimates (user_id, created_at DESC);

CREATE TABLE estimate_items (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    estimate_id     UUID NOT NULL REFERENCES estimates (id) ON DELETE CASCADE,
    line_index      INTEGER NOT NULL,
    name            VARCHAR(500) NOT NULL,
    description     TEXT,
    quantity        NUMERIC(19, 4),
    unit            VARCHAR(40),
    unit_price      NUMERIC(19, 4),
    tax_amount      NUMERIC(19, 4),
    line_total      NUMERIC(19, 4),
    original_name   VARCHAR(500),
    normalized_name VARCHAR(500),
    attributes      JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE estimate_extractions (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    estimate_id         UUID NOT NULL REFERENCES estimates (id) ON DELETE CASCADE,
    document_id         UUID REFERENCES estimate_documents (id),
    raw_text            TEXT,
    extracted_payload   JSONB NOT NULL,
    field_confidences   JSONB NOT NULL DEFAULT '[]'::jsonb,
    model_name          VARCHAR(80) NOT NULL,
    model_version       VARCHAR(80) NOT NULL,
    adapter_version     VARCHAR(80),
    prompt_version      VARCHAR(80),
    dataset_version     VARCHAR(80),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE estimate_feedback (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id             UUID NOT NULL REFERENCES users (id),
    estimate_id         UUID REFERENCES estimates (id),
    field_path          VARCHAR(255) NOT NULL,
    original_prediction TEXT,
    corrected_value     TEXT,
    model_version       VARCHAR(80),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE comparison_sessions (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id             UUID NOT NULL REFERENCES users (id),
    company_id          UUID REFERENCES companies (id),
    title               VARCHAR(255) NOT NULL,
    status              VARCHAR(32) NOT NULL DEFAULT 'QUEUED',
    progress_step       VARCHAR(80),
    estimate_count      INTEGER NOT NULL,
    credits_charged     INTEGER NOT NULL DEFAULT 0,
    quota_used          BOOLEAN NOT NULL DEFAULT FALSE,
    scoring_version     VARCHAR(40),
    analysis_payload    JSONB NOT NULL DEFAULT '{}'::jsonb,
    error_message       TEXT,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    deleted_at          TIMESTAMPTZ
);

CREATE INDEX idx_comparisons_user ON comparison_sessions (user_id, created_at DESC);
CREATE INDEX idx_comparisons_user_week ON comparison_sessions (user_id, created_at);

CREATE TABLE comparison_estimates (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    session_id          UUID NOT NULL REFERENCES comparison_sessions (id) ON DELETE CASCADE,
    estimate_id         UUID REFERENCES estimates (id),
    document_id         UUID REFERENCES estimate_documents (id),
    sort_order          INTEGER NOT NULL,
    UNIQUE (session_id, estimate_id)
);

CREATE TABLE ai_usage (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id             UUID REFERENCES users (id),
    request_type        VARCHAR(64) NOT NULL,
    provider            VARCHAR(64) NOT NULL,
    model               VARCHAR(80) NOT NULL,
    input_tokens        INTEGER,
    output_tokens       INTEGER,
    total_tokens        INTEGER,
    estimated_cost      NUMERIC(19, 6),
    latency_ms          INTEGER,
    status              VARCHAR(32) NOT NULL,
    comparison_id       UUID REFERENCES comparison_sessions (id),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_ai_usage_created ON ai_usage (created_at DESC);
CREATE INDEX idx_ai_usage_user ON ai_usage (user_id, created_at DESC);

CREATE TABLE generated_estimates (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         UUID NOT NULL REFERENCES users (id),
    company_id      UUID REFERENCES companies (id),
    estimate_id     UUID NOT NULL REFERENCES estimates (id),
    prompt          TEXT NOT NULL,
    mode            VARCHAR(32) NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE estimate_templates (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         UUID REFERENCES users (id),
    company_id      UUID REFERENCES companies (id),
    name            VARCHAR(180) NOT NULL,
    payload         JSONB NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE datasets (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         UUID NOT NULL REFERENCES users (id),
    company_id      UUID REFERENCES companies (id),
    name            VARCHAR(180) NOT NULL,
    status          VARCHAR(32) NOT NULL DEFAULT 'DRAFT',
    column_map      JSONB,
    row_count       INTEGER NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE dataset_files (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    dataset_id      UUID NOT NULL REFERENCES datasets (id) ON DELETE CASCADE,
    document_id     UUID NOT NULL REFERENCES estimate_documents (id),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE dataset_rows (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    dataset_id      UUID NOT NULL REFERENCES datasets (id) ON DELETE CASCADE,
    row_index       INTEGER NOT NULL,
    payload         JSONB NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_dataset_rows_dataset ON dataset_rows (dataset_id, row_index);

CREATE TABLE notifications (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         UUID NOT NULL REFERENCES users (id),
    title           VARCHAR(180) NOT NULL,
    body            TEXT NOT NULL,
    read_at         TIMESTAMPTZ,
    resource_type   VARCHAR(80),
    resource_id     UUID,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE razorpay_orders (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id             UUID NOT NULL REFERENCES users (id),
    razorpay_order_id   VARCHAR(80) NOT NULL UNIQUE,
    purpose             VARCHAR(40) NOT NULL,
    amount              NUMERIC(19, 4) NOT NULL,
    currency            CHAR(3) NOT NULL DEFAULT 'INR',
    status              VARCHAR(32) NOT NULL DEFAULT 'CREATED',
    plan_code           VARCHAR(40),
    credits             INTEGER,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE payments (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id             UUID NOT NULL REFERENCES users (id),
    razorpay_order_id   UUID REFERENCES razorpay_orders (id),
    razorpay_payment_id VARCHAR(80),
    amount              NUMERIC(19, 4) NOT NULL,
    currency            CHAR(3) NOT NULL DEFAULT 'INR',
    status              VARCHAR(32) NOT NULL,
    purpose             VARCHAR(40) NOT NULL,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE razorpay_webhooks (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    event_id        VARCHAR(120) UNIQUE,
    event_type      VARCHAR(80) NOT NULL,
    payload         JSONB NOT NULL,
    processed_at    TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
