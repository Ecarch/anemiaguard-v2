"""Singleton ChromaDB PersistentClient."""
import logging
from dataclasses import dataclass
from pathlib import Path

import chromadb

from ia_service.config import settings

logger = logging.getLogger(__name__)
_client: chromadb.PersistentClient | None = None


def get_chroma_client() -> chromadb.PersistentClient:
    global _client
    if _client is None:
        db_path = Path(settings.chroma_path)
        db_path.mkdir(parents=True, exist_ok=True)
        _client = chromadb.PersistentClient(path=str(db_path))
        logger.info("ChromaDB iniciado en %s", db_path)
    return _client


@dataclass
class QueryResult:
    text: str
    score: float        # cosine similarity 0-1 (higher = more relevant)
    metadata: dict


def query(text: str, k: int = 5, collection_name: str = "nts_cred") -> list[QueryResult]:
    """
    Query the NTS-CRED collection. Returns up to k results sorted by relevance.
    Returns [] gracefully if collection doesn't exist yet.
    """
    from ia_service.vectorstore.embedder import embed_query as _embed

    client = get_chroma_client()
    try:
        collection = client.get_collection(collection_name)
    except Exception:
        return []

    n = min(k, collection.count())
    if n == 0:
        return []

    embedding = _embed(text)
    results = collection.query(
        query_embeddings=[embedding],
        n_results=n,
        include=["documents", "distances", "metadatas"],
    )

    # ChromaDB cosine distance is 1-similarity; convert to similarity score
    docs       = results["documents"][0]
    distances  = results["distances"][0]
    metadatas  = results["metadatas"][0]

    items = [
        QueryResult(
            text=doc,
            score=round(1.0 - dist, 4),
            metadata=meta or {},
        )
        for doc, dist, meta in zip(docs, distances, metadatas)
    ]
    # Sort descending by score (most relevant first)
    items.sort(key=lambda x: x.score, reverse=True)
    return items
