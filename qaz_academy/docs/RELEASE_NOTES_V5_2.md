# QAZ Academy v5.2 — Depth, Language Craft and Frontier Science

**Released:** 2026-10-25 · **Status:** authored · **Previous release:** v5.1.0

## 1. Headline

v5.2 is a depth release, not another shell. It adds 45 authored lessons in 15 modules, twelve new
editable language-art cards, and the specification fields that make the generated lesson packs
specific:

```text
4 tracks · 120 modules · 360 lessons · 357.8 learner hours
360 full QAZ-standard lesson packs (31 hand-authored, 329 generated)
47 source records · 16 Drive/Notion provenance records
36 editable language-art cards
0 external web dependencies in the explorer
```

Every new lesson carries an authored `why`, a worked-example seed and a terminology table. The
pack generator uses those fields when it writes the 13-section pack, so the new pages make a
subject-specific argument instead of repeating the module abstract.

## 2. Languages — 84 lessons, 28 modules, 36 art cards

Four new modules:

| Module | Level | What it adds |
|---|---|---|
| `LANG-L1-05` Spelling, Morphology and Vocabulary | L1 | morphemes, suffix rules, etymology, academic word families |
| `LANG-L2-05` Poetry: Sound, Shape and Image | L2 | line breaks, enjambment, meter, metaphor, revision |
| `LANG-L3-05` Drama, Media and Information Literacy | L3 | subtext and blocking, framing and bias, source-chain verification |
| `LANG-L4-05` History of English and Sociolinguistics | L4 | contact layers, language change, dialect, idiolect and power |

Twelve new art cards (`ART-025`–`ART-036`) cover morpheme, etymology, line break, stanza, tenor and
vehicle, subtext, framing, source chain, register, dialect, language change and verification. The
frames remain editable learner blocks. No generated images and no audio.

## 3. Programming — 93 lessons, 31 modules

| Module | Level | What it adds |
|---|---|---|
| `PROG-L4-07` Performance, Profiling and Reliability | L4 | benchmark distributions, CPU/memory profiling, timeouts, bounded retries, backpressure |
| `PROG-L5-07` Embedded, Real-Time and Safety-Critical Systems | L5 | memory-mapped I/O and volatile, WCET and scheduling, safety cases, invariants |

The new code examples stay inside the safety contract: no real hardware access, no credentials,
no destructive paths. The C snippets are explicitly labelled as illustrative.

## 4. Mathematics — 87 lessons, 29 modules

| Module | Level | What it adds |
|---|---|---|
| `MATH-L5-07` Geometry, Topology and Invariants | L5 | non-Euclidean geometry, homeomorphism, Euler characteristic, intrinsic curvature |
| `MATH-L5-08` Logic, Sets and Computability | L5 | cardinality, quantifier scope, countermodels, Turing machines, undecidability |
| `MATH-L5-09` Stochastic Processes and Information | L5 | Markov chains, martingales, Brownian motion, entropy and prefix codes |

The bridge now covers all 87 lessons: 47 have at least one verified placement skill and all 87 have
at least one workbook subject. The reference atlas gains topology, logic, computability and
information-theory sections. Topology and computability do not pretend to have dedicated workbook
generators; the bridge says which existing subject is the nearest practice surface.

## 5. Science — 96 lessons, 32 modules

| Module | Level | What it adds |
|---|---|---|
| `SCI-L4-05` Scientific Methods, Measurement and Reproducibility | L4 | uncertainty budgets, controls and confounds, reproducibility vs replication |
| `SCI-L5-07` Quantum Field Theory and the Standard Model | L5 | fields and quanta, gauge symmetry, Feynman diagrams, cross sections |
| `SCI-L5-08` General Relativity and Gravitation | L5 | equivalence principle, field equations, Schwarzschild geometry, gravitational waves |
| `SCI-L5-09` Condensed Matter and Quantum Technology | L5 | bands and phonons, superconductivity, qubits, decoherence, quantum-advantage claims |
| `SCI-L5-10` Astrophysics, Cosmology and Multi-messenger Astronomy | L5 | stellar nucleosynthesis, ΛCDM, combined EM/GW/neutrino inference |
| `SCI-L5-11` Statistical Physics, Complexity and Information | L5 | entropy, phase transitions, universality, networks and emergence |

The ladder now reaches beyond the first advanced-physics survey into the actual frameworks,
calculations and open problems. It remains a curriculum, not a claim that every frontier result is
settled or that "all human knowledge" is a finite checklist.

## 6. Documentation and verification

Updated: `README.md`, `LANGUAGES_LADDER.md`, `PROGRAMMING_LADDER.md`, `SCIENCE_LADDER.md`,
`MATHEMATICS_ENGINE_BRIDGE.md`, `MIGRATION_V5.md`, the generated catalog docs, the site and the
math bridge.

Verification commands:

```bash
python3 -m qaz_academy validate
python3 -m unittest discover -s qaz_academy/tests -t .
python3 scripts/build_qaz_data.py
python3 -m qaz_academy build
node math_engine/audit_v2.js
node math_engine/audit_v3.js
node math_engine/audit_v3_semantics.js
```

The release run recorded 0 validation errors and 53 passing academy tests. The v3 workbook audits
remain at 65,400 structural template runs and 15,750 independent semantic checks.

## 7. Known gaps

- Subject-specialist review is still the real gate. The new QFT, relativity, condensed-matter,
  astrophysics, topology and computability packs are authored candidates.
- Native-speaker review and audio remain out of scope.
- C, Rust, Java and shell examples are not executed by a polyglot CI.
- Topology and computability need dedicated workbook generators before the bridge can claim
  practice coverage rather than nearest-subject mapping.
- Botany is still distributed across biology and Earth systems rather than a dedicated L4–L5
  strand.
- The "Thomas pocket guide" was not located in the available Drive/Notion records, so it is not
  cited. If it is a specific text, add its exact title and locator to the source registry before
  using it as a claim-level source.

## 8. Next gate

Review and execution, not more volume:

1. specialist review of one new module per track;
2. run every Python example in CI and add a polyglot runner;
3. pilot one new assessment per level;
4. native-speaker review of the 36 art cards;
5. decide whether topology, computability and information theory get dedicated workbook
   generators.
