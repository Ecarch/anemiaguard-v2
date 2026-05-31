#!/usr/bin/env python3
"""
Convenience wrapper — run from ia-api/ root:
    python scripts/index_nts_cred.py --pdf /path/to/nts.pdf
"""
import argparse
import logging
import sys
from pathlib import Path

from ia_service.vectorstore.indexer import index_pdf

if __name__ == "__main__":
    logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s - %(message)s")
    parser = argparse.ArgumentParser(description="Indexar NTS-CRED en ChromaDB")
    parser.add_argument("--pdf", required=True, help="Ruta al PDF de la NTS-CRED")
    args = parser.parse_args()
    if not Path(args.pdf).exists():
        print(f"ERROR: {args.pdf} no encontrado", file=sys.stderr)
        sys.exit(1)
    index_pdf(args.pdf)
