# Mathematics Engine Bridge

## 1. What the engine did before v5.2

`math_engine/src/placement.js` defines 17 bands and 57 skills from whole-number facts through
derivatives, integrals, 2×2 determinants, means and combinations. `generator_v2.js` exposed eight
workbook subjects:

- Arithmetic — Order of Operations
- Prime Factorization
- Algebra
- Algebra — Quadratic Equations
- Geometry
- Trigonometry
- Square Roots & Radicals
- Precalculus

The generator has tested templates and an audit harness. It is not a full curriculum; it is a
practice engine with a limited subject surface.

## 2. What v5.2 adds

### 2.1 Bridge

`math_engine/src/qaz_math_bridge.json` maps **all 87** QAZ mathematics lessons to at least one of:

- a verified placement skill in `placement.js`; or
- a named workbook subject in `workbook_catalog.json`.

The bridge is generated from `engine:<skill>` and `workbook:<subject>` tags in the Mathematics
track. Build fails if a lesson has neither target, if a placement id is unknown, or if a workbook
subject is not in the generated catalog.

Forty-seven lessons have a placement skill; all 87 have at least one workbook subject. Placement
skills and workbook subjects are different claims: a placement skill returns a diagnostic band,
while a workbook subject returns practice problems. Neither is a mastery certificate.

The v5.2 mathematics modules (geometry/topology, logic/sets/computability and stochastic
processes/information) extend the reference atlas and the bridge. Topology and computability do
not yet have dedicated workbook generators; they map to geometry, proof/logic, discrete
mathematics and research-model subjects, and the reference marks the difference between a
generated practice set and a teaching section.

### 2.2 Reference expansion

`math_engine/src/reference.md` is a teaching atlas covering the core progression: place value,
fractions/decimals, percents/ratios, integers, inequalities, systems, exponents and logarithms,
sequences/series, limits, derivatives, integrals, probability, descriptive statistics, linear
algebra, discrete mathematics and proof, plus the advanced v3 subjects.

The reference is a teaching aid, not a proof assistant. Every formula should still be checked by a
subject reviewer.

### 2.3 Workbook generator v3

`math_engine/Mathematics_Workbook_Generator_v3.html` is a single-file workbook with **33 subjects
and 218 templates**. It keeps the original eight subjects and adds:

- Place Value & Number Sense
- Fractions & Decimals
- Percents & Ratios
- Integers & Inequalities
- Systems of Linear Equations
- Exponents & Logarithms
- Sequences & Series
- Calculus
- Integrals
- Probability
- Statistics
- Linear algebra
- Discrete mathematics
- Number theory
- Abstract algebra
- Real analysis
- Complex analysis
- Differential equations
- Numerical mathematics
- Mathematical logic
- Optimization
- Applied mathematics
- Mathematical research
- Multivariable Calculus
- Proof & Logic

`math_engine/src/workbook_catalog.json` is the generated manifest of subjects, guide/tip presence
and template counts. `build_v3.js` rebuilds the page, the in-page source and the manifest together.
The v1 and v2 generators remain intact so existing worksheets and links still work.

## 3. Coverage summary

| Engine layer | Count | Meaning |
|---|---:|---|
| Placement bands | 17 | A1–F, from whole-number facts to discrete mathematics |
| Placement skills | 57 | Each has a deterministic generator and distractor logic |
| QAZ mathematics lessons | 87 | Authored curriculum specifications |
| Lessons with a placement bridge | 47 | At least one verified placement skill |
| Lessons with a workbook target | 87 | At least one generated practice subject |
| Workbook subjects v2 | 8 | Original practice surface |
| Workbook subjects v3 | 33 | Adds twenty-five subjects across foundations, analysis, algebra/proof and applications |
| Workbook templates v3 | 218 | Six or more templates per subject, split across easy/medium/hard |

## 4. Verification

```bash
node math_engine/build_v3.js          # rebuild page, source and workbook manifest
node math_engine/audit_v3.js          # 65,400 template runs; structure and numeric checks
node math_engine/audit_v3_semantics.js # 15,750 independent prompt-to-answer checks
node math_engine/audit_v2.js          # original templates still pass
python3 -m qaz_academy validate       # bridge targets and curriculum integrity
python3 -m unittest discover -s qaz_academy/tests -t .
```

`audit_v3.js` checks every generated object for missing fields, non-finite answers, `NaN`,
`undefined`, `Infinity`, `[object Object]`, and numeric-expression mismatches.
`audit_v3_semantics.js` re-parses the printed prompt and recomputes the answer independently for
the ten new v3 subjects; it does not trust the generator's own arithmetic.

The bridge test reads `placement.js`, extracts every `def('...')` id, and fails if a QAZ lesson
points at an id that does not exist. It also fails if a workbook subject is missing from the
manifest or a mathematics lesson is absent from the bridge.

## 5. What is still not automatic

- Some advanced workbook problems ask for a single number from a prose prompt. The semantic audit
  covers the ten new subjects, not every advanced v2 subject.
- A workbook answer is not a proof. Written proof, modelling and lab lessons still require human
  review.
- The placement engine is a diagnostic, not a validated psychometric instrument.

## 6. Source review

The external Python modules and open curricula considered for this track, and the reasons they
were not adopted as content sources, are recorded in
[`MATHEMATICS_SOURCE_REVIEW.md`](MATHEMATICS_SOURCE_REVIEW.md). The short version: the workbook
generator is ours, SymPy stays an optional verification tool, and external curricula are scope
and misconception references only.
