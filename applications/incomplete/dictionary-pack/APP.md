# Offline visual dictionary pilot — incomplete

**Status:** incomplete · **Canonical:** [`dictionary_pack/`](../../../dictionary_pack) · **Audited:** 2026-11-17 · **Provenance re-recorded:** 2026-11-18

## What exists

Eight promoted files for an English-first multilingual visual dictionary pilot: v1.7 with five representative A-headwords and a Norwegian Bokmål sense/audio correction, and v1.8 built from it with translation coverage and a validation report. `build_v1_8.py` reads the v1.7 pack and writes v1.8; nothing fetches or prints.

## The provenance gate

`python3 dictionary_pack/check.py` exits 0:

```text
dictionary_pack 8 file(s), 2,196,022 bytes, 0 absent rule(s) — ok
RESULT folders=1 failed=0
```

The two coverage CSVs are six LF lines each. The old record was exactly six bytes larger on each file — one extra CR per line from a CRLF copy. The canonical files on disk, in `HEAD`, and in both the `v0.4.0` and `v5.2.0` snapshots are byte-identical, so the record was recomputed from those verified bytes rather than the files being changed to fit a stale record. `PROVENANCE.json`, the README byte/hash table and the registry now carry the same figures.

## Why it is not approved

- It is explicitly a five-headword pilot, not a complete dictionary.
- Native-speaker review is still pending.
- No application imports it; the academy cites it as a source.

## Exit criteria

1. Expand beyond the five-headword pilot.
2. Complete native-speaker review before calling it a dictionary.
3. Re-run `python3 dictionary_pack/check.py` after any content change and update the record from the verified files.
