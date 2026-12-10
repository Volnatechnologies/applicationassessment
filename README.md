# Volna CRM — Multi-Tenant Lead Management API

A production-oriented Spring Boot REST API for multi-tenant CRM lead management with stateless JWT authentication, role-based access control (RBAC), Flyway schema migrations, and PostgreSQL data isolation.

## Tech Stack
- **Java 21** & **Spring Boot** (Web, Data JPA, Security, Validation)
- **PostgreSQL** with **Flyway** versioned SQL migrations
- **JJWT (0.12.6)** for stateless HMAC-SHA256 JWT authentication
- **JUnit 5 & Spring MockMvc** for end-to-end integration testing

## Architecture & Key Design Decisions
- **Tenant Isolation:** Every authenticated JWT carries `userId`, `tenantId`, and `role`. All lead queries, updates, assignments, and deletes are strictly scoped by the caller's `tenantId`.
- **Database-Enforced Integrity:**
  - Composite foreign key `(tenant_id, assigned_user_id) -> users(tenant_id, id)` prevents cross-tenant lead assignment even at the SQL layer.
  - Partial unique index (`uq_leads_tenant_email_active WHERE deleted_at IS NULL`) prevents duplicate active leads per tenant while allowing email reuse after soft deletion.
- **Role-Based Access Control (RBAC):**
  - `USER`, `MANAGER`, and `ADMIN` can create, list/filter, view, and update leads within their tenant.
  - Only `MANAGER` and `ADMIN` can assign/unassign leads (`PATCH /api/v1/leads/{id}/assign`) or soft-delete leads (`DELETE /api/v1/leads/{id}`).

## Local Setup & Running

### 1. Prerequisites
- Java 21 (JDK)
- PostgreSQL 15+ running locally on port `5432`
- Create an empty database named `volna_crm`

### 2. Configuration
Update `src/main/resources/application.properties` or pass environment variables:
- `DB_URL` (default: `jdbc:postgresql://localhost:5432/volna_crm`)
- `DB_USERNAME` (default: `postgres`)
- `DB_PASSWORD` (default: `postgres123`)
- `JWT_SECRET` (Base64-encoded 256-bit key)

### 3. Run Application & Tests
```bash
# Run the application
./mvnw spring-boot:run

# Run integration tests
./mvnw test
```

## Seeded Test Accounts
When starting on an empty database, `DataSeeder` creates two tenants for testing isolation:

| Tenant | Email | Password | Role |
| :--- | :--- | :--- | :--- |
| Acme Corp | `admin@acme.com` | `Password@123` | `ADMIN` |
| Acme Corp | `manager@acme.com` | `Password@123` | `MANAGER` |
| Acme Corp | `user@acme.com` | `Password@123` | `USER` |
| Globex Inc | `admin@globex.com` | `Password@123` | `ADMIN` |

## API Endpoints

| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/auth/login` | Public | Authenticate with email/password and obtain JWT |
| `POST` | `/api/v1/leads` | Authenticated | Create a new lead in caller's tenant |
| `GET` | `/api/v1/leads` | Authenticated | Paginated list with optional `status`, `source`, `assignedUserId`, and `search` filters |
| `GET` | `/api/v1/leads/{id}` | Authenticated | Fetch active lead details by ID |
| `PATCH` | `/api/v1/leads/{id}` | Authenticated | Partially update lead fields or status |
| `PATCH` | `/api/v1/leads/{id}/assign` | `ADMIN`, `MANAGER` | Assign or unassign lead to a user in the same tenant |
| `DELETE` | `/api/v1/leads/{id}` | `ADMIN`, `MANAGER` | Soft-delete a lead (`deleted_at` timestamp) |