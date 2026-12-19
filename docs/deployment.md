# Deployment

Each module has a Dockerfile. `docker-compose.yml` runs frontend, backend, aimodel, PostgreSQL, and Redis for local and small-team environments.

Production should:

- Run each service as a separate deployment (independent scaling)
- Terminate TLS at the ingress in front of the frontend and backend
- Keep aimodel on a private network
- Use managed PostgreSQL with pgvector and managed Redis
- Inject secrets from a vault; never bake them into images
- Set `COOKIE_SECURE=true` behind HTTPS
