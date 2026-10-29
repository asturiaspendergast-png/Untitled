# Intake triage, 2026-10-29 — what was read, what was run, what the pull dropped

The 231 files from the 2026-10-29 Drive pull were extracted unreviewed on purpose.
This pass reads the two archives that carry code — QAZ v1.7 and VeraBridge 0.6.1 —
runs what can be run, and records one defect in how the pull decided what to keep.
That defect was then repaired by re-pulling both archives and extracting by relative
path (§4); all 415 files across the two are now present.

Nothing has been adopted, moved or deleted. Verdicts are recommendations, and the
items that need the owner are marked as such rather than resolved here.

## 1. The selection rule dropped files it should have kept

The pull kept a file only when its **basename** had no counterpart anywhere in the
tree. Generic names make that rule wrong, and running the packages produced three
proofs:

| File the package needs | Treated as present because | What it costs |
|---|---|---|
| `qaz_v1_7_package/android-library/README.md` | 42 other `README.md` files exist | the package's own SHA-256 manifest lists it; it cannot verify |
| `qaz_v1_7_package/android-library/storage/src/main/AndroidManifest.xml` | `android_host/android/AndroidManifest.xml` exists | same manifest entry fails |
| `integrations/vera_legacy_v4_7/source/core/brain.py` | `drive_dl/restored_core/brain.py` exists | `test_vera_cli` fails: `ModuleNotFoundError: No module named 'core.brain'` |

So **231 was a lower bound**, not a count of what is absent here. For VeraBridge,
245 files were treated as already present on the strength of a shared basename
alone. Both archives were re-fetched and re-extracted by relative path; of those
245, **128 are byte-identical to a file already elsewhere in the tree and 117 were
genuinely absent**. Both dropped QAZ files differ from their same-named
counterparts. The rule was right 128 times and wrong 119 — a 48% error rate on the
largest archive, which is what a basename rule buys. See §4.

The other six archives were then checked the same way, by digest rather than by
name: 842 entries, 0 absent, 223 packaging artifacts. Their "already here" verdict
survives, with one correction — `catalog/INTAKE_2026-10-29_SIX_ARCHIVES.md`.

## 2. QAZ v1.7 — the package runs

`qaz_v1_7_package` is a Python reference implementation of QAZ's storage,
key-recovery and governance line: key lifecycle, workspace-key recovery
envelopes, signed anti-rollback checkpoints, streaming encryption, storage
permissions, backup/restore, a governance service, the canonical registry,
schema compatibility and staged migration — each with its own tests.

| check | result |
|---|---|
| files extracted | 75 |
| its own SHA-256 manifest | 76 entries — **76 verify**, exit 0 (§4) |
| `python3 run_qaz_tests_v1_7.py` | **235 tests, OK**, 7.1 s, exit 0 |
| environment | Python 3.12.3, `cryptography` 50.0.2 (requirement `>=42.0.0`) |
| Android side | 3 Kotlin files, 3 Gradle files, no README, no manifest — authored, never compiled |

This is the first intake in the QAZ line that executes cleanly here. It does not
overlap `qaz_academy`: the academy is curriculum, this is storage, keys and
governance. Whether the academy should depend on it, vendor it, or leave it as a
reference is the owner's call (§5).

## 3. VeraBridge 0.6.1 — the control set is the valuable part

93 files: 47 markdown, 17 Kotlin, 12 Python, 6 WebP, 6 JSON, 3 Gradle Kotlin
scripts, 2 `.pyc`, 1 YAML, 1 text. Nineteen of the markdown files are `00_CONTROL`
— the part that is not code:

- **ADR-0001** Android-host-first: a no-root APK first, and an RPG boot screen must
  not be described as a real BIOS or bootloader.
- **ADR-0002** the runtime backend sits behind a versioned Runtime API; the first
  backend is a stub, a later Linux userspace backend must implement the same
  contract.
- **ADR-0003** all storage translation — SAF documents, removable volumes, Linux
  paths — passes through one VFS boundary; B1 requests no storage permission.
- **ADR-0004** Vera requests scoped tool capabilities through an explicit broker;
  unknown tools are denied; model output is never itself authorization.

Plus the architecture baseline (ARCH-BASE-002), dependency rules, module map,
runtime/VFS/terminal API v1 contracts, phase-1 requirements, a risk register, a
rootfs manifest schema, and the B1–B4 acceptance gates.

The code does not yet stand on its own here:

| check | result |
|---|---|
| its own SHA-256 manifest | 336 entries; **336 verify**, exit 0 (§4) |
| `tests/test_vera_bridge_protocol.py` + `tests/test_vera_cli.py` | **11 tests, OK**, exit 0 |
| Android app | 12 Kotlin classes + 5 Kotlin tests, `com.stitchreaper.guildos`, `0.6.1-vera-bridge-fix-alpha`, versionCode 7, bridge protocol 1.0 |
| compiled evidence | none — `VERSION.json` itself says `source-alpha`, APK build unverified |

Before the re-pull this was 11 tests with 4 failures — 2 protocol, 2 CLI. All four
were the §1 defect: `vera_cli.py` imports `core.brain`, which the pull had dropped.

One redundancy worth naming: 3 documents are byte-identical between
`app/src/main/assets/reference_docs/` and `docs/reference/` — 168,262 bytes
carried twice (the geometry/topology section, the integrated masterplan summary,
and the 001–260 master source). The archive ships the same corpus to two readers.

## 4. The re-pull, done

Both archives were re-fetched by file id on 2026-10-29 and checked against the md5s
already recorded in `PROVENANCE.json` — `f0efbe0d…` and `1e322a88…`, both exact —
then extracted to a scratch directory and matched against the tree on **relative
path**.

| Archive | Files | Restored | After |
|---|---|---|---|
| QAZ v1.7 | 77 | 2 | 77/77 present, 0 mismatches |
| VeraBridge 0.6.1 | 338 | 245 | 338/338 present, 0 mismatches |

Zero content mismatches also settles the other question: the 324 files the first
pass did keep were already byte-identical to the archive. The defect was one of
selection only, never of extraction.

What the repair changed, measured after it:

| check | before | after |
|---|---|---|
| QAZ `sha256sum -c SHA256SUMS_QAZ_v1_7_PACKAGE.txt` | 74 OK, 2 FAILED, exit 1 | **76 OK, exit 0** |
| QAZ `run_qaz_tests_v1_7.py` | 235 OK, 8.5 s | 235 OK, 7.1 s |
| VeraBridge `sha256sum -c docs/source_registry/SHA256SUMS.txt` | 92 of 336 verify | **336 OK, exit 0** |
| VeraBridge `tests.test_vera_bridge_protocol` + `tests.test_vera_cli` | 11 tests, 4 failures | **11 tests, OK** |

The restored files sit at their true relative paths under
`intake/drive_pull_2026-10-29/`, which now holds 479 files. `intake/` is ignored by
`.gitignore`, so none of this enters history: the archives stay in Drive and this
note plus `catalog/INTAKE_2026-10-29_DRIVE_PULL.md` are the record.

## 5. The owner's call

- **Two Android hosts.** `com.stitchreaper.guildos` (12 classes, 5 tests,
  APK-shaped, no compiled evidence) and this tree's `android_host/` (`vera.host`,
  a JVM host plus an Android activity and `build.sh`). Both claim the host role.
  Nothing here merges them, and picking one is a product decision.
- **Whether `qaz_academy` depends on the v1.7 storage layer**, vendors it, or
  leaves it as a reference implementation.
- **Whether the ADR set becomes this repository's tracked decision baseline.**
  The four decisions are consistent with what the tree already does — no-root
  Android host, replaceable runtime, VFS boundary, capability broker — and
  adopting them would give those choices a citable record.

## 6. What this does not say

- No file was moved out of `intake/`, adopted or deleted — and since `intake/` is
  gitignored, the restored files exist on disk while these notes are the tracked record.
- No APK was built: the Kotlin in both packages is uncompiled in this environment.
- The suites that pass are the packages' own; they are not this repository's
  gates and do not appear in `make check`.
