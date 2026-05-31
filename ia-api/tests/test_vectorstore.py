"""
Prompt 7 acceptance tests — vectorstore (no real PDF required).
Uses a small synthetic text corpus.
"""
import hashlib
import pytest
from unittest.mock import MagicMock, patch

from ia_service.vectorstore.indexer import _chunk_page, _stable_id, COLLECTION_NAME


# ── chunk_page ────────────────────────────────────────────────────────────────

def test_chunk_page_splits_correctly():
    words = " ".join([f"word{i}" for i in range(1200)])
    chunks = _chunk_page(words, page_num=1, chunk_words=500, overlap_words=50)
    assert len(chunks) >= 2
    for c in chunks:
        assert c["page"] == 1
        assert len(c["text"].split()) <= 500 + 5  # small tolerance


def test_chunk_page_overlap_shared_words():
    """With overlap=50, adjacent chunks share ~50 words."""
    words = " ".join([f"w{i}" for i in range(600)])
    chunks = _chunk_page(words, page_num=1, chunk_words=200, overlap_words=50)
    assert len(chunks) >= 2
    # Last words of chunk 0 should appear at start of chunk 1
    end_words_c0 = set(chunks[0]["text"].split()[-60:])
    start_words_c1 = set(chunks[1]["text"].split()[:60])
    assert len(end_words_c0 & start_words_c1) >= 40


def test_chunk_page_skips_very_short_fragments():
    chunks = _chunk_page("hi", page_num=1)
    assert chunks == []


# ── stable IDs ────────────────────────────────────────────────────────────────

def test_stable_id_same_text_same_id():
    t = "Fragmento de prueba sobre anemia infantil"
    assert _stable_id(t) == _stable_id(t)


def test_stable_id_different_texts_differ():
    assert _stable_id("texto A") != _stable_id("texto B")


def test_stable_id_is_24_chars():
    assert len(_stable_id("anything")) == 24


# ── idempotency (with mocked ChromaDB) ───────────────────────────────────────

def test_indexer_upsert_called_not_add():
    """Indexer must use upsert() — ensures re-run doesn't duplicate."""
    mock_collection = MagicMock()
    mock_collection.count.return_value = 0
    mock_client = MagicMock()
    mock_client.get_or_create_collection.return_value = mock_collection

    dummy_pdf = "dummy.pdf"
    chunks_text = "Este es un fragmento de prueba " * 20  # ~100 words

    with patch("ia_service.vectorstore.indexer.get_chroma_client", return_value=mock_client), \
         patch("ia_service.vectorstore.indexer.embed_passages", return_value=[[0.1]*1024]), \
         patch("ia_service.vectorstore.indexer.PdfReader") as mock_reader:
        mock_page = MagicMock()
        mock_page.extract_text.return_value = chunks_text
        mock_reader.return_value.pages = [mock_page]

        from ia_service.vectorstore.indexer import index_pdf
        index_pdf(dummy_pdf)

    # upsert must have been called at least once; add must NOT
    assert mock_collection.upsert.called, "upsert() must be used for idempotent indexing"
    assert not mock_collection.add.called, "add() would create duplicates on re-run"


# ── query function ────────────────────────────────────────────────────────────

def test_query_returns_empty_when_no_collection():
    """query() must return [] gracefully if collection doesn't exist."""
    with patch("ia_service.vectorstore.client.get_chroma_client") as mock_client:
        mock_client.return_value.get_collection.side_effect = Exception("not found")
        from ia_service.vectorstore.client import query
        results = query("anemia severa en lactantes", k=5)
    assert results == []


def test_query_sorts_by_score_descending():
    """Results must be sorted best-first (highest similarity score first)."""
    mock_collection = MagicMock()
    mock_collection.count.return_value = 3
    mock_collection.query.return_value = {
        "documents": [["doc_C", "doc_A", "doc_B"]],
        "distances": [[0.1,     0.5,     0.3]],    # 0.1 = closest
        "metadatas": [[{},      {},      {}]],
    }
    mock_client = MagicMock()
    mock_client.get_collection.return_value = mock_collection

    with patch("ia_service.vectorstore.client.get_chroma_client", return_value=mock_client), \
         patch("ia_service.vectorstore.client._embed", return_value=[0.0]*1024, create=True), \
         patch("ia_service.vectorstore.embedder.embed_query", return_value=[0.0]*1024):
        from ia_service.vectorstore.client import query
        results = query("test query", k=3)

    # Sorted by score desc: distance 0.1 → score 0.9 (highest first)
    scores = [r.score for r in results]
    assert scores == sorted(scores, reverse=True)
    assert results[0].text == "doc_C"  # distance 0.1 → score 0.9
