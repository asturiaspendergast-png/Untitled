# documentation/ — the planning source

**Plan version 4.23 · 2026-12-02.** This folder is the single planning source for every
project in this repository. It does not replace source code, evidence records or the
frozen snapshots. It replaces **five current planning layers** (plus historical intake) with one indexed set.

Read [`00_MASTER_PLAN.md`](00_MASTER_PLAN.md) first, then
[`08_PROJECT_CHECKLISTS.md`](08_PROJECT_CHECKLISTS.md) for the project you own, then
[`07_NEXT_STEPS.md`](07_NEXT_STEPS.md) for the Linux queue. The base is Debian
**13.8 “trixie”** (point pin rechecked 2026-11-26).

## The rule

> A plan item is a claim about work. A claim without an exit test is a wish.
> Every item here has an exit test, and no item is done until that test is evidenced.

## What is here

| File | Answers |
|---|---|
| [`00_MASTER_PLAN.md`](00_MASTER_PLAN.md) | What is the plan, what drifted, what is the order (part 1 of 2) |
| [`00_MASTER_PLAN_PART2.md`](00_MASTER_PLAN_PART2.md) | Part 2: the findings, the verified status table with the OS-L and OS-T splits, the phases and gates, the supersession map |
| [`01_PROJECT_REGISTER.md`](01_PROJECT_REGISTER.md) | Which projects exist, where they live, what state they are in |
| [`02_INDEX.md`](02_INDEX.md) | Every file in this set, every planning document reviewed, every item count |
| [`03_RESEARCH_PROTOCOL.md`](03_RESEARCH_PROTOCOL.md) | How to research a topic before touching it, with citations and dates |
| [`04_GATES.md`](04_GATES.md) | What counts as evidence, and what may never be claimed |
| [`05_DECISIONS.md`](05_DECISIONS.md) | The rulings, with date, reason and reversal condition |
| [`06_CONTRACTS_AND_RISKS.md`](06_CONTRACTS_AND_RISKS.md) | The seams between projects and the risk register |
| [`07_NEXT_STEPS.md`](07_NEXT_STEPS.md) | The step-by-step queue, with commands |
| [`08_PROJECT_CHECKLISTS.md`](08_PROJECT_CHECKLISTS.md) | One gate-ordered checkbox list per project |

## The volumes

| Volume | Project | Priority |
|---|---|---|
| [V01](volumes/V01_OPERATING_SYSTEMS/V01.00_OVERVIEW.md) | Operating systems — Linux first; Android, Windows, macOS, BSD and embedded/RTOS separate | **P0** |
| [V02](volumes/V02_SHELL_SESSION_FRONTEND/V02.00_OVERVIEW.md) | Shell, session service, desktop, Godot freeze, UE5 migration | P1 |
| [V03](volumes/V03_VERA_BISHOP/V03.00_ROADMAP.md) | Vera Bishop | P2 |
| [V04](volumes/V04_QAZ_ACADEMY/V04.00_ROADMAP.md) | QAZ Academy | P2 |
| [V05](volumes/V05_PERSONA_MATH_GEM/V05.00_OVERVIEW.md) | QAZ Persona, mathematics engine, Gem | P2 |
| [V06](volumes/V06_ART_AND_ASSETS/V06.00_ROADMAP.md) | Art, rigs and assets | P3 |
| [V07](volumes/V07_CORPUS_AND_DATA/V07.00_ROADMAP.md) | Drive, Notion, dictionary, novels, codex corpus | P3 |
| [V08](volumes/V08_INFRA_RELEASE_DOCS/V08.00_OVERVIEW.md) | CI, release, packaging, documentation, tests | P1 support |

Each project has its own committed roadmap (work that must happen) and each volume
keeps a backlog of embellishments (work that would make it better). Backlog items are numbered and
never counted as commitments. The 520 second-pack ideas added in v4.0 are backlog only. Together they hold **1,180 backlog ideas** and
**729 committed items**; [`02_INDEX.md`](02_INDEX.md) carries the exact counts. V01–V08
have second embellishment packs; V01.14 adds a third OS pack for the expanded OS
layer.

## What this set is not

- Not a second copy of the repository. Every project keeps its canonical path.
- Not a promise that anything compiles, boots or ships. The evidence ladder in
  [`04_GATES.md`](04_GATES.md) governs what may be said.
- Not an edit of the old documents. `MASTER_ROADMAP.md`, `docs/volumes/`,
  `catalog/` and the per-track TODOs stay as evidence and are indexed, not erased.
- Not a reason to delete a track. Windows, Android, macOS, BSD, embedded/RTOS and the Godot shell stay.

## Verify this set

```bash
make estate-check
```

It runs `plan-check` and `docs-check`, then `documentation/tools/check_estate.py`:
every file indexed, every item ID unique, every declared count matching its table,
every link and `#fragment` resolving, every volume complete, every file within the
64,000-byte filing guard, the 1,909-item split and
the catalog totals agreeing with the source, and every superseded layer banner-ed at
`00_MASTER_PLAN.md`. It writes nothing.
