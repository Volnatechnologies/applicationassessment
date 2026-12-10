CREATE UNIQUE INDEX uq_leads_tenant_email_active
    ON leads (tenant_id, lower(email))
    WHERE deleted_at IS NULL;