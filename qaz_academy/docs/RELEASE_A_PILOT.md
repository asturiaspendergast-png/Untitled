# Release A — cross-lesson integration pilot

**Status:** design pilot recorded 2026-11-11 · **Release:** A · **Scope:** applying the learning-science module to existing lessons

This record closes the **cross-lesson integration** part of the Release A gate: one existing lesson now uses a mastery scale, and a different existing lesson now runs a formative exit ticket. It does **not** claim learner gains, validated rubrics, independent inter-rater agreement or specialist review. Those remain separate review gates.

## 1. Integration points

| Requirement | Existing lesson | Location | Evidence now in the pack |
|---|---|---|---|
| An existing lesson uses the mastery scale | `MATH-L2-02-03` — Distance and Applications | Section 9, Acceptance test | A local M2–M5 scale with evidence and non-examples, plus an explicit calibration check against the lesson's worked examples |
| An existing lesson uses an exit ticket | `SCI-L4-04-03` — Deep Time and Stratigraphy | Section 9, Acceptance test | Three closed-book items, four response groups and a next-step rule |

Neither lesson was added or renumbered. The catalog remains **121 modules, 374 lessons and 373.2 learner hours**.

## 2. Method

This was a desk pilot with the author as a realistic proxy, not a classroom study.

1. Read each lesson's existing acceptance test and worked example.
2. Add only the instrument that the lesson can support without changing its capability or evidence.
3. Apply the mastery scale to four authored exemplars spanning M2–M5.
4. Complete the exit ticket from the lesson's worked example, then test the sort against four authored response patterns, including two misconceptions.
5. Revise any descriptor or routing rule that produced two defensible readings.
6. Rebuild the catalog and run the normal integrity checks.

The authored exemplars are test material for the instrument. They are not learner responses and are not counted as learner evidence.

## 3. Mastery-scale result — `MATH-L2-02-03`

The scale was applied to four desk exemplars:

| Exemplar | Evidence | Rating |
|---|---|---|
| E1 | Writes the formula and identifies the two coordinate differences, but cannot derive it or handle a negative coordinate. | M2 Recall |
| E2 | Derives the formula from the right triangle and explains the square and positive root, but does not complete three independent distance calculations with units. | M3 Understanding |
| E3 | Derives the formula, computes three distances including a vertical segment, retains exact form and attaches units. | M4 Application |
| E4 | Compares a straight-line distance with a route distance on a map, defends the representation and states the unit limitation. | M5 Transfer |

All four exemplars landed on the intended row. The first draft allowed a copied derivation to satisfy M3; the descriptor now requires the learner to name the hypotenuse and the reason for the positive root. The scale therefore separates explanation from copying, and application from transfer.

**Finding:** the lesson's own worked examples are M4 exemplars, not M5 exemplars. M5 requires the map/route extension or another unfamiliar representation and a written defence. A reviewer must not award M5 from a correctly repeated plane exercise.

**Limit:** one author applied the scale. Independent second-rater agreement was not established, so the scale is a calibrated local instrument, not a validated test.

## 4. Exit-ticket result — `SCI-L4-04-03`

The three items ask for the cross-cutting relationship, the difference between an anchor date and a direct date, and an explicit uncertainty. The desk run completed the ticket from the lesson's worked example:

1. The fault is younger than layer 4 but older than undisturbed layer 5; the cross-cutting principle orders it.
2. The ash date anchors layer 3 at 12 ± 1 Ma. Layer 4 is younger by superposition, but the date does not date layer 4 directly and does not remove the ± 1 Ma uncertainty.
3. The absolute age of layer 4, or the duration of the gap before layer 5, cannot be ordered from the supplied evidence; another date or an additional exposure would be needed.

Four authored responses were then used to test the sort:

| Response | Reasoning | Route |
|---|---|---|
| A | Correct cross-cutting order, anchor date with uncertainty, and a named unresolved event. | Secure |
| B | Says the fault is older than layer 5 because it cuts older layers. | Re-teach cross-cutting |
| C | Treats 12 ± 1 Ma as the exact age of layer 4. | Re-teach dating |
| D | Says every event can be ordered and names no uncertainty. | Incomplete evidence |

The four responses route to four different next moves. One ambiguity was found and fixed: an answer that gives a correct date but omits the uncertainty could have been marked secure. The rule now requires both the anchor and the limit for a secure rating.

**Limit:** the responses are authored test cases, not learner responses. The ticket has been checked for routing clarity, not for classroom effectiveness.

## 5. Decision

- **Closed:** the Release A cross-lesson integration gate — an existing lesson uses the mastery scale and a different existing lesson uses an exit ticket.
- **Not claimed:** learner learning gains, rubric validity, independent inter-rater agreement, specialist review, or a completed classroom pilot.
- **Next review work:** run the scale with two independent raters and at least three learner artefacts; run the exit ticket with a real group and check whether the next-step plan changes the following lesson; record the counts and disagreements in this file or a successor.

The lessons remain `authored` candidates. A design pilot is not a subject review.

## 6. Reproduction checks

```bash
python -m qaz_academy show MATH-L2-02-03 --full
python -m qaz_academy show SCI-L4-04-03 --full
python -m qaz_academy validate
python -m unittest discover -s qaz_academy/tests -t .
```

The two lesson files must retain all 13 QAZ sections, and the catalog counts must remain 121 modules, 374 lessons and 373.2 learner hours.
