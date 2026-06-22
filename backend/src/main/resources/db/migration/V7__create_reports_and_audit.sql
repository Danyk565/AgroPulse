-- Reports table
CREATE TABLE reports (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    field_id    UUID NOT NULL REFERENCES fields(id),
    crop_id     UUID NOT NULL REFERENCES crops(id),
    forecast_id UUID REFERENCES yield_forecasts(id),
    generated_at TIMESTAMP NOT NULL DEFAULT now(),
    summary     TEXT,
    risk_level  VARCHAR(50),
    created_at  TIMESTAMP NOT NULL DEFAULT now()
);

-- Audit records table
CREATE TABLE audit_records (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID REFERENCES users(id),
    action_type VARCHAR(100) NOT NULL,
    entity_type VARCHAR(100) NOT NULL,
    entity_id   UUID,
    occurred_at TIMESTAMP NOT NULL DEFAULT now(),
    result      VARCHAR(50) NOT NULL DEFAULT 'SUCCESS',
    details     JSONB,
    CONSTRAINT chk_audit_result CHECK (result IN ('SUCCESS', 'FAILURE'))
);

-- Indexes
CREATE INDEX idx_reports_field ON reports(field_id);
CREATE INDEX idx_audit_user ON audit_records(user_id);
CREATE INDEX idx_audit_occurred ON audit_records(occurred_at DESC);
CREATE INDEX idx_audit_entity ON audit_records(entity_type, entity_id);
