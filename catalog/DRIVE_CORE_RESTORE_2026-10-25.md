# The restored `core/` — what came back, and what it turned out to be

**2026-10-25 · the `08_VERA_BISHOP/core/` question is now answered with evidence**

The consolidation pass left one blocker: `00_DRIVE_BUILD_2026-09-29/core/` was in
the trash (`1hALnuAfGvOXcJOKymdMN3pcA9hwkkbUh`), so the Drive build could not run
as a unit, and the "restore `core/` or declare Drive archive-only" decision was
listed as the owner's. It has been restored. This is what is actually there.

## 1. The restored folder is empty — and nothing was lost

| | |
|---|---|
| Restored folder | `core`, id `1hALnuAfGvOXcJOKymdMN3pcA9hwkkbUh` |
| `trashed` | **false** — the restore worked |
| Parent | `00_DRIVE_BUILD_2026-09-29` (`1VoH5-hvpd2QJ9KIIgoq4-HukO8aC5pJL`) |
| Children | **0** |

The parent is a small tkinter build of Vera:

| Entry | Kind | Size |
|---|---|---|
| `Vera_main.py` | file | 1,982 B |
| `Vera_smoke_test.py` | file | 5,598 B |
| `Vera_gui_smoke_test.py` | file | 3,812 B |
| `Vera_README.md` | file | 6,977 B |
| `gui/Vera_main_window.py` | file | 9,313 B |
| `gui/__init__.py` | file | 43 B |
| `config/settings.json` | file | 124 B |
| `plugins/` | folder | — |
| `core/` | folder | **empty** |

Those scripts import exactly five modules that are not in the folder:

```
core.Vera_log_setup   core.Vera_memory   core.Vera_personality / _v5
core.Vera_brain       core.Vera_file_learner
```

No trashed object of those names remains anywhere (`trashed = true and name
contains 'Vera'` → 0 results; `trashed = true` folders named `core` → 0). The
restore was complete; the folder came back as it left.

## 2. The complete core was never in the trash

It is `Base/01_core_engine/core` — id `1iUysR8CvW3qMXoVeWxGQ8srKA30Np5cT`,
parent `01_core_engine` (`1Kim0zJnT0yQIMIFAaRa6Wk1jm2f621bI`), `trashed: false`,
**22 entries**. It contains both naming generations side by side:

| Name | Size (B) | md5 |
|---|---|---|
| `__init__.py` | 44 | `cc52a46bfb778302e6939eb0c4a4efde` |
| `brain.py` | 10,408 | `80743b18fd291e595de1a7406ed186ee` |
| `memory.py` | 8,917 | `dfdc3e1ca8ca700295421096a7ad8298` |
| `personality.py` | 8,255 | `b5b103ffdef3258e3174278b237b64a4` |
| `tokenizer.py` | 2,319 | `a0ee3c8834bc6036c22e414eefeb7001` |
| `log_setup.py` | 2,141 | `aa9685b7e998c02055fa56cc9347f9ad` |
| `file_learner.py` | 3,126 | `b961aabe26b88e6654cc4f32106c479d` |
| `thought_lattice.py` | 7,332 | `d907af18318d71180d895ace9f862fbd` |
| `subconscious_loop.py` | 10,040 | `8fa7f7ece8142bf6a257233657105288` |
| `cognitive_regions.py` | 5,622 | `404dc65bacf0c0425eb829e223fd6c47` |
| `avatar_self_image.py` | 4,645 | `4acc19875e72c1578f96ccc77f5f8bdd` |
| `Vera_brain.py` | 6,315 / 6,297 | `afdad004…` / `371955dc…` |
| `Vera_memory.py` | 5,480 / 5,462 | `11bcef50…` / `6b33bd6d…` |
| `Vera_personality.py` | 12,887 | `714a37cf6c87f8358e30b9ae2b933b9c` |
| `Vera_personality_v5.py` | 28,017 / 27,992 | `6dc7914f…` / `e448d408…` |
| `Vera_tokenizer.py` | 2,319 | `a0ee3c8834bc6036c22e414eefeb7001` |
| `Vera_log_setup.py` | 958 | `52907c19e65e4c47999872e735610431` |
| `Vera_file_learner.py` | 3,126 | `b961aabe26b88e6654cc4f32106c479d` |
| `Vera_brain_v5_integration_example.py` | 2,380 / 2,315 | `bd7f30aa…` / `9cf8007a…` |

Two `Vera_*` files per name are **different revisions**, not copies: the sizes
and hashes differ (`Vera_brain` 6,315 vs 6,297; `Vera_personality_v5` 28,017 vs
27,992). The pairs that *are* identical — `Vera_tokenizer.py` = `tokenizer.py`,
`Vera_file_learner.py` = `file_learner.py` — are the same module under the old
and new naming convention. Both are kept: one line of import decides which name a
given build needs, and nothing here is proven unreferenced.

## 3. Verdict

1. **Nothing was lost.** The restored folder is an empty stub from an older
   build; the real core lives under `Base/01_core_engine/core` and has all 22
   entries. The "restore `core/`" blocker is therefore **closed, not deferred**.
2. **Do not copy the full core into `00_DRIVE_BUILD_2026-09-29/core/`.** That
   would create a third copy of the same modules to satisfy one old build. The
   old build stays what it is: a snapshot, kept, not runnable in place.
3. **Drive is archive-only for Vera's development** — the choice the
   consolidation pass offered. `vera_bishop/` in the repo is the codebase.
4. **The empty folder stays** as the record of the build's real state. Deleting
   it would remove the evidence that this build was already incomplete when it
   was archived.

## 4. What was taken from it

`thought_lattice.py` is the one piece the living tree never had. It is now
`vera_bishop/branches/cognition/lattice.py` (Vera 5.2.2), ported rather than
rewritten, with three changes that are law-driven (deterministic, synchronous,
bounded) and one real defect fixed: the archived diffusion conserved activation
exactly, so a thought could never fade.

Since **5.2.3** it is no longer write-only: `Attention.select` reads `totals()`
before each tick and applies a gain capped at 1.25×, scaled against the strongest
concept and ignored below activation 0.5. A held concept can move a percept into
attention, but a clearly more salient percept still wins, and a faded concept
stops influencing.

Still in the archive, listed so it is not mistaken for done:

* `subconscious_loop.py` — the threaded driver and the self-study/daydream loops.
* `cognitive_regions.py` — the region generators that seed the lattice.
* `tokenizer.py`, `memory.py`, `brain.py` — a from-scratch Markov pipeline that
  `veracodex` and the branches now cover; merge only what is not duplicated.
* `Vera_personality_v5.py` — the 937-line model the living `personality.py` was
  derived from; still the reference for the parts that were dropped.

These are checklist item **V12** (archive merge), not this pass.
