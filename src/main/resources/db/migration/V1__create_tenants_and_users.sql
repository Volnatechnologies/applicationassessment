CREATE TABLE tenants (
                         id UUID PRIMARY KEY,
                         name VARCHAR(160) NOT NULL,
                         created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE users (
                       id UUID PRIMARY KEY,
                       tenant_id UUID NOT NULL REFERENCES tenants(id),
                       email VARCHAR(254) NOT NULL,
                       password_hash VARCHAR(255) NOT NULL,
                       role VARCHAR(24) NOT NULL CHECK (role IN ('ADMIN', 'MANAGER', 'USER')),
                       active BOOLEAN NOT NULL DEFAULT TRUE,
                       created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                       CONSTRAINT uq_users_tenant_id_id UNIQUE (tenant_id, id)
);

CREATE UNIQUE INDEX uq_users_tenant_email ON users (tenant_id, lower(email));