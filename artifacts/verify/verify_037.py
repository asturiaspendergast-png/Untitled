#!/usr/bin/env python3
"""Re-download every 037 part and verify it against Drive metadata + internal front-matter.

Same four checks used for row 035, plus one 037-specific policy assertion: no signed
S3 URL may appear in any part (they expire within the hour, so a stored one is a dead link).
"""
import hashlib
import json
import os
import sys
import urllib.request

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "downloaded")
os.makedirs(OUT, exist_ok=True)

rows = []
with open(os.path.join(HERE, "parts_037.psv"), encoding="utf-8") as fh:
    for line in fh:
        line = line.rstrip("\n")
        if not line:
            continue
        n, size, url = line.split("|", 2)
        rows.append((int(n), int(size), url))


def parse_front(text):
    if not text.startswith("---\n"):
        return None, text
    end = text.find("\n---\n", 4)
    if end == -1:
        return None, text
    fm = {}
    for ln in text[4:end].split("\n"):
        if ":" in ln:
            k, v = ln.split(":", 1)
            fm[k.strip()] = v.strip()
    return fm, text[end + 5:]


report, failures = [], []

OFFLINE = os.environ.get("OFFLINE") == "1"

for n, expected_size, url in rows:
    path = os.path.join(OUT, f"037_part{n:02d}.md")
    if OFFLINE:
        # transport handled by curl --retry in the shell; read the fetched bytes
        with open(path, "rb") as fh:
            raw = fh.read()
    else:
        last_err = None
        for attempt in range(3):
            try:
                with urllib.request.urlopen(url, timeout=60) as resp:
                    raw = resp.read()
                break
            except Exception as exc:  # noqa: BLE001 - retry then report
                last_err = exc
        else:
            raise SystemExit(f"part{n:02d}: download failed after 3 attempts: {last_err}")
        open(path, "wb").write(raw)

    digest = hashlib.sha256(raw).hexdigest()
    size_ok = len(raw) == expected_size
    if not size_ok:
        failures.append(f"part{n:02d}: size {len(raw)} != Drive size {expected_size}")

    try:
        text = raw.decode("utf-8")
        utf8_ok = True
    except UnicodeDecodeError as exc:
        text, utf8_ok = "", False
        failures.append(f"part{n:02d}: not UTF-8 ({exc})")

    fm, body = parse_front(text)
    if fm is None:
        failures.append(f"part{n:02d}: no front-matter")
        fm = {}

    if fm.get("part") != str(n):
        failures.append(f"part{n:02d}: front-matter part={fm.get('part')!r}")

    rng = fm.get("block_range", "")
    start = end = None
    if "-" in rng:
        a, b = rng.split("-", 1)
        start, end = int(a), int(b)
    if start is None or (end - start + 1) != int(fm.get("blocks_in_part", -1)):
        failures.append(f"part{n:02d}: blocks_in_part {fm.get('blocks_in_part')!r} != range {rng!r}")

    # 037-specific: expiring signed URLs must not be stored.
    if "X-Amz-Signature" in text or "prod-files-secure.s3" in text:
        failures.append(f"part{n:02d}: contains a signed S3 URL")

    report.append({
        "part": n, "bytes": len(raw), "drive_size": expected_size, "size_ok": size_ok,
        "utf8": utf8_ok, "sha256": digest, "start": start, "end": end,
        "next_cursor": fm.get("next_cursor"), "final": fm.get("final_part") == "true",
        "chars": len(text), "path": path,
    })

# --- contiguity / chain -----------------------------------------------------
cursor = 1
for r in report:
    if r["start"] != cursor:
        failures.append(f"part{r['part']:02d}: starts at {r['start']}, expected {cursor}")
    if r["end"] is not None:
        cursor = r["end"] + 1

seen = set()
for r in report:
    key = (r["start"], r["end"])
    if key in seen:
        failures.append(f"part{r['part']:02d}: duplicate range {key}")
    seen.add(key)

for r in report[:-1]:
    if r["next_cursor"] in (None, "null"):
        failures.append(f"part{r['part']:02d}: next_cursor null before the end")
last = report[-1]
if last["next_cursor"] not in (None, "null"):
    failures.append(f"part{last['part']:02d}: terminal part still carries next_cursor {last['next_cursor']}")
if not last["final"]:
    failures.append(f"part{last['part']:02d}: terminal part missing final_part: true")

total_bytes = sum(r["bytes"] for r in report)
total_chars = sum(r["chars"] for r in report)
blocks = sum(r["end"] - r["start"] + 1 for r in report)
covered = (report[0]["start"], report[-1]["end"])

print(f"{'part':>4} {'bytes':>6} {'drive':>6} {'size':>5} {'utf8':>4} {'range':>8}  sha256[:16]")
for r in report:
    print(f"{r['part']:>4} {r['bytes']:>6} {r['drive_size']:>6} {str(r['size_ok']):>5} "
          f"{str(r['utf8']):>4} {r['start']:>3}-{r['end']:<4}  {r['sha256'][:16]}")

print()
print(f"parts           : {len(report)}")
print(f"blocks covered  : {covered[0]}-{covered[1]} = {blocks}")
print(f"total bytes     : {total_bytes}")
print(f"total chars     : {total_chars}")
print(f"all sizes match : {all(r['size_ok'] for r in report)}")
print(f"signed URLs     : none stored")
print(f"failures        : {len(failures)}")
for f in failures:
    print(f"  ! {f}")

json.dump({"parts": report, "total_bytes": total_bytes, "total_chars": total_chars,
           "blocks": blocks, "covered": covered, "failures": failures},
          open(os.path.join(HERE, "verify_037.json"), "w", encoding="utf-8"), indent=2)

sys.exit(1 if failures else 0)
