from pydantic_settings import BaseSettings, SettingsConfigDict

class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_file=".env", env_file_encoding="utf-8", extra="ignore")

    # Server
    port: int = 8000
    internal_key: str = "change-me-internal-key"
    log_level: str = "INFO"
    model_name: str = "Qwen/Qwen2.5-VL-7B-Instruct"

    # Database (python_ia user)
    db_url: str = "postgresql://python_ia:python_pass@postgres:5432/anemiaguard"

    # Redis
    redis_url: str = "redis://:redis_secret@redis:6379/0"

    # Storage (must match Java's LocalFileStorageAdapter path)
    storage_path: str = "/app/uploads/conjuntiva"

    # IA mode: "mock" skips real model inference; "real" loads Qwen2.5-VL-7B
    ia_analyzer_mode: str = "mock"

    # ChromaDB path for RAG knowledge base
    chroma_path: str = "./chroma_db"

    # vLLM URL (future — not used in pilot with single Qwen model)
    vllm_url: str = "http://vllm:8001"

    # LLM endpoint and model for RAG chain (Sprint 2C)
    llm_base_url: str = "http://vllm:8001/v1"
    llm_model: str = "qwen2.5-vl-7b-instruct"

    # Consumer
    consumer_name: str = "ia-worker-1"
    consumer_group: str = "python-consumers"
    jobs_stream: str = "ia.jobs"
    results_stream: str = "ia.results"
    dlq_stream: str = "ia.dlq"

settings = Settings()
