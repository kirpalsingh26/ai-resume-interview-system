# AI model service

FastAPI service in `aimodel/`. Phase 1 exposes process health only; extraction and inference APIs arrive in Phase 4.

```bash
cd aimodel
python -m venv .venv
source .venv/bin/activate
pip install -e ".[dev]"
uvicorn app.main:app --port 8081
```

- `GET /health` liveness (public)
- `GET /ready` readiness
- Internal routes require `X-Internal-Token` matching `AI_SERVICE_SECRET`

Do not expose this service on a public ingress without the internal token and network policy.
