"""Memory — teaching Vera a folder of text.

The codex can already store one allow-listed text file safely. Until now only
its own command line exposed that, so Vera's port had no way to learn from a
directory. This module is the port: discover, bound, write, and report.

Three rules are deliberate.

* **Text, never code.** Only the vendor allow-list is read, the body is decoded
  strictly as UTF-8, NUL bytes are refused, and the content is stored as data.
  Nothing found in a folder is imported or executed.
* **Two caps, not one.** ``max_file_bytes`` stops a single huge file;
  ``max_total_bytes`` stops five hundred merely-large ones. A file that does
  not fit the budget is counted under ``total_budget`` rather than skipped
  silently.
* **No clock and no threads.** Files are visited in sorted order and the report
  is the same for the same tree. Ingestion is a host action, not a tick action;
  the loop never calls this on its own.

Re-ingesting the same tree is idempotent: the vendor reader hashes the body and
returns ``unchanged`` instead of writing a second record. A changed file
supersedes the old record, keeping the original.
"""
from __future__ import annotations

from pathlib import Path
from typing import Any, Iterable

from ...vendor.veracodex.errors import VeraCodexError
from ...vendor.veracodex.ingestion import discover_text_files, ingest_text_file
from ...vendor.veracodex.service import MAX_CONTENT_BYTES, MemoryService

#: A lesson corpus is hundreds of small files; a model folder is a handful of
#: enormous ones. These defaults keep one command from becoming a bulk import.
DEFAULT_MAX_FILES = 200
DEFAULT_MAX_FILE_BYTES = 256_000
DEFAULT_MAX_TOTAL_BYTES = 8_000_000


def _note(counts: dict[str, int], reason: str) -> None:
    counts[reason] = counts.get(reason, 0) + 1


def ingest_folder(
    service: MemoryService,
    target: str | Path,
    *,
    scope: str,
    kind: str = "source",
    sensitivity: str = "local",
    verification: str = "unverified",
    tags: Iterable[str] = (),
    max_files: int = DEFAULT_MAX_FILES,
    max_file_bytes: int = DEFAULT_MAX_FILE_BYTES,
    max_total_bytes: int = DEFAULT_MAX_TOTAL_BYTES,
    include_hidden: bool = False,
    dry_run: bool = False,
) -> dict[str, Any]:
    """Store every allow-listed UTF-8 file under ``target``, within budgets.

    ``max_file_bytes`` may not exceed the codex's own content cap; the smaller
    of the two is used. ``max_total_bytes`` is the read budget for this one
    run, so an unchanged re-run still counts against it. ``dry_run`` performs
    discovery and budget accounting but writes nothing.
    """
    if not isinstance(scope, str) or not scope.strip():
        raise ValueError("scope must be a non-empty string")
    if max_files < 1:
        raise ValueError("max_files must be at least 1")
    if max_file_bytes < 1 or max_total_bytes < 1:
        raise ValueError("byte limits must be at least 1")
    if max_file_bytes > MAX_CONTENT_BYTES:
        raise ValueError(f"max_file_bytes may not exceed {MAX_CONTENT_BYTES}")

    records_before = int(service.status().get("records", 0))
    discovery = discover_text_files(
        target,
        include_hidden=include_hidden,
        max_files=max_files,
        max_file_bytes=max_file_bytes,
    )
    skipped: dict[str, int] = dict(discovery["skipped"])
    items: list[dict[str, Any]] = []
    created = unchanged = failed = would_ingest = 0
    bytes_accepted = bytes_stored = 0

    for candidate in discovery["candidates"]:
        if bytes_accepted + candidate.size_bytes > max_total_bytes:
            _note(skipped, "total_budget")
            items.append(
                {
                    "source": candidate.source_label,
                    "bytes": candidate.size_bytes,
                    "status": "skipped",
                    "reason": "total_budget",
                }
            )
            continue

        bytes_accepted += candidate.size_bytes
        if dry_run:
            would_ingest += 1
            items.append(
                {
                    "source": candidate.source_label,
                    "bytes": candidate.size_bytes,
                    "status": "would_ingest",
                }
            )
            continue

        try:
            result = ingest_text_file(
                service,
                path=candidate.path,
                source_label=candidate.source_label,
                relative_path=candidate.relative_path,
                scope=scope,
                kind=kind,
                sensitivity=sensitivity,
                verification=verification,
                tags=list(tags),
            )
        except (VeraCodexError, OSError) as exc:
            failed += 1
            items.append(
                {
                    "source": candidate.source_label,
                    "bytes": candidate.size_bytes,
                    "status": "failed",
                    "error": str(exc),
                    "error_type": type(exc).__name__,
                }
            )
            continue

        record = result["record"]
        if result["created"]:
            created += 1
            bytes_stored += candidate.size_bytes
        else:
            unchanged += 1
        items.append(
            {
                "source": result["source"],
                "memory_id": record["memory_id"],
                "bytes": candidate.size_bytes,
                "status": "created" if result["created"] else "unchanged",
                "supersedes": len(result.get("supersedes_ids", [])),
            }
        )

    records_after = int(service.status().get("records", 0))
    return {
        "root": discovery["root_label"],
        "scope": scope,
        "dry_run": dry_run,
        "files_discovered": discovery["candidate_count"],
        "created": created,
        "unchanged": unchanged,
        "failed": failed,
        "would_ingest": would_ingest,
        "skipped_by_reason": dict(sorted(skipped.items())),
        "bytes_accepted": bytes_accepted,
        "bytes_stored": bytes_stored,
        "records_before": records_before,
        "records_after": records_after,
        "limits": {
            "max_files": max_files,
            "max_file_bytes": max_file_bytes,
            "max_total_bytes": max_total_bytes,
            "include_hidden": include_hidden,
        },
        "items": items,
        "note": (
            "Only allow-listed UTF-8 text is read; content is stored, never executed. "
            "A file over either byte cap is reported, not silently dropped."
        ),
    }
