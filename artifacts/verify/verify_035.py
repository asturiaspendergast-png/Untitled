#!/usr/bin/env python3
"""Re-download every 035 part file and verify it against Drive metadata + internal front-matter.

Checks, per part:
  * downloaded byte length == the `size` Drive reported in the folder listing
  * content is valid UTF-8
  * YAML front-matter parses and its `part` matches the filename number
  * `blocks_in_part` == end - start + 1 of `block_range`
  * block ranges are contiguous across parts, starting at 1
  * only the terminal part has next_cursor: null / final_part: true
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
with open(os.path.join(HERE, "parts.psv"), encoding="utf-8") as fh:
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
    fm_raw = text[4:end]
    body = text[end + 5:]
    fm = {}
    for ln in fm_raw.split("\n"):
        if ":" in ln:
            k, v = ln.split(":", 1)
            fm[k.strip()] = v.strip()
    return fm, body

report = []
failures = []

for n, expected_size, url in rows:
    path = os.path.join(OUT, f"part{n:02d}.md")
    with urllib.request.urlopen(url, timeout=120) as resp:
        raw = resp.read()
    with open(path, "wb") as fh:
        fh.write(raw)

    digest = hashlib.sha256(raw).hexdigest()
    size_ok = len(raw) == expected_size
    if not size_ok:
        failures.append(f"part{n:02d}: size {len(raw)} != Drive size {expected_size}")

    try:
        text = raw.decode("utf-8")
        utf8_ok = True
    except UnicodeDecodeError as exc:
        text = ""
        utf8_ok = False
        failures.append(f"part{n:02d}: not UTF-8 ({exc})")

    fm, body = parse_front(text)
    fm_ok = fm is not None
    if not fm_ok:
        failures.append(f"part{n:02d}: no front-matter")
        fm = {}

    part_ok = fm.get("part") == str(n)
    if not part_ok:
        failures.append(f"part{n:02d}: front-matter part={fm.get('part')!r}")

    rng = fm.get("block_range", "")
    start = end = None
    if "-" in rng:
        a, b = rng.split("-", 1)
        start, end = int(a), int(b)
    count_ok = start is not None and (end - start + 1) == int(fm.get("blocks_in_part", -1))
    if not count_ok:
        failures.append(f"part{n:02d}: blocks_in_part {fm.get('blocks_in_part')!r} != range {rng!r}")

    report.append({
        "part": n,
        "bytes": len(raw),
        "drive_size": expected_size,
        "size_ok": size_ok,
        "utf8": utf8_ok,
        "sha256": digest,
        "start": start,
        "end": end,
        "next_cursor": fm.get("next_cursor"),
        "final": fm.get("final_part") == "true",
        "body_bytes": len(body.encode("utf-8")),
        "chars": len(text),
        "path": path,
    })

# --- chain continuity -------------------------------------------------------
cursor = 1
for r in report:
    if r["start"] != cursor:
        failures.append(f"part{r['part']:02d}: starts at {r['start']}, expected {cursor}")
    if r["end"] is not None:
        cursor = r["end"] + 1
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

print(f"{'part':>4} {'bytes':>6} {'drive':>6} {'size':>5} {'utf8':>4} {'range':>9}  sha256[:16]")
for r in report:
    print(f"{r['part']:>4} {r['bytes']:>6} {r['drive_size']:>6} {str(r['size_ok']):>5} "
          f"{str(r['utf8']):>4} {r['start']:>4}-{r['end']:<4}  {r['sha256'][:16]}")

print()
print(f"parts            : {len(report)}")
print(f"blocks covered   : {covered[0]}-{covered[1]} = {blocks}")
print(f"total bytes      : {total_bytes}")
print(f"total chars      : {total_chars}")
print(f"all sizes match  : {all(r['size_ok'] for r in report)}")
print(f"failures         : {len(failures)}")
for f in failures:
    print(f"  ! {f}")

with open(os.path.join(HERE, "verify_035.json"), "w", encoding="utf-8") as fh:
    json.dump({"parts": report, "total_bytes": total_bytes, "total_chars": total_chars,
               "blocks": blocks, "covered": covered, "failures": failures}, fh, indent=2)

sys.exit(1 if failures else 0)
