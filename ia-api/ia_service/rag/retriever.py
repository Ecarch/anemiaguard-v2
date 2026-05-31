"""
LangChain-compatible retriever wrapping the ChromaDB vectorstore.
Prompt 8: retriever must be a Runnable so it can be used in LCEL chains.
"""
from __future__ import annotations

import logging
from typing import TYPE_CHECKING

from langchain_core.documents import Document
from langchain_core.retrievers import BaseRetriever
from pydantic import Field

if TYPE_CHECKING:
    from langchain_core.callbacks import CallbackManagerForRetrieverRun

logger = logging.getLogger(__name__)


class NtsCREDRetriever(BaseRetriever):
    """
    LangChain BaseRetriever wrapping ia_service.vectorstore.client.query().
    By extending BaseRetriever it is a Runnable and works in LCEL chains.
    """
    k: int = Field(default=5, description="Number of fragments to retrieve")

    def _get_relevant_documents(
        self,
        query: str,
        *,
        run_manager: "CallbackManagerForRetrieverRun | None" = None,
    ) -> list[Document]:
        from ia_service.vectorstore.client import query as chroma_query

        results = chroma_query(query, k=self.k)
        if not results:
            logger.warning("RAG: no hay fragmentos NTS-CRED para '%s'", query[:80])

        return [
            Document(
                page_content=r.text,
                metadata={**r.metadata, "score": r.score},
            )
            for r in results
        ]
