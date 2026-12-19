# EstimateAI

Production-oriented SaaS for **AI Estimate Analyzer** and **AI Estimate Builder**.

The repository is split into three independently deployable modules:

| Module | Stack | Responsibility |
| --- | --- | --- |
| `frontend/` | Next.js, TypeScript, Tailwind | UX, forms, visualization, API client |
| `backend/` | Java 17, Spring Boot 3, PostgreSQL, Redis | Auth, tenancy, billing authority, orchestration |
| `aimodel/` | Python 3.11, FastAPI | Document AI, matching, RAG, training |

## Current status

**Phase 1 — Foundation is implemented.** Users can register, verify email, sign in, manage a company, and open a live dashboard backed by database-driven plans and credit wallets. Comparison, extraction, Razorpay, and model training are intentionally not faked; they follow in later phases.

## Local setup

1. Copy environment templates:

```bash
cp backend/.env.example backend/.env
cp aimodel/.env.example aimodel/.env
cp frontend/.env.example frontend/.env.local
```

2. Start PostgreSQL and Redis (Docker):

```bash
docker compose up postgres redis -d
```

3. Run the three applications:

```bash
# backend
cd backend && mvn spring-boot:run

# aimodel
cd aimodel && python -m venv .venv && source .venv/bin/activate && pip install -e ".[dev]" && uvicorn app.main:app --port 8081

# frontend
cd frontend && npm install && npm run dev
```

Open http://localhost:3000

Full Compose (all services):

```bash
docker compose up --build
```

## Tests

```bash
cd backend && mvn test
cd aimodel && pytest
cd frontend && npm test
```

## Documentation

See `docs/` for architecture, security, database, API, billing, AI, training, RAG, deployment, and testing.
