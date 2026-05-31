import logging
from sentence_transformers import SentenceTransformer

logger = logging.getLogger(__name__)
_model: SentenceTransformer | None = None


def get_embedder() -> SentenceTransformer:
    global _model
    if _model is None:
        logger.info("Cargando SentenceTransformer multilingual-e5-large...")
        _model = SentenceTransformer("intfloat/multilingual-e5-large")
        logger.info("Embedder cargado (1024 dimensiones)")
    return _model


def embed_query(text: str) -> list[float]:
    """Encode a single query string with the e5 'query:' prefix."""
    model = get_embedder()
    return model.encode(f"query: {text}").tolist()


def embed_passages(texts: list[str]) -> list[list[float]]:
    """Encode a list of passages with the e5 'passage:' prefix."""
    model = get_embedder()
    return model.encode([f"passage: {t}" for t in texts]).tolist()
