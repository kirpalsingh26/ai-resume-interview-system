# API

Base path: `/api/v1`

Success:

```json
{ "success": true, "data": {} }
```

Error:

```json
{
  "success": false,
  "error": { "code": "WEEKLY_LIMIT_EXCEEDED", "message": "...", "details": {} },
  "timestamp": "2026-08-23T00:00:00Z"
}
```

## Phase 1 endpoints

| Method | Path | Auth |
| --- | --- | --- |
| POST | `/api/v1/auth/register` | public |
| POST | `/api/v1/auth/login` | public |
| POST | `/api/v1/auth/refresh` | cookie |
| POST | `/api/v1/auth/logout` | public/cookie |
| POST | `/api/v1/auth/verify-email` | public |
| POST | `/api/v1/auth/resend-verification` | public |
| POST | `/api/v1/auth/forgot-password` | public |
| POST | `/api/v1/auth/reset-password` | public |
| POST | `/api/v1/auth/change-password` | user |
| GET | `/api/v1/users/me` | user |
| GET | `/api/v1/companies/me` | user |
| PUT | `/api/v1/companies/me` | user |
| GET | `/api/v1/dashboard` | user |
| GET | `/api/v1/subscriptions/plans` | public |
| GET | `/health` | public |
| GET | `/ready` | public |
