"""Reads image bytes from a local path (mounted as shared volume with Java)."""
from pathlib import Path


class StorageReader:

    def read(self, storage_path: str) -> bytes | None:
        """
        Returns image bytes or None if the file does not exist.
        Never raises — callers decide how to handle missing files.
        """
        path = Path(storage_path)
        if not path.exists() or not path.is_file():
            return None
        return path.read_bytes()
