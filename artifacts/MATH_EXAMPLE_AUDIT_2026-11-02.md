# Mathematics worked-example audit — 2026-11-02

## Scope

- 87 mathematics teaching scripts.
- 348 structured worked examples (4 per lesson).
- 1,641 worked-example steps.

The audit reads `qaz_academy/data/teaching/MATH-*.json` and checks the
structured `steps` that also feed the lesson packs.

## Result

**No arithmetic mismatches found.**

| Measure | Count |
|---|---:|
| Worked examples screened | 348 |
| Steps inspected | 1,641 |
| Equation chains extracted | 1,471 |
| Numeric comparisons recomputed | 513 |
| Comparisons skipped as symbolic / non-numeric | 1,353 |
| Examples with at least one numeric comparison | 193 |
| Examples with no numeric equality | 155 |

The checker recomputes plain numbers, fractions, ratios, tuples and unit-bearing
values. It uses a rounding-aware tolerance so printed values such as
`0.8333` are not treated as errors against `5/6`. Intentional contradiction
steps such as `0 = -2` are excluded from the failure count.

One apparent failure was traced to interval notation (`]_1^5`) being read as a
standalone power. The parser was corrected; it was not a lesson error.

## Findings outside the numeric result

1. **Resolved in 5.4.91: literal paragraph markers in five generated packs.**
   `MATH-L2-03-01`, `MATH-L2-03-02`, `MATH-L2-04-01`, `MATH-L2-04-02` and
   `MATH-L2-04-03` contained literal `\n\n` sequences in section 5, so their
   examples ran together instead of forming separate paragraphs. The source
   now uses real newlines, and a regression test rejects the escaped form.

2. **Resolved in 5.4.92: two packs had three labelled prose examples.**
   `MATH-L2-01-03` and `MATH-L2-02-03` had three `**Example N**` labels in the
   pack even though their teaching JSON contains four structured worked
   entries. The composite-figure pack now separates its first two accounts,
   the distance pack labels its existing derivation as Example 1, and a
   regression test requires four labels in every mathematics pack.

3. **Resolved in 5.4.93: symbolic coverage completed.**
   All 155 examples without a numeric equality were reviewed, including their
   755 structured steps. Two content defects were found and corrected; the
   remaining 153 passed. This closes the gap left by the numeric checker.

## Symbolic / non-numeric audit

| Measure | Count |
|---|---:|
| Examples reviewed | 155 |
| Steps reviewed | 755 |
| Examples passed as written | 153 |
| Content defects corrected | 2 |

The 155 examples cover place value and arithmetic, algebra and functions,
geometry, calculus, matrices and complex analysis, proof and logic, and
applied probability and numerical methods.

Corrected defects:

1. **`MATH-L0-01-01` #2 — zero removal reversed.** The original text said
   removing the thousands zero produced 3,058 and removing the tens zero
   produced 35,008. From 30,508 those removals produce **3,508** and **3,058**
   respectively. The generated source, the teaching script and the pack now
   use the correct values.
2. **`MATH-L5-03-03` #2 — wrong converse.** The original text said the
   converse was “every even number is a cube” and that it was false. The
   converse of “n^3 even implies n even” is “n even implies n^3 even,” which
   is true. The generated source, the teaching script and the deep proof pack
   now state the actual converse.

## Guardrail

The two corrections and nine high-risk verified claims are recorded in
`qaz_academy/tests/data/math_claim_registry.json`. The claims cover the
salary totals, Hamming block error, spherical and hyperbolic distances,
torus curvature, entropy, channel capacity and the weather-chain stationary
law and simulation. The test `test_audited_math_claims_stay_aligned` checks
every registry entry against the generator, teaching script, pack and built
catalog, and rejects the old formulations. New audited claims can be added
to the registry without changing test code.

Targeted checks independently reproduced the salary totals, Hamming(7,4)
block-error value, spherical and hyperbolic side lengths, torus curvatures,
entropy, channel capacity, and the weather-chain stationary vector. An
independent seed-2026 simulation of the weather chain landed inside the
published intervals; exact batch means remain implementation-dependent.

Limitation: proof and logic correctness was reviewed by hand, not by a
theorem prover. The numeric checker still certifies only comparisons it can
parse; this symbolic review supplements rather than replaces it.

## Reproduce

```bash
python artifacts/verify_math_examples.py
```

The full output, including every example without a numeric comparison, is in
`artifacts/math_example_audit.log`.
