#!/usr/bin/env python3
"""Evaluate the Vera Phase 1 performance gates from capture CSVs.

The gates live in ``ue5/vera_phase1_gates.json``. This tool turns them into an
exit status so "the slice runs fine" is never a human judgement call:

    python3 ue5/tools/vera_phase1_perf.py \
      --frame-csv applications/evidence/vera-ue5-phase1-DATE/frame_samples.csv \
      --protocol-csv applications/evidence/vera-ue5-phase1-DATE/protocol_samples.csv \
      --json applications/evidence/vera-ue5-phase1-DATE/vera_perf_report.json

Missing data is a failure, not a pass: a gate whose metric cannot be computed
from the CSVs is reported as ``missing``.

CSV schemas (exact headers):

    frame_samples.csv     capture,frame,visibility,frame_ms,cpu_ms,gpu_ms,draw_calls,memory_mb,cloth_solver_ms
    protocol_samples.csv  frame,latency_ms,payload_bytes,dropped
"""
from __future__ import annotations

import argparse
import csv
import json
import math
import statistics
import sys
from collections import defaultdict
from pathlib import Path
from typing import Any, Iterable

ROOT = Path(__file__).resolve().parents[2]
DEFAULT_GATES = ROOT / "ue5" / "vera_phase1_gates.json"

FRAME_COLUMNS = (
    "capture", "frame", "visibility", "frame_ms", "cpu_ms", "gpu_ms",
    "draw_calls", "memory_mb", "cloth_solver_ms",
)
PROTOCOL_COLUMNS = ("frame", "latency_ms", "payload_bytes", "dropped")

#: Every metric this evaluator can produce. The plan test checks that each
#: ``source == "perf"`` gate names one of these.
METRICS = (
    "frame_ms.p50", "frame_ms.p95", "frame_ms.p99", "frame_ms.max",
    "cpu_ms.p95", "gpu_ms.p95",
    "vera.frame_delta_ms", "vera.cpu_delta_ms", "vera.gpu_delta_ms",
    "vera.draw_call_delta", "vera.memory_mb_delta",
    "cloth.solver_ms_max",
    "protocol.frames", "protocol.latency_p50_ms", "protocol.latency_p95_ms",
    "protocol.latency_p99_ms", "protocol.payload_bytes_max",
    "protocol.dropped_frames",
)


class CaptureError(ValueError):
    """The CSV does not match the documented schema."""


def percentile(values: list[float], fraction: float) -> float:
    """Nearest-rank percentile: index = ceil(p * n) - 1 on the sorted sample."""
    if not values:
        raise CaptureError("percentile of an empty sample")
    ordered = sorted(values)
    index = max(0, min(len(ordered) - 1, math.ceil(fraction * len(ordered)) - 1))
    return ordered[index]


def read_csv(path: Path, columns: Iterable[str]) -> list[dict[str, str]]:
    if not path.is_file():
        raise CaptureError(f"missing capture: {path}")
    with path.open(newline="", encoding="utf-8") as handle:
        reader = csv.DictReader(handle)
        header = tuple(reader.fieldnames or ())
        if header != tuple(columns):
            raise CaptureError(f"{path.name}: header {header} != {tuple(columns)}")
        rows = list(reader)
    if not rows:
        raise CaptureError(f"{path.name}: no rows")
    return rows


def number(row: dict[str, str], column: str, path: str) -> float:
    raw = (row.get(column) or "").strip()
    if raw == "":
        raise CaptureError(f"{path}: empty {column} in row {row}")
    try:
        return float(raw)
    except ValueError as error:
        raise CaptureError(f"{path}: {column} is not numeric: {raw!r}") from error


def _medians(rows: list[dict[str, str]], column: str, path: str) -> dict[tuple[str, str], float]:
    grouped: dict[tuple[str, str], list[float]] = defaultdict(list)
    for row in rows:
        visibility = (row.get("visibility") or "").strip().lower()
        if visibility not in {"visible", "hidden"}:
            raise CaptureError(f"{path}: visibility must be visible or hidden, got {visibility!r}")
        grouped[((row.get("capture") or "").strip(), visibility)].append(number(row, column, path))
    return {key: statistics.median(values) for key, values in grouped.items()}


def worst_delta(rows: list[dict[str, str]], column: str, path: str) -> float:
    medians = _medians(rows, column, path)
    captures = {capture for capture, _ in medians}
    deltas = []
    for capture in sorted(captures):
        visible = medians.get((capture, "visible"))
        hidden = medians.get((capture, "hidden"))
        if visible is None or hidden is None:
            raise CaptureError(f"{path}: capture {capture!r} is missing a visibility arm")
        deltas.append(visible - hidden)
    if not deltas:
        raise CaptureError(f"{path}: no paired captures")
    return max(deltas)


def evaluate(
    frame_rows: list[dict[str, str]],
    protocol_rows: list[dict[str, str]],
    gates: dict[str, Any],
) -> dict[str, Any]:
    visible = [row for row in frame_rows if (row.get("visibility") or "").strip().lower() == "visible"]
    if not visible:
        raise CaptureError("frame_samples.csv has no visible rows")

    frame_ms = [number(row, "frame_ms", "frame_samples.csv") for row in visible]
    cpu_ms = [number(row, "cpu_ms", "frame_samples.csv") for row in visible]
    gpu_ms = [number(row, "gpu_ms", "frame_samples.csv") for row in visible]
    cloth = [number(row, "cloth_solver_ms", "frame_samples.csv") for row in frame_rows]
    latency = [number(row, "latency_ms", "protocol_samples.csv") for row in protocol_rows]
    payload = [number(row, "payload_bytes", "protocol_samples.csv") for row in protocol_rows]
    dropped = sum(
        1 for row in protocol_rows
        if (row.get("dropped") or "").strip().lower() in {"1", "true", "yes"}
    )

    metrics: dict[str, float] = {
        "frame_ms.p50": percentile(frame_ms, 0.50),
        "frame_ms.p95": percentile(frame_ms, 0.95),
        "frame_ms.p99": percentile(frame_ms, 0.99),
        "frame_ms.max": max(frame_ms),
        "cpu_ms.p95": percentile(cpu_ms, 0.95),
        "gpu_ms.p95": percentile(gpu_ms, 0.95),
        "vera.frame_delta_ms": worst_delta(frame_rows, "frame_ms", "frame_samples.csv"),
        "vera.cpu_delta_ms": worst_delta(frame_rows, "cpu_ms", "frame_samples.csv"),
        "vera.gpu_delta_ms": worst_delta(frame_rows, "gpu_ms", "frame_samples.csv"),
        "vera.draw_call_delta": worst_delta(frame_rows, "draw_calls", "frame_samples.csv"),
        "vera.memory_mb_delta": worst_delta(frame_rows, "memory_mb", "frame_samples.csv"),
        "cloth.solver_ms_max": max(cloth),
        "protocol.frames": len(protocol_rows),
        "protocol.latency_p50_ms": percentile(latency, 0.50),
        "protocol.latency_p95_ms": percentile(latency, 0.95),
        "protocol.latency_p99_ms": percentile(latency, 0.99),
        "protocol.payload_bytes_max": max(payload),
        "protocol.dropped_frames": float(dropped),
    }

    results = []
    for gate in gates.get("performance_gates", []):
        if gate.get("source") != "perf":
            continue
        if gate.get("phase", "phase1") != "phase1":
            results.append({
                "id": gate["id"],
                "title": gate["title"],
                "metric": gate["metric"],
                "op": gate["op"],
                "target": float(gate["value"]),
                "unit": gate["unit"],
                "actual": None,
                "status": "deferred",
                "reason": gate.get("defer_reason", "deferred to a later phase"),
            })
            continue
        metric = gate["metric"]
        actual = metrics.get(metric)
        ok = actual is not None and compare(actual, gate["op"], float(gate["value"]))
        results.append({
            "id": gate["id"],
            "title": gate["title"],
            "metric": metric,
            "op": gate["op"],
            "target": float(gate["value"]),
            "unit": gate["unit"],
            "actual": None if actual is None else round(actual, 4),
            "status": "pass" if ok else ("missing" if actual is None else "fail"),
        })

    evaluated = [entry for entry in results if entry["status"] != "deferred"]
    return {
        "schema": 1,
        "phase": gates.get("phase"),
        "captures": sorted({(row.get("capture") or "").strip() for row in frame_rows}),
        "frame_rows": len(frame_rows),
        "protocol_rows": len(protocol_rows),
        "metrics": {name: round(value, 4) for name, value in metrics.items()},
        "gates": results,
        "evaluated": len(evaluated),
        "deferred": len(results) - len(evaluated),
        "passed": bool(evaluated) and all(entry["status"] == "pass" for entry in evaluated),
    }


def compare(actual: float, operator: str, target: float) -> bool:
    if operator == "<=":
        return actual <= target
    if operator == ">=":
        return actual >= target
    if operator == "==":
        return abs(actual - target) <= 1e-9
    raise CaptureError(f"unsupported operator {operator!r}")


def format_table(report: dict[str, Any]) -> str:
    lines = [
        f"{'gate':<7} {'metric':<28} {'target':>10} {'actual':>10}  status",
        "-" * 70,
    ]
    for entry in report["gates"]:
        actual = "-" if entry["actual"] is None else f"{entry['actual']:.3f}"
        if entry["status"] == "deferred":
            actual = "deferred"
        lines.append(
            f"{entry['id']:<7} {entry['metric']:<28} {entry['op']} {entry['target']:<6.1f} "
            f"{actual:>9}  {entry['status']}"
        )
    lines.append("")
    lines.append("PASS" if report["passed"] else "FAIL")
    return "\n".join(lines)


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--frame-csv", type=Path, required=True)
    parser.add_argument("--protocol-csv", type=Path, required=True)
    parser.add_argument("--gates", type=Path, default=DEFAULT_GATES)
    parser.add_argument("--json", type=Path, help="write the full report here")
    args = parser.parse_args(argv)

    try:
        gates = json.loads(args.gates.read_text(encoding="utf-8"))
        report = evaluate(
            read_csv(args.frame_csv, FRAME_COLUMNS),
            read_csv(args.protocol_csv, PROTOCOL_COLUMNS),
            gates,
        )
    except (OSError, KeyError, json.JSONDecodeError, CaptureError) as error:
        print(f"ERROR {error}", file=sys.stderr)
        return 2

    print(format_table(report))
    if args.json:
        args.json.parent.mkdir(parents=True, exist_ok=True)
        args.json.write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
        print(f"wrote {args.json}")
    return 0 if report["passed"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
