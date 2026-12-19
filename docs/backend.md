# Backend

Spring Boot 3.3 / Java 17 Maven service.

## Setup

PostgreSQL 16 with pgvector and Redis 7 are required.

```bash
cd backend
cp .env.example .env
export $(grep -v '^#' .env | xargs)
mvn spring-boot:run
```

Flyway migrations run on startup (`src/main/resources/db/migration`).

Hibernate `ddl-auto` is `validate`. Schema changes go through Flyway only.

## Auth

- `POST /api/v1/auth/register`
- `POST /api/v1/auth/login`
- `POST /api/v1/auth/refresh`
- `POST /api/v1/auth/logout`
- `POST /api/v1/auth/verify-email`
- `POST /api/v1/auth/forgot-password`
- `POST /api/v1/auth/reset-password`
- `POST /api/v1/auth/change-password`

Passwords are BCrypt (strength 12). Refresh tokens are SHA-256 hashed, family-tracked, and revoked on reuse.

## Tests

```bash
mvn test
```
