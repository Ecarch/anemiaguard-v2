import pytest
from unittest.mock import MagicMock, patch
from ia_service.rag.retriever import NtsCREDRetriever


def test_retriever_returns_empty_when_collection_missing():
    """Returns empty list gracefully when ChromaDB collection doesn't exist."""
    with patch("ia_service.rag.retriever.get_chroma_client") as mock_client:
        mock_client.return_value.get_collection.side_effect = Exception("Not found")
        retriever = NtsCREDRetriever()
        results = retriever.retrieve("anemia palidez niño")
        assert results == []


def test_retriever_returns_empty_when_no_documents():
    """Returns empty list when collection exists but has 0 documents."""
    with patch("ia_service.rag.retriever.get_chroma_client") as mock_client:
        mock_coll = MagicMock()
        mock_coll.count.return_value = 0
        mock_client.return_value.get_collection.return_value = mock_coll
        retriever = NtsCREDRetriever()
        results = retriever.retrieve("test query")
        assert results == []
