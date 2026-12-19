# Database

PostgreSQL is the source of truth. Phase 1 tables:

- `users`, `roles`, `user_roles`, `companies`
- `refresh_tokens`, `email_verification_tokens`, `password_reset_tokens`
- `subscription_plans`, `subscriptions`
- `credit_wallets`, `credit_transactions`
- `audit_logs`
- `scoring_weight_versions`

UUIDs, foreign keys, uniqueness on email, soft-delete columns on users/companies, and monetary `NUMERIC(19,4)` for plan prices.

Plan limits live in `subscription_plans` and are seeded (FREE, STARTER, PROFESSIONAL, BUSINESS). They are not hard-coded in the frontend.

Migrations: Flyway `V1__init.sql`, `V2__seed_roles_plans.sql`.
