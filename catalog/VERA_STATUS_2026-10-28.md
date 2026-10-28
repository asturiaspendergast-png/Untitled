# VERA BISHOP — status, 2026-10-28 (5.2.21–5.2.22)

Date: 2026-10-28. Working copy **5.2.22**. This is the current-state review: what
runs, what was measured today, what is still only claimed, and the order of the
remaining work. Every number below came from a command in this tree during this
pass; nothing is estimated and nothing is copied from an earlier document.

## 1. What changed today

| Change | Proof |
|---|---|
| Vendored codex engine upgraded 0.1.0 → 0.3.0, keeping this tree's chunked reader | `tools/codex_probe.py` exit 0; `tests/test_codex_03.py` (8 tests); the release's own 43 tests green against the vendored copy |
| `split_repos/vera-bishop` mirrored and then made self-checking | `tools/mirror_check.py`; `tests/test_mirror.py` (6 tests); 194 files compared by SHA-256; drift was injected, detected, and repaired in a demonstrated run |
| Godot avatar actually run, not read | `tools/godot_live_check.py --ticks 200`, exit 0 (output below) |
| Version and test counts corrected | `VERSION` 5.2.17 → 5.2.22; `docs/MEMORY.md` 480 → 545 tests |

## 2. The in-engine run

`GODOT_BIN=~/godot-tools/Godot_v4.3-stable_linux.x86_64
python -m vera_bishop.tools.godot_live_check --ticks 200` → **exit 0**.

```
ops sent    consume, look, move, speak, touch
frames      200 sent, 148 replies, 148 arrivals
poses       look -> walk -> look -> walk -> idle -> look -> idle -> look -> talk -> idle -> talk -> look -> talk -> look
moved       2.06 units
subtitle    I can see the cat, I can see the lamp and I can see the window_frame. …
bones       chest swing 1.2 deg, jaw swing 7.7 deg
palette     moods content; primary 7fa87f; light b2c7c5
memory      625 records, levels {'verbatim': 155, 'gist': 362, 'trace': 108, 'residue': 0}
PASS PROBE_READY avatar=true bones=39 fallback=false bridge=true label=true
```

What that settles: all 39 bones load from the rig, the capsule fallback is not
used, the body moves and changes pose, the jaw moves while she speaks, the
subtitle label receives text, arrivals come back to Python, and a `self_image`
palette reaches the scene light with a colour from the Python table.

What it does not settle: there is no display, so materials, lighting, shadows
and cloth intersections are unobserved. Headless is a behavioural proof, not a
visual one. The binary prints `libfontconfig.so.1: cannot open shared object
file` at start-up; it does not affect the probe, which reads bones and label
text rather than rasterising.

## 3. Mass test — every suite in the workspace

| Suite | Tests | Result |
|---|---:|---|
| `vera_bishop/tests` (workspace) | 545 | **OK**, 5 skipped, exit 0 |
| `vera_bishop/tests` (split repo, standalone) | 545 | **OK**, 66 skipped, exit 0 |
| `stitchreaperos/tests` | 391 | **OK**, exit 0 |
| `qaz_persona/tests` (split repo) | 86 | **OK**, exit 0 |
| `qaz_academy/tests` | 77 | **OK**, exit 0 |
| **Total** | **1,644** | **0 failures** |

Additional checks in the same run:

| Check | Result |
|---|---|
| `python -m vera_bishop.tools.recovery_smoke --check` | exit 0, `SMOKE.json is current` |
| `python -m vera_bishop.tools.mirror_check` | clean, 194 files identical |
| `python -m vera_bishop.tools.godot_live_check --ticks 200` | exit 0, output in §2 |
| `python -m vera_bishop.tools.qaz_probe` | **not run**: `/tmp/qaz_codex_full` did not survive the runner restart; the corpus would need re-ingest before the citation probe is meaningful |

The split repo's 66 skips are declared, not hidden: 36 `StitchReaperOS is not
installed`, 20 missing `archive_extract/`, 5 optional `sympy`, 2 missing
`qaz_academy`, 2 mirror tests with no workspace beside them, 1 missing persona
checkout.

## 4. What is true about the system, in one table

| Area | State | Proof |
|---|---|---|
| One ordered tick | running | `test_loop.py`, 545-test suite |
| Memory lifecycle and persistence | running | `docs/MEMORY.md`, `test_memory_lifecycle.py` |
| Consolidation → goal derivation | running | `test_goal_derivation.py`, `goal_derivation_probe.py` |
| Causal suppression with replay-safe evidence | running | `test_causal_suppression.py`, `test_causal_persistence.py` |
| Point trust and the deception objection | running | `test_point_trust.py` |
| Codex storage, concept-expanded recall | running; expansion reached through `CodexBridge` | `codex_probe.py` (0 lexical vs 1 expanded hit) |
| Claim/evidence graph, artifact library | vendored, tested, **not tick-wired** | `test_codex_03.py` |
| QAZ persona at the prompt | running, separate repository | `qaz` builtin, 86 persona tests |
| Godot body | in-engine run passes | §2 |
| Mirror of the core repo | enforced by test | `test_mirror.py` |
| Real sensors, APK, LLM conversation | not implemented, by design or hardware | README "honestly not done" |

## 5. What remains, in order

The owner's direction for the next workstream is **the educational packages and
the QAZ Academy syllabus**, integrating what exists. That reorders the backlog:

1. **QAZ syllabus depth** — **the structured syllabus shipped on 2026-10-28**
   (`qaz_academy` 5.3.0: 120 units, 360 lessons, 10 package surfaces, 360
   citations, all validated and cited against the re-ingested corpus — §8). What
   remains is depth of *lesson content*: richer tasks, more worked examples, and
   assessment items per lesson. That is authoring, not plumbing.
2. **QAZ Phase 4 adapter decision** — synonym layer or embeddings. Still the
   owner's call; build the measurement harness against the committed gold set
   before either is implemented.
3. **Tutor dialogue engine** — the 573-line design (contracts, state machine,
   hint ladder) is unbuilt. Phases 1–2 are pure Python and do not need a UI.
4. **Evidence graph wired into the tick** — scope-enforced first, then Möbius
   writes claims instead of bare conflicts.
5. **Android host protocol + Python reference** — the only Android work that can
   be verified here; Kotlin still needs a JDK/SDK.
6. **Checkpoints (107) / entity identity (109)** — parked by the owner until a
   concrete observable behaviour is named.
7. **Blocked or deliberate seams** — real sensors, APK, LLM conversation.

## 6. Honest limits

- The codex upgrade changed retrieval, but no tick-level A/B has been run to show
  an action differs because of it. The claim is about retrieval, not behaviour.
- `EvidenceGraph` takes ids, not scopes, and is deliberately not exposed to the
  QAZ persona until that changes.
- The mirror check compares `vera_bishop/` only; the split repo's root README is
  not covered.
- The qaz corpus probe **did** run in the follow-up pass: 400 files → 455
  records, 0 failed, and `qaz_probe` exit 0 with a syllabus citation resolving
  to a stored record (§8).
- Nothing here was pushed. Both repositories are committed locally and clean:
  workspace on `catalog-pass`, split repo two commits ahead of `origin/main`.

## 7. How to reproduce this review

```bash
python -m unittest discover -s vera_bishop/tests -t .        # 545, OK (5 skipped)
python -m unittest discover -s stitchreaperos/tests -t .     # 391, OK
python -m unittest discover -s qaz_academy/tests -t .        # 77, OK
(cd split_repos/vera-bishop && python -m unittest discover -s vera_bishop/tests -t .)  # 545, OK (66 skipped)
(cd split_repos/qaz-persona && python -m unittest discover -s tests -t .)              # 86, OK
python -m vera_bishop.tools.recovery_smoke --check
python -m vera_bishop.tools.mirror_check
python -m vera_bishop.tools.godot_live_check --ticks 200
python -m unittest discover -s qaz_academy/tests -t .          # 93, OK
python -m qaz_academy syllabus                                 # 120 units, 360 lessons
python -m vera_bishop.tools.qaz_probe --home /tmp/qaz_codex_full
```

## 8. The syllabus, added the same day (qaz_academy 5.3.0)

`qaz_academy/data/syllabus.json` turns the catalog into a teaching plan: **120
units** (one per module), **360 lessons**, **10 package surfaces**, **360
distinct citations**, 357.8 learner hours. Every lesson names an objective (the
catalog's own `focus`), one importable surface of this package, and
`file:qaz_academy/lessons/<track>/<id>.md` — the exact string the Codex stores as
a record source.

Validation is part of loading, not a convention: a dropped lesson, an undeclared
package, a citation outside the pack convention, or a prerequisite placed after
its dependent lesson is refused by `load_syllabus()` and by sixteen tests in
`qaz_academy/tests/test_syllabus.py`.

The corpus was rebuilt from the repository's own tree:

```
$ python -m vera_bishop.tools.ingest qaz_academy --home /tmp/qaz_codex_full \
    --scope qaz-academy --chunk-over-cap --max-files 600 --max-total-bytes 20000000
files_discovered 400 · created 400 · failed 0   (455 records; academy.json in 29 parts)

$ python -m vera_bishop.tools.qaz_probe --home /tmp/qaz_codex_full     # exit 0
-- qaz syllabus --
units 120, lessons 360, first lesson LANG-L0-01-01
  citation file:qaz_academy/lessons/languages/LANG-L0-01-01.md
  resolves to a stored record: True
```

What this does not do: it adds no lesson text. The objectives are the catalog's
own statements, the packages are this package's own surfaces, and `math_engine`
(JavaScript) and the persona (separate repository) are not claimed as importable.

## 9. The corpus was smaller than the folder it came from

After the syllabus shipped, the owner asked whether the Drive `Random find`
folder held more education material than we had taken. It did: the previous
intake downloaded 10 of 61 items and never read the QAZ compendium family. The
science compendium alone exists in five generations (v1 479 KB → v7 3.27 MB),
with verification packs that map outcomes to concepts, plus a separate
`Computing/IT` curriculum build (1.3 MB zipped, 24 MB of JSON specs).

Fifty-seven files were fetched in three passes, every one byte-checked against
Drive's own `size` and MD5-checked where Drive published a checksum; 145
de-duplicated text files (44.05 MB) were ingested, taking the `qaz-academy` scope
from **455 → 901 records**, with the compendiums stored as `#part-NNNN-of-NNNN`
chunks and real search hits landing inside them. The third pass closed the
domains folder outright — **21 of 21** `*_full_depth.md` — and took the charter
markdown, the master plan/roadmap, the cleanup log, the newest mathematics
reference and the studio-archives integration note.

The earlier claim that the PDFs had no extractor was **wrong**: `pypdf` installs
from pip into a throwaway target, and all eight PDFs extracted — including the
905-page QAZ charter (2,147,976 chars, 18 parts) and the 216-page script
workbook (94,583 chars). Their text is ingested; the PDFs themselves are kept in
`intake/` with the text beside them.

The QAZ education corpus now **matches Drive**: every compendium generation,
every verification and starter pack, all 21 domain files, the Computing/IT
build, the charter and Thomas material, the workbooks and cheat sheets are on
disk and ingested. Drive as a whole does not, and the note names each exclusion
with a reason: five older mathematics reference generations and the workbook
generators (newest taken as canonical), the English visual-dictionary pilot (a
language product), the course snapshots and `00_SOURCE_CHARTER`, nine
`03_qaz_archives_current` app files, the `Vera files` script bulk (≥87 entries
plus a 5.2 GB zip), art plates, two lore PDFs, the GUI prototype and the
superseded roadmap v1. None of those is curriculum text the syllabus would
cite. The two structural limits are unchanged: the corpus is ephemeral in
`/tmp` and the syllabus is still not mapped onto compendium sections.

## 10. The corpus moved out of `/tmp`

`python -m vera_bishop.tools.corpus --rebuild` built `.corpus/qaz_codex` from the
declared sources in **12 s**: 401 files from `qaz_academy/`, 145 from
`intake/random_finds_2026-10-28/qaz_education`, **902 records**, with three
markers verified afterwards (the syllabus's first lesson, the 28-part science
compendium, the 18-part charter text). A fresh process then ran `--check`
(exit 0, `durable True`) and `qaz_probe --home .corpus/qaz_codex`
(`records readable: 902`, `all checks passed`). The corpus is still disposable —
git-ignored, and `intake/` must be re-downloaded before a rebuild on a fresh
checkout — but it is no longer a claim about one machine's `/tmp`.

## 11. Citations point at recovered material

`python -m vera_bishop.tools.catalog_map --rebuild` wrote
`qaz_academy/data/lesson_resources.json`: **360/360 lessons** resolve to a record
in the `qaz-academy` corpus — 66 by a shared heading word, 294 by the corpus's own
subject domain, 0 unmapped — across 16 distinct recovered documents. `--check`
recomputes the map from the corpus and syllabus and exits 0; `qaz_probe --home
.corpus/qaz_codex` prints `mapped citation … (family)` /
`mapped citation resolves: True` and `all checks passed`. Full suite **575 tests
OK (skipped=5)**; `qaz_academy` **110 OK**.

Limits: family rows are domain-level, not paragraph-level. The corpus is a domain
corpus, and calling a 40-word lesson title a match for a 5,000-word domain overview
would be invented precision. A section row is only as good as the heading the
recovered document carries; the matched words are stored per row so the call can
be argued with.
