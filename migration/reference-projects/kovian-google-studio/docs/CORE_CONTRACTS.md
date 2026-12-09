# KOVIAN Core Contracts

The shared platform exposes contracts, not direct database coupling.

Core domains:
- Identity and organizations
- Authorization and permissions
- Notifications
- Search
- Files
- Automation
- Audit
- Feature flags

Every domain service remains authoritative for its own records. Core contracts are versioned and backward-compatible where possible.

## Security rules

- owner/organization scope is mandatory
- service-to-service calls require authenticated identity
- least privilege
- sensitive operations require explicit authorization
- AI tools call application services only
- no cross-product direct database access
