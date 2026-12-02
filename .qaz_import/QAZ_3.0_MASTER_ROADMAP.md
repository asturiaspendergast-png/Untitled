# QAZ 3.0 — Master Roadmap
**Delivery plan for turning the canonical charter (`QAZ_3.0_MASTER_PLAN.md`) into the real QAZ Academy programming course**

> **HISTORICAL — intake, not the planning authority.** This QAZ 3.0 delivery plan is kept as
> source evidence. Current plan: [documentation/00_MASTER_PLAN.md](../documentation/00_MASTER_PLAN.md).
> Current QAZ canon: [QAZ 4.0 persona charter](../qaz_academy/docs/QAZ_4_0_PERSONA_CHARTER.md),
> [knowledge and mastery matrix](../qaz_academy/docs/QAZ_KNOWLEDGE_MASTERY_MATRIX.md) and
> [research engine](../qaz_academy/docs/QAZ_RESEARCH_ENGINE.md). It is not a competing roadmap.

Status: living document. Phases A–F below are the source charter's own phasing, verbatim in spirit, with real current-state tracking added (the source didn't have this — it's new).

---

## Phase A — Lock the foundation
*Charter, lesson template, archive structure, Unit Zero, Unit One*

Source charter's own wording: "lock the QAZ charter, lesson template, archive structure and Unit Zero/Unit One."

| Piece | State |
|---|---|
| QAZ charter (identity, doctrine, teaching philosophy) | **Done** — consolidated in `QAZ_3.0_MASTER_PLAN.md` §1–2 |
| Lesson template (13-part "QAZ Standard") | **Done** — §5 |
| Archive/folder structure | **Specified**, not built — §3. No `MASTER_PLAN_ROADMAP-QAZ_CHARTER/00_CHARTER/` etc. exists in Drive yet |
| Product-deployment boundaries (AI disclosure, no romantic framing) | **Done** — `QAZ Academy/QAZ_PERSONA_PRODUCT_BOUNDARIES.md`, additive to the charter, not in the charter itself |
| Unit Zero full content | **Written** (charter §6) — not yet built as an actual interactive lesson on the site |
| Unit One full content | **Written** (charter §7) — not yet built as an actual interactive lesson on the site |
| "Hacked terminal" intro sequence | **Sketched** (one example line in conversation) — not built |

**Phase A is content-complete, build-not-started.** Nothing here blocks moving to content work; it blocks nothing to start Unit Zero/Unit One as actual site pages next.

## Phase B — Units Two through Nine
*Network, Python, C, analysis labs*

Recon/Scanning, Python Systems, C/C++, Shell Scripting, Networking, Web/API Security, Reverse Engineering, Cryptography. Charter has topic + shared method only for all eight (Master Plan §8) — no full lesson content exists yet for any of them. This is the first real content-writing phase: each unit needs its own Lesson Template (§5) filled in for real, the way Units Zero and One already are.

## Phase C — Windows, Android, kernel, embedded, cloud, forensics, detection
Windows Internals, Android/Termux/AOSP, Linux Kernel, Embedded/IoT/RF, Cloud/DevSecOps, Digital Forensics, Detection Engineering/SIEM, Threat Modeling. Same state as Phase B: topic-only.

## Phase D — AI, games, RPG, compilers, DSLs
AI/ML/AI Security, Game Engines, RPG Systems, Compilers/DSL Design. Topic-only. Units 20–21 (game engines, RPG systems) are also where this course and the StitchReaperguildOS game project most directly overlap — worth sequencing alongside that project rather than in isolation, given the shared engineering domain (Master Plan §9).

## Phase E — Mathematics and natural sciences
Units 23–24, plus the separate Science Masterplan (Master Plan §10: math/physics/chemistry/biology/botany progressions). **Note:** `QAZ Academy/Mathematics/` already has a working placement-test-and-workbook generator, built independently of this charter, before this document existed. That's a *different* math product (general K–adult practice workbooks) from what QAZ's Science Masterplan describes (math as engineering substrate for Units 22–23). Worth deciding whether these stay separate or the QAZ course references the existing workbook tool rather than building its own math content — flagging, not deciding here.

## Phase F — Cross-unit capstones
Unit 25 (Legacy Capstone). Depends on everything above existing first.

---

## StitchReaper engineering track (runs alongside, not part of A–F)
Source's own staged order: foundation → runtime → terminal → VFS → Vera → developer environment → RPG → integrated desktop → native optimization → platform research → AOSP/device work. This is the *game's* build order (tracked in `VBStruct/`), separate from the QAZ *course's* phase order above, even though Units 20–21 and Vera Bishop's own bridge architecture connect the two.

---

## Recommended near-term order, given where things actually stand
This isn't in the source — it's a proposal based on current state:

1. Build Unit Zero and Unit One as real, working site content first (content already exists — §6–7 of the Master Plan — this is the highest ratio of "ready to build" to "effort").
2. Build the "hacked terminal" intro sequence as the course's entry point (small, self-contained, high impact on whether the voice lands).
3. Get a read on whether the voice/format is working before writing Units 2–9 from scratch (Phase B) — five units' worth of new content is a lot to commit to before checking the first two land.
4. Resolve the math-content question (Phase E note above) before it's actually blocking anything, since it's cheap to decide now and annoying to unwind later.

## Open, not decided here
- Exact folder structure in Drive (Master Plan §3 is a spec, not yet built as real folders).
- Whether "QAZ folder"'s charter files move into `VBStruct/` or `QAZ Academy/` — see `Kat/DECISIONS.md` (now resolved toward `QAZ Academy/Programming/`, see the 2026-09-30 addendum).
- Sequencing against the StitchReaperguildOS game build.
