# Mathematics Source Review

**Date:** 2026-10-30
**Scope:** Python modules and open curricula considered for the QAZ mathematics track.
**Decision:** author the curriculum in-house. Use external material as a checklist for scope,
sequence and misconceptions, never as a source of copied prose, questions or assets.

## 1. What we already have

The repository already contains a working practice engine and a safe symbolic pattern:

- `math_engine/src/placement.js` — 57 seeded placement skills across 17 bands, with exact
  fraction helpers and distractor generation.
- `math_engine/generators_v3.js` — 33 workbook subjects and 218 templates, with independent
  audit harnesses.
- `vera_bishop/limbs/tools/algebra.py` — an optional SymPy solver that verifies every result by
  substitution before reporting it.

That is a problem generator and a verification pattern, not a curriculum. The curriculum remains
the authored lesson packs and delivery scripts in `qaz_academy`.

## 2. Python modules evaluated

| Candidate | Finding | Decision |
|---|---|---|
| `mathgenerator` 1.5.0 | MIT, last released 2022, unmaintained; declares SymPy and SciPy; no documented seed interface. | Do not adopt. |
| SymPy 1.14.0 | Mature BSD symbolic library, but not a curriculum and not an equivalence oracle. `simplify()` is heuristic. | Keep optional, behind the existing `sympy` extra; verify by substitution. |
| `fractions` / `decimal` | Stdlib, exact and deterministic for the current arithmetic. | Use as the basis for any future answer kernel. |
| Pint 0.26.2 | Useful when units and dimensional analysis become central. | Defer; not needed for L0/L1 arithmetic. |
| `jsonschema` 4.26.0 | General schema validation, but the current handwritten validators already enforce the catalog. | Do not add a dependency without a concrete need. |
| nbgrader / Otter-Grader | Notebook and code-assignment workflows; the wrong layer for the JSON tutor. | Do not adopt. |
| QTI, Common Cartridge, SCORM, xAPI | Packaging and interoperability standards, not an authoring or mastery engine. | Revisit only if an LMS export becomes a requirement. |

The core package keeps zero runtime dependencies. Adding SciPy through a generator, or making
SymPy mandatory, would break that design without supplying curriculum.

## 3. Curriculum references

These are scope and misconception references. Their licences are recorded so a later contributor
does not mistake access for permission to copy. Verify at asset level before any reuse.

- **Oak National Academy** — API and bulk JSON expose units, lessons, quizzes, answer keys and
  misconceptions under the Open Government Licence v3, with attribution. Older content from
  before September 2022 has a more restrictive licence. API access needs a key.
  [API](https://open-api.thenational.academy/) ·
  [bulk data](https://open-api.thenational.academy/bulk-download) ·
  [terms](https://www.thenational.academy/legal/terms-and-conditions-api-version)
- **Illustrative Mathematics** — first edition CC BY 4.0; v.360 CC BY-NC 4.0.
  [Terms](https://illustrativemathematics.org/terms-of-use/)
- **Open Up Resources 6–8** — generally CC BY 4.0, but specified unit assessments are excluded.
  [Licensing](https://www.openupresources.org/help-support/licensing-questions/)
- **Siyavula** — unbranded books CC BY 3.0 and adaptable; branded books CC BY-ND 3.0 and not
  adaptable.
  [Textbooks](https://www.siyavula.com/read)
- **OpenStax** — the mathematics titles checked report CC BY-NC-SA 4.0 and are college-level.
  Check the title-level licence.
  [College Algebra preface](https://openstax.org/books/college-algebra-2e/pages/preface)
- **CK-12** — custom educational-purpose licence, not a blanket Creative Commons licence.
  [Licence](https://info.ck12.org/curriculum-materials-license)
- **Khan Academy** — the legacy public REST API was scheduled for removal in 2020; most content
  is CC BY-NC-SA. Use only as an explanatory-sequence reference.
  [API notice](https://github.com/Khan/khan-api)
- **Common Core State Standards** — limited public licence plus a separate commercial licence.
  Use identifiers and scope with care.
  [Public licence](https://thecorestandards.org/public-license/) ·
  [Commercial licence](https://thecorestandards.org/commercial-license/) ·
  [Developer identifiers](https://thecorestandards.org/developers-and-publishers/)

Evaluation datasets are for testing tutoring and item quality, not for sourcing lessons:
GSM8K (MIT), MathDial (CC BY-SA 4.0) and FoundationalASSIST (CC BY-NC 4.0).
[GSM8K](https://github.com/openai/grade-school-math) ·
[MathDial](https://github.com/eth-nlped/mathdial) ·
[FoundationalASSIST paper](https://arxiv.org/html/2602.00070v1)

## 4. Working rule

Algorithms, sequencing ideas and misconception categories can inform our design. Prose, worked
examples, practice items and assets stay ours. Even where a licence permits adaptation, QAZ does
not import third-party lesson text. If a future lesson follows an external sequence closely,
record the alignment and the licence in the lesson notes rather than copying the source.

No external module or curriculum was added to the build for this decision. The next internal
step is a small stdlib `Fraction`/`Decimal` answer kernel, piloted on one lesson before it is
adopted across the track.
