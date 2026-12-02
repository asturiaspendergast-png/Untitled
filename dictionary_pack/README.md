# dictionary_pack — the English-first visual dictionary, offline pilot

This folder existed only inside `v0.4.0/` and `v5.2.0/` until 2026-10-29. V06.04
listed it as migration gap **M-1** and H-3 as a hierarchy defect: eight files of
finished work that the working tree could not reach. Both snapshots are
byte-identical, so promotion involved no choice of version.

It is now at the root, with the hashes recorded in `PROVENANCE.json` and checked
by `check.py` — roadmap **S38** (checksum test) and **S39** (this README).

## What it is

An English-first multilingual visual dictionary built as an **offline pilot**:

| Version | What it is |
|---|---|
| `v1_7/` | five representative A-headwords; v1.7 reconciled a Norwegian Bokmål sense/audio mismatch (`adresse` is the postal/location noun, `tale` the formal-speech noun) |
| `v1_8/` | built from v1.7 by `build_v1_8.py`; translation coverage and a validation report |

`build_v1_8.py` reads `v1_7/pack.json` and writes `v1_8/`. Neither version prints
or fetches anything: the pack is offline by construction.

## What it is not

- **Not a complete dictionary.** Five headwords, chosen to represent the A range.
- **Not reviewed.** `qaz_academy/docs/catalog/SOURCES.md` records native-speaker
  review as still pending, and promotion does not change that.
- **Not a build dependency.** Nothing in `vera_bishop/` or `qaz_academy/` imports
  it; the academy cites it as a source (`local-dictionary`), which is why it had
  to be reachable.

## Files

| File | Bytes | sha256 (first 12) |
|---|---:|---|
| `build_v1_8.py` | 10,608 | `6f18dafbe5e8` |
| `v1_7/coverage.csv` | 1,042 | `ea9d56de3525` |
| `v1_7/pack.json` | 951,240 | `ccdc59721f4a` |
| `v1_7/pack.md` | 71,286 | `3bd87a199a2f` |
| `v1_7/quality_review.md` | 3,525 | `3bc782adc37b` |
| `v1_8/english_first_visual_dictionary_offline_pilot_v1_8.json` | 1,156,481 | `dc185378787f` |
| `v1_8/english_first_visual_dictionary_offline_pilot_v1_8_translation_coverage.csv` | 588 | `80aa730a0dae` |
| `v1_8/v1_8_validation_report.md` | 1,252 | `64d522689e69` |

Total 2,196,022 bytes across 8 files.

## Check it

```bash
python dictionary_pack/check.py   # exit 0 when every byte matches the record
make pack                         # the same check, from `make check`
```

A mismatch names the file and both values; nothing is repaired automatically.
