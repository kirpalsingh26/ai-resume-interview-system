# Architecture

EstimateAI is a three-module SaaS:

```
User → Next.js frontend → HTTPS REST → Spring Boot backend
                                      ├── PostgreSQL (+ pgvector)
                                      ├── Redis
                                      ├── Object storage (Phase 2)
                                      └── Internal authenticated API → FastAPI AI service
```

## Responsibility boundaries

- **Frontend** owns UX only. It never enforces credits, plan limits, or payment success.
- **Backend** is the system of record for users, companies, subscriptions, credits, files metadata, audit logs, and AI job orchestration.
- **AI model service** owns extraction, matching, analysis, generation, embeddings, and training. It does not own auth or billing.

## Phase 1 delivered

- Multi-tenant user and company records
- JWT access tokens + rotating refresh cookies
- Email verification and password reset (hashed tokens)
- Database-seeded subscription plans and zero-balance credit wallets
- Dashboard API reading live plan/credit data
- Structured logs with request IDs
- `/health` and `/ready`

Later phases add document processing, comparison engines, Razorpay, estimate builder, and model training without changing this split.
