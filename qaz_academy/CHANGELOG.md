# QAZ Academy — version record

## Unreleased — Release A · learning science

Six learning-engine lessons are authored as a new Science module, `SCI-L4-06`
(Learning Science and Assessment), numbered `SCI-L4-06-01` through `SCI-L4-06-06`:
mastery definitions, three learning theories, memory, retrieval practice, spacing,
and formative assessment. Each is a direct Markdown pack with all 13 sections, a
worked example, terminology, laboratory, assignment, acceptance test, troubleshooting,
mentor log and bibliography.

- `SCI-L5-01` now requires `SCI-L4-05` explicitly, so inserting the module does not
  make L5 physics depend on learning science.
- The domain map closes six original gaps as `full`: `D19-01`, `D02-01`, `D02-02`,
  `D02-04`, `D02-05` and `D19-02`. Coverage is now 121/224 (22 full, 99 partial),
  with 103 explicit gaps.
- The catalog is now 4 tracks, 121 modules, 374 lessons and 373.2 learner hours;
  the four-catalog projection has 1,118 typed edges (370 `requires`, 748 `applies`).
- No version bump: catalog data remains at `5.2.0` and the package at `5.4.93`.
- The packs are authored, not specialist-reviewed. The cross-lesson integration
  gate is now recorded in `docs/RELEASE_A_PILOT.md`: `MATH-L2-02-03` uses a local
  M2–M5 mastery scale and `SCI-L4-04-03` runs a three-item exit ticket. This is a
  desk/realistic-proxy pilot, not learner evidence or specialist review.
- The pilot adds no lesson IDs. The catalog remains 121 modules, 374 lessons and
  373.2 learner hours.

## 5.4.93 — 2026-11-02 · correct two symbolic worked-example claims

The symbolic audit reviewed all 155 worked examples that had no numeric equality. It found two content defects: `MATH-L0-01-01` #2 reversed the numbers produced by removing the thousands and tens zeros, and `MATH-L5-03-03` #2 described a false cube claim as the converse. Both are corrected in the generated source, the teaching script and the deep proof pack; the remaining 153 examples passed review.

- `MATH-L0-01-01` now shows that removing the thousands zero gives 3,508 and removing the tens zero gives 3,058.
- `MATH-L5-03-03` now states the actual converse: n even implies n^3 even.
- Targeted numeric checks reproduced the salary, Hamming, spherical, hyperbolic, torus, entropy, capacity and Markov-chain values.
- A JSON claim registry now drives the consistency test across the generator, teaching scripts, packs and catalog; it is seeded with the two corrections and nine high-risk verified claims from the salary, Hamming, curvature, entropy, capacity and Markov-chain checks.
- Registry schema 2 adds numeric assertions with executable formulas and explicit tolerances; it now carries 27 claims and 51 checks across 13 lessons, including 16 additional audited worked examples. The test evaluates the arithmetic and finds each value in every artifact without depending on one exact text format. Textual anchors remain only where the wording carries the claim.
- Mutation tests corrupt one salary formula and one teaching-script value and require the claim gate to reject both, so the failure path is covered rather than assumed.
- The academy catalog data remains at `5.2.0`; the package version is now `5.4.93`.

## 5.4.92 — 2026-11-02 · reconcile every mathematics worked-example set

Two hand-authored packs exposed three labelled examples while their structured scripts carried four worked entries. `MATH-L2-01-03` now separates its first account into Examples 1 and 2, and `MATH-L2-02-03` labels its existing distance-formula derivation as Example 1 before renumbering the three applications.

- All 87 mathematics packs now show four labelled worked examples, matching their structured teaching scripts.
- A regression test enforces exactly four labels in every mathematics pack's worked-example section.
- No arithmetic or explanatory wording changed; the composite figure and distance calculations remain the same.
- The academy catalog data remains at `5.2.0`; the package version is now `5.4.92`.

## 5.4.91 — 2026-11-02 · restore paragraph breaks in five mathematics packs

Five L2 lesson examples carried double-escaped newlines, so their four examples and procedure ran together as one paragraph. The source strings now use real newlines, and a regression test rejects literal `\n\n` in any mathematics pack.

- `MATH-L2-03-01`, `MATH-L2-03-02`, `MATH-L2-04-01`, `MATH-L2-04-02` and `MATH-L2-04-03` now render separate example paragraphs.
- No wording or arithmetic changed.
- All 87 mathematics packs keep four structured worked examples and at least nine glossary terms.
- The academy catalog data remains at `5.2.0`; the package version is now `5.4.91`.

## 5.4.90 — 2026-11-02 · give every mathematics glossary a working minimum

The remaining 22 mathematics term tables that held five to eight entries now carry nine or ten. Additions are limited to terms the lessons already use or need to distinguish: coefficients and like terms, per-unit rates, coordinate axes, zero and undefined slope, trends, perpendicular height, angle relationships, Pythagorean triples, the product property of square roots, function domain and range, endpoints, rigid transformations, consistent and inconsistent systems, back-substitution, quadratic standard form and the quadratic formula, power laws, logarithmic domain restrictions, and exponential growth and decay.

- All 87 mathematics lessons now have at least nine reference terms.
- No worked example or practice item was changed in this pass; it is a glossary-only patch.
- The teaching-script floor remains four worked examples and four practice items.
- The academy catalog data remains at schema/release `5.2.0`; the package version is now `5.4.90`.

## 5.4.89 — 2026-11-02 · give the arithmetic bridge four full runs

The ten mathematics delivery scripts that still had two or three worked examples now carry four worked cases and four practice items. Five cases were already present in the generated packs and have been synchronized back into the scripts; five new cases close conceptual gaps in fraction equivalence, mixed-number borrowing, repeating decimals, part-to-whole ratios and proportional tables.

- `MATH-L0-04-01` adds an invalid-renaming diagnosis: adding the same amount to numerator and denominator does not preserve a fraction.
- `MATH-L0-04-02` adds borrowing across a whole in `3 1/4 - 1 5/6`.
- `MATH-L0-04-03` adds the repeating decimal `5/6 = 0.8333... = 83 1/3%`.
- `MATH-L1-01-01` separates part-to-part from part-to-whole using a paint mix.
- `MATH-L1-01-02` tests a table and rejects an additive row that breaks a proportion.
- The five packs whose fourth case already existed now have that case in their delivery script too. Every one of the ten scripts has four practice items.
- The ten terminology tables now carry nine or ten entries. New terms include common factor, improper fraction, bar notation, part-to-whole ratio, constant of proportionality, percentage point, additive inverse, negative base and equivalent equations.
- The teaching-script test now requires four worked cases and four practice items, so the floor cannot regress.
- The academy catalog data remains at schema/release `5.2.0`; the package version is now `5.4.89`.

## 5.4.88 — 2026-11-02 · audit the mathematics track without flattening it

A full mathematics audit checked every lesson, teaching script, generated pack, bridge mapping and engine generator. All 87 lessons and 29 modules resolve, every JSON and Python/JavaScript file parses, and the workbook audits remain clean.

- Preserve paragraph breaks and Markdown tables in generated `Why` and `Worked example` sections. The previous prose normaliser flattened four worked examples, and the radical table, into one dense paragraph.
- Restore the decimal approximations in `MATH-L2-02-02`'s six-radical worked answer; its prompt asked for both exact forms and one-decimal estimates.
- The audit found no missing lessons, modules, citations, workbook targets or bridge entries. It did find depth variation in the older material: 10 lessons use two or three worked examples, 10 use three practice items, and 32 terminology tables have five to eight entries. Those are recorded as review work rather than silently rewritten here.
- The academy catalog data remains at schema/release `5.2.0`; the package version is separate and is now `5.4.88`.

## 5.4.87 — 2026-11-02 · every composite has a prime skeleton

`MATH-L0-03-03` (Factors and Primes) now has an authored pack and delivery script. It lists factor pairs, applies divisibility tests, classifies primes and composites, uses the square-root bound to justify a prime claim, and decomposes composites into prime factors.

- `data/teaching/MATH-L0-03-03.json` — four worked examples, four practice items with hints, and a mastery check on factor lists, 91 and 97, prime factorization and the status of 1 and 2.
- The lesson has ten reference terms, including factor, factor pair, prime, composite, prime factorization, divisibility test and perfect square.
- The teaching-script total is 87; Multiplication and Division is complete with three authored lessons.
- The mathematics track is complete: 87/87 lessons are authored and 29/29 modules are complete.

The catalog remains at 120 modules and 368 lessons. No mathematics lesson remains unauthored. Authored status is not the same as specialist review, so the remaining work is review, piloting and correction rather than first-draft coverage.

## 5.4.86 — 2026-11-02 · whole groups, honest leftovers

`MATH-L0-03-02` (Division and Remainders) now has an authored pack and delivery script. It distinguishes equal sharing from grouping, records quotient and remainder, enforces remainder < divisor, converts remainders to fractional form, and interprets a leftover differently when a problem asks for full groups or for enough groups to hold everything.

- `data/teaching/MATH-L0-03-02.json` — four worked examples, four practice items with hints, and a mastery check on exact division, six quotient/remainder calculations, fractional forms, inverse checks and a packing decision.
- The lesson has ten reference terms, including dividend, divisor, quotient, remainder, equal sharing, grouping, divisible and fractional part.
- The teaching-script total is 86; Multiplication and Division now has two authored lessons.

The catalog remains at 120 modules and 368 lessons. The next unauthored mathematics lesson is `MATH-L0-03-03` (Factors and Primes); one lesson remains in `MATH-L0-03`.

## 5.4.85 — 2026-11-02 · rows and groups tell the same story

`MATH-L0-03-01` (Equal Groups and Arrays) now has an authored pack and delivery script. It connects repeated addition to multiplication, names factors and products, uses arrays to make commutativity visible, and rejects unequal rows where a single multiplication fact would misrepresent the total.

- `data/teaching/MATH-L0-03-01.json` — four worked examples, four practice items with hints, and a mastery check on equal groups, array dimensions, rotation, real-world arrays and the additive error 6 × 4 = 10.
- The lesson has ten reference terms, including equal groups, factor, product, repeated addition, array, row, column and commutativity.
- The teaching-script total is 85; Multiplication and Division now has one authored lesson.

The catalog remains at 120 modules and 368 lessons. The next unauthored mathematics lesson is `MATH-L0-03-02` (Division and Remainders); two lessons remain in `MATH-L0-03`.

## 5.4.84 — 2026-11-02 · let the relationship choose the operation

`MATH-L0-02-03` (Word Problems and Inverse Checks) now has an authored pack and delivery script. It models result, change and start unknowns, writes two different stories for one equation, distinguishes a missing part from a removal, and checks every answer with the inverse operation.

- `data/teaching/MATH-L0-02-03.json` — four worked examples, four practice items with hints, and a mastery check on part-part-whole models, unknown changes and starts, two stories for one relationship, and a keyword-driven addition error.
- The lesson has ten reference terms, including word problem, quantity, unknown, equation, bar model, inverse operation and unit.
- The teaching-script total is 84; Addition and Subtraction is complete with three authored lessons.

The catalog remains at 120 modules and 368 lessons. The next unauthored mathematics lesson is `MATH-L0-03-01` (Equal Groups and Arrays); three lessons remain in `MATH-L0-03`.

## 5.4.83 — 2026-11-02 · make every exchange visible

`MATH-L0-02-02` (Column Algorithms) now has an authored pack and delivery script. It aligns numbers by place value, performs column addition with carries and subtraction with borrows, and annotates the borrow chain through zeros. Six worked problems are checked with inverse operations.

- `data/teaching/MATH-L0-02-02.json` — four worked examples, four practice items with hints, and a mastery check on carries, borrows through zero, inverse checks and a smaller-from-larger digit error.
- The lesson has ten reference terms, including column algorithm, place-value column, regroup, carry, borrow, decompose and inverse operation.
- The teaching-script total is 83; Addition and Subtraction now has two authored lessons.

The catalog remains at 120 modules and 368 lessons. The next unauthored mathematics lesson is `MATH-L0-02-03` (Word Problems and Inverse Checks); four lessons remain across `MATH-L0-02` and `MATH-L0-03`.

## 5.4.82 — 2026-11-02 · make the unknown fact familiar

`MATH-L0-02-01` (Facts and Strategies) now has an authored pack and delivery script. It teaches number facts through make-ten, near doubles and fact families, records a 20-fact strategy log, distinguishes addition's commutativity from subtraction's direction, and uses marked facts for spaced review.

- `data/teaching/MATH-L0-02-01.json` — four worked examples, four practice items with hints, and a mastery check on make ten, near doubles, complete fact families, strategy classification and a commutative-subtraction error.
- The lesson has ten reference terms, including number fact, addend, doubles, near doubles, make ten, number bond, fact family and inverse operations.
- The teaching-script total is 82; Addition and Subtraction now has one authored lesson.

The catalog remains at 120 modules and 368 lessons. The next unauthored mathematics lesson is `MATH-L0-02-02` (Column Algorithms); five lessons remain across `MATH-L0-02` and `MATH-L0-03`.

## 5.4.81 — 2026-11-02 · estimate before you trust

`MATH-L0-01-03` (Estimation and Reasonableness) now has an authored pack and delivery script. It estimates sums and differences by rounding to a common place, records error direction, builds lower and upper bounds, and uses those checks to reject claims that are the wrong size. It also shows the limit of the method: an answer can pass an estimate and a range yet still be wrong by a small amount.

- `data/teaching/MATH-L0-01-03.json` — four worked examples, four practice items with hints, and a mastery check on five-sum estimation, bounds, difference direction, a plausible-looking wrong claim and front-end adjustment.
- The lesson has ten reference terms, including estimate, exact value, reasonableness, friendly number, front-end estimation, compensation, underestimation and range.
- The teaching-script total is 81; Place Value and Number Sense is complete with three authored lessons.

The catalog remains at 120 modules and 368 lessons. The next unauthored mathematics lesson is `MATH-L0-02-01` (Facts and Strategies); six lessons remain across `MATH-L0-02` and `MATH-L0-03`.

## 5.4.80 — 2026-11-02 · compare first, round second

`MATH-L0-01-02` (Compare, Order and Round) now has an authored pack and delivery script. It compares numbers place by place, orders sets on a number line, and rounds to the nearest ten, hundred and thousand using the test-digit rule. It also separates exact comparison from approximate values: rounding can merge two distinct numbers into a tie, but it cannot reverse their exact order.

- `data/teaching/MATH-L0-01-02.json` — four worked examples, four practice items with hints, and a mastery check on comparison symbols, ascending and descending order, rounding at three precisions, halfway ties and a carried round.
- The lesson has ten reference terms, including compare, ascending order, descending order, number line, rounding place and test digit.
- The teaching-script total is 80; Place Value and Number Sense now has two authored lessons.

The catalog remains at 120 modules and 368 lessons. The next unauthored mathematics lesson is `MATH-L0-01-03` (Estimation and Reasonableness); seven lessons remain across the three open L0 modules.

## 5.4.79 — 2026-11-02 · the value of a position

`MATH-L0-01-01` (Place Value) now has an authored pack and delivery script. It reads and builds four- and five-digit numbers, separates face value from place value, treats zero as a placeholder, converts between standard and expanded form, and demonstrates ten-for-one regrouping.

- `data/teaching/MATH-L0-01-01.json` — four worked examples, four practice items with hints, and a mastery check on expanded form, composing from place-value parts, zero placeholders, shifts and exchanges.
- The lesson has ten reference terms, including digit, base-ten system, face value, place value, place-value chart, expanded form and zero placeholder.
- The teaching-script total is 79; Place Value and Number Sense now has one authored lesson.

The catalog remains at 120 modules and 368 lessons. The next unauthored mathematics lesson is `MATH-L0-01-02` (Compare, Order and Round); eight lessons remain across the three open L0 modules.

## 5.4.78 — 2026-11-02 · information has a floor

`MATH-L5-09-03` (Entropy, Coding and Information) now has an authored pack and delivery script. It computes entropy, builds and checks Huffman trees, applies Kraft's inequality, contrasts optimal codes when ties leave the tree non-unique, introduces entropy rate for sources with memory, and computes binary symmetric channel capacity.

- `data/teaching/MATH-L5-09-03.json` — four worked examples, four practice items with hints, and a mastery check on entropy, Huffman coding, Kraft feasibility, mutual information and compression limits.
- The lesson has ten reference terms, including entropy, self-information, joint and conditional entropy, mutual information, prefix code, Kraft inequality, Huffman code, entropy rate and channel capacity.
- The teaching-script total is 78; Stochastic Processes and Information is complete with three authored lessons.

The catalog remains at 120 modules and 368 lessons. The next unauthored mathematics lesson is `MATH-L0-01-01` (Place Value); the three L0 modules `MATH-L0-01` through `MATH-L0-03` remain open.

## 5.4.77 — 2026-11-02 · fair games still wander

`MATH-L5-09-02` (Random Walks, Martingales and Brownian Motion) now has an authored pack and delivery script. It simulates symmetric walks, checks mean-zero and √n variance scaling, proves the compensated-square martingale, distinguishes time and scale in martingale tests, derives Brownian covariance and quadratic variation, and shows why optional stopping fails at the first hit of 1.

- `data/teaching/MATH-L5-09-02.json` — four worked examples, four practice items with hints, and a mastery check on walk distributions, quadratic martingales, Brownian scaling, optional stopping and simulation design.
- The lesson has ten reference terms, including random walk, martingale, filtration, quadratic variation, Brownian motion, Donsker's theorem, optional stopping, recurrence and scaling limit.
- The teaching-script total is 77; Stochastic Processes and Information now has two authored lessons.

The catalog remains at 120 modules and 368 lessons. The next lesson is `MATH-L5-09-03` (Entropy, Coding and Information).

## 5.4.76 — 2026-11-02 · the long run is a fixed vector

`MATH-L5-09-01` (Markov Chains and Stationary Distributions) now has an authored pack and delivery script. It builds a three-state weather chain, computes one- and two-step distributions, solves and checks a stationary law, contrasts periodic and reducible chains, and compares the algebra with a seeded batch simulation.

- `data/teaching/MATH-L5-09-01.json` — four worked examples, four practice items with hints, and a mastery check on transition matrices, fixed points, ergodicity, simulation uncertainty and state design.
- The lesson has ten reference terms, including Markov property, transition matrix, stationary distribution, irreducibility, aperiodicity, ergodicity and detailed balance.
- The teaching-script total is 76; Stochastic Processes and Information now has one authored lesson.

The catalog remains at 120 modules and 368 lessons. The next lesson is `MATH-L5-09-02` (Random Walks, Martingales and Brownian Motion).

## 5.4.75 — 2026-11-02 · some questions have no algorithm

`MATH-L5-08-03` (Computability, Halting and Gödel) now has an authored pack and delivery script. It traces a binary-successor Turing machine, proves the halting problem undecidable by diagonalization, reduces HALT to HALTε, and explains Gödel's incompleteness through the proof predicate and diagonal lemma.

- `data/teaching/MATH-L5-08-03.json` — four worked examples, four practice items with hints, and a mastery check on decidability, recognizability, reduction, incompleteness and termination analysis.
- The lesson has ten reference terms, including Turing machine, configuration, decidable and recognizable languages, halting problem, many-one reduction, universal Turing machine and Gödel sentence.
- The teaching-script total is 75; Logic, Sets and Computability is complete with three authored lessons.

The catalog remains at 120 modules and 368 lessons. The next module is `MATH-L5-09` (Stochastic Processes and Information); its first lesson is `MATH-L5-09-01` (Markov Chains and Stationary Distributions).

## 5.4.74 — 2026-11-02 · validity is not truth

`MATH-L5-08-02` (Propositional and Predicate Logic) now has an authored pack and delivery script. It builds truth tables, distinguishes validity from soundness, refutes invalid arguments with countermodels, tracks quantifier scope, and formalises ambiguous natural-language claims.

- `data/teaching/MATH-L5-08-02.json` — four worked examples, four practice items with hints, and a mastery check on De Morgan, hypothetical syllogism, a countermodel, quantified negation and soundness.
- The lesson has ten reference terms, including proposition, truth table, tautology, logical equivalence, valid argument, countermodel, predicate, quantifier and scope.
- The teaching-script total is 74; Logic, Sets and Computability now has two authored lessons.

The catalog remains at 120 modules and 368 lessons. The next lesson is `MATH-L5-08-03` (Computability, Halting and Gödel).

## 5.4.73 — 2026-11-02 · some infinities cannot be listed

`MATH-L5-08-01` (Sets, Relations and Functions) now has an authored pack and delivery script. It checks equivalence relations, separates injections, surjections and bijections, constructs an explicit bijection from N to Z, enumerates N × N, and proves that (0,1) and P(N) are uncountable by diagonalization.

- `data/teaching/MATH-L5-08-01.json` — four worked examples, four practice items with hints, and a mastery check combining finite function counts, countability, diagonalization and equivalence classes.
- The lesson has ten reference terms, including relation, equivalence relation, injection, surjection, bijection, cardinality and diagonal argument.
- The teaching-script total is 73; Logic, Sets and Computability now has one authored lesson.

The catalog remains at 120 modules and 368 lessons. The next lesson is `MATH-L5-08-02` (Propositional and Predicate Logic).

## 5.4.72 — 2026-11-02 · curvature from the inside

`MATH-L5-07-03` (Manifolds, Curvature and the Shape of Space) now has an authored pack and delivery script. It computes principal and Gaussian curvature for spheres, cylinders and tori, separates intrinsic from extrinsic curvature, applies the Theorema Egregium to map distortion, and uses Gauss–Bonnet to connect curvature to Euler characteristic.

- `data/teaching/MATH-L5-07-03.json` — four worked examples, four practice items with hints, and a mastery check on curvature scaling, developable surfaces, torus signs and global topology.
- The lesson has ten reference terms, including manifold, chart, principal curvatures, Gaussian curvature, Theorema Egregium, isometry and Gauss–Bonnet.
- The teaching-script total is 72; Geometry, Topology and Invariants is complete with three authored lessons.

The catalog remains at 120 modules and 368 lessons. The next module is `MATH-L5-08` (Logic, Sets and Computability); its first lesson is `MATH-L5-08-01` (Sets, Relations and Functions).

## 5.4.71 — 2026-11-02 · invariants survive the stretching

`MATH-L5-07-02` (Topology: Continuity and Invariants) now has an authored pack and delivery script. It computes Euler characteristic from cell decompositions, classifies five surfaces by orientability and boundary, proves separation from an invariant, and shows why a continuous bijection need not be a homeomorphism.

- `data/teaching/MATH-L5-07-02.json` — four worked examples, four practice items with hints, and a mastery check on genus, crosscap number, boundary components and compactness.
- The lesson has ten reference terms, including homeomorphism, compactness, orientability, Euler characteristic, genus and connected sum.
- The teaching-script total is 71; Geometry, Topology and Invariants now has two authored lessons.

The catalog remains at 120 modules and 368 lessons. The next lesson is `MATH-L5-07-03` (Manifolds, Curvature and the Shape of Space).

## 5.4.70 — 2026-11-02 · angle sums reveal curvature

`MATH-L5-07-01` (From Euclid to Curved Space) now has an authored pack and delivery script. It compares Euclidean, spherical and hyperbolic geometry through the parallel postulate, geodesics, angular excess and defect, Gauss–Bonnet, and the three distance laws.

- `data/teaching/MATH-L5-07-01.json` — four worked examples, four practice items with hints, and a mastery check on spherical area scaling, hyperbolic defect, triangle classification and a spherical distance calculation.
- The lesson has ten reference terms, including parallel postulate, geodesic, Gaussian curvature, angular excess, angular defect and Gauss–Bonnet.
- The teaching-script total is 70; Geometry, Topology and Invariants now has one authored lesson.

The catalog remains at 120 modules and 368 lessons. The next lesson is `MATH-L5-07-02` (Topology: Continuity and Invariants).

## 5.4.69 — 2026-11-02 · know which parameter matters

`MATH-L5-06-03` (Mathematical Modelling and Sensitivity) now has an authored pack and delivery script. It defines a two-parameter saturating model, derives local sensitivities and elasticities, builds a 10% one-at-a-time table, propagates independent uncertainty, and shows how the operating point changes identifiability.

- `data/teaching/MATH-L5-06-03.json` — four worked examples, four practice items with hints, and a mastery check combining elasticity, finite perturbations, uncertainty and calibration design.
- The lesson has ten reference terms, including parameter, calibration, validation, elasticity, one-at-a-time analysis, uncertainty propagation and identifiability.
- The teaching-script total is 69; Complex Analysis and Mathematical Modelling is complete with three authored lessons.

The catalog remains at 120 modules and 368 lessons. The next module is `MATH-L5-07` (Geometry, Topology and Invariants); its first lesson is `MATH-L5-07-01` (From Euclid to Curved Space).

## 5.4.68 — 2026-11-02 · uncertainty has a price

`MATH-L5-06-02` (Information Theory and Coding) now has an authored pack and delivery script. It computes entropy for skewed sources, builds Huffman codes, checks the Kraft inequality, evaluates a binary symmetric channel, and separates Hamming-distance guarantees from observed block error.

- `data/teaching/MATH-L5-06-02.json` — four worked examples, four practice items with hints, and a mastery check connecting entropy, optimal coding, repetition and a Hamming(7,4) code.
- The lesson has ten reference terms, including self-information, entropy, prefix code, Kraft inequality, channel capacity and Hamming distance.
- The teaching-script total is 68; Complex Analysis and Mathematical Modelling now has two authored lessons.

The catalog remains at 120 modules and 368 lessons. The next lesson is `MATH-L5-06-03` (Mathematical Modelling and Sensitivity).

## 5.4.67 — 2026-11-01 · analytic is stronger than smooth

`MATH-L5-06-01` (Complex Functions and Residues) now has an authored pack and delivery script. It tests the Cauchy–Riemann equations on z² and z̄, computes simple and higher-order residues, evaluates contour integrals, and turns a real trigonometric integral into a residue calculation.

- `data/teaching/MATH-L5-06-01.json` — four worked examples, four practice items with hints, and a mastery check combining analyticity, two simple poles and a pole of order two.
- The lesson has ten reference terms, including complex differentiability, analytic function, Cauchy–Riemann equations, pole, residue and residue theorem.
- The teaching-script total is 67; Complex Analysis and Mathematical Modelling now has one authored lesson.

The catalog remains at 120 modules and 368 lessons. The next lesson is `MATH-L5-06-02` (Information Theory and Coding).

## 5.4.66 — 2026-11-01 · from divisibility to keys

`MATH-L5-05-03` (Primes, Modular Arithmetic and Cryptography) now has an authored pack and delivery script. It computes modular inverses with the extended Euclidean algorithm, works a toy RSA round trip and a Diffie–Hellman exchange, and separates the underlying number theory from the security assumptions and implementation failures.

- `data/teaching/MATH-L5-05-03.json` — four worked examples, four practice items with hints, and a mastery check combining RSA, Diffie–Hellman, padding and authentication.
- The lesson has ten reference terms, including modular inverse, Euler's totient, RSA, Diffie–Hellman and discrete logarithm.
- The teaching-script total is 66; Real Analysis, Algebra and Number Theory is complete with three lessons.

The catalog remains at 120 modules and 368 lessons. The next module is Complex Analysis and Mathematical Modelling; its first lesson is `MATH-L5-06-01` (Complex Functions and Residues).

## 5.4.65 — 2026-11-01 · axioms before algebra

`MATH-L5-05-02` (Groups, Rings and Fields) now has an authored pack and delivery script. It audits Z, Q, Z/6Z and Z/5Z against the group and field axioms, exposes zero divisors and failed inverses, and shows why a prime modulus produces a field.

- `data/teaching/MATH-L5-05-02.json` — four worked examples, four practice items with hints, and a mastery check on the group, monoid, field and unit structure of Z/8Z.
- The lesson has ten reference terms, including binary operation, closure, identity, inverse, group, ring, zero divisor and field.
- The teaching-script total is 65; Real Analysis, Algebra and Number Theory now has two authored lessons.

The catalog remains at 120 modules and 368 lessons. The next lesson is `MATH-L5-05-03` (Primes, Modular Arithmetic and Cryptography).

## 5.4.64 — 2026-11-01 · completeness supplies the limit

`MATH-L5-05-01` (Completeness and Limits) now has an authored pack and delivery script. It proves a bounded monotone sequence converges from the least-upper-bound property, contrasts the reals with the rational gap at sqrt(2), and separates Cauchy convergence from mere boundedness.

- `data/teaching/MATH-L5-05-01.json` — four worked examples, four practice items with hints, and a mastery check on a monotone recurrence, a rational gap and bounded nonconvergence.
- The lesson has ten reference terms, including supremum, monotone convergence, Cauchy sequence, nested intervals and the Bolzano–Weierstrass theorem.
- The teaching-script total is 64; Real Analysis, Algebra and Number Theory now has one authored lesson.

The catalog remains at 120 modules and 368 lessons. The next lesson is `MATH-L5-05-02` (Groups, Rings and Fields).

## 5.4.63 — 2026-11-01 · a step is not universal

`MATH-L5-04-03` (Optimisation and Stability) now has an authored pack and delivery script. It solves
bounded and unbounded linear programs graphically, runs gradient descent at stable and unstable
learning rates, and shows how one curvature direction can diverge while another converges.

- `data/teaching/MATH-L5-04-03.json` — four worked examples, four practice items with hints, and a
  mastery check combining a linear program with a two-dimensional stability and rescaling analysis.
- The lesson has ten reference terms, including objective function, feasible region, vertex, learning
  rate, condition number and numerical stability.
- The teaching-script total is 63; Numerical Methods and Optimisation is complete with three lessons.

The catalog remains at 120 modules and 368 lessons. The next module is Real Analysis, Algebra and
Number Theory; its first lesson is `MATH-L5-05-01` (Completeness and Limits).

## 5.4.62 — 2026-11-01 · sample, weight, refine

`MATH-L5-04-02` (Numerical Integration) now has an authored pack and delivery script. It derives
composite trapezoid and Simpson weights, compares their truncation errors on a smooth exponential,
and shows a narrow peak where coarse Simpson loses to trapezoid before the asymptotic order takes
over.

- `data/teaching/MATH-L5-04-02.json` — four worked examples, four practice items with hints, and a
  mastery check integrating 1/(1+x) against ln 2 while diagnosing the peaked case.
- The lesson has ten reference terms, including quadrature, composite rule, degree of exactness,
  truncation error, adaptive quadrature and convergence order.
- The teaching-script total is 62; Numerical Methods and Optimisation now has two authored lessons.

The catalog remains at 120 modules and 368 lessons. The next lesson is `MATH-L5-04-03`
(Optimisation and Stability).

## 5.4.61 — 2026-11-01 · bracket, then accelerate

`MATH-L5-04-01` (Root Finding) now has an authored pack and delivery script. It runs bisection and
Newton on the same square-root problem, compares their error and cost, demonstrates a Newton
two-cycle, and explains why a double root defeats bisection and degrades Newton to linear
convergence.

- `data/teaching/MATH-L5-04-01.json` — four worked examples, four practice items with hints, and a
  mastery check comparing three bisection and three Newton iterations on x^2 - 3.
- The lesson has ten reference terms, including bracket, bisection, Newton step, quadratic
  convergence, residual, stopping criterion and multiplicity.
- The teaching-script total is 61; Numerical Methods and Optimisation now has one authored lesson.

The catalog remains at 120 modules and 368 lessons. The next lesson is `MATH-L5-04-02`
(Numerical Integration).

## 5.4.60 — 2026-11-01 · justify every step

`MATH-L5-03-03` (Proof Methods) now has an authored pack and delivery script. It proves a parity claim
directly, proves a cube-parity implication by contrapositive, proves the irrationality of √3 by
contradiction, and establishes a binomial identity combinatorially.

- `data/teaching/MATH-L5-03-03.json` — four worked examples, four practice items with hints, and a
  mastery check that builds a four-proof portfolio covering divisibility, parity, infinite primes and
  a two-group counting identity.
- The lesson has ten reference terms, including direct proof, contrapositive, contradiction, cases,
  induction and combinatorial proof.
- The teaching-script total is 60; Discrete Mathematics and Proof is complete with three lessons.

The catalog remains at 120 modules and 368 lessons. The next module is Numerical Methods and
Optimisation; its first lesson is `MATH-L5-04-01` (Root Finding).

## 5.4.59 — 2026-11-01 · order, then adjacency

`MATH-L5-03-02` (Combinatorics and Graphs) now has an authored pack and delivery script. It counts
ordered codes with and without repetition, separates permutations from combinations, handles
indistinguishable letters and lattice paths, and models an Euler-trail problem as a graph.

- `data/teaching/MATH-L5-03-02.json` — four worked examples, four practice items with hints, and a
  mastery check combining speaker schedules with a six-edge graph.
- The lesson has ten reference terms, including permutation, combination, binomial coefficient,
  multiset permutation, degree and Euler trail.
- The teaching-script total is 59; Discrete Mathematics and Proof now has two authored lessons.

The catalog remains at 120 modules and 368 lessons. The next lesson is `MATH-L5-03-03`
(Proof Methods).

## 5.4.58 — 2026-11-01 · quantify, then negate

`MATH-L5-03-01` (Logic and Quantifiers) now has an authored pack and delivery script. It builds truth
tables for implication and contrapositive, translates quantified statements over explicit domains,
negates nested claims, distinguishes `∀x ∃y` from `∃y ∀x`, and separates vacuous truth from a
counterexample.

- `data/teaching/MATH-L5-03-01.json` — four worked examples, four practice items with hints, and a
  mastery check translating and negating three statements about primes, parity and integer order.
- The lesson has ten reference terms, including proposition, implication, converse, contrapositive,
  universal quantifier, existential quantifier and counterexample.
- The teaching-script total is 58; Discrete Mathematics and Proof now has one authored lesson.

The catalog remains at 120 modules and 368 lessons. The next lesson is `MATH-L5-03-02`
(Combinatorics and Graphs).

## 5.4.57 — 2026-11-01 · fields before formulas

`MATH-L5-02-03` (Direction Fields and Numerics) now has an authored pack and delivery script. It reads
slope fields and isoclines, applies Euler's method with explicit error tables, tests step-size
stability, and compares numerical approximations with exact solutions.

- `data/teaching/MATH-L5-02-03.json` — four worked examples, four practice items with hints, and a
  mastery check combining a direction-field sketch with Euler and an exact linear solution.
- The lesson has ten reference terms, including direction field, isocline, step size, local
  truncation error, global error and numerical stability.
- The teaching-script total is 57; Differential Equations is complete with three authored lessons.

The catalog remains at 120 modules and 368 lessons. The next module is Discrete Mathematics and
Proof; its first lesson is `MATH-L5-03-01` (Logic and Quantifiers).

## 5.4.56 — 2026-11-01 · two solutions, two conditions

`MATH-L5-02-02` (Second-Order Linear Equations) now has an authored pack and delivery script. It
solves constant-coefficient equations with distinct, repeated and complex roots, states fundamental
bases, applies two initial conditions and interprets damped oscillation.

- `data/teaching/MATH-L5-02-02.json` — four worked examples, four practice items with hints, and a
  repeated-root mastery check with a Wronskian verification.
- The lesson has ten reference terms, including characteristic equation, fundamental set,
  Wronskian, superposition principle and damping.
- The teaching-script total is 56; Differential Equations now has two authored lessons.

The catalog remains at 120 modules and 368 lessons. The next lesson is `MATH-L5-02-03` (Direction
Fields and Numerics).

## 5.4.55 — 2026-11-01 · separate the variables

`MATH-L5-02-01` (First-Order Equations) now has an authored pack and delivery script. It solves
separable equations explicitly and implicitly, applies initial conditions, recovers equilibrium
solutions lost by division, and identifies intervals of validity and finite-time blow-up.

- `data/teaching/MATH-L5-02-01.json` — four worked examples, four practice items with hints, and a
  check that solves a separable equation with a trigonometric right-hand side and a finite interval.
- The lesson has ten reference terms, including general solution, implicit solution, equilibrium
  solution, singular solution and interval of validity.
- The teaching-script total is 55; Differential Equations now has one authored lesson.

The catalog remains at 120 modules and 368 lessons. The next lesson is `MATH-L5-02-02` (Second-Order
Linear Equations).

## 5.4.54 — 2026-11-01 · integrals accumulate, fields circulate

`MATH-L5-01-03` (Multiple Integrals and Vector Fields) now has an authored pack and delivery script.
It evaluates double integrals over rectangles, triangles and disks, changes the order of integration,
uses polar area elements, and interprets divergence and curl at points.

- `data/teaching/MATH-L5-01-03.json` — four worked examples, four practice items with hints, and a
  check combining a rectangle integral with source/sink interpretations of divergence.
- The lesson has ten reference terms, including Fubini's theorem, polar area element, line integral,
  flux, circulation, divergence and curl.
- The teaching-script total is 54; Multivariable Calculus is complete with three authored lessons.

The catalog remains at 120 modules and 368 lessons. The next module is Differential Equations; its
first lesson is `MATH-L5-02-01` (First-Order Equations).

## 5.4.53 — 2026-11-01 · constraints turn gradients into tangencies

`MATH-L5-01-02` (Constrained Optimisation) now has an authored pack and delivery script. It solves
Lagrange multiplier problems, reads tangency from contour plots, checks boundary candidates, and
interprets the multiplier as a shadow price.

- `data/teaching/MATH-L5-01-02.json` — four worked examples, four practice items with hints, and a
  check that maximises a product on a quarter-circle and compares the interior tangency with the
  boundary.
- The lesson has ten reference terms, including feasible set, tangency condition, constraint
  qualification, boundary point and shadow price.
- The teaching-script total is 53; Multivariable Calculus now has two authored lessons.

The catalog remains at 120 modules and 368 lessons. The next lesson is `MATH-L5-01-03` (Multiple
Integrals and Vector Fields).

## 5.4.52 — 2026-11-01 · the gradient points uphill

`MATH-L5-01-01` (Partial Derivatives and Gradient) now has an authored pack and delivery script. It
computes partial derivatives and gradients in two and three variables, evaluates directional
derivatives, identifies steepest ascent, writes tangent planes, and connects the gradient to level
curves and surfaces.

- `data/teaching/MATH-L5-01-01.json` — four worked examples, four practice items with hints, and a
  check combining a gradient, a directional derivative, steepest ascent and a tangent plane.
- The lesson has ten reference terms, including directional derivative, level surface, tangent
  plane, linearisation and critical point.
- The teaching-script total is 52; Multivariable Calculus now has one authored lesson.

The catalog remains at 120 modules and 368 lessons. The next lesson is `MATH-L5-01-02` (Constrained
Optimisation).

## 5.4.51 — 2026-11-01 · eigenvectors keep their direction; eigenvalues scale it

`MATH-L4-04-03` (Eigenvalues and Eigenvectors) now has an authored pack and delivery script. It
derives the characteristic equation from the trace and determinant, finds and verifies eigenpairs,
sketches invariant lines, and contrasts distinct, negative, repeated and complex eigenvalues.

- `data/teaching/MATH-L4-04-03.json` — four worked examples, four practice items with hints, and a
  check that verifies two eigenpairs geometrically before explaining why a rotation has none.
- The lesson has ten reference terms, including eigenspace, algebraic multiplicity, geometric
  multiplicity and diagonalisable.
- The teaching-script total is 51; all three Linear Algebra lessons are now authored.

The catalog remains at 120 modules and 368 lessons. The next lesson is `MATH-L5-01-01` (Partial
Derivatives and Gradient).

## 5.4.50 — 2026-11-01 · determinants classify, but consistency decides

`MATH-L4-04-02` (Determinants and Systems) now has an authored pack and delivery script. It computes
2 × 2 and 3 × 3 determinants, interprets area and volume scaling, uses an inverse and Cramer's rule,
and distinguishes singular systems with no solution from those with infinitely many.

- `data/teaching/MATH-L4-04-02.json` — four worked examples, four practice items with hints, and a
  check that computes two determinants before classifying two singular systems.
- The lesson has ten reference terms, including minor, cofactor, singular matrix, augmented matrix
  and inconsistent system.
- The teaching-script total is 50; Linear Algebra now has two authored lessons.

The catalog remains at 120 modules and 368 lessons. The next lesson is `MATH-L4-04-03`
(Eigenvalues and Eigenvectors).

## 5.4.49 — 2026-11-01 · matrices compose maps in a fixed order

`MATH-L4-04-01` (Vectors and Matrices) now has an authored pack and delivery script. It builds
matrix-vector multiplication from column combinations, adds and scales matrices, multiplies matrices
with dimension checks, and verifies that rotation-then-stretch differs from stretch-then-rotation
using a two-step diagram.

- `data/teaching/MATH-L4-04-01.json` — four worked examples, four practice items with hints, and a
  check that combines addition, both products and a composition applied to a test vector.
- The lesson has ten reference terms, including linear map, composition, identity matrix and
  dimension compatibility.
- The teaching-script total is 49; Linear Algebra now has one authored lesson.

The catalog remains at 120 modules and 368 lessons. The next lesson is `MATH-L4-04-02`
(Determinants and Systems).

## 5.4.48 — 2026-11-01 · intervals carry uncertainty; associations do not prove causes

`MATH-L4-03-03` (Inference and Causation) now has an authored pack and delivery script. It computes
a small-sample t interval, distinguishes a confidence level from a probability about a fixed
parameter, identifies a confounder in an observational association, and scopes a causal conclusion
from a randomized trial. The mastery check combines a 95% interval, correct interpretation and a
voluntary-programme causal claim.

- `data/teaching/MATH-L4-03-03.json` — four worked examples, four practice items with hints, and a
  check that separates sampling uncertainty from bias and association from causation.
- The lesson has ten reference terms, including standard error, confidence interval, confidence
  level, t-distribution and confounding variable.
- The teaching-script total is 48; all three Probability and Statistics lessons are now authored.

The catalog remains at 120 modules and 368 lessons. The next lesson is `MATH-L4-04-01` (Vectors and
Matrices).

## 5.4.47 — 2026-11-01 · centre without spread hides the data

`MATH-L4-03-02` (Describing Data) now has an authored pack and delivery script. It contrasts mean
and median under an outlier, computes a sample standard deviation, reads a five-number summary and
IQR, and compares two datasets with the same centre but different spread. The mastery check reports
centre, range, IQR and standard deviation before choosing the more consistent dataset.

- `data/teaching/MATH-L4-03-02.json` — four worked examples, four practice items with hints, and a
  check that explains why the mean alone cannot distinguish the two datasets.
- The lesson has ten reference terms, including quartile, interquartile range, variance, standard
  deviation and five-number summary.
- The teaching-script total is 47; Probability and Statistics now has two authored lessons.

The catalog remains at 120 modules and 368 lessons. The next lesson is `MATH-L4-03-03` (Inference
and Causation).

## 5.4.46 — 2026-11-01 · probability rules respect the sample space

`MATH-L4-03-01` (Probability Rules) now has an authored pack and delivery script. It counts a
two-dice sample space, applies the addition rule to overlapping card events, conditions on a
two-way table, and samples counters without replacement. The mastery check separates overlap from
independence and uses the product test.

- `data/teaching/MATH-L4-03-01.json` — four worked examples, four practice items with hints, and a
  check that states the sample space before using union, conditional and independence rules.
- The lesson has ten reference terms, including complement, mutually exclusive, conditional
  probability, multiplication rule and independence.
- The teaching-script total is 46; Probability and Statistics now has one authored lesson.

The catalog remains at 120 modules and 368 lessons. The next lesson is `MATH-L4-03-02` (Describing
Data).

## 5.4.45 — 2026-11-01 · substitution reverses chains, parts reverse products

`MATH-L4-02-03` (Substitution and Parts) now has an authored pack and delivery script. It evaluates
an indefinite substitution, a definite substitution with changed limits, and two products by
integration by parts. The mastery check combines a definite substitution, a logarithmic parts
integral, and the error of keeping x-limits after switching to u.

- `data/teaching/MATH-L4-02-03.json` — four worked examples, four practice items with hints, and a
  check that requires the technique choice to be stated and verified.
- The lesson has ten reference terms, including differential, change of limits, boundary term,
  repeated integration by parts and the LIATE heuristic.
- The teaching-script total is 45; all three Integrals lessons are now authored.

The catalog remains at 120 modules and 368 lessons. The next lesson is `MATH-L4-03-01` (Probability
Rules).

## 5.4.44 — 2026-11-01 · definite integrals add signs, not just areas

`MATH-L4-02-02` (Definite Integrals and Area) now has an authored pack and delivery script. It
evaluates polynomial and radical integrals with the fundamental theorem, reads a negative signed
integral across the x-axis, and computes total geometric area by splitting an absolute value. The
mastery check contrasts a zero net integral with a nonzero geometric area and explains why the
constant of integration disappears.

- `data/teaching/MATH-L4-02-02.json` — four worked examples, four practice items with hints, and a
  check that separates net signed area from total area.
- The lesson has ten reference terms, including Riemann sum, signed area, geometric area, the
  fundamental theorem of calculus and orientation of limits.
- The teaching-script total is 44; Integrals now has two authored lessons.

The catalog remains at 120 modules and 368 lessons. The next lesson is `MATH-L4-02-03` (Substitution
and Parts).

## 5.4.43 — 2026-11-01 · antiderivatives recover a family, conditions pick one

`MATH-L4-02-01` (Antiderivatives) now has an authored pack and delivery script. It reverses the
power rule, rewrites reciprocals and radicals as powers, solves first- and second-order
initial-value problems, and verifies every result by differentiating. The mastery check combines a
general antiderivative, a particular solution, and the reason two antiderivatives differ by a
constant.

- `data/teaching/MATH-L4-02-01.json` — four worked examples, four practice items with hints, and a
  check that fixes constants from initial conditions.
- The lesson has ten reference terms, including indefinite integral, constant of integration,
  particular antiderivative and second-order antiderivative.
- The teaching-script total is 43; Integrals now has one authored lesson.

The catalog remains at 120 modules and 368 lessons. The next lesson is `MATH-L4-02-02` (Definite
Integrals and Area).

## 5.4.42 — 2026-11-01 · constraints turn optimisation into one variable

`MATH-L4-01-03` (Optimisation and Related Rates) now has a full generated pack and delivery script,
replacing the compact hand-authored outline. It optimises a wall-backed pen and an open-top box,
then solves a sliding-ladder and an inflating-balloon related-rates problem. The mastery check
combines a 60 m pen, a cube's volume rate, and the error of substituting a changing radius before
differentiating.

- `data/teaching/MATH-L4-01-03.json` — four worked examples, four practice items with hints, and a
  check that requires an endpoint comparison and a time derivative with units.
- The lesson has ten reference terms, including objective function, feasible domain, candidate test,
  related rates and implicit differentiation.
- The teaching-script total is 42; all three Limits and Derivatives lessons are now authored.

The catalog remains at 120 modules and 368 lessons. The next lesson is `MATH-L4-02-01`
(Antiderivatives).

## 5.4.41 — 2026-11-01 · derivative rules compose local change

`MATH-L4-01-02` (Derivative Rules) now has an authored pack and delivery script. It differentiates
polynomials with the power and sum rules, applies the product and quotient rules, and uses the chain
rule on powers and radicals. The mastery check combines the product and chain rules, evaluates the
result at a point, and diagnoses a missing inner derivative.

- `data/teaching/MATH-L4-01-02.json` — four worked examples, four practice items with hints, and a
  check that labels the rule at each step and tests the simplified derivative at x = 1.
- The lesson has ten reference terms, including difference quotient, product rule, quotient rule,
  chain rule and differentiability.
- The teaching-script total is 41; Limits and Derivatives now has two authored lessons.

The catalog remains at 120 modules and 368 lessons. The next lesson is `MATH-L4-01-03` (Optimisation
and Related Rates).

## 5.4.40 — 2026-11-01 · limits approach; continuity needs the value

`MATH-L4-01-01` (Limits and Continuity) now has an authored pack and delivery script. It evaluates
limits by factoring and rationalizing, compares one-sided limits at a jump, distinguishes infinite
limits from limits at infinity, and classifies removable, jump and infinite discontinuities. The
mastery check combines a hole, a radical limit and a piecewise jump.

- `data/teaching/MATH-L4-01-01.json` — four worked examples, four practice items with hints, and a
  check that separates a limit's existence from continuity at the point.
- The lesson has ten reference terms, including one-sided limit, indeterminate form, removable
  discontinuity and continuity at a point.
- The teaching-script total is 40; Limits and Derivatives now has one authored lesson.

The catalog remains at 120 modules and 368 lessons. The next lesson is `MATH-L4-01-02` (Derivative
Rules).

## 5.4.39 — 2026-11-01 · induction proves the transition, not the examples

`MATH-L3-04-03` (Induction and Proof) now has an authored pack and delivery script. It proves the
odd-number sum, a divisibility claim and an inequality with a threshold, then diagnoses the
“all horses” argument where the transition fails at the first step. The mastery check proves the
sum-of-squares formula and exposes a proposed inequality proof whose algebraic step is false at
`k = 1`.

- `data/teaching/MATH-L3-04-03.json` — four worked examples, four practice items with hints, and a
  check that labels the base case, inductive hypothesis and algebraic step before diagnosing a
  flawed induction.
- The lesson has ten reference terms, including base case, inductive hypothesis, inductive step and
  strong induction.
- The teaching-script total is 39; all three Sequences and Series lessons are now authored.

The catalog remains at 120 modules and 368 lessons. The next lesson is `MATH-L4-01-01` (Limits and
Continuity).

## 5.4.38 — 2026-11-01 · finite sums pair, shift and subtract

`MATH-L3-04-02` (Finite Series) now has an authored pack and delivery script. It derives the
arithmetic sum by pairing terms, applies the geometric sum formula through a shifted subtraction,
handles term counts and the special case `r = 1`, and totals two 20-year salary offers.

- `data/teaching/MATH-L3-04-02.json` — four worked examples, four practice items with hints, and a
  check that solves for an arithmetic term count before evaluating a geometric sum.
- The lesson has ten reference terms, including partial sum, summation notation and closed form for
  a sum.
- The teaching-script total is 38; Sequences and Series now has two authored lessons.

The catalog remains at 120 modules and 368 lessons. The next lesson is `MATH-L3-04-03` (Induction and
Proof).

## 5.4.37 — 2026-11-01 · sequences distinguish adding from multiplying

`MATH-L3-04-01` (Arithmetic and Geometric Sequences) now has an authored pack and delivery
script. It derives recurrence and closed forms from constant differences and ratios, distinguishes
linear from exponential growth, classifies sequences that are neither, and compares two salary
offers whose long-run ordering reverses.

- `data/teaching/MATH-L3-04-01.json` — four worked examples, four practice items with hints, and a
  check finding the first term above 500 in an arithmetic and a geometric sequence.
- The lesson has ten reference terms, including common difference, common ratio, recurrence and
  closed form.
- The teaching-script total is 37; Sequences and Series now has one authored lesson.

The catalog remains at 120 modules and 368 lessons. The next lesson is `MATH-L3-04-02` (Finite
Series).

## 5.4.36 — 2026-11-01 · periodic models close the trigonometry module

`MATH-L3-03-03` (Periodic Models) now has an authored pack and delivery script. It reads amplitude,
period, midline and phase shift from a sinusoidal equation, builds models from tide and temperature
extrema, solves a Ferris-wheel height equation within one cycle, and predicts a value from a fitted
daily cycle. The mastery check asks for a model from a maximum and minimum and every midline crossing
in a closed interval.

- `data/teaching/MATH-L3-03-03.json` — four worked examples, four practice items with hints, and a
  check connecting amplitude, period, phase and midline.
- The lesson has ten reference terms, including cycle, frequency, phase shift and angular frequency.
- All three trigonometry lessons are now authored; the teaching-script total is 36.

The catalog remains at 120 modules and 368 lessons. The next lesson is `MATH-L3-04-01` (Arithmetic and
Geometric Sequences).

## 5.4.35 — 2026-11-01 · audit the authored mathematics lessons

An eight-lesson audit checked every delivery script, generated pack, practice answer and worked
numeric claim across the authored L3 mathematics sequence. Three defects were repaired:

- `MATH-L3-01-03` had been left as a self-referential `deep=` stub. It now generates a full
  13-part pack with four worked examples, four practice items and ten terminology entries.
- The factoring capability said that factoring turns a product into zero conditions. It now says
  that factoring rewrites a sum as a product and that the zero-product property creates the zero
  conditions. The quadratic definition also states explicitly that `a` is not zero.
- The radian check no longer calls the reciprocal-factor error a simple reverse conversion; it now
  says that applying the reverse factor to a degree value produces a meaningless number.

All eight authored packs now have four worked examples, four practice items, a check and all 13
sections. Numeric checks passed, as did the full QAZ suite (131 tests), catalog validation
(0 errors, 0 warnings) and `git diff --check`. The catalog remains at 120 modules and 368 lessons.

## 5.4.34 — 2026-11-01 · radians make the unit circle a coordinate map

`MATH-L3-03-02` (Radians and the Unit Circle) now has an authored pack and a delivery script. The
lesson converts six angles between degrees and radians, finds exact sine and cosine for four
unit-circle points across all four quadrants, derives arc length from `s = rθ`, and uses a coterminal
angle to evaluate a negative angle. Its closing check distinguishes the two conversion factors and
explains why radian measure is dimensionless because it is arc length divided by radius.

- `data/teaching/MATH-L3-03-02.json` — opening question, four worked examples, four practice items
  with hints, and a mastery check connecting conversion, reference angles and coordinates.
- The teaching-script test covers all 35 scripts; Trigonometry now has two authored lessons.

The catalog still has 368 lessons; this release adds teaching material, not lessons. The next lesson
is `MATH-L3-03-03` (Periodic Models).

## 5.4.33 — 2026-11-01 · right-triangle ratios stay fixed when the triangle scales

`MATH-L3-03-01` (Right-Triangle Ratios) now has an authored pack and a delivery script, opening the
authored Trigonometry sequence. The lesson defines sine, cosine and tangent relative to a chosen
acute angle, solves four right triangles with different known quantities, and checks every result
with Pythagoras. It uses a 30-60-90 triangle, a 7-24-25 triangle, a 12° ramp and a 9-12-15 triangle;
the closing check explains why a 5 m and a 10 m ramp at the same angle have the same sine even though
their opposite sides differ.

- `data/teaching/MATH-L3-03-01.json` — opening question, four worked examples, four practice items
  with hints, and a similarity check on scaling.
- The teaching-script test covers all 34 scripts; Trigonometry now has its first authored lesson.

The catalog still has 368 lessons; this release adds teaching material, not lessons. The next lesson
is `MATH-L3-03-02` (Radians and the Unit Circle).

## 5.4.32 — 2026-11-01 · growth and decay become straight lines when ratios are logged

`MATH-L3-02-03` (Growth, Decay and Log Scales) now has an authored pack and a delivery script,
completing the authored lessons in Exponentials and Logarithms. The lesson models 5% growth and 15%
decay, solves doubling and half-life times with logarithms, and compares `G(t) = 100 * 2^t` with
`D(t) = 100 * (1/2)^t` on a base-10 log plot. Their slopes are `+0.301` and `-0.301` per step: equal
ratios occupy equal distances, so a straight log plot means exponential change rather than linear
growth.

- `data/teaching/MATH-L3-02-03.json` — opening question, four worked examples, four practice items
  with hints, and a mastery check interpreting log-plot slopes.
- The teaching-script test covers all 33 scripts; all three lessons in the module now have authored
  packs and delivery scripts.

The catalog still has 368 lessons; this release adds teaching material, not lessons. The next
mathematics module is Trigonometry, beginning with `MATH-L3-03-01` (Right-Triangle Ratios).

## 5.4.31 — 2026-11-01 · logarithms restate exponents before evaluating

`MATH-L3-02-02` (Logarithms) now has an authored pack and a delivery script. The lesson converts
between exponential and logarithmic form, evaluates exact logs without a calculator, distinguishes
common and natural logarithms, and keeps the domain conditions `b > 0`, `b != 1` and `x > 0`
visible. It uses the mistaken claim `log_2(-8) = 3` to show why a negative argument cannot be
repaired by switching to a negative base.

- `data/teaching/MATH-L3-02-02.json` — opening question, four worked examples, four practice items
  with hints, and a mastery check on the logarithm domain.
- Exponentials and Logarithms now has two authored lessons; the teaching-script test covers all
  32 scripts.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.30 — 2026-11-01 · exponent laws count factors before applying shortcuts

`MATH-L3-02-01` (Exponent Laws) now has an authored pack and a delivery script. The pack derives the
product, quotient and power laws from repeated multiplication, applies zero and negative exponents,
and keeps the matching-base and nonzero-denominator restrictions visible. It also shows why
`((-3)^2)^(1/2)` is `3`, while `(-3)^(2 * 1/2)` is `-3`, so the power-of-a-power law needs a domain
check for fractional exponents. It defines base, exponent, product law, quotient law,
power-of-a-power law, negative exponent, zero exponent and rational exponent.

- `data/teaching/MATH-L3-02-01.json` — opening question, four worked examples, four practice items
  with hints, and a mastery check comparing `((-3)^2)^(1/2)` with `(-3)^(2 * 1/2)`.
- Exponentials and Logarithms now has its first lesson authored; the teaching-script test covers all
  31 scripts.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.29 — 2026-11-01 · the discriminant classifies before the model judges

`MATH-L3-01-03` (The Discriminant and Models) now has a delivery script for its existing deep pack.
It classifies quadratics with zero, negative and positive discriminants, connects each sign to the
number of x-intercepts, solves a projectile model, and rejects a negative time because it lies outside
the model's domain. It defines discriminant, standard form, repeated root, domain, extraneous root and
projectile model.

- `data/teaching/MATH-L3-01-03.json` — opening question, four worked examples, four practice items
  with hints, and a mastery check solving `-5t^2 + 20t + 25 = 0` as `t = 5`, rejecting `t = -1`.
- Quadratics now has all three lessons authored, with a delivery script for each; the teaching-script
  test covers all 30 scripts.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.28 — 2026-11-01 · completing the square exposes the vertex

`MATH-L3-01-02` (Completing the Square) now has an authored pack and a delivery script. The pack
builds perfect-square trinomials, balances the added term, handles a non-monic quadratic by factoring
first, reads vertex form, derives the quadratic formula from `ax^2 + bx + c = 0`, and checks exact
roots. It defines completing the square, perfect-square trinomial, vertex form, vertex, axis of
symmetry and the square-root property.

- `data/teaching/MATH-L3-01-02.json` — opening question, four worked examples, four practice items
  with hints, and a mastery check solving `x^2 - 6x + 2 = 0` as `3 ± sqrt(7)`.
- Quadratics now has two of its three lessons authored; the teaching-script test covers all 29
  scripts.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.27 — 2026-11-01 · quadratics begin by factoring before solving

`MATH-L3-01-01` (Factoring and Roots) now has an authored pack and a delivery script. The pack
factors monic and non-monic trinomials, recognises a difference of squares, factors out a common
term before applying the zero-product property, and explains why dividing by a variable can discard
a root. It defines quadratic, factor, root, zero-product property, difference of squares and greatest
common factor.

- `data/teaching/MATH-L3-01-01.json` — opening question, four worked examples, four practice items
  with hints, and a mastery check solving `x^2 - x - 12 = 0` as `4` or `-3`.
- Quadratics now has its first authored lesson; the teaching-script test covers all 28 scripts.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.26 — 2026-10-30 · feasible regions are intersections, not collections of shaded sides

`MATH-L2-04-03` (Inequalities and Feasible Regions) now has an authored pack and a delivery script.
The pack uses boundary lines, solid versus dashed edges, test points, non-negativity constraints and
candidate-point tables to build feasible regions. It works a half-plane, a triangular system, a
budget with three candidates and a strict boundary, and defines linear inequality, boundary line,
half-plane, feasible region, constraint and test point.

- `data/teaching/MATH-L2-04-03.json` — opening question, four worked examples, four practice
  items with hints, and a mastery check placing `(3, 4)` on the boundary of
  `4x + 3y <= 24`.
- Systems and Inequalities is now complete with all three lessons authored; the persona
  integration test walks twenty-seven real scripts to completion.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.25 — 2026-10-30 · elimination removes a variable and classifies what remains

`MATH-L2-04-02` (Elimination and Special Cases) now has an authored pack and a delivery script.
The pack aligns like terms, creates opposite coefficients, multiplies whole equations, and reads a
canceled system as either a contradiction or an identity. It works two unique systems, a parallel
no-solution case and a coincident infinite-solution case, and defines elimination, opposite
coefficients, equivalent equations, inconsistent system, consistent system and coincident lines.

- `data/teaching/MATH-L2-04-02.json` — opening question, four worked examples, four practice
  items with hints, and a mastery check solving `2x + 3y = 16` with `4x - 3y = 14` as `(5, 2)`.
- Systems and Inequalities now has two of its three lessons authored; the persona integration test
  walks twenty-six real scripts to completion.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.24 — 2026-10-30 · systems begin where two lines meet or fail to meet

`MATH-L2-04-01` (Graphing and Substitution) now has an authored pack and a delivery script.
The pack treats a system as simultaneous constraints, solves one system by graphing and one by
substitution, and distinguishes parallel lines with no solution from coincident lines with
infinitely many. It defines system of equations, solution, substitution, intersection point,
parallel lines and coincident lines.

- `data/teaching/MATH-L2-04-01.json` — opening question, four worked examples, four practice
  items with hints, and a mastery check solving `y = 3x - 2` with `y = x + 4` as `(3, 7)`.
- Systems and Inequalities now has its first authored lesson; the persona integration test walks
  twenty-five real scripts to completion.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.23 — 2026-10-30 · transformations are tracked by vertex and order

`MATH-L2-03-03` (Transformations) now has an authored pack and a delivery script.
The pack separates inside changes from outside changes, tracks shifts and reflections by vertex and
symmetric points, and shows why `2f(x) + 3` differs from `2(f(x) + 3)`. It works the parent parabola,
a vertical shift, a horizontal shift and a combined transformation, and defines transformation,
parent function, translation, reflection, vertical stretch and order of transformations.

- `data/teaching/MATH-L2-03-03.json` — opening question, four worked examples, four practice
  items with hints, and a mastery check describing `(x - 5)^2 - 1` as right 5 and down 1.
- Functions and Transformations is now complete with all three lessons authored; the persona
  integration test walks twenty-four real scripts to completion.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.22 — 2026-10-30 · function notation and the sets behind a graph

`MATH-L2-03-01` (Function Notation) and `MATH-L2-03-02` (Domain, Range and Graphs) now have
authored packs and delivery scripts. The first lesson evaluates four functions at three inputs,
solves backward, distinguishes notation from multiplication, and applies units. The second derives
domain and range from lines, parabolas, square roots and a discrete ticket context, and introduces
the vertical line test.

- `data/teaching/MATH-L2-03-01.json` and `MATH-L2-03-02.json` — four worked examples each, four
  practice items, and mastery checks for `f(x) = 5x - 3` at `x = 4` and `h(x) = sqrt(x + 2)`.
- Functions and Transformations has two of its three lessons authored; the persona integration
  test walks twenty-three real scripts to completion.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.21 — 2026-10-30 · coordinate distance is Pythagoras with a unit audit

`MATH-L2-02-03` (Distance and Applications) now has an expanded hand-authored deep pack, authored
catalog fields and a delivery script. The pack derives the distance formula from coordinate
differences, solves a 3-4-5 pair, a non-integer distance and a vertical segment, and checks exact
forms, rounding and units. It defines distance formula, coordinate difference, hypotenuse, right
triangle, exact form and approximation.

- `data/teaching/MATH-L2-02-03.json` — opening question, four worked examples, four practice
  items with hints, and a mastery check finding the distance between `(0, 0)` and `(5, 12)` as
  `13` units.
- Pythagoras and Right Triangles is now complete with all three lessons authored; the persona
  integration test walks twenty-one real scripts to completion.

The catalog still has 368 lessons; this release expands teaching material, not lesson count.

## 5.4.20 — 2026-10-30 · exact radicals stay exact until an estimate is needed

`MATH-L2-02-02` (Radicals and Exact Answers) now has an authored pack and a delivery script.
The pack extracts the largest perfect-square factor, keeps exact and approximate columns separate,
estimates a root between consecutive squares, and adds only like radicals. It includes a six-radical
simplification table and defines square root, radical expression, radicand, perfect square, simplest
radical form and like radicals.

- `data/teaching/MATH-L2-02-02.json` — opening question, four worked examples, four practice
  items with hints, and a mastery check simplifying `sqrt(98)` as `7 sqrt(2)`.
- Pythagoras and Right Triangles now has two of its three lessons authored; the persona integration
  test walks twenty real scripts to completion.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.19 — 2026-10-30 · the Pythagorean relationship runs in both directions

`MATH-L2-02-01` (The Theorem and Its Converse) now has an authored pack and a delivery script.
The pack identifies the hypotenuse before substituting, verifies two triples, solves for a missing
leg or hypotenuse, and uses the converse to classify triangles as right, acute or obtuse. It defines
right triangle, leg, hypotenuse, Pythagorean theorem, converse, acute triangle and obtuse triangle.

- `data/teaching/MATH-L2-02-01.json` — opening question, four worked examples, four practice
  items with hints, and a mastery check finding the hypotenuse of a 7-24 right triangle as `25` cm.
- Pythagoras and Right Triangles now has its first authored lesson; the persona integration test
  walks nineteen real scripts to completion.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.18 — 2026-10-30 · composite areas are reconciled across two decompositions

`MATH-L2-01-03` (Composite Figures) now has an authored pack and a delivery script.
The pack treats composite area as a decomposition problem, compares additive and subtractive routes
for an L-shape, subtracts a shared overlap once, and combines a rectangle with a triangle. It defines
composite figure, decompose, overlapping region, cutout, additive method and subtractive method.

- `data/teaching/MATH-L2-01-03.json` — opening question, four worked examples, four practice
  items with hints, and a mastery check finding the area of a rectangle-plus-roof figure as
  `72 m^2`.
- Measurement and Geometry is now complete with all three lessons authored; the persona integration
  test walks eighteen real scripts to completion.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.17 — 2026-10-30 · angle facts become constraints, not drawing conventions

`MATH-L2-01-02` (Angles and Polygons) now has an authored pack and a delivery script.
The pack derives the polygon interior-angle sum from n - 2 triangles, applies triangle and
quadrilateral sums, uses alternate-interior and co-interior relationships between parallel lines,
and computes the regular-hexagon interior angle from the total. It defines interior angle, polygon,
transversal, alternate interior angles, co-interior angles and regular polygon.

- `data/teaching/MATH-L2-01-02.json` — opening question, four worked examples, four practice
  items with hints, and a mastery check finding the missing pentagon angle as `80` degrees.
- Measurement and Geometry now has two of its three lessons authored; the persona integration test
  walks seventeen real scripts to completion.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.16 — 2026-10-30 · measurement begins by matching the unit to the dimension

`MATH-L2-01-01` (Perimeter, Area and Volume) now has an authored pack and a delivery script.
The pack distinguishes one-, two- and three-dimensional measures, applies rectangle, triangle and
rectangular-prism formulas, explains why base and height determine a triangle's area but not its
perimeter, and converts between metres and centimetres before multiplying. It works a rectangle, a
triangle, a prism and a mixed-unit rectangle, and defines perimeter, area, volume, square unit,
cubic unit and rectangular prism.

- `data/teaching/MATH-L2-01-01.json` — opening question, four worked examples, four practice
  items with hints, and a mastery check finding the volume of a `10 cm x 3 cm x 4 cm` prism as
  `120 cm^3`.
- Measurement and Geometry now has its first authored lesson; the persona integration test walks
  sixteen real scripts to completion.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.15 — 2026-10-30 · a linear model is a scoped claim, not the data

`MATH-L1-04-03` (Linear Models) now has an authored pack and a delivery script.
The pack distinguishes data from a fitted line, interprets slope and intercept with units, uses
residuals to judge a hand fit, separates interpolation from extrapolation, and requires an explicit
scope and failure condition. It works four plant-height observations, an interpolation, a residual
table and a week-10 extrapolation, and defines linear model, fitted line, residual, interpolation,
extrapolation and scope.

- `data/teaching/MATH-L1-04-03.json` — opening question, four worked examples, four practice
  items with hints, and a mastery check finding the residual `-1` when a model predicts 10 and the
  observed value is 9.
- Coordinates and Linear Patterns is now complete with all three lessons authored; the persona
  integration test walks fifteen real scripts to completion.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.14 — 2026-10-30 · slope becomes a rate and the intercept a starting value

`MATH-L1-04-02` (Slope and Intercept) now has an authored pack and a delivery script.
The pack explains slope as a rate of change, taking coordinate differences in the same order,
finding the y-intercept from a point, reading constant differences from a table, interpreting slope
and intercept with units, and distinguishing zero slope from undefined slope. It works two points,
a table, a depreciation model, and horizontal and vertical boundary cases, and defines slope, rise,
run, y-intercept, slope-intercept form and rate of change.

- `data/teaching/MATH-L1-04-02.json` — opening question, four worked examples, four practice
  items with hints, and a mastery check finding slope `4` and y-intercept `1` for the line through
  `(1, 5)` and `(4, 17)`.
- Coordinates and Linear Patterns now has two of its three lessons authored; the persona
  integration test walks fourteen real scripts to completion.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.13 — 2026-10-30 · the plane opens with ordered pairs, reflections and distance

`MATH-L1-04-01` (The Coordinate Plane) now has an authored pack and a delivery script.
The pack explains the order of the coordinates, the sign pattern of the four quadrants, points on
axes, reflections across the x-axis, y-axis and origin, axis-aligned distance, and a 3-4-5 preview
of diagonal distance. It reads eight points across the plane and defines ordered pair, x-coordinate,
y-coordinate, origin, quadrant and reflection.

- `data/teaching/MATH-L1-04-01.json` — opening question, four worked examples, four practice
  items with hints, and a mastery check finding the distance between `(-3, -1)` and `(2, -1)` as
  `5` units.
- Coordinates and Linear Patterns now has its first authored lesson; the persona integration test
  walks thirteen real scripts to completion.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.12 — 2026-10-30 · words become equations, then answers are checked against context

`MATH-L1-03-03` (From Words to Equations) now has an authored pack and a delivery script.
The pack explains how to name the unknown with units, translate fixed charges and per-unit rates,
set two expressions equal, and check an algebraic result against units and a boundary condition. It
works a taxi fare, two competing plans, a rectangle described in words, and a capacity limit that
rejects the equation's value of 25 in favour of 20 guests. It defines unknown, variable definition,
translate, fixed charge, boundary condition and domain.

- `data/teaching/MATH-L1-03-03.json` — opening question, four worked examples, four practice
  items with hints, and a mastery check comparing two phone plans at `100` minutes.
- Linear Equations is now complete with all three lessons authored; the persona integration test
  walks twelve real scripts to completion.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.11 — 2026-10-30 · variables on both sides become one collected equation

`MATH-L1-03-02` (Variables on Both Sides) now has an authored pack and a delivery script.
The pack explains how to collect variable terms without changing the solution, why choosing the
move that leaves a positive coefficient is a convenience rather than a rule, how to expand before
collecting, and how a canceled variable produces either an identity or a contradiction. It works
`5x - 3 = 2x + 9`, `2x + 7 = 5x - 8` by two routes, `4(x - 1) = x + 11`, `3x + 2 = 3x + 7`
and `2(x + 3) = 2x + 6`, and defines variable term, collect, expand, identity, contradiction and
solution set.

- `data/teaching/MATH-L1-03-02.json` — opening question, four worked examples, four practice
  items with hints, and a mastery check solving `2(x + 4) = 5x - 7` as `5`.
- Linear Equations now has two of its three lessons authored; the persona integration test walks
  eleven real scripts to completion.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.10 — 2026-10-30 · linear equations begin by undoing operations in reverse

`MATH-L1-03-01` (One- and Two-Step Equations) now has an authored pack and a delivery script.
The pack explains an equation as a balance, why inverse operations are applied in reverse order,
why the negative sign belongs to a negative coefficient, and why a substitution check is part of
the solution. It works `x + 7 = 12`, `2x + 5 = 17`, `-3x + 4 = 13` and `x/4 - 2 = 3`, and
defines equation, solution, inverse operation, isolate the variable, balance and coefficient.

- `data/teaching/MATH-L1-03-01.json` — opening question, three worked examples, three practice
  items with hints, and a mastery check solving `x/4 + 3 = 7` as `16`.
- The linear equations module now has its first authored lesson; the persona integration test
  walks ten real scripts to completion.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.9 — 2026-10-30 · the integers module closes with structure and substitution

`MATH-L1-02-03` (Expressions and Substitution) now has an authored pack and a delivery script.
The pack explains an expression as a recipe, why a negative substitution needs parentheses, how
to combine like terms, how grouping changes an evaluation, and how phrase order maps to
expression structure. It works `3x + 5` at `x = -2`, `4x + 3 - 2x + 7`, `2(x - 3)^2` at
`x = 1`, and the difference between `3n - 5` and `2(n + 4)`, and defines variable, expression,
term, coefficient, like terms and substitution.

- `data/teaching/MATH-L1-02-03.json` — opening question, three worked examples, three practice
  items with hints, and a mastery check evaluating `2(x - 3) + 4x` at `x = 2` as `6`.
- All three lessons in the integers and algebraic expressions module are now authored and
  deliverable. The persona integration test now walks nine real scripts to completion.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.8 — 2026-10-30 · signed expressions are evaluated by rank, not by sight

`MATH-L1-02-02` (Order of Operations with Signs) now has an authored pack and a delivery
script. The pack explains grouping, equal-rank left-to-right evaluation, the difference between
a unary minus and subtraction, and why parentheses change an exponent's base. It works
`-3 + 4 x (-2)`, `(-2)^3 - 3 x (-4)`, `-2 x (3 - (-5))` and the contrast between `-3^2 + 4`
and `(-3)^2 + 4`, and defines order of operations, grouping symbols, exponent, base, unary minus
and the left-to-right rule.

- `data/teaching/MATH-L1-02-02.json` — opening question, three worked examples, three practice
  items with hints, and a mastery check evaluating `(-3)^2 - 2 x (4 - 7)` as `15`.
- The persona integration test now walks eight real scripts to completion.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.7 — 2026-10-30 · signed arithmetic is taught from direction, not a slogan

`MATH-L1-02-01` (Signed Arithmetic) now has an authored pack and a delivery script. The pack
explains the number line as direction, why subtracting a negative moves right, why the sign rule
belongs to multiplication and division rather than addition, and how exponents repeat signed
multiplication. It works `-7 + 3`, `2 - (-5)`, `(-4) x (-3)` and the contrast between `(-2)^2`
and `(-2)^3`, and defines integer, opposite, absolute value, sign and sign rule.

- `data/teaching/MATH-L1-02-01.json` — opening question, three worked examples, three practice
  items with hints, and a mastery check evaluating `(-3)^2 - 4 x (-2)` as `17`.
- `docs/MATHEMATICS_SOURCE_REVIEW.md` — records the external module and curriculum review,
  including why `mathgenerator`, mandatory SymPy, and third-party lesson text were not adopted.
- The persona integration test now walks seven real scripts to completion.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.6 — 2026-10-30 · proportional reasoning closes with percent change

`MATH-L1-01-03` (Percent Change) now has an authored pack and a delivery script. The pack
explains why the original amount is the base, works an increase, a decrease, two successive
changes that do not cancel, and a reverse change, and defines percent change, base amount,
percent increase, percent decrease and growth factor.

- `data/teaching/MATH-L1-01-03.json` — opening question, three worked examples, three practice
  items with hints, and a mastery check that recovers a `$60` original price from `$75` after a
  25% increase.
- The proportional reasoning module now has all three lessons authored; the persona integration
  test walks six real scripts to completion.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.5 — 2026-10-30 · proportions are taught as scaling

`MATH-L1-01-02` (Proportions and Scaling) now has an authored pack and a delivery script. The
pack explains why every quantity must be multiplied by the same factor, why adding the same
amount breaks the relationship, and why cross-multiplication is a check rather than a separate
method. It works an algebraic proportion, a recipe scaled from 12 to 30 muffins, and a map
scale, and it defines proportion, scaling factor, equivalent ratios, cross-multiplication and
scale drawing.

- `data/teaching/MATH-L1-01-02.json` — opening question, three worked examples, three practice
  items with hints, and a mastery check scaling a recipe to `7.5` cups.
- The persona integration test now walks five real scripts to completion.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.4 — 2026-10-30 · proportional reasoning begins with ratios and unit rates

`MATH-L1-01-01` (Ratios and Unit Rates) is the first authored lesson of the proportional
reasoning module. The pack explains why ratio order matters, why totals cannot rank unlike
offers, and why a unit rate can. It works a ratio simplification, a price-per-kilogram
comparison where the larger bag wins despite costing more, and a speed-and-distance problem,
and it defines ratio, rate, unit rate, unit price and simplest form.

- `data/teaching/MATH-L1-01-01.json` — opening question, three worked examples, three practice
  items with hints, and a mastery check that computes both unit prices and selects the cheaper
  bag at `$2.50/kg`.
- The persona integration test now walks four real scripts to completion.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.3 — 2026-10-30 · the number module closes with decimals and percents

`MATH-L0-04-03` (Decimals and Percents) now has an authored pack and a third delivery script.
The pack explains the three notations for one value, why % means /100, and why converting moves
the point two places. It works a fraction-to-percent conversion, a small percent that becomes
0.006, and an ordering that would fail if the written numbers were compared directly, and it
defines decimal, percent, place value, terminating decimal and repeating decimal.

- `data/teaching/MATH-L0-04-03.json` — opening question, three worked examples, three practice
  items with hints, and a mastery check converting `7/8` to `87.5%`.
- The fractions-and-decimals module now has all three lessons authored and deliverable.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.2 — 2026-10-30 · unlike denominators are taught, not asserted

`MATH-L0-04-02` (Add and Subtract Fractions) now carries an authored pack and a second
delivery script. The pack explains why 2/3 + 1/4 is not 3/7, works through an addition, a
mixed-number sum and a subtraction that crosses zero, and defines common denominator, least
common denominator, least common multiple, mixed number and simplest form.

- `data/teaching/MATH-L0-04-02.json` — opening question, two worked examples, three practice
  items with hints, and a mastery check accepting `19/15` or `1 4/15`.
- The persona test suite now walks every real script in this checkout through
  `TeachingSession` to completion, using each item's own accepted answers.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.1 — 2026-10-30 · the first lesson is taught, not templated

`MATH-L0-04-01` (Equivalent Fractions) is no longer a generic 13-part pack. It now carries
a written rationale, three checked worked examples, a general cross-multiplication test and
five defined terms, and it ships with the first structured teaching script:

- `data/teaching/MATH-L0-04-01.json` — opening question, two worked examples, three practice
  items with hints, and one mastery check that accepts any listed equivalent fraction.
- `tests/test_teaching_scripts.py` — every script must name a real catalog lesson, match its
  title and pack citation, and carry answers and hints; an orphaned script fails the suite.
- The delivery engine is `qaz_persona.teaching` 0.3.0 in `split_repos/qaz-persona`. It reads
  the script by path and never imports or merges this repository; the academy never imports it.

The catalog still has 368 lessons; this release adds teaching material, not lessons.

## 5.4.0 — 2026-10-30 · the eight CI-02 gap lessons are taught

The id map left eight CI-02 topics with no academy counterpart. All eight now have a
lesson and a full 13-part pack:

| Lesson | Title | Module |
|---|---|---|
| `PROG-L1-01-04` | Numeric Precision | Python: Values and Control |
| `PROG-L1-02-04` | Recursion and Base Cases | Python: Functions and Data |
| `PROG-L1-02-05` | Pure and Impure Functions | Python: Functions and Data |
| `PROG-L1-04-04` | Test Doubles and Fixtures | Testing and Craft |
| `PROG-L2-02-04` | State Machines and Transitions | Object-Oriented Design |
| `PROG-L4-02-04` | Fuzzing and Randomised Inputs | Security Engineering |
| `PROG-L4-03-04` | Dependency Injection and Test Seams | Architecture and APIs |
| `PROG-L4-07-04` | Coverage and Its Limits | Performance, Profiling and Reliability |

Programming goes from 93 to **101** lessons and the catalog from 360 to **368**; hours
from 357.8 to **365.8**. Modules stay at 120, so six modules now hold four lessons and
`PROG-L1-02` holds five. The tidy promise that every module holds exactly three is
gone deliberately, not by accident.

Each lesson carries authored `why`, `example` and terminology fields, so its pack is
specific rather than generated filler; the 31 hand-authored flagship packs are
untouched. The CI-02 map closes with it: **67 of 67** topics now map, 40 `direct` and
27 `related`, none `none`, onto **47** of the 101 programming lessons. The draft bank
follows the map, so all 67 items now name a lesson while staying
`draft_item_needs_review`.

Derived data rebuilt: `syllabus.json` (120 units, 368 lessons), `labs` untouched,
`lesson_resources.json` at **368/368** — 67 section-level, 301 family-level, 0 unmapped
— and the Codex corpus at 1006 records. Fourteen count assertions across six test
files moved with the catalog, and `catalog/CI02_GAP_LESSONS.md` records the change
instead of proposing it.

## 5.3.2 — 2026-10-29 · the CI-02 question bank, carried as drafts

67 items from the superseded v2.3 pack now live in `data/ci02_bank.json`, each
attached to an academy lesson through the authored map in
`catalog/CI02_ID_MAP.csv` — 59 mapped, 8 with no counterpart. `bank.py` loads them
and **refuses any status other than `draft_item_needs_review`**, so the file cannot
be read as reviewed material and a future review has to change the data, not the
code.

Sidecar only: `academy.json` is untouched, the 360 lessons and 120 modules are
unchanged, and nothing in the bank is reachable from the catalog's own lesson walks.

## 5.3.1 — 2026-10-29 · the nine CI-02 labs, carried over

The v2.3 CI-02 pack is superseded as curriculum and is not imported: its 67
records, question bank and explorer stay in intake. Its nine labs are a different
case — standalone stdlib scripts with assertions, and the catalog had no `labs/` at
all. They now sit in `qaz_academy/labs/`, **byte-identical to the archive**, with
`PROVENANCE.json` pinning each digest and `tests/test_labs.py` running the pack's
own assertions under `make test-qaz`.

No catalog change: `academy.json` is generated, the 360 lessons and 120 modules are
untouched, and `Module.lab` stays the prompt string it already was. The pack's gap
register still lists 12 review gates, so the labs carry the pack's status —
candidate, not reviewed teaching material.

## 5.3.0 — 2026-10-28 · the syllabus is data, and every citation resolves

The catalog already said what is taught and in what order. It did not say, for
any one of the 360 lessons, what the learner should be able to do afterwards,
which part of this package the lesson exercises, or which stored record the
lesson cites. That layer now exists as `data/syllabus.json`, generated from the
catalog by `qaz_academy.syllabus.build_syllabus` and validated on load.

```
$ python -m qaz_academy syllabus
QAZ Academy syllabus 5.2.0
4 tracks · 120 units · 360 lessons · 357.8 learner hours
10 package surfaces · 360 distinct citations
```

Each of the 120 units carries its module's big idea and outcomes, the package
surfaces its lessons use — all importable from this package: `Academy`,
`Academy.search`, `Academy.prerequisites`, `Academy.module_for`,
`load_catalog`, `retrieval.search`, `Retriever`, `sitegen.build`,
`docsgen.build_docs`, `cli.main` — and a catalog citation. Each of the 360
lessons carries its objective (the catalog's own `focus`), one of those package
targets, and `file:qaz_academy/lessons/<track>/<id>.md`: the exact string the
Codex stores as a record source, so a citation resolves by source lookup rather
than by convention.

Validation refuses a syllabus that drops a lesson, names an undeclared package,
points a citation anywhere else, or puts a prerequisite after the lesson that
needs it. Sixteen tests in `tests/test_syllabus.py` cover the counts, referential
integrity, ordering, the negative cases, and the CLI.

The ingested corpus was rebuilt for this release: **400 files → 455 records, 0
failed** (`academy.json` in 29 parts). `python -m vera_bishop.tools.qaz_probe
--home /tmp/qaz_codex_full` exits 0 and its new syllabus check shows the first
lesson resolving to a stored record:

```
-- qaz syllabus --
units 120, lessons 360, first lesson LANG-L0-01-01
  citation file:qaz_academy/lessons/languages/LANG-L0-01-01.md
  resolves to a stored record: True
```

Not claimed: this release adds no new lesson text, and the package targets are
this package's own surfaces. `math_engine` is JavaScript and the persona is a
separate repository, so neither is named as importable here.

## 5.2.0 — 2026-10-25

The v5 catalog: 4 tracks, 120 modules, 360 lessons, 47 sources, the offline
explorer, the retrieval layer and the mathematics bridge notes.
