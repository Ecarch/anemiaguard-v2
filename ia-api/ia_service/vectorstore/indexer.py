#!/usr/bin/env python3
"""
Index NTS N°134-MINSA/2017-DGIESP into ChromaDB.

Idempotent: chunk IDs are stable SHA-256 hashes of the chunk text.
Re-running upserts existing chunks (no duplicates).

Usage:
  python -m ia_service.vectorstore.indexer --pdf /path/to/nts_cred.pdf
  python scripts/index_nts_cred.py --pdf /path/to/nts_cred.pdf
"""
from __future__ import annotations

import argparse
import hashlib
import logging
import sys
from pathlib import Path

logger = logging.getLogger(__name__)

COLLECTION_NAME = "nts_cred"
CHUNK_WORDS     = 500
OVERLAP_WORDS   = 50


def _chunk_page(text: str, page_num: int,
                chunk_words: int = CHUNK_WORDS,
                overlap_words: int = OVERLAP_WORDS) -> list[dict]:
    """
    Split page text into overlapping word-count chunks.
    Returns list of dicts with 'text', 'page', 'chunk_idx'.
    """
    words = text.split()
    chunks = []
    i = 0
    idx = 0
    while i < len(words):
        chunk_text = " ".join(words[i : i + chunk_words])
        if len(chunk_text.strip()) > 80:  # skip very short fragments
            chunks.append({
                "text":      chunk_text,
                "page":      page_num,
                "chunk_idx": idx,
            })
            idx += 1
        i += chunk_words - overlap_words
    return chunks


def _stable_id(chunk_text: str) -> str:
    """SHA-256 prefix — same content always maps to the same ChromaDB id."""
    return hashlib.sha256(chunk_text.encode("utf-8")).hexdigest()[:24]


def index_pdf(pdf_path: str) -> int:
    """
    Index a PDF into ChromaDB. Returns number of chunks upserted.
    Idempotent: safe to call multiple times on the same file.
    """
    from pypdf import PdfReader
    from ia_service.vectorstore.client import get_chroma_client
    from ia_service.vectorstore.embedder import embed_passages

    logger.info("Leyendo %s …", pdf_path)
    reader = PdfReader(pdf_path)

    all_chunks: list[dict] = []
    for page_num, page in enumerate(reader.pages, start=1):
        page_text = page.extract_text() or ""
        if page_text.strip():
            all_chunks.extend(_chunk_page(page_text, page_num))

    if not all_chunks:
        logger.warning("No se extrajeron chunks de %s", pdf_path)
        return 0

    logger.info("Generando embeddings para %d chunks …", len(all_chunks))
    texts = [c["text"] for c in all_chunks]
    embeddings = embed_passages(texts)

    ids        = [_stable_id(t) for t in texts]
    metadatas  = [{"source": pdf_path, "page": c["page"],
                   "chunk_idx": c["chunk_idx"]} for c in all_chunks]

    client = get_chroma_client()
    # get_or_create with cosine distance
    collection = client.get_or_create_collection(
        COLLECTION_NAME,
        metadata={"hnsw:space": "cosine"},
    )

    # Upsert in batches of 100 to avoid memory spikes
    batch = 100
    for i in range(0, len(texts), batch):
        collection.upsert(
            documents=texts[i : i + batch],
            embeddings=embeddings[i : i + batch],
            ids=ids[i : i + batch],
            metadatas=metadatas[i : i + batch],
        )
        logger.info("  Upserted %d/%d", min(i + batch, len(texts)), len(texts))

    total = collection.count()
    logger.info("Indexación completa — %d fragmentos en colección '%s'",
                total, COLLECTION_NAME)
    return len(texts)


def index_markdown(md_path: str) -> int:
    """
    Alternative: index a plain text / Markdown file.
    Splits by paragraphs first, then chunks by words.
    Idempotent via stable IDs.
    """
    from ia_service.vectorstore.client import get_chroma_client
    from ia_service.vectorstore.embedder import embed_passages

    content = Path(md_path).read_text(encoding="utf-8")
    # Split by double newlines (paragraph boundaries)
    paragraphs = [p.strip() for p in content.split("\n\n") if p.strip()]

    all_chunks = []
    for p_idx, para in enumerate(paragraphs):
        all_chunks.extend(_chunk_page(para, page_num=p_idx + 1))

    if not all_chunks:
        return 0

    texts      = [c["text"] for c in all_chunks]
    embeddings = embed_passages(texts)
    ids        = [_stable_id(t) for t in texts]
    metadatas  = [{"source": md_path, "page": c["page"],
                   "chunk_idx": c["chunk_idx"]} for c in all_chunks]

    collection = get_chroma_client().get_or_create_collection(
        COLLECTION_NAME, metadata={"hnsw:space": "cosine"}
    )
    collection.upsert(documents=texts, embeddings=embeddings,
                      ids=ids, metadatas=metadatas)
    logger.info("Markdown indexado — %d chunks", len(texts))
    return len(texts)


if __name__ == "__main__":
    logging.basicConfig(level=logging.INFO,
                        format="%(asctime)s %(levelname)s - %(message)s")
    parser = argparse.ArgumentParser(description="Indexar NTS-CRED en ChromaDB")
    parser.add_argument("--pdf",  help="Ruta al PDF de la NTS-CRED")
    parser.add_argument("--md",   help="Ruta a un Markdown alternativo")
    args = parser.parse_args()

    if args.pdf:
        if not Path(args.pdf).exists():
            print(f"ERROR: {args.pdf} no encontrado", file=sys.stderr)
            sys.exit(1)
        index_pdf(args.pdf)
    elif args.md:
        if not Path(args.md).exists():
            print(f"ERROR: {args.md} no encontrado", file=sys.stderr)
            sys.exit(1)
        index_markdown(args.md)
    else:
        print("Usa --pdf o --md", file=sys.stderr)
        sys.exit(1)
