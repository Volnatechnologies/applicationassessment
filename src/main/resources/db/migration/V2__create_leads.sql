CREATE TABLE leads (
                       id UUID PRIMARY KEY,
                       tenant_id UUID NOT NULL REFERENCES tenants(id),
                       full_name VARCHAR(160) NOT NULL,
                       email VARCHAR(254) NOT NULL,
                       phone VARCHAR(32),
                       company_name VARCHAR(160),
                       source VARCHAR(32) NOT NULL CHECK (source IN ('WEBSITE', 'REFERRAL', 'LINKEDIN', 'COLD_OUTREACH', 'EVENT', 'OTHER')),
                       status VARCHAR(24) NOT NULL CHECK (status IN ('NEW', 'CONTACTED', 'QUALIFIED', 'UNQUALIFIED')),
                       assigned_user_id UUID,
                       notes TEXT,
                       created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                       updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                       deleted_at TIMESTAMPTZ,
                       CONSTRAINT fk_leads_assigned_same_tenant
                           FOREIGN KEY (tenant_id, assigned_user_id)
                               REFERENCES users (tenant_id, id)
);

CREATE INDEX idx_leads_tenant_status_created ON leads (tenant_id, status, created_at DESC);
CREATE INDEX idx_leads_tenant_source_created ON leads (tenant_id, source, created_at DESC);
CREATE INDEX idx_leads_tenant_assigned_user ON leads (tenant_id, assigned_user_id);