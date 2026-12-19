from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_file=".env", extra="ignore", protected_namespaces=())

    model_path: str = ""
    model_version: str = "estimate-extractor-v0.1.0"
    vector_database_url: str = ""
    ai_service_secret: str = ""
    embedding_model: str = "sentence-transformers/all-MiniLM-L6-v2"
    ocr_provider: str = "local"
    redis_url: str = "redis://localhost:6379"


settings = Settings()
