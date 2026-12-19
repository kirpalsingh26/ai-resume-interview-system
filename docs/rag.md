# RAG

Phase 1 enables PostgreSQL + pgvector. Chunking, embeddings, and retrievers are implemented with the dataset and comparison pipelines.

Historical prices, specifications, and prior estimates will be stored per tenant. Retrieval must always filter by `user_id` / `company_id`.
