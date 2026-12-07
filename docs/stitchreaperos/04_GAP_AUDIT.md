# 04 — Gap audit: the live tree, 2026-11-06

> **HISTORICAL analysis (2026-10-28).** Current planning: [documentation/00_MASTER_PLAN.md](../../documentation/00_MASTER_PLAN.md).

**The estate is not placeholder-heavy. It is integration-light.**

> **Follow-up, 2026-11-07:** the 1280×720 visual pass now exists in
> [the visual set](visual/README.md). It closes S1 for the session shell and
> partially closes V1: the body, materials, lighting and static composition have
> been seen. Motion, cloth intersections, interaction and Android remain open.
>
> **Follow-up, 2026-11-10:** QAZ method records, the second focus-based domain
> coverage pass and the 200-test suite are in the working tree. Q4 and Q5 below
> record the measured state; the 103 domain gaps remain curriculum work, not a
> completed map.

## Scope and method

I audited the working tree at `eb0f0fc`:

- live packages: `stitchreaperos/`, `vera_bishop/`, `qaz_academy/`, `android_host/`,
  `math_engine/`, `scripts/`, `docs/`, `catalog/`;
- the current session shell and its Godot smoke tests;
- the current state volumes (`docs/volumes/`) and the split-repo persona.

I excluded `artifacts/`, `archive_extract/`, `v0.4.0/`, `v5.2.0/`, `.archive-staging/`,
`drive_dl/`, `intake/` and the generated ZIPs. Those are snapshots, archives or intake
evidence; treating their placeholder text as live TODOs would create false work.

I searched for `TODO`, `FIXME`, `XXX`, `HACK`, `TBD`, `NotImplemented`, `stub`,
`placeholder`, `coming soon`, `WIP` and bare `pass` statements, then read the
authoritative state documents and the code behind the current claims.

## Executive read

1. **The session shell is real and visually recorded.** Boot, login, desktop, dock,
   terminal and logout are wired; the headless smokes pass; a ten-frame 1280×720
   pass now exists. Interaction and motion remain unproven.
2. **The terminal is the most complete component.** 522 tests across the session,
   terminal and QAZ suite, a real PTY and a real VFS. Its missing features are
   documented boundaries, not abandoned stubs.
3. **Vera has a real body and memory but no eyes on the world.** 714 tests with 0 failures and 5 skips, a 39-bone
   rig, headless motion and an upright static display pass; real sensors and conversation are absent.
4. **QAZ Academy is broad and validated, but unreviewed.** 374 lessons, 0 validation
   errors, 0 specialist-reviewed lessons in the latest ledger.
5. **The biggest missing build is still connective tissue:** local learner, mastery and
   learner-state ledgers, eligibility matrix v1, the T01–T12 evaluator, method records
   and a second 121/224 domain coverage pass now exist, but 103 domain gaps and the
   installer remain open; the opt-in 3D Vera feed is now wired.
   QAZ is reachable from the session; the old roadmap called the rest G1–G12, and it is
   still the right map.

## What runs now

| Surface | Evidence | State |
|---|---|---|
| Session shell | Commit `eb0f0fc` plus retry; seven Godot headless smokes; `OS_SMOKE` lines for avatar, shell, terminal, reconnect, QAZ, the opt-in Vera panel and 3D feed; [visual set](visual/README.md) | Wired; static visual pass recorded; codex panel and 3D feed functional; interaction/motion review pending |
| StitchRIP | **522** session/terminal/QAZ tests; real PTY; 46 commands; VFS and boot chain | Mature; limits documented |
| Vera | **714** tests, **0 failures**, 5 skipped; `VERSION` 5.2.54; 39 bones; headless motion; upright display pass; opt-in 3D feed | Working; split mirror clean; codex and 3D feed opt-in; no hardware senses or visual motion review |
| QAZ Academy | **200** tests; `validate` 0 errors; 374 lessons; 47 sources; four-catalog projection validated; 8 method records with provenance; 121/224 domain subtopics mapped | Broad; 103 domain gaps, review and Notion learner-state import missing |
| QAZ persona | **107** tests; P01/P02/P03/P04/P06; P05 open; `qaz` app with server-owned scope, matrix v1, T01–T12 evaluator and separate mastery records | Real split product and session app; no Vera read |
| Android host | Read-only loopback host; signed APK pipeline; probe | Seam proven; no device test |
| Math engine | 33 subjects, 218 templates; four audit harnesses | Working bridge; not the blocker |
| Split mirror | **316 files identical** (exit 0) | Enforcement exists; root is canonical and the mirror is refreshed with `mirror_check --apply` |

## Gap register

Severity is about **what blocks the first credible armor**, not about how interesting
the work is.

### A. Session and OS surface

| ID | Gap | Evidence | Why it matters | Exit test |
|---|---|---|---|---|
| S1 | ~~No visual proof of boot, login, desktop, dock or terminal~~ **Resolved in the working tree** | [Visual set](visual/README.md); `capture_visual.gd`; ten 1280×720 frames, including two live Vera states | The tunic has now been seen as a garment, not just inferred from smoke output | A 1280×720 visual pass, recorded |
| S2 | ~~No retry/reconnect screen for a missing or dead endpoint~~ **Resolved in the working tree** | `SessionClient` re-arms and re-reads the endpoint; the login card offers Retry; `smoke_reconnect.gd` kills one fake server and recovers from a second | A dead server looked like a dead OS | Kill the server; retry from the UI; no invented terminal |
| S3 | One terminal window, no resize path | `Desktop`/`TerminalWindow` support one window; no resize intent | Work is cramped and the window model is incomplete | Two windows or a documented single-window decision |
| S4 | ~~Opt-in Vera codex panel and 3D body feed~~ **Resolved in the working tree** | `vera_window.tscn`; `desktop.gd`; `smoke_vera.gd`; `smoke_vera3d.gd`; `stitchreaperos/session/vera_panel.py`; `TestVeraPanel`; `TestVeraLivePanel`; `AvatarStage` starts `VeraBridge`/`VeraProbe` only with `STITCHREAPEROS_VERA_3D`; the panel reports `LIVE`/`WAITING`/`OFFLINE` | The codex is visible with status, ask and a kill switch; the body feed is opt-in and stops with the panel | Panel status/ask/kill and 3D frame round-trip smokes pass; visual/motion review remains |
| S5 | No installer, image, recovery or packaging | No root installer; no `.deb`/image; no recovery shell | The OS cannot be put on another machine | Clean-machine install and rollback |
| S6 | No 20-layer control scaffold at the root | `V06.04` G1/S01; Godot `os/` is session chrome, not that tree | The OS ambition has no structural home | 20 named layers, each with purpose/status, or a decision to drop them |

### B. Terminal boundaries

| ID | Gap | Evidence | Why it matters | Exit test |
|---|---|---|---|---|
| T1 | Mouse reporting, insert mode and tab stops unimplemented | `stitchreaperos/README.md` limits; `stitchreaperos/docs/TERMINAL_SPEC.md` | Full-screen and editing programs degrade | Capability tests and a real PTY transcript |
| T2 | Long-line readline repaint can leave fragments | Same README | Editing a long command is unreliable | Repaint test across a wrapped line |
| T3 | Mixed external pipeline stage is not interactive | Same README | Full-screen programs need a pure external pipeline | Documented or bridged with a PTY |
| T4 | VFS is not process-wide isolation | Same README; VFS limits | `cd`/external tools still use host paths | Explicit scope statement; no false sandbox claim |
| T5 | Windows has no PTY path | `stitchreaperos/terminal/session.py` falls back to pipes | `top`-class programs degrade on Windows | Documented degradation or ConPTY implementation |
| T6 | No sixel/kitty graphics or OSC 8 hyperlinks | Same README | Modern terminal integration is absent | Capability probe and graceful ignore |

These are **known boundaries**, not hidden stubs. The terminal's own README names them.

### C. Vera

| ID | Gap | Evidence | Why it matters | Exit test |
|---|---|---|---|---|
| V1 | **Partial:** static display pass recorded; no motion/cloth or body checklist | [Visual set](visual/README.md); `V13.05`; `vera_bishop/README.md` | Materials, lighting and composition have been seen; cloth intersections in motion have not | A pose-by-pose display pass with a body checklist |
| V2 | Real sensors are absent | `V08.02`; `vera_bishop/bark/ports.py` has no hardware implementation | She reads a simulated world, not the machine | One real `SensePort`, scoped and permissioned |
| V3 | No C++ bridge | **0** `.cpp`/`.h` files; `V08.02` | The terminal binding is Python-only | A native host through the same command surface |
| V4 | Archive merge incomplete | **17 Python scripts (36 archive files)** in `archive_extract`, triaged but not merged; `V08.02` records an older, larger inventory | Older cognition/adaptation work is stranded | Port or explicitly quarantine each cluster |
| V5 | v4.7 production rules and Bridge Trace v0 absent | `V06.03`; `V08.02` | The reasoning provenance is incomplete | One real verb round-trips Shell → Python → Shell with audit |
| V6 | No LLM conversation | By design; `V08.02` | This is a limit, not a bug | Keep the refusal explicit; decide before adding one |

### D. QAZ Academy

| ID | Gap | Evidence | Why it matters | Exit test |
|---|---|---|---|---|
| Q1 | 0 specialist-reviewed lessons | `CONTRIBUTING.md` (2026-10-30): 0 of 374 | Authored is not reviewed; the catalog is a candidate | A named reviewer signs a rubric-scored lesson |
| Q2 | **Resolved in the working tree:** Notion T01–T12 target eligibility plus local completion/mastery/learner-state ledgers, matrix v1, a `qaz.state` path and one hint write through `qaz.hint`; the four-catalog projection is now derived separately | `V06.03` C05; `MASTER_ROADMAP` G3; `stitchreaperos/session/qaz_eligibility.py`; `stitchreaperos/tests/test_qaz_eligibility.py`; `stitchreaperos/session/qaz_state.py`; `stitchreaperos/tests/test_qaz_state.py`; `qaz.eligibility`; `qaz.state`; `qaz.hint`; `qaz.pathway` / `qaz.complete` / `qaz.mastery`; `vera_bishop/limbs/godot_project/os/tests/smoke_qaz.gd` | The server gates hard/soft/uncertain dependencies, retention, transfer, workload, equivalence, cycles and missing nodes; mastery remains a separate claim | Each named T01–T12 test drives the socket intent and passes; four-catalog integrity passes |
| Q3 | **Resolved in the working tree:** four ID-joined catalogs derived from `academy.json` | `V06.03` G4; `qaz_academy/catalogs.py`; `qaz_academy/tests/test_catalogs.py`; `qaz_academy catalogs` | Knowledge, skills, methods and roadmaps are no longer one blob; 374 lessons and 121 modules are covered exactly once | `qaz_academy catalogs` reports 0 integrity errors; references, IDs, typed edges and cycles are tested |
| Q4 | **Resolved in the working tree:** 8 Notion-sourced method records with per-record provenance (1 mapped, 7 explicitly unmapped); local assessment/mastery record path implemented | `V06.03` G5; `V15.51`; `qaz.mastery`; `mastery-events.jsonl`; `qaz_academy/methods.py`; `qaz_academy/data/methods.json`; `vera_bishop/limbs/godot_project/os/scripts/qaz_view.gd`; `vera_bishop/limbs/godot_project/os/tests/smoke_qaz.gd`; `stitchreaperos/tests/test_qaz_mastery.py` | A scored artifact yields a separate mastery record through the QAZ-window claim form; every method record names its claim, evidence, review stage and Notion anchor | `qaz_academy methods --check` reports 8 records, 1 mapped, 7 unmapped, 0 errors; a scored artifact yields a mastery record through the server intent |
| Q5 | **Second pass implemented in the working tree:** 21 domains / 224 subtopics, 121 mapped (22 full, 99 partial), 103 explicit gaps | `V06.03` C02; `V15.50`; `MASTER_ROADMAP` G11; `qaz_academy/domains.py`; `qaz_academy/data/domains.json`; `qaz_academy/docs/DOMAIN_GAP_BACKLOG.md`; `qaz_academy/tests/test_domains.py` | 103 subtopics still do not map to a current lesson; the map names them and the backlog ranks them instead of guessing | `qaz_academy domains --check` reports 121 mapped, 103 none, 0 errors |
| Q6 | Operator ladder absent | `V06.04` G6/C03 | The 26-unit QAZ 3.0 charter is not a lesson ladder | Units 00–02 authored and tested |
| Q7 | Lesson depth uneven | 31 flagships; rest generated from specs | The catalog is valid but not equally deep | Review sample and author the weak units |
| Q8 | 67 draft assessment items need review | `qaz_academy/README.md`; `qaz_academy/data/ci02_bank.json` | Drafts can be mistaken for approved items | Every item has a reviewer and a rubric |

### E. QAZ persona

| ID | Gap | Evidence | Why it matters | Exit test |
|---|---|---|---|---|
| P1 | P05 personal programming track absent | `V14.03`; eligibility matrix v1 exists, but not the personal track | The tutor cannot yet start from *this* learner's programming history | A pathway from a learner-state fixture |
| P2 | ~~Not a first-class session app~~ **Resolved in the working tree** | `stitchreaperos/session/qaz_app.py` reads the academy catalog; `qaz.scope` returns the banner and scope; `vera_bishop/limbs/godot_project/os/tests/smoke_qaz.gd` covers launch, loss and recovery | The user could not reach the tutor from the tunic | `qaz` app opens with a server-owned scope banner |
| P3 | Persona/corpus boundary needs a live enforcement test | `V14.03`; tests exist in the repo | A boundary that is only documented drifts | A session-level test that QAZ cannot read Vera's records |

### F. Android

| ID | Gap | Evidence | Why it matters | Exit test |
|---|---|---|---|---|
| A1 | No device test | `android_host/README.md` | The APK and wire are unproven on a phone | `--device` produces `PASS device wire` |
| A2 | No writes, sensors or `/sdcard` access | Same README | It is a read-only storage host, not a phone mount | A02/A07 decision, then a scoped write test |
| A3 | Mount decision still open | `V06.05` A02/A07 | Every Android storage path depends on it | One root or two stores, recorded |

### G. Structure, packaging and documentation

| ID | Gap | Evidence | Why it matters | Exit test |
|---|---|---|---|---|
| O1 | 20-layer `StitchReaperguildOS` absent | `V06.04` G1; `catalog/metadata/06_stitchreaper_os/metadata.md` | The OS has no control hierarchy | The 20 layers or a deliberate replacement |
| O2 | Workspace5 tree and live GROK log absent | `V06.04` G2/G10 | The original operating record is not in the repo | A `workspace/` with logs, or a decision to archive it |
| O3 | Art and UI tokens absent | `V06.04` G9; only two `.glb` | The visual direction has no shared token set | Palette/type/spacing tokens consumed by shell and docs |
| O4 | `v5.3.0` snapshot not cut | `V06.04` H03 | The next whole-repo snapshot is undefined | A snapshot build and a green clean-clone test |
| O5 | Installer/recovery absent; ISOs built | `V06.04` packaging; `V06.05` | The OS boots to a live system but cannot install | Install, roll back, uninstall |
| O6 | Stale “current state” documents | See the drift table below | Readers cannot tell what is true | Generated counts or dated headers |

## The TODO and placeholder scan

This is the important distinction the audit found.

| Location | What it looks like | Verdict |
|---|---|---|
| `stitchreaperos/terminal/session.py:55–71` | `raise NotImplementedError` on `start`, `close`, `write`, `drain`, `poll` | **Intentional abstract base.** `PtySession` and `PipeSession` implement it. Do not “fix” the base. |
| `vera_bishop/branches/perception/organ.py:45–64` | Four `NotImplementedError` phase hooks | **Intentional template.** Concrete sense organs implement transduce/normalize/attend/encode. |
| `archive_extract/vera_core_v1/core/learning/coordinator.py:845` | `NotImplementedError` | **Archived evidence.** The live cognition modules were rewritten; do not port this stub as if it were live. |
| `dictionary_pack/v1_7/pack.md` and `.json` | `IMAGE … PLACEHOLDER` strings | **Intentional learner blocks.** The policy is editable art, not generated images. |
| `qaz_academy` language-art cards | 36 editable cards | **Intentional.** No image generation requirement. |
| `qaz_academy/data/ci02_bank.json` | 67 draft assessment items | **Review queue, not code stubs.** They are labelled `draft_item_needs_review`. |
| `catalog/areas.json` | 25 novel roadmap stubs described as placeholders | **Drive creative-writing evidence.** Out of the OS build scope. |
| Live packages scanned | no `TODO`/`FIXME` markers | **No abandoned commented stubs found.** The work is missing capability, not hidden comments. |

The last row is easy to misread. A clean TODO scan does **not** mean the project is
finished; it means the unfinished work is expressed as absent features, failing
reviews or open decisions rather than as comments left in code.

## Documentation drift

These are not all equally severe, but they are the reason a new reader cannot trust a
number without checking it.

| Document | Says | Current evidence |
|---|---|---|
| `docs/000_START_HERE.md` | 360 packs | updated 2026-11-10 to **374** packs |
| `vera_bishop/README.md` | 545 tests, 5 skipped (older line) | **714** tests, 0 failures, 5 skipped; mirror clean |
| `catalog/VERA_STATUS_2026-10-28.md` | working copy 5.2.22; 545 tests | `VERSION` **5.2.54**; 714 tests, 0 failures, 5 skipped |
| `MASTER_ROADMAP.md` | tip `c2da651`; 53 tests | Current commit is **`eb0f0fc`**; suites are larger |
| `qaz_academy` CLI | prints “QAZ Academy 5.2.0” | `qaz_academy/VERSION` is **5.4.93**; catalog data is 5.2.0 |
| `V06.03` | game layer has no desktop/dock | Now partially true: the session shell has a desktop and dock, headless |
| `V06.04` | 0 of 360 reviewed | **0 of 374** in the latest review ledger |

Do not repair these by editing generated volumes by hand. The generated volumes have a
source and a check; prose counts should point at a generated table or a command.

## Ranked queue

### P0 — make the tunic true

1. ~~Visual pass at 1280×720; fix layout, typography, avatar composition.~~ **Resolved in the working tree:** ten frames in [the visual set](visual/README.md); Z-up body and login overlap fixed. Interaction remains.
2. Endpoint retry/reconnect — **resolved in the working tree**; `smoke_reconnect.gd` covers loss and recovery, and the existing restart test preserves geometry.
3. Refresh the live-state documents or add dated headers; stop quoting stale counts.
4. Decide the one-window baseline and document it.

### P1 — put the plate on

5. Opt-in Vera codex panel window and 3D body feed — **done in the working tree**; visual/motion review remains.
6. ~~QAZ persona as a session app with a scope banner.~~ **Resolved in the working tree.**
7. **Local slice in the working tree:** completion/mastery ledgers + the learner-state event model (relationship, quest, mastery state, consented memory) + eligibility matrix v1 + the T01–T12 evaluator with deterministic selection, explicit rejection reasons and scored mastery records; `qaz.state` serves the model, the window summarizes it, and `qaz.hint` records one hint observation; Notion import remains; method records are in the working tree with per-record provenance.
8. **Resolved in the working tree:** the four-catalog projection and its 1,118 typed edges; the domain map has a second 121/224 pass (22 full, 99 partial; 103 gaps remain).

### P2 — make it armor

9. Review pipeline: named specialists, rubrics, 0/374 becomes a moving number.
10. Installer/image, 20-layer scaffold, art tokens, Android mount decision.

## What this audit did not do

- It did not run an interactive visual review; a static 1280×720 pass is recorded in [the visual set](visual/README.md).
- It did not visually review the opt-in Vera panel or its 3D motion; `smoke_vera.gd` and `smoke_vera3d.gd` prove lifecycle and frame arrival, not composition.
- It did not run the Android `--device` test; there is no phone.
- It did not re-enumerate all of Drive or Notion; it retrieved only the two eligibility pages needed to close Q2.
- It did not subject-review 374 lessons; that requires named humans.
- It did not claim that a clean test suite means the content is correct.

## Reproduction

```bash
python -m unittest discover -s stitchreaperos/tests -t .     # 522
python -m unittest discover -s vera_bishop/tests -t .        # 714, 5 skipped
python -m unittest discover -s qaz_academy/tests -t .        # 200
python -m qaz_academy validate                               # 0 errors
python -m qaz_academy catalogs                               # 0 integrity errors
(cd split_repos/qaz-persona && python -m unittest discover -s tests -t .)  # 107
python -m vera_bishop.tools.mirror_check                     # 316 files identical (exit 0)
```

The Godot smokes need a Godot 4.3 binary and the generated boot frames:

```bash
make boot-frames
.tools/godot/Godot_v4.3-stable_linux.x86_64 --headless \
  --path vera_bishop/limbs/godot_project \
  --script res://os/tests/smoke_shell.gd
.tools/godot/Godot_v4.3-stable_linux.x86_64 --headless \
  --path vera_bishop/limbs/godot_project \
  --script res://os/tests/smoke_reconnect.gd
.tools/godot/Godot_v4.3-stable_linux.x86_64 --headless \
  --path vera_bishop/limbs/godot_project \
  --script res://os/tests/smoke_qaz.gd
```

The audit's conclusion is not "the project is empty." It is "the body is built; the
nervous system is next."
