# Security

- Spring Security, stateless JWT, RBAC (`USER`, `BUSINESS_USER`, `ADMIN`, `SUPER_ADMIN`)
- BCrypt passwords; no plaintext storage
- Refresh token rotation and reuse detection
- Verification and reset tokens stored as SHA-256 hashes
- CORS allowlist, rate limiting (Redis when available)
- Request IDs, audit log on register/login/password change
- Secrets only via environment variables
- AI service called with an internal token, never from the browser
- Super admin bootstrap uses `BOOTSTRAP_SUPER_ADMIN_EMAIL` / `BOOTSTRAP_SUPER_ADMIN_PASSWORD` (optional)

File upload hardening and signed object-storage URLs arrive with Phase 2.
