# Bishop: Project QAZ — Mathematics Master Compendium

**Document role:** Canonical consolidated Markdown master file  
**Version:** 1.0  
**Compilation date:** 2026-10-27  
**Scope:** All unique substantive files created for the Project QAZ mathematics work in this conversation, consolidated into one `.md` document.

## Purpose and source-of-truth rule

This compendium brings the existing global mathematics course inventory, speed-calculation catalog, expansion plan, knowledge architecture, structured registries, and validation manifest together in one portable file. It is intended to be the single readable master artifact for this current body of work.

**Preservation note:** The four source Markdown documents are included in full, with heading levels shifted downward to fit inside this master document. Their substantive prose, lists, tables, diagrams/code blocks, cited URLs, and references are preserved. The four CSV registries are included in full as fenced CSV data, preserving the records and fields (with the optional UTF-8 byte-order mark omitted for readability). The JSON manifest is included in full as fenced JSON. The separate ZIP archive is not embedded as binary data because it is a packaging duplicate; its member list is recorded below, and the contents of all nine archive members are represented in this document.

## Master contents

1. [Global Mathematics Course Master List](#part-1--global-mathematics-course-master-list)
2. [Global Speed Mathematics and Calculation Methods Catalog](#part-2--global-speed-mathematics-and-calculation-methods-catalog)
3. [Mathematics Beyond the Curriculum Expansion Plan](#part-3--mathematics-beyond-the-curriculum-expansion-plan)
4. [Mathematical Knowledge Architecture and Prototype Graph](#part-4--mathematical-knowledge-architecture-and-prototype-graph)
5. [Concept Node Registry](#part-5--concept-node-registry)
6. [Prerequisite and Relationship Edge Registry](#part-6--prerequisite-and-relationship-edge-registry)
7. [Calculation Method Registry](#part-7--calculation-method-registry)
8. [Research Frontier Registry](#part-8--research-frontier-registry)
9. [Architecture Validation Manifest](#part-9--architecture-validation-manifest)
10. [Compilation record and integrity checks](#compilation-record-and-integrity-checks)

## Project-wide status and caveats

- This is an integrated prototype, not a claim that the global course inventory includes every course offered by every institution worldwide.
- The course list contains a mix of documented course names, course families, and specialist areas; these should continue to be distinguished in the planned global curriculum registry.
- The prerequisite graph is a proposed learning model. A graph with no cycles can still contain a pedagogically debatable relationship; course-specific prerequisite claims require validation against actual syllabi, official standards, and assessment requirements.
- “Fastest” calculation is context-dependent. Method evaluation must specify the problem family, constraints, accuracy, participant/tool conditions, and verification method.
- Research-frontier topics must retain maturity labels and verification dates. A research topic is not automatically an established school course, and computational outputs are not automatically mathematical proofs.
- Spectrometry belongs in scientific measurement and data analysis, not among mental arithmetic techniques. Its mathematical connections include calibration, signal processing, peak detection, regression/curve fitting, uncertainty analysis, and numerical methods where suitable.

## Compilation and validation summary

The registry files have been re-read and checked during this consolidation. The results below are structural checks, not a claim of independent mathematical or curricular review.

| Check | Result |
|---|---:|
| `concept_records` | 63 |
| `relationship_records` | 169 |
| `calculation_method_records` | 28 |
| `research_frontier_records` | 20 |
| `concept_ids_unique` | true |
| `edge_ids_unique` | true |
| `method_ids_unique` | true |
| `frontier_ids_unique` | true |
| `edge_references_valid` | true |
| `no_self_edges` | true |
| `prerequisite_graph_acyclic` | true |
| `prerequisite_edges_counted` | 79 |

### Original source files included

| Included part | Original filename | Format | Source bytes | SHA-256 |
|---|---|---|---:|---|
| Part 1 — Global Mathematics Course Master List | `Project_QAZ_Global_Mathematics_Course_Master_List.md` | markdown | 49512 | `4860a1ed01b0da66dc43f8c5a2e5b5a78274d7073728a190098bd546afafd10e` |
| Part 2 — Global Speed Mathematics and Calculation Methods Catalog | `Project_QAZ_Global_Speed_Mathematics_and_Calculation_Methods.md` | markdown | 54322 | `3c14405c15ccaafd104df5c5242583dc5502825676b0bb7faf4c5caa0fab9754` |
| Part 3 — Mathematics Beyond the Curriculum Expansion Plan | `Project_QAZ_Mathematics_Beyond_Curriculum_Expansion_Plan.md` | markdown | 20590 | `245c257e755ed4dab8a066d3bbeffe66b19d5c01b4035be481e3f2d852a135c4` |
| Part 4 — Mathematical Knowledge Architecture and Prototype Graph | `Project_QAZ_Mathematical_Knowledge_Architecture_v1.md` | markdown | 25219 | `2589055dca2ecac8392f86a8e6d06d4daa835e2cc4b4e82a3929ee6bf164b523` |
| Part 5 — Concept Node Registry | `Project_QAZ_Math_Concept_Node_Registry_v1.csv` | csv | 30546 | `c97d673140ffbc3a6027075f4f5406bcba16016cd8ef01f918712b5eeb08382f` |
| Part 6 — Prerequisite and Relationship Edge Registry | `Project_QAZ_Math_Prerequisite_and_Relationship_Edges_v1.csv` | csv | 36022 | `dfcaff1d1d8bc98f0d8812a49e5c13e70b7c069a44165bfc149f924a3446d897` |
| Part 7 — Calculation Method Registry | `Project_QAZ_Math_Calculation_Method_Registry_v1.csv` | csv | 12744 | `7f28e7bdb872bfec63c21bc39667ac9b74f3d9f94d9156c03bb4fc223657f127` |
| Part 8 — Research Frontier Registry | `Project_QAZ_Math_Research_Frontier_Registry_v1.csv` | csv | 9498 | `410966926b57b97bc0ad8d8969edbef1f99a88af7de6da88d3483596adc37918` |
| Part 9 — Architecture Validation Manifest | `Project_QAZ_Math_Architecture_Manifest_v1.json` | json | 1207 | `856bf84c27610340256226e1554b65220be799fa38c7a8461f193b975b0d3190` |

### ZIP packaging inventory

The standalone starter-pack ZIP is a duplicate packaging of the following nine source files; each is incorporated below. The ZIP itself is not embedded in the Markdown because a binary archive cannot be represented as ordinary document content.

- `Project_QAZ_Mathematical_Knowledge_Architecture_v1.md`
- `Project_QAZ_Math_Concept_Node_Registry_v1.csv`
- `Project_QAZ_Math_Prerequisite_and_Relationship_Edges_v1.csv`
- `Project_QAZ_Math_Calculation_Method_Registry_v1.csv`
- `Project_QAZ_Math_Research_Frontier_Registry_v1.csv`
- `Project_QAZ_Math_Architecture_Manifest_v1.json`
- `Project_QAZ_Global_Mathematics_Course_Master_List.md`
- `Project_QAZ_Global_Speed_Mathematics_and_Calculation_Methods.md`
- `Project_QAZ_Mathematics_Beyond_Curriculum_Expansion_Plan.md`

---

## Part 1 — Global Mathematics Course Master List

**Consolidated from:** `Project_QAZ_Global_Mathematics_Course_Master_List.md`

### Bishop: Project QAZ
### Global Mathematics Course Master List

**Version:** 1.0  
**Research date:** 27 October 2026  
**Status:** Global reference catalog; foundational inventory, not a claim that every locally named course on Earth has been captured.

#### 1. Purpose and scope

This master list brings together mathematics course names and subject families encountered across school curricula, national examinations, international programmes, colleges, universities, and postgraduate study. It is designed to support Project QAZ's goals of comparing curricula, prerequisites, learning outcomes, mastery expectations, and assessment methods without simply blending every system into one.

A literal, final list of *every* mathematics course worldwide is not possible from public sources alone: countries, provinces, states, districts, universities, and individual departments create local electives, renumber courses, combine subjects, and revise curricula. Therefore, this version provides:

1. **A canonical course inventory:** normalized names that can be compared across systems.
2. **A named curriculum register:** documented course names and course pathways from selected national and international curricula.
3. **A topic/discipline map:** specialist fields and advanced university courses that institutions may title differently.
4. **A source register:** official curriculum or university pages for verification and future updates.

**Important distinction:** a *discipline* is a broad field (for example, algebra); a *course* is a taught unit or sequence (for example, Algebra II); a *topic* is a component inside a course (for example, factoring quadratic polynomials). This catalog separates the three as far as practical.

#### 2. Global curriculum patterns

Mathematics is not packaged into the same course titles in every country. Some systems use grade-by-grade mathematics with strands; others use named courses, examination levels, or integrated sequences. A valid global comparison must keep both the original title and a normalized equivalent.

##### Documented examples of course naming and curriculum structure

- **United States (selected state/district pathways):** Elementary and middle grades mathematics; Algebra I; Geometry; Algebra II; Statistics and Probability; Precalculus; Calculus; Integrated Mathematics I–III or other integrated sequences; courses may be combined or locally sequenced. College Board Advanced Placement titles include AP Precalculus, AP Calculus AB, AP Calculus BC, and AP Statistics.
- **England:** statutory mathematics programmes of study at Key Stages 1–4, followed by qualification routes such as GCSE Mathematics and A-level Mathematics/Further Mathematics. The national curriculum is expressed through programmes of study, not a single universal year-by-year course title for every school.
- **Japan (upper secondary):** Mathematics I, Mathematics II, Mathematics III, Mathematics A, Mathematics B, and Mathematics C. Course selection and combinations depend on the course of study and school offering; check the current MEXT curriculum edition before assigning detailed prerequisites.
- **France (general and technological lycée pathways):** Seconde mathematics; Première mathematics integrated into scientific education for relevant students; Mathematics specialty; Terminale Mathematics specialty; Mathematics Complementary option; Mathematics Expert option. Official programmes are periodically revised, so edition/year must be recorded.
- **India (CBSE examples):** Mathematics (including Classes XI–XII) and Applied Mathematics; unit labels include Sets and Functions, Algebra, Coordinate Geometry, Calculus, Statistics and Probability, Combinatorics, Numerical Applications, Financial Mathematics, and related content.
- **China:** compulsory mathematics followed by upper-secondary required, selective-compulsory, and elective content. Public curriculum descriptions identify areas including calculus, spatial vectors and algebra, and social surveys/data analysis. Local course labels and implementation should be recorded alongside the national standard.
- **Australia:** Foundation–Year 10 Australian Curriculum Mathematics; senior-secondary course titles vary by jurisdiction. Common state/territory titles include Essential Mathematics, General Mathematics, Mathematical Methods, and Specialist Mathematics. These are jurisdiction-specific titles, not one uniform national course ladder.
- **New Zealand:** Years 0–10 Mathematics and Statistics teaching sequences are organized through Number, Algebra, Measurement, Geometry, Statistics, and Probability. Senior secondary Mathematics and Statistics pathways are linked to NCEA standards and school course design.
- **Canada (example: British Columbia):** Foundations of Mathematics and Pre-calculus 10; Workplace Mathematics 10; Foundations of Mathematics 11; Pre-calculus 11; Workplace Mathematics 11; Pre-calculus 12; Foundations of Mathematics 12; Workplace Mathematics 12; and selected courses such as History of Mathematics 11. Course offerings depend on the province and school.
- **Ireland:** Junior Cycle Mathematics; Leaving Certificate Mathematics at Higher, Ordinary, and Foundation levels; Leaving Certificate Applied Mathematics; and Mathematical Applications for Leaving Certificate Applied.
- **International Baccalaureate Diploma Programme:** Mathematics: Analysis and Approaches SL; Mathematics: Analysis and Approaches HL; Mathematics: Applications and Interpretation SL; Mathematics: Applications and Interpretation HL. Students take one DP mathematics course. IB course specifications are changing for first teaching in August 2027 and first assessment in 2029; always label which specification is being used.
- **Cambridge International:** IGCSE Mathematics; IGCSE Additional Mathematics; AS & A Level Mathematics; and Further Mathematics options/pathways. A Level Mathematics can combine Pure Mathematics with Mechanics and/or Probability & Statistics according to the syllabus route.
- **Philippines (K–12/senior high examples):** Mathematics across basic education; General Mathematics; Statistics and Probability; Precalculus; Basic Calculus; and specialized/applied math subjects where provided. Confirm current national and local implementation before using these titles in a live mapping.
- **Germany:** Mathematics is commonly organized as a continuing school subject, with state-specific courses and upper-secondary basic/advanced course arrangements. Major upper-secondary content domains include analysis, linear algebra/analytic geometry, and stochastics.
- **South Africa:** Mathematics and Mathematical Literacy are distinct school subjects in the senior grades; their aims and content should not be treated as interchangeable.
- **Brazil:** Mathematics is a required learning area through basic education and the upper-secondary area commonly termed Mathematics and its Technologies; state curricula and school pathways add local structure.

This register intentionally does **not** treat differences in course number, unit value, grade placement, language, or exam level as proof that two courses are equivalent. Equivalence requires a content and outcome comparison.

#### 3. Canonical mathematics course inventory

The labels below are **course-title candidates or normalized subject names** for the master database. Not every course is offered in every country or institution. Entries are grouped by typical progression, but actual prerequisite order differs among systems.

##### A. Early learning, foundational numeracy, and primary mathematics

1. Early Numeracy
2. Mathematical Play and Pattern Discovery
3. Counting and Cardinality
4. Number Sense
5. Number Names and Numeral Recognition
6. Place Value and Base-Ten Numeration
7. Non-Decimal Number Systems and Numeration Bases
8. Mental Mathematics and Estimation
9. Arithmetic Fluency
10. Addition and Subtraction
11. Multiplication and Division
12. Whole-Number Operations
13. Factors and Multiples
14. Prime and Composite Numbers
15. Divisibility and Divisibility Rules
16. Fractions: Concepts and Operations
17. Decimals: Concepts and Operations
18. Percentages and Percent Reasoning
19. Integers and Directed Numbers
20. Rational Number Foundations
21. Ratios and Rates
22. Proportional Reasoning
23. Introductory Patterns and Sequences
24. Early Algebraic Thinking
25. Variables, Expressions, and Equality Foundations
26. Introductory Geometry
27. Shape Recognition and Classification
28. Spatial Reasoning and Visualization
29. Position, Direction, and Coordinates Foundations
30. Symmetry and Transformations Foundations
31. Measurement and Units
32. Time, Calendars, and Timetables
33. Money and Everyday Arithmetic
34. Perimeter, Area, and Volume Foundations
35. Angles and Angle Measurement
36. Data Collection and Representation
37. Tables, Pictographs, Bar Charts, and Line Graphs
38. Introductory Statistics
39. Chance and Informal Probability
40. Mathematical Reasoning and Problem Solving
41. Mathematical Communication and Representation
42. Practical Mathematics for Everyday Life
43. Primary Mathematics Enrichment
44. Mathematics Intervention and Foundational Skills
45. Mathematics for Multilingual Learners (where offered as a supported course)

##### B. Upper-primary and lower-secondary mathematics

46. Mathematics 4 / Grade 4 Mathematics (local grade course)
47. Mathematics 5 / Grade 5 Mathematics
48. Mathematics 6 / Grade 6 Mathematics
49. Mathematics 7 / Grade 7 Mathematics
50. Mathematics 8 / Grade 8 Mathematics
51. Mathematics 9 / Grade 9 Mathematics
52. Mathematics 10 / Grade 10 Mathematics
53. General Mathematics
54. Core Mathematics
55. Standard Mathematics
56. Foundation Mathematics
57. Enhanced Mathematics
58. Extended Mathematics
59. Enriched Mathematics
60. Integrated Mathematics
61. Integrated Mathematics I
62. Integrated Mathematics II
63. Integrated Mathematics III
64. Integrated Mathematics IV
65. Number Systems and Real Numbers
66. Exponents, Powers, and Roots
67. Scientific Notation and Orders of Magnitude
68. Radical Expressions and Surds
69. Absolute Value and Distance on the Number Line
70. Ratios, Rates, Proportions, and Scale
71. Percent Change, Growth, and Decay
72. Linear Relationships and Graphs
73. Expressions and Equations
74. Linear Equations and Inequalities
75. Systems of Linear Equations
76. Coordinate Plane and Analytic Foundations
77. Introductory Functions and Relations
78. Sequences and Patterns
79. Geometric Reasoning
80. Euclidean Geometry Foundations
81. Constructions and Geometric Tools
82. Congruence and Similarity
83. Triangle Geometry
84. Pythagorean Theorem and Applications
85. Circles and Circle Geometry
86. Polygons and Quadrilaterals
87. Transformations and Symmetry
88. Perimeter, Area, Surface Area, and Volume
89. Three-Dimensional Geometry Foundations
90. Introductory Trigonometric Ratios
91. Data Analysis and Displays
92. Measures of Center and Spread
93. Introductory Probability and Simulations
94. Mathematical Modeling and Applications
95. Logic, Argument, and Mathematical Proof Foundations
96. Introductory Computational Thinking in Mathematics
97. Practical Geometry and Measurement
98. Consumer Arithmetic
99. Financial Numeracy
100. Workplace Mathematics Foundations

##### C. Secondary algebra and functions

101. Pre-Algebra
102. Algebra Readiness
103. Algebra I
104. Algebra II
105. Algebra III
106. Advanced Algebra
107. Intermediate Algebra
108. College Preparatory Algebra
109. College Algebra
110. Linear Algebra Foundations (school level)
111. Abstract Algebra Foundations (enrichment level)
112. Algebraic Expressions and Polynomial Operations
113. Factoring and Polynomial Equations
114. Linear Functions
115. Quadratic Functions and Equations
116. Polynomial Functions and Equations
117. Rational Expressions and Functions
118. Radical Expressions, Equations, and Functions
119. Exponential Functions and Equations
120. Logarithmic Functions and Equations
121. Absolute-Value and Piecewise Functions
122. Inequalities and Systems of Inequalities
123. Systems of Equations
124. Nonlinear Systems
125. Complex Numbers and Complex Algebra
126. Matrices and Determinants (school level)
127. Sequences and Series (school level)
128. Arithmetic and Geometric Sequences
129. Recursion and Recursive Relations
130. Mathematical Induction (introductory or enrichment)
131. Relations, Functions, Domain, and Range
132. Inverse and Composite Functions
133. Transformations of Graphs
134. Function Modeling
135. Parametric and Polar Functions (advanced secondary)
136. Mathematical Modeling with Algebra

##### D. Geometry, trigonometry, vectors, and spatial mathematics

137. Plane Geometry
138. Euclidean Geometry
139. Geometry and Proof
140. Synthetic Geometry
141. Coordinate Geometry
142. Analytic Geometry
143. Solid Geometry
144. Three-Dimensional Geometry
145. Spherical Geometry
146. Non-Euclidean Geometry (introductory/enrichment)
147. Geometric Transformations
148. Similarity, Scaling, and Dilation
149. Circle Geometry and Theorems
150. Conic Sections
151. Trigonometry
152. Advanced Trigonometry
153. Unit-Circle Trigonometry
154. Trigonometric Identities and Equations
155. Inverse Trigonometric Functions
156. Trigonometric Modeling
157. Vectors and Vector Geometry
158. Vectors in Two and Three Dimensions
159. Vector Algebra and Applications
160. Matrices and Transformations
161. Coordinate Systems and Polar Coordinates
162. Parametric Equations
163. Spatial Visualization and Technical Geometry
164. Geometric Optimization

##### E. Precalculus, calculus, and mathematical analysis at school/transition level

165. Precalculus
166. Advanced Precalculus
167. Mathematical Analysis (school course title)
168. Advanced Mathematical Methods
169. Mathematical Methods for Science
170. Mathematical Methods for Engineering (introductory)
171. Calculus Readiness
172. Introductory Calculus
173. Differential Calculus
174. Integral Calculus
175. Applications of Derivatives
176. Applications of Integrals
177. Limits and Continuity (introductory)
178. Derivatives and Rates of Change
179. Integration and Accumulation
180. Fundamental Theorem of Calculus (introductory)
181. Differential Equations Foundations
182. Optimization Using Calculus
183. Calculus with Parametric and Polar Curves
184. Calculus with Vectors (introductory)
185. Calculus Enrichment / Honors Calculus

##### F. Probability, statistics, data science, and uncertainty

186. Statistics
187. Introductory Statistics
188. Applied Statistics
189. Mathematical Statistics (introductory)
190. Probability
191. Probability and Statistics
192. Statistics and Probability
193. Advanced Statistics
194. Statistical Reasoning
195. Statistical Investigations and Data Literacy
196. Data Analysis
197. Data Science Mathematics
198. Exploratory Data Analysis
199. Descriptive Statistics
200. Inferential Statistics
201. Sampling and Survey Design
202. Experimental Design
203. Random Variables and Probability Distributions
204. Discrete Probability Distributions
205. Continuous Probability Distributions
206. Normal Distribution and Statistical Inference
207. Hypothesis Testing
208. Confidence Intervals and Estimation
209. Correlation and Regression
210. Linear Regression and Modeling
211. Multiple Regression
212. Categorical Data Analysis
213. Bayesian Statistics
214. Nonparametric Statistics
215. Multivariate Statistics
216. Time Series Analysis
217. Forecasting and Predictive Analytics
218. Spatial Statistics
219. Survival Analysis and Reliability Statistics
220. Sampling Theory
221. Survey Statistics
222. Stochastic Processes
223. Probability Models
224. Simulation and Monte Carlo Methods
225. Statistical Computing
226. Statistical Learning Foundations
227. Quantitative Reasoning with Data
228. Risk, Uncertainty, and Decision-Making
229. Actuarial Probability and Statistics

##### G. Discrete mathematics, logic, computation, and information

230. Discrete Mathematics
231. Discrete Structures
232. Finite Mathematics
233. Mathematical Logic
234. Propositional and Predicate Logic
235. Set Theory
236. Relations and Functions (discrete mathematics)
237. Proof Techniques and Mathematical Writing
238. Introduction to Mathematical Proof
239. Combinatorics
240. Enumerative Combinatorics
241. Graph Theory
242. Network Mathematics
243. Tree Structures and Graph Algorithms (mathematical treatment)
244. Recurrence Relations
245. Generating Functions
246. Boolean Algebra
247. Switching Theory and Logic Circuits
248. Number Systems for Computing
249. Algorithms and Complexity: Mathematical Foundations
250. Automata and Formal Languages (mathematical foundations)
251. Coding Theory
252. Error-Correcting Codes
253. Cryptography and Number Theory
254. Information Theory
255. Computational Mathematics
256. Experimental Mathematics
257. Symbolic Computation
258. Computer-Assisted Proof and Mathematical Software
259. Mathematical Optimization for Computing
260. Combinatorial Optimization
261. Algorithmic Game Theory
262. Discrete Probability
263. Discrete Geometry
264. Computational Geometry
265. Randomized Algorithms (mathematical foundations)

##### H. University mathematics foundations and core sequences

266. Mathematics for Liberal Arts
267. Quantitative Literacy
268. Quantitative Reasoning
269. Mathematical Reasoning for the Sciences
270. Mathematical Literacy for Business
271. Mathematics for Social Sciences
272. Mathematics for Biological Sciences
273. Mathematics for Health Sciences
274. Mathematics for Computing
275. Mathematics for Engineers
276. Mathematics for Economists
277. Mathematics for Physics
278. Mathematics for Chemistry
279. Mathematics for Life Sciences
280. Remedial Arithmetic
281. Developmental Mathematics
282. Developmental Algebra
283. Intermediate Algebra (college)
284. College Trigonometry
285. College Algebra and Trigonometry
286. Precalculus Algebra and Trigonometry
287. Finite Mathematics for Business and Social Sciences
288. Applied Calculus
289. Business Calculus
290. Calculus for Life Sciences
291. Calculus for Economics and Social Sciences
292. Calculus I / Single-Variable Calculus I
293. Calculus II / Single-Variable Calculus II
294. Calculus III / Multivariable Calculus
295. Calculus IV (institution-dependent title)
296. Honors Calculus I
297. Honors Calculus II
298. Honors Calculus III
299. Advanced Calculus
300. Vector Calculus
301. Multivariable Calculus
302. Linear Algebra
303. Applied Linear Algebra
304. Abstract Linear Algebra
305. Differential Equations
306. Ordinary Differential Equations
307. Partial Differential Equations
308. Introduction to Proofs
309. Foundations of Higher Mathematics
310. Transition to Advanced Mathematics
311. Mathematical Problem Solving
312. Mathematics Research Seminar / Undergraduate Seminar
313. Undergraduate Thesis in Mathematics
314. Independent Study in Mathematics
315. Special Topics in Mathematics

##### I. Pure mathematics: advanced undergraduate and graduate course families

316. Real Analysis I
317. Real Analysis II
318. Advanced Real Analysis
319. Measure Theory
320. Measure and Integration
321. Lebesgue Integration
322. Complex Analysis
323. Advanced Complex Analysis
324. Functional Analysis
325. Operator Theory
326. Harmonic Analysis
327. Fourier Analysis
328. Wavelets and Multiscale Analysis
329. Abstract Algebra I
330. Abstract Algebra II
331. Modern Algebra
332. Group Theory
333. Ring Theory
334. Field Theory
335. Galois Theory
336. Representation Theory
337. Lie Groups and Lie Algebras
338. Algebraic Number Theory
339. Analytic Number Theory
340. Elementary Number Theory
341. Diophantine Equations
342. Additive Number Theory
343. Algebraic Geometry
344. Commutative Algebra
345. Homological Algebra
346. Category Theory
347. Homological Methods
348. Algebraic Topology
349. Point-Set Topology
350. General Topology
351. Differential Topology
352. Geometric Topology
353. Knot Theory
354. Differential Geometry
355. Riemannian Geometry
356. Symplectic Geometry
357. Complex Geometry
358. Projective Geometry
359. Algebraic Topology II / Advanced Algebraic Topology
360. Manifolds and Smooth Structures
361. Riemann Surfaces
362. Several Complex Variables
363. Set Theory (advanced)
364. Model Theory
365. Proof Theory
366. Computability Theory / Recursion Theory
367. Mathematical Foundations and Axiomatic Systems
368. Foundations of Mathematics
369. Mathematical Logic (advanced)
370. Lattice Theory
371. Order Theory
372. Universal Algebra
373. Combinatorial Theory
374. Extremal Combinatorics
375. Probabilistic Combinatorics
376. Ramsey Theory
377. Enumerative and Algebraic Combinatorics
378. Graph Theory (advanced)
379. Spectral Graph Theory
380. Matroid Theory
381. Convex Geometry
382. Discrete and Computational Geometry
383. Geometric Group Theory
384. Ergodic Theory
385. Dynamical Systems
386. Symbolic Dynamics
387. Chaos Theory and Nonlinear Dynamics
388. Fractal Geometry
389. Mathematical Structures and Symmetry
390. Special Functions
391. Asymptotic Analysis
392. Perturbation Theory
393. Calculus of Variations
394. Optimal Transport
395. Geometric Measure Theory
396. Partial Differential Equations: Advanced Theory
397. Elliptic and Parabolic PDEs
398. Hyperbolic PDEs
399. Nonlinear Partial Differential Equations
400. Inverse Problems

##### J. Applied mathematics, modeling, numerical methods, and optimization

401. Introduction to Applied Mathematics
402. Mathematical Modeling
403. Advanced Mathematical Modeling
404. Modeling with Differential Equations
405. Numerical Analysis I
406. Numerical Analysis II
407. Numerical Linear Algebra
408. Scientific Computing
409. Computational Differential Equations
410. Numerical Methods for Differential Equations
411. Finite Difference Methods
412. Finite Element Methods
413. Boundary Element Methods
414. Numerical Optimization
415. Continuous Optimization
416. Convex Optimization
417. Nonlinear Optimization
418. Linear Programming
419. Integer and Combinatorial Optimization
420. Dynamic Programming
421. Operations Research
422. Mathematical Programming
423. Decision Analysis
424. Game Theory
425. Cooperative Game Theory
426. Noncooperative Game Theory
427. Mechanism Design (mathematical foundations)
428. Control Theory
429. Optimal Control
430. Systems Theory
431. Dynamical Systems and Applications
432. Mathematical Biology
433. Mathematical Ecology
434. Epidemiological Modeling
435. Mathematical Neuroscience
436. Mathematical Chemistry
437. Mathematical Physics
438. Mathematical Methods of Physics
439. Fluid Mechanics (mathematical methods)
440. Continuum Mechanics
441. Elasticity and Solid Mechanics (mathematical methods)
442. Geophysical Fluid Dynamics
443. Atmospheric and Climate Modeling
444. Mathematical Oceanography
445. Mathematical Finance
446. Stochastic Finance
447. Quantitative Finance
448. Financial Mathematics
449. Actuarial Mathematics
450. Risk Theory
451. Insurance Mathematics
452. Mathematical Economics
453. Econometrics (mathematical/statistical methods)
454. Optimization in Economics
455. Mathematical Epidemiology
456. Queueing Theory
457. Reliability Mathematics
458. Inventory and Supply-Chain Optimization
459. Transportation and Traffic Modeling
460. Scheduling and Network Optimization
461. Image Processing Mathematics
462. Inverse Imaging and Tomography
463. Signal Processing Mathematics
464. Information and Communication Mathematics
465. Mathematical Robotics
466. Mathematics of Machine Learning
467. Mathematics of Artificial Intelligence
468. Machine Learning Theory
469. Deep Learning: Mathematical Foundations
470. Mathematical Foundations of Data Science
471. High-Performance Numerical Computing
472. Mathematics of Networks
473. Mathematical Methods for Engineering
474. Engineering Statistics
475. Approximation Theory
476. Interpolation and Splines
477. Wave Propagation and Scattering
478. Mathematical Materials Science
479. Computational Fluid Dynamics
480. Computational Mechanics

##### K. Specialized statistics, data, risk, and decision courses

481. Probability Theory I
482. Probability Theory II
483. Advanced Probability
484. Measure-Theoretic Probability
485. Stochastic Calculus
486. Brownian Motion and Martingales
487. Markov Chains
488. Markov Processes
489. Stochastic Differential Equations
490. Random Fields
491. Bayesian Inference
492. Statistical Decision Theory
493. Causal Inference
494. Design of Experiments (advanced)
495. Generalized Linear Models
496. Mixed-Effects Models
497. Multilevel / Hierarchical Models
498. Statistical Computing with R (course title variant)
499. Statistical Computing with Python (course title variant)
500. Computational Bayesian Statistics
501. High-Dimensional Statistics
502. Statistical Genetics
503. Biostatistics
504. Clinical Trials Statistics
505. Medical Statistics
506. Psychometrics
507. Educational Measurement and Statistics
508. Environmental Statistics
509. Econometric Time Series
510. Financial Econometrics
511. Spatial Data Analysis
512. Geostatistics
513. Extreme-Value Theory
514. Statistical Quality Control
515. Industrial Statistics
516. Reliability and Survival Models
517. Official Statistics
518. Data Visualization and Statistical Communication
519. Survey Sampling and Census Methods
520. Big Data Analytics (statistical foundations)

##### L. Business, financial, consumer, and workplace mathematics

521. Consumer Mathematics
522. Practical Mathematics
523. Everyday Mathematics
524. Functional Mathematics
525. Workplace Mathematics
526. Mathematics for Trades
527. Technical Mathematics
528. Business Mathematics
529. Commercial Arithmetic
530. Business Statistics
531. Financial Literacy Mathematics
532. Financial Mathematics
533. Personal Finance Mathematics
534. Interest, Loans, and Credit Mathematics
535. Annuities and Amortization
536. Taxation and Payroll Mathematics
537. Budgeting and Household Economics
538. Investment Mathematics
539. Mathematics of Banking
540. Accounting Quantification and Measurement
541. Retail and Inventory Mathematics
542. Logistics Mathematics
543. Management Science
544. Quantitative Methods for Business
545. Quantitative Methods for Management
546. Mathematics for Hospitality and Tourism
547. Surveying Mathematics
548. Construction Mathematics
549. Trade and Vocational Mathematics
550. Applied Mathematics for Industry

##### M. Mathematics education, history, culture, and interdisciplinary studies

551. History of Mathematics
552. History of Mathematical Ideas
553. Philosophy of Mathematics
554. Foundations and Philosophy of Mathematics
555. Ethnomathematics
556. Mathematics Across Cultures
557. Mathematics and Society
558. Mathematics for Teachers
559. Elementary Mathematics Methods
560. Secondary Mathematics Methods
561. Mathematics Curriculum and Assessment
562. Teaching Number and Arithmetic
563. Teaching Algebraic Thinking
564. Teaching Geometry and Spatial Reasoning
565. Teaching Probability and Statistics
566. Mathematical Thinking and Problem-Solving Pedagogy
567. Mathematics Learning and Cognition
568. Mathematics Education Research Methods
569. Mathematical Communication
570. Mathematical Writing
571. Mathematics Seminar
572. Mathematics Capstone Project
573. Mathematics Practicum / Teaching Practicum
574. Mathematical Modeling Project
575. Interdisciplinary Quantitative Research
576. Recreational Mathematics and Mathematical Puzzles
577. Mathematical Competitions and Olympiad Problem Solving
578. Advanced Problem-Solving Seminar
579. Mathematics of Music
580. Mathematics of Art and Design
581. Mathematics of Architecture
582. Mathematics of Cryptography and Digital Security
583. Mathematics of Computer Graphics
584. Mathematics of Games and Game Design
585. Mathematics of Networks and Social Systems
586. Mathematical Modeling in Public Policy
587. Mathematics of Sustainability
588. Environmental and Climate Mathematics
589. Mathematics of Population and Demography
590. Quantitative Methods in Archaeology and History

##### N. Additional specialist/graduate course families to preserve in the catalog

591. Algebraic Combinatorics
592. Algebraic Statistics
593. Arithmetic Geometry
594. Diophantine Geometry
595. Tropical Geometry
596. Toric Geometry
597. Enumerative Geometry
598. Scheme Theory
599. Number Theory and Cryptography
600. Modular Forms
601. Automorphic Forms
602. Elliptic Curves
603. Modular Representation Theory
604. Algebraic Groups
605. Lie Theory
606. Geometric Representation Theory
607. Homotopy Theory
608. Homotopical Algebra
609. Higher Category Theory
610. Derived Categories and Derived Geometry
611. Sheaf Theory
612. Sheaf Cohomology
613. Differential Forms and Cohomology
614. Cohomology of Groups
615. Spectral Sequences
616. K-Theory
617. Index Theory
618. Geometric Analysis
619. Noncommutative Geometry
620. Operator Algebras
621. C*-Algebras and von Neumann Algebras
622. Probability on Groups
623. Stochastic Analysis
624. Random Matrix Theory
625. Percolation Theory
626. Interacting Particle Systems
627. Mathematical Statistical Mechanics
628. Information Geometry
629. Optimal Experimental Design
630. Optimal Transport and Applications
631. Variational Analysis
632. Nonsmooth Analysis and Optimization
633. Robust Optimization
634. Stochastic Optimization
635. Distributionally Robust Optimization
636. Multiobjective Optimization
637. Optimal Scheduling
638. Mathematical Control of PDEs
639. Infinite-Dimensional Dynamical Systems
640. Bifurcation Theory
641. Mathematical Fluid Dynamics
642. Turbulence Modeling
643. Applied Harmonic Analysis
644. Inverse Scattering
645. Mathematical Imaging
646. Imaging Science
647. Numerical PDEs
648. High-Order Numerical Methods
649. Finite Volume Methods
650. Mesh Generation and Adaptivity
651. Uncertainty Quantification
652. Sensitivity Analysis
653. Mathematical Verification and Formal Proof
654. Formal Methods for Mathematics
655. Computability and Complexity
656. Computational Number Theory
657. Computational Algebra
658. Computational Topology
659. Topological Data Analysis
660. Persistent Homology
661. Mathematical Foundations of Quantum Information
662. Quantum Computing Mathematics
663. Quantum Probability
664. Mathematical Cryptanalysis
665. Coding and Information Theory
666. Algorithmic Information Theory
667. Information-Theoretic Statistics
668. Mathematical Economics: General Equilibrium
669. Financial Derivatives and Risk-Neutral Pricing
670. Portfolio Optimization
671. Insurance Risk Models
672. Actuarial Survival Models
673. Mathematical Epidemiology: Advanced Models
674. Population Dynamics
675. Mathematical Evolutionary Theory
676. Mathematical Genomics
677. Neural Networks: Theory
678. Statistical Learning Theory
679. Probabilistic Machine Learning
680. Causal Discovery and Graphical Models
681. Graphical Models
682. Bayesian Networks
683. Optimization for Machine Learning
684. Reinforcement Learning: Mathematical Foundations
685. Mathematical Foundations of Computational Linguistics
686. Mathematical Morphology
687. Robotics: Geometry and Kinematics
688. Localization and Mapping Mathematics
689. Scheduling Theory
690. Queueing Networks
691. Logistics and Supply Chain Optimization
692. Mathematical Transportation Planning
693. Mathematical Methods in Operations Management
694. Mathematical Models in Energy Systems
695. Mathematical Climate Dynamics
696. Numerical Weather Prediction Mathematics
697. Remote Sensing Mathematics
698. Geometric Modeling
699. Computer-Aided Geometric Design
700. Mathematical Methods in Imaging and Vision

#### 4. Standardized and named curriculum course register

This section stores actual titles alongside normalized subject families. The purpose is not to imply that every school offers every title, but to retain the naming conventions that are essential for cross-system comparison.

##### 4.1 United States: common secondary and advanced placement examples

- Elementary Mathematics / Grade-level Mathematics
- Middle School Mathematics
- Pre-Algebra
- Algebra I
- Geometry
- Algebra II
- Algebra III / Advanced Algebra (local title)
- Statistics and Probability
- Precalculus
- Trigonometry
- Mathematical Analysis
- Calculus
- Integrated Mathematics I, II, III (or locally numbered integrated sequences)
- AP Precalculus
- AP Calculus AB
- AP Calculus BC
- AP Statistics

These titles coexist with locally developed courses; no nationwide district uses one mandated complete course sequence. California's standards documentation explicitly notes that algebra, geometry, trigonometry, mathematical analysis, linear algebra, statistics/probability, and calculus may be taught as separate or integrated courses. College Board's current AP list includes the four AP mathematics courses named above.

##### 4.2 England and United Kingdom qualification terminology

- Primary mathematics / Key Stage 1 mathematics
- Lower-primary mathematics / Key Stage 2 mathematics
- Key Stage 3 mathematics
- GCSE Mathematics
- A-level Mathematics
- A-level Further Mathematics
- Pure Mathematics (qualification component)
- Mechanics (qualification component)
- Statistics (qualification component)
- Decision Mathematics (offered in some legacy or qualification-specific Further Mathematics routes; verify current board specification)
- Core Mathematics (qualification title used in some UK post-16 routes)
- Functional Skills Mathematics (qualification family)

Course names, content and exam components differ by jurisdiction and awarding body. Do not treat historical module titles as currently available everywhere.

##### 4.3 Japan

- 算数 (Sansū; elementary arithmetic/mathematics)
- 数学 (Sūgaku; mathematics)
- Mathematics I
- Mathematics II
- Mathematics III
- Mathematics A
- Mathematics B
- Mathematics C

For Project QAZ, retain the Japanese title, romanization, English translation, course-specification year, and source. Do not infer identical content between editions simply because the course title remains the same.

##### 4.4 France

- Mathématiques — Seconde générale et technologique
- Mathématiques intégrées à l'enseignement scientifique (Première, relevant pathway)
- Spécialité mathématiques — Première générale
- Spécialité mathématiques — Terminale générale
- Mathématiques complémentaires — Terminale (option)
- Mathématiques expertes — Terminale (option)
- Mathematics in technological pathways (pathway-specific programme)

France published updated lycée programmes in April 2026, including new Seconde and Première programme documents. Record school year and programme version for all mappings.

##### 4.5 India (CBSE examples)

- Mathematics — Class IX / secondary level (course title, current syllabus year applies)
- Mathematics — Class XI
- Mathematics — Class XII
- Applied Mathematics — Class XI
- Applied Mathematics — Class XII
- Sets and Functions
- Algebra
- Coordinate Geometry
- Calculus
- Statistics and Probability
- Numbers, Quantification and Numerical Applications
- Combinatorics and Probability
- Descriptive Statistics
- Basics of Financial Mathematics
- Mathematical and Logical Reasoning
- Practical and Project Work

The last entries are syllabus units or components, not necessarily standalone courses. The catalog must store them as units unless an institution separately offers them as courses.

##### 4.6 China

- Mathematics — compulsory curriculum
- Mathematics — selective-compulsory curriculum
- Mathematics — elective curriculum
- Calculus (elective content family)
- Spatial Vectors and Algebra (elective content family)
- Social Surveys and Data Analysis (elective content family)

These are broad curriculum/course families from national curriculum descriptions. Further work should collect the full current Chinese-language standards and province/school implementations before assigning detailed course titles or equivalencies.

##### 4.7 Australia

**Foundation–Year 10:** Australian Curriculum Mathematics, organized through year-level content and achievement standards.  
**Senior-secondary titles vary by jurisdiction; commonly encountered titles include:**

- Essential Mathematics
- General Mathematics
- Mathematical Methods
- Specialist Mathematics
- Foundation Mathematics (jurisdiction-specific)
- Numeracy / Essential Numeracy (jurisdiction- or qualification-specific)

Do not assume the same scope, prerequisite, or university entry status for a title across all Australian states and territories.

##### 4.8 New Zealand

- Mathematics and Statistics — Years 0–10
- Number
- Algebra
- Measurement
- Geometry
- Statistics
- Probability
- NCEA Mathematics and Statistics course pathways (school-designed and standards-based)
- Calculus (senior-secondary pathway/course title, subject to school offering)
- Statistics (senior-secondary pathway/course title, subject to school offering)

The six items in the middle are *strands*, not six separate compulsory courses for all students. They must be stored as taxonomy fields rather than treated as stand-alone course titles unless a provider does so.

##### 4.9 Canada (example: British Columbia)

- Foundations of Mathematics and Pre-calculus 10
- Workplace Mathematics 10
- Foundations of Mathematics 11
- Pre-calculus 11
- Workplace Mathematics 11
- Foundations of Mathematics 12
- Pre-calculus 12
- Workplace Mathematics 12
- History of Mathematics 11

This is a province-specific example, not a complete list for Canada.

##### 4.10 Ireland

- Junior Cycle Mathematics
- Leaving Certificate Mathematics — Higher Level
- Leaving Certificate Mathematics — Ordinary Level
- Leaving Certificate Mathematics — Foundation Level
- Leaving Certificate Applied Mathematics
- Mathematical Applications (Leaving Certificate Applied)

The Irish curriculum page has indicated a draft Leaving Certificate Mathematics specification for consultation in 2026. Store the status/version date as well as the course title.

##### 4.11 International Baccalaureate

- Mathematics: Analysis and Approaches SL
- Mathematics: Analysis and Approaches HL
- Mathematics: Applications and Interpretation SL
- Mathematics: Applications and Interpretation HL

The IB announced revised mathematics courses for first teaching in August 2027 and first assessment in May 2029. The current and upcoming specifications must have separate version identifiers.

##### 4.12 Cambridge International

- Cambridge IGCSE Mathematics
- Cambridge IGCSE Additional Mathematics
- Cambridge International AS Level Mathematics
- Cambridge International A Level Mathematics
- Pure Mathematics 1
- Pure Mathematics 2
- Pure Mathematics 3
- Mechanics
- Probability & Statistics 1
- Probability & Statistics 2
- Further Mathematics (where available under the relevant qualification)

The component names above are syllabus components in relevant routes; do not automatically count each component as a separately enrolled course.

##### 4.13 Other country and region mappings to build in later catalog versions

The first version should be extended using official current standards and actual course catalogs for: South Africa (Mathematics and Mathematical Literacy), Philippines (General Mathematics, Statistics and Probability, Precalculus, Basic Calculus and locally offered specializations), Brazil (Mathematics and its Technologies), Singapore (primary, secondary, Additional Mathematics, and post-secondary mathematics offerings), Germany (state-specific secondary and Abitur pathways), Israel (3-, 4-, and 5-unit mathematics pathways), Russia (basic/advanced mathematics and specialist tracks), and other national systems.

These are planned extension targets, not a claim that this document already contains every official course title from those systems.

#### 5. University, graduate, and research catalog: how to represent the courses

The course families in Sections H–N cover common undergraduate through research-level offerings. They should be modeled as related records rather than forced into a single linear sequence. For example, real analysis, abstract algebra, topology, probability, numerical analysis, and mathematical statistics have different prerequisites and can branch into specialist paths.

Suggested broad university pathways:

1. **Mathematical foundations:** algebra readiness → college algebra/precalculus → calculus/linear algebra/discrete mathematics → proofs.
2. **Pure mathematics:** proof-writing → abstract algebra and real analysis → topology/complex analysis/number theory → graduate specializations.
3. **Applied mathematics:** calculus → linear algebra and differential equations → numerical methods/optimization/modeling → applied domain specialization.
4. **Probability and statistics:** calculus and linear algebra (depending on course) → probability and mathematical statistics → inference/modeling/computation → advanced theory or application.
5. **Computational mathematics and data science:** discrete mathematics, linear algebra, probability/statistics, programming foundations → numerical/computational mathematics → optimization, statistical learning, or mathematical AI.
6. **Finance and actuarial mathematics:** calculus, probability, statistics, and linear algebra → financial mathematics/actuarial mathematics → stochastic finance, risk theory, and optimization.
7. **Mathematics education:** mathematical content, proof and reasoning, pedagogy, cognition, curriculum, assessment, and supervised practice.

These are pathway sketches only. The exact prerequisite graph must be built from an institution's official catalog or syllabus, not assumed from the title.

#### 6. Data model recommended for Project QAZ

Each course record should contain:

- `canonical_course_id`: stable QAZ identifier
- `official_course_title`: exact local title
- `title_language` and `romanization` where applicable
- `country_or_region`
- `jurisdiction_or_provider`
- `curriculum_authority`
- `school_or_tertiary_level`
- `grade_or_year_band`
- `course_type`: course / course sequence / curriculum strand / examination component / topic / credential
- `discipline_family`
- `topic_tags`
- `course_version_or_academic_year`
- `prerequisites`
- `co-requisites`
- `learning_outcomes`
- `content_outline`
- `hours_or_credits` (where documented)
- `assessment_method`
- `official_source_url`
- `source_access_date`
- `equivalence_status`: confirmed / partial / candidate / not yet compared
- `mastery_levels`
- `review_status` and `last_verified_date`

##### Non-negotiable comparison rules

- Keep the official title even when a normalized title exists.
- Never equate courses solely because they share a name.
- Never treat a curriculum strand or syllabus unit as a standalone course unless the provider does so.
- Record course specification year and jurisdiction.
- Compare content, depth, prerequisites, hours/credits, assessment, and expected learner performance before labeling equivalence.
- Distinguish required core courses from elective, honors, advanced, vocational, remedial, and enrichment courses.
- Record discontinued/historical courses separately rather than presenting them as currently available.
- Do not assume a course is offered in every school in a country just because it appears in a framework.

#### 7. Official source register

The following sources were consulted to anchor course naming and curriculum families. Most are national curriculum authorities, qualification providers, or university catalogs.

1. **England — Department for Education:** National curriculum in England: mathematics programmes of study, Key Stages 1–4.  
   https://www.gov.uk/government/publications/national-curriculum-in-england-mathematics-programmes-of-study
2. **California — California Department of Education:** Mathematics Standards Maps for Higher Mathematics; names Algebra I, Geometry, Algebra II, Statistics and Probability, Precalculus, and integrated courses.  
   https://www.cde.ca.gov/ci/cr/cf/stdsmaps4highermath.asp
3. **Japan — MEXT:** mathematics subject examples including high-school Mathematics I, B, and C.  
   https://www.mext.go.jp/a_menu/shotou/zyouhou/mext_00005.html
4. **Japan — MEXT:** official course/subject table listing Mathematics I, II, III, A, B, C (refer to publication edition before using as current).  
   https://www.mext.go.jp/a_menu/shotou/cs/1320224.htm
5. **IB:** Diploma Programme mathematics course titles and programme specification updates.  
   https://www.ibo.org/programmes/diploma-programme/curriculum/mathematics/  
   https://www.ibo.org/university-admission/latest-curriculum-updates/dp-mathematics-analysis-and-approaches-updates/
6. **Cambridge International:** IGCSE Mathematics, Additional Mathematics, and AS/A Level Mathematics.  
   https://www.cambridgeinternational.org/programmes-and-qualifications/cambridge-igcse-mathematics-0580/  
   https://www.cambridgeinternational.org/programmes-and-qualifications/cambridge-igcse-mathematics-additional-0606/  
   https://www.cambridgeinternational.org/programmes-and-qualifications/cambridge-international-as-and-a-level-mathematics-9709/
7. **New Zealand Ministry of Education:** Mathematics and Statistics Years 0–10; strands include Number, Algebra, Measurement, Geometry, Statistics, Probability.  
   https://newzealandcurriculum.tahurangi.education.govt.nz/5637289330.p
8. **British Columbia Ministry of Education:** mathematics course listings, including Foundations of Mathematics, Pre-calculus, Workplace Mathematics, and History of Mathematics 11.  
   https://www.curriculum.gov.bc.ca/curriculum/mathematics
9. **Ireland — Curriculum Online:** Leaving Certificate Mathematics, Applied Mathematics, and Mathematical Applications.  
   https://curriculumonline.ie/senior-cycle/senior-cycle-subjects/mathematics/  
   https://www.curriculumonline.ie/senior-cycle/senior-cycle-subjects/applied-mathematics/  
   https://www.curriculumonline.ie/senior-cycle/lca/mathematical-applications/
10. **France — Ministry of Education / Éduscol:** mathematics programmes and options for general and technological lycée.  
    https://eduscol.education.gouv.fr/5817/programmes-et-ressources-en-mathematiques-voie-gt
11. **India — CBSE Academic:** 2026–2027 Mathematics and Applied Mathematics curriculum documents.  
    https://cbseacademic.nic.in/web_material/CurriculumMain27/SecPart2/Maths_SecP2_2026-27.pdf  
    https://cbseacademic.nic.in/web_material/CurriculumMain27/SecPart2/Applied_Mathematics_SecP2_2026-27.pdf
12. **China — Ministry of Education:** compulsory-education curriculum standards (2022) and descriptions of upper-secondary required/elective course structure.  
    https://www.moe.gov.cn/srcsite/A26/s8001/202204/t20220420_619921.html  
    https://www.moe.gov.cn/jyb_xxgk/xxgk_jyta/jyta_jijiaosi/201912/t20191206_411058.html
13. **Australia — Australian Government Department of Education:** Australian Curriculum overview.  
    https://www.education.gov.au/australian-curriculum
14. **United States — College Board:** current AP mathematics courses and AP Statistics/AP Precalculus course frameworks.  
    https://apcentral.collegeboard.org/courses  
    https://apcentral.collegeboard.org/courses/ap-statistics  
    https://apcentral.collegeboard.org/courses/ap-precalculus
15. **Germany — Kultusministerkonferenz:** national educational standards for mathematics at secondary and upper-secondary levels.  
    https://www.kmk.org/bildungsministerkonferenz/bildungsthemen/bildungsstandards.html
16. **Philippines — Department of Education Learning Resource Management and Development System:** K–12 Mathematics Grade 1–10 curriculum guide.  
    https://lrmds.deped.gov.ph/detail/25/3271
17. **University mathematics examples:** Howard University undergraduate mathematics courses; University of Connecticut mathematics course families; University of California, Davis mathematics B.S. catalog.  
    https://mathematics.howard.edu/academics/undergraduate-program  
    https://catalog.uconn.edu/undergraduate/liberal-arts-sciences/mathematics-ba-bs/  
    https://catalog.ucdavis.edu/departments-programs-degrees/mathematics/mathematics-bs/

#### 8. Coverage gaps and next research pass

To progress from a broad global inventory to a verified, country-by-country catalog, the next pass should:

1. Capture current official mathematics standards and course titles for every national system and major subnational curriculum authority.
2. Split school-level courses from course components, topics, exam papers, and qualification options.
3. Collect senior-secondary vocational, technical, workplace, business, and university-preparation tracks, not only academic mathematics.
4. Expand country-specific course mappings for Africa, the Middle East, Central Asia, South Asia, East Asia, Southeast Asia, Europe, Latin America, the Caribbean, and Oceania.
5. Gather undergraduate and graduate catalogs from representative public universities in every region, then add specialized and postgraduate course families.
6. Compare prerequisites, learning outcomes, instructional time, assessment, and mastery evidence before declaring courses equivalent.
7. Maintain version history; course names and syllabi change over time.

**Project QAZ rule:** treat this file as the *master index*, not as proof that every entry is universally offered or already fully researched. The next level of completeness comes from linking each course record to its official source, curriculum year, content outline, prerequisites, and mastery/assessment framework.

---

## Part 2 — Global Speed Mathematics and Calculation Methods Catalog

**Consolidated from:** `Project_QAZ_Global_Speed_Mathematics_and_Calculation_Methods.md`

### Bishop: Project QAZ
### Global Speed Mathematics and Calculation Methods Catalog

**Version:** 1.0  
**Research date:** 27 October 2026  
**Status:** Research-backed companion to the *Global Mathematics Course Master List*. This is a structured inventory, not a claim that every named trick or local tradition in the world has been identified.

#### 1. Purpose

This catalog maps methods for calculating efficiently across the same major divisions used in the Global Mathematics Course Master List: foundational numeracy, primary mathematics, secondary mathematics, specialist mathematics, university and research mathematics, applied mathematics, and international curriculum pathways. It also separates scientific measurement and spectral data analysis from speed arithmetic.

The purpose is not simply to collect tricks. Project QAZ should identify **which method is appropriate for which problem**, compare its speed and reliability with alternatives, verify the result, and teach the underlying mathematical principle so the method transfers to unfamiliar problems.

##### What “fastest” means

There is no single fastest calculation method for all numbers or all tasks. Efficiency depends on:

1. **Input structure:** for example, multiplying by 25 is different from multiplying two very large arbitrary integers.
2. **Required answer:** exact, rounded, bounded, probabilistic, or explanatory.
3. **Scale:** one calculation by hand, hundreds of repeated calculations, or billions of machine operations.
4. **Constraints:** mental-only, paper, calculator, spreadsheet, scientific software, or specialized hardware.
5. **Reliability:** speed is not useful if the method increases unnoticed errors or returns an answer with unsuitable precision.
6. **Learning objective:** an assessment may require showing reasoning instead of using the shortest route.

A method should therefore be tagged with its best-use conditions and limitations. “Fastest” in this document means **a strong candidate for reducing the work for a specified class of problems**, not a universal ranking.

#### 2. Four distinct layers of calculation

##### Layer A — Mental calculation

A person calculates without writing out a full algorithm or using an electronic calculator. Common tools are number sense, known facts, decomposition, compensation, compatible numbers, and mental estimation. These strategies are supported in school mathematics resources as flexible methods rather than one mandatory trick system. [1][2][3]

##### Layer B — Written and instrument-assisted arithmetic

A person uses paper-and-pencil algorithms, an abacus, tables, a slide rule, a calculator, or similar aids. The best choice depends on the task and the precision needed. Historical calculation systems—including the Chinese suanpan and Japanese soroban—deserve inclusion as calculation technologies and learned procedures, not as mere curiosities. [4][5]

##### Layer C — Mathematical shortcuts and problem-structure recognition

The solver changes the form of a problem to make it easier: factorization, symmetry, substitution, cancellation, invariants, modular arithmetic, choosing compatible units, or using a geometric interpretation. These methods can reduce the number of operations or avoid unnecessary calculation.

##### Layer D — Numerical and computational algorithms

Algorithms exploit structure to carry out a large number of operations efficiently. Examples include fast integer multiplication, fast Fourier transforms, fast exponentiation, Newton-type methods, sparse linear solvers, and adaptive integration. What matters here is runtime, memory, numerical stability, and error—not how quickly a person can do a problem in their head. [6][7][8]

These layers should be connected but not conflated. A fast mental shortcut may be useful for a two-digit number but irrelevant to a huge matrix computation; a numerically stable algorithm may be preferable to a theoretically faster method for a sensitive scientific problem.

#### 3. Catalog method record: recommended fields

Every method recorded in Project QAZ should have these fields:

- **Canonical name** and alternative names/translations.
- **Method class:** mental, written, instrument-assisted, symbolic, numerical, or computational.
- **Mathematics branches** and courses where it applies.
- **Prerequisites** and underlying principle.
- **Applicable input conditions:** number pattern, domain, assumptions, size, or data type.
- **Procedure** and a worked example.
- **Typical advantage:** fewer steps, lower memory load, better scaling, or improved stability.
- **Failure modes:** carrying errors, domain restrictions, round-off, ill-conditioning, bias, or assumptions.
- **Verification strategy** and precision requirement.
- **Evidence type:** formal curriculum, university syllabus, mathematical source, historical source, or practitioner method.
- **Comparative test:** time, correctness, error rate, transfer to new problems, and memory burden.

#### 4. Foundational and primary mathematics: fast, flexible calculation

This division covers counting, place value, arithmetic fluency, fractions, decimals, ratios, proportionality, early algebra, measurement, and estimation.

##### 4.1 Number sense and number facts

1. **Subitizing:** recognizing a small quantity without counting every object.
2. **Skip counting:** counting by a fixed step to use known multiples.
3. **Number bonds / complements:** recalling pairs that total 10, 20, 100, or another useful base.
4. **Doubles and near doubles:** use a known double, then adjust by one or a small amount.
5. **Known-fact derivation:** derive an unknown fact from a related known fact, such as 6×8 from 5×8 plus 8.
6. **Multiplication–division fact families:** use inverse relationships to retrieve a related result.
7. **Place-value partitioning:** separate hundreds, tens, and ones, or other place values.
8. **Regrouping across a base:** bridge through 10, 100, or 1,000 rather than adding or subtracting each digit independently.
9. **Commutativity:** reorder addends or factors to make a friendlier calculation.
10. **Associativity:** regroup additions or multiplications to create convenient partial results.
11. **Distributivity:** replace one difficult operation with easier operations, such as 7×48 = 7×(50−2).
12. **Inverse-operation checking:** check addition with subtraction, multiplication with division, and equations by substitution.
13. **Front-end calculation:** process leading place values first where this yields a manageable sequence.
14. **Compatible numbers:** adjust quantities to create an easier sum, product, or quotient.
15. **Benchmark numbers:** compare with familiar anchors such as 0, 1/2, 1, 10, 100, or powers of ten.
16. **Reasonableness estimation:** estimate the size and sign before calculating exactly.
17. **Rounding and compensation:** round one value, then correct the result by the amount changed.
18. **Order-of-magnitude estimation:** determine whether an answer should be tens, thousands, millionths, and so forth.

**Best use:** choose these approaches early, before committing to a long written algorithm. England's curriculum and Manitoba's education resources explicitly include mental calculation, place value, derived facts, compatible numbers, halving/doubling, estimation, and written methods as related skills. [1][2]

##### 4.2 Addition methods

- **Make-a-ten / make-a-hundred:** move part of one addend to complete a base.
- **Compensation:** 398 + 57 = 400 + 55 = 455.
- **Partitioning:** 468 + 257 = (400+200)+(60+50)+(8+7).
- **Left-to-right addition:** add hundreds, then tens, then ones, carrying or adjusting when needed.
- **Pairing to round totals:** reorder values such as 19+31+49+21 into 50+50+20.
- **Running total:** useful for lists of prices, scores, or measurements.
- **Column addition:** reliable for long or irregular sums, especially when recording and auditability matter.
- **Pairwise/tree summation:** for long lists, combine pairs and then combine partial sums; in computing, pairwise summation can also reduce some floating-point error relative to a naïve sequential sum.

##### 4.3 Subtraction methods

- **Count up / complementary difference:** turn 503−298 into the gap from 298 to 503: +2 to 300, then +203.
- **Compensation:** 712−398 = 712−400+2 = 314.
- **Constant difference:** add the same amount to both numbers to create a friendlier subtraction.
- **Partitioning:** subtract hundreds, tens, and ones in stages.
- **Bridge through a base:** subtract to 10, 100, or 1,000, then continue.
- **Inverse addition check:** add the difference back to the subtrahend.
- **Column subtraction with regrouping:** best when values are large or carrying the mental state becomes error-prone.

##### 4.4 Multiplication methods

**General-purpose mental methods**

1. **Distributive decomposition:** 23×14 = 23×(10+4).
2. **Factor-and-reorder:** transform a product into easier factor pairs, such as 16×25 = 4×(4×25) = 400.
3. **Doubling and halving:** if one factor is even, halve it and double the other: 16×35 = 8×70 = 560.
4. **Compensation around a base:** 49×32 = (50×32)−32.
5. **Near-100/base method:** for two numbers close to 100, use their deviations from 100; excellent when the deviations are small and manageable.
6. **Difference of squares:** (a−b)(a+b)=a²−b²; useful for nearby factors.
7. **Square-near-a-round-number:** 49² = (50−1)² = 2,401.
8. **Multiplication by 5:** halve the number and multiply by 10 when the number parity makes that convenient.
9. **Multiplication by 25:** multiply by 100 and divide by 4.
10. **Multiplication by 50:** multiply by 100 and halve.
11. **Multiplication by 125:** multiply by 1,000 and divide by 8.
12. **Multiplication by 9 or 99:** multiply by 10 or 100 and subtract the original number.
13. **Multiplication by 11:** for a two-digit number, add the digits into the middle and handle carrying correctly; this shortcut is not a substitute for understanding place value.
14. **Trailing-zero factorization:** handle powers of 10 separately and multiply the remaining significant parts.
15. **Known squares and products:** exploit memorized products only when the recall is reliable and useful.

**Written and historical methods**

16. **Standard long multiplication:** dependable general-purpose paper method.
17. **Partial products / area model:** split each factor by place value and add all component products.
18. **Lattice (gelosia) multiplication:** arrange digit products in a grid and sum along diagonals.
19. **Egyptian doubling-and-halving multiplication:** decompose one factor into sums of powers of two, double the other factor, and select the needed rows.
20. **Russian-peasant multiplication:** a closely related doubling/halving procedure; useful for understanding binary decomposition.
21. **Trachtenberg system:** a family of digit-by-digit arithmetic rules designed to turn selected operations into local procedures. Evaluate each rule separately; it is not always faster than ordinary multiplication.
22. **Vedic-mathematics-style shortcuts:** a modern collection of pattern-based arithmetic procedures, including complements-to-a-base and crosswise multiplication methods. Some are useful in particular cases; their claimed historical derivation from ancient Vedic texts is disputed in mathematical-history scholarship, and they should be tested against standard methods rather than accepted as universally faster. [9]
23. **Abacus calculation:** soroban (Japanese) and suanpan (Chinese) procedures can support rapid, practiced arithmetic. Their speed depends on training, task, and user; comparisons must use equivalent proficiency and must not be universalized. [4][5]

**Selection rule:** use a structural shortcut when the number pattern makes it simpler; use a standard algorithm when the shortcut adds too much bookkeeping. For arbitrary large products on a computer, use established big-integer libraries rather than manually selecting a mental trick.

##### 4.5 Division methods

- **Use multiplication facts in reverse:** retrieve a quotient from known products.
- **Factor cancellation:** simplify numerator and denominator before dividing.
- **Chunking / partial quotients:** subtract convenient multiples of the divisor, recording the total quotient.
- **Long division:** reliable paper algorithm for general division.
- **Doubling multiples:** generate 1×, 2×, 4×, 8× the divisor and combine useful chunks.
- **Divide by 5:** multiply by 2 and divide by 10 when it simplifies the arithmetic.
- **Divide by 25:** multiply by 4 and divide by 100.
- **Divide by 125:** multiply by 8 and divide by 1,000.
- **Scale numerator and denominator:** move decimal points together or rewrite a ratio so the divisor is easier to handle.
- **Recurring-decimal recognition:** use known forms such as 1/8=0.125 and 1/16=0.0625.
- **Remainder checks / divisibility tests:** use digit sums for divisibility by 3 or 9; last-digit and last-two-digit rules for select divisors; modular reasoning for more advanced cases.
- **Euclidean algorithm:** compute a greatest common divisor quickly and use it to simplify fractions.

##### 4.6 Fractions, decimals, ratios, and percentages

- **Reduce before operating:** find common factors before multiplying fractions to keep intermediate numbers small.
- **Benchmark fractions:** compare with 0, 1/2, 1, and other familiar fractions.
- **Common-denominator strategy:** use the least common denominator when helpful, but avoid unnecessary expansion.
- **Fraction of a quantity:** divide by the denominator, then multiply by the numerator when that order is easier.
- **Fraction–decimal anchors:** memorize high-value conversions such as 1/2, 1/4, 1/5, 1/8, 1/10, 1/16, and their useful multiples.
- **Percentage decomposition:** 18% of a quantity = 10% + 5% + 3% (or another convenient split).
- **1% / 10% anchor:** calculate 10% by dividing by 10 and 1% by dividing by 100, then scale.
- **Reverse percentages:** divide by the multiplier, rather than subtracting the same percentage from the new value. An increase of 20% and then a decrease of 20% do not cancel.
- **Percent change:** calculate change ÷ original × 100%; distinguish percent change from percentage-point difference.
- **Ratio scaling:** simplify the ratio, find one part, then scale parts.
- **Unit rate:** divide both quantities to express “per one” before comparing.
- **Direct proportion:** use a common multiplier or unit rate.
- **Inverse proportion:** verify the invariant product when that model applies.
- **Compound growth:** multiply by the growth factor repeatedly; use powers or logarithms for repeated periods.
- **Rule of 72:** estimate doubling time for a constant annual percentage rate; explicitly label it an approximation, not an exact formula.

##### 4.7 Powers, squares, roots, and scientific notation

- **Exponent laws:** combine powers with the same base and simplify before evaluating.
- **Powers of 2 and 10:** use binary/decimal place value where suitable.
- **Known squares:** learn squares in a practical range, then derive nearby squares with (n±1)²=n²±2n+1.
- **Square-root bracketing:** locate the root between known squares before estimating.
- **Prime factorization:** find exact roots of perfect powers and simplify radicals.
- **Newton iteration for roots:** a numerical method for square roots and more general root-finding; useful for iterative computation, not always the easiest mental method.
- **Scientific notation:** separate significant digits from powers of ten to avoid long strings of zeros.
- **Order-of-magnitude checks:** use powers of ten to detect impossible scales.

#### 5. Secondary mathematics: the fastest route is often structural recognition

This section covers pre-algebra, algebra, geometry, trigonometry, precalculus, calculus foundations, statistics, probability, and mathematical modeling. These techniques reduce symbolic work; they do not replace checking assumptions or showing a required proof.

##### 5.1 Algebra and equations

1. **Collect like terms before expanding.**
2. **Factor before solving** when a common factor, difference of squares, or recognizable polynomial pattern appears.
3. **Use identities:** (a+b)², (a−b)², a²−b², sum/difference of cubes, and selected binomial identities.
4. **Substitute a repeated expression:** set u to a recurring expression to reduce complexity; retain domain restrictions and check for lost solutions.
5. **Choose variables strategically:** define a sum, difference, ratio, or product if it reduces the number of distinct expressions.
6. **Use symmetry:** for symmetric equations or systems, consider sums and products of variables.
7. **Choose elimination vs. substitution** based on the coefficients and expression complexity.
8. **Use completing the square** when it provides clearer roots, extrema, or a geometric interpretation.
9. **Use the quadratic formula selectively:** factorization or a known root may be shorter, while the formula is general.
10. **Use Vieta's relations** when sums/products of roots matter more than individual roots.
11. **Use discriminants** to answer questions about the number or nature of real roots without calculating each root.
12. **Normalize equations** by dividing common factors or scaling variables where safe.
13. **Check extraneous roots** after squaring, rationalizing, or using substitutions.
14. **Use logarithm laws** before calculating large powers or products; check positivity and domain conditions.
15. **Rationalize or simplify radicals only when it helps** the intended comparison or exact form.

##### 5.2 Geometry and trigonometry

- **Choose coordinates strategically:** a coordinate or vector representation may simplify a geometric configuration.
- **Exploit symmetry and congruence:** prove equal lengths/angles rather than recomputing them.
- **Use similarity and scale factors:** map a complicated figure to a simpler one.
- **Recognize Pythagorean triples** such as 3–4–5 and their multiples.
- **Use special triangles:** 30°–60°–90° and 45°–45°–90° where applicable.
- **Use exact trig values** for standard angles before reaching for decimals.
- **Apply identities** such as sin²x+cos²x=1 and angle-sum identities before direct calculation.
- **Vector dot products** quickly establish perpendicularity or angle relationships.
- **Cross products / determinants** calculate area or test parallelism in appropriate dimensions.
- **Shoelace formula** computes the area of a polygon from ordered planar coordinates.
- **Decompose a shape** into standard components when that avoids a complicated formula.
- **Use dimensional analysis** to catch a formula that produces the wrong units.

##### 5.3 Sequences, series, and precalculus

- **First and second differences:** recognize linear or quadratic patterns in sequences or sampled functions.
- **Arithmetic/geometric series formulas:** use the closed form instead of adding terms one by one when assumptions hold.
- **Telescoping sums:** expand terms to reveal cancellation.
- **Index shifts:** align summation terms before combining them.
- **Symmetry:** paired terms may simplify sums or definite integrals.
- **Factorial cancellation:** simplify binomial coefficients before evaluating large factorials.
- **Use function transformations:** read shifts, scaling, and reflections from structure rather than calculating every point.

##### 5.4 Probability and statistics

- **Complement rule:** calculate 1−P(event) when the complement is simpler.
- **Linearity of expectation:** E[X+Y]=E[X]+E[Y] without requiring independence, provided expectations exist.
- **Symmetry and exchangeability:** reduce repeated cases when the assumptions are valid.
- **Count then divide:** for equally likely outcomes, use favorable outcomes ÷ total outcomes.
- **Organized cases / tree / table:** choose the representation that prevents duplicate counting.
- **Condition on useful information:** partition a complex probability problem into simpler cases.
- **Use combinations/permutations formulas** only after deciding whether order matters and whether repetition is allowed.
- **Standardization (z-scores):** transform a value to standard-deviation units when a suitable model applies.
- **Use distribution tables/software** for repeated probability calculations, but confirm the distribution assumptions.
- **Separate correlation from causation.** No shortcut calculation repairs a bad study design.
- **Use robust summaries** such as median and interquartile range when outliers make the mean/standard deviation misleading.
- **Prefer exact counts or algebraic expressions** where they are straightforward; approximate numerical results should carry appropriate uncertainty.

##### 5.5 Word problems and modeling

- **Estimate first:** narrow the expected scale and detect implausible outcomes.
- **Translate once:** define variables and units before manipulating the equations.
- **Use a diagram, table, or graph** if it reduces verbal complexity.
- **Work backward** when the final state is known and operations are reversible.
- **Use proportional reasoning** before building a larger algebraic system.
- **Separate knowns, unknowns, assumptions, and constraints.**
- **Check units at every major step.**
- **Substitute the result into the original situation**, not only into the transformed equation.

#### 6. Specialist mathematics: method families by branch

##### 6.1 Number theory

- **Euclidean algorithm:** efficient greatest-common-divisor computation.
- **Extended Euclidean algorithm:** finds integer coefficients for a linear combination equal to the GCD; useful for modular inverses.
- **Modular arithmetic:** work with remainders to rule out possibilities and simplify integer problems.
- **Parity checks:** use odd/even structure to eliminate cases.
- **Divisibility tests and congruences:** avoid full division when only divisibility is needed.
- **Prime-factor structure:** simplify powers, roots, divisibility, and common factors.
- **Sieve of Eratosthenes / segmented sieve:** generate primes efficiently over ranges.
- **Fast exponentiation by squaring:** compute powers in O(log n) multiplications rather than O(n) sequential multiplications.
- **Modular exponentiation:** reduce intermediate values modulo m to control number size.
- **Chinese remainder theorem:** combine compatible modular conditions rather than search all integers.
- **Use bounds and residues before brute force:** many integer problems can be ruled out with parity, size bounds, or modular arguments.

##### 6.2 Combinatorics and discrete mathematics

- **Complementary counting:** count everything then subtract the unwanted cases.
- **Symmetry reduction:** identify equivalent cases.
- **Pigeonhole principle:** prove that a repeated or shared value must exist without exhaustive enumeration.
- **Invariants and parity:** show that some states are impossible.
- **Recurrence relations:** summarize repeated structure instead of re-deriving each term.
- **Generating functions:** encode sequences or counts algebraically where their structure supports it.
- **Memoization / dynamic programming:** reuse solved subproblems rather than recompute them.
- **Branch-and-bound / pruning:** discard search branches that cannot lead to a valid or better solution.
- **Graph representations:** use paths, connectivity, or matching algorithms rather than trying to reason from a dense textual description.
- **Proof by extremal principle:** examine a maximum/minimum object when that forces a strong property.

##### 6.3 Linear algebra and matrix computation

- **Exploit triangular structure:** solve triangular systems by substitution rather than generic elimination.
- **LU factorization:** reuse a factorization when solving multiple systems with the same matrix.
- **Cholesky factorization:** efficient for suitable symmetric positive-definite matrices.
- **QR factorization:** useful in least-squares problems and often more stable than normal equations.
- **Sparse methods:** exploit zeros rather than storing or operating on every matrix entry.
- **Iterative methods:** Jacobi, Gauss–Seidel, conjugate-gradient and related methods can be effective for appropriate systems; convergence depends on matrix properties and preconditioning.
- **Preconditioning:** transform a difficult system to improve iterative convergence.
- **Eigenvalue methods:** use power iteration for a dominant eigenvalue when conditions fit, instead of always computing a full decomposition.
- **Block methods / reuse:** exploit repeated structure and cached decompositions.
- **Numerical stability:** prefer a stable method over a nominally shorter but error-sensitive procedure.

##### 6.4 Calculus and mathematical analysis

- **Simplify symbolically first** to reduce the amount of differentiation or integration.
- **Recognize chain/product/quotient rules** and simplify expressions before applying them.
- **Substitution / change of variables:** choose variables to expose a standard integral or differential equation.
- **Integration by parts:** select u and dv so repeated differentiation/integration simplifies the expression.
- **Symmetry of definite integrals:** use even/odd functions or symmetry around an interval's midpoint when valid.
- **Fundamental theorem of calculus:** use antiderivatives where available rather than numerical integration.
- **Taylor series / local approximation:** use near a suitable expansion point with an error estimate.
- **Asymptotic approximation:** retain the terms that dominate the requested scale and quantify what has been discarded.
- **Logarithmic differentiation:** useful for products, powers, and variable exponents after checking domains.
- **Inequalities and bounds:** bound a value when an exact value is unnecessary or difficult.
- **Dimensional and scaling arguments:** detect governing quantities and reduce the number of independent parameters.

##### 6.5 Optimization

- **Recognize convexity:** in a convex problem, local minima are global minima under the relevant assumptions.
- **Set derivatives to zero** only for differentiable interior candidates; also check endpoints and constraints.
- **Exploit symmetry** to reduce variables.
- **Use Lagrange multipliers** for suitable constrained smooth problems.
- **Gradient descent / stochastic gradient methods:** useful for large differentiable objectives, with convergence and learning-rate caveats.
- **Newton and quasi-Newton methods:** may converge rapidly near a solution but need appropriate initialization and safeguards.
- **Dynamic programming:** ideal when the problem has reusable overlapping subproblems and valid optimal substructure.
- **Linear/integer programming algorithms:** use established solvers when formal constraints and objective structure fit.
- **Sensitivity analysis:** identify which parameters materially affect the answer before computing excessive detail.

#### 7. University, postgraduate, and research-level computational methods

At this level, “speed math” primarily concerns **algorithmic complexity, numerical stability, memory use, parallelizability, and error bounds**.

##### 7.1 Fast arithmetic algorithms

1. **Schoolbook multiplication:** O(n²) digit operations in the usual model; often fastest for small inputs because it has low overhead.
2. **Karatsuba multiplication:** divide-and-conquer multiplication with asymptotic cost approximately O(n^1.585); helpful beyond implementation-dependent size thresholds. [6]
3. **Toom–Cook methods:** split operands into more pieces and interpolate; useful for large integers in selected size ranges.
4. **FFT/NTT-based multiplication:** transform-based methods accelerate large integer or polynomial multiplication; details and best algorithms depend on input size and number representation.
5. **Fast division:** algorithms may use reciprocal approximation and Newton iteration or rely on optimized integer-division routines; exact implementation depends on the arithmetic library.
6. **Fast polynomial multiplication:** schoolbook, Karatsuba, and transform-based algorithms selected by polynomial degree and coefficient type.
7. **Fast exponentiation:** repeated squaring reduces the number of multiplications to logarithmic growth in the exponent.
8. **Binary GCD:** a GCD algorithm using shifts and subtraction, advantageous on some machine representations.

A better asymptotic complexity does not automatically imply a faster result for small inputs; overhead, memory layout, coefficient growth, and hardware matter. Cambridge University Press's *Modern Computer Algebra* discusses Karatsuba, Fourier-transform approaches, and the connection between fast multiplication and fast division. [6]

##### 7.2 Fourier methods and signal processing

- **Discrete Fourier transform (DFT):** decomposes a finite sequence into frequency components.
- **Fast Fourier transform (FFT):** a family of algorithms that computes a DFT with substantially fewer operations than the naïve O(N²) approach for supported sizes, commonly O(N log N). [7]
- **Fast convolution:** use FFT-based convolution for sufficiently large sequences when overhead and boundary handling justify it.
- **Windowing:** reduce spectral leakage in selected frequency-analysis settings, with trade-offs in resolution and amplitude.
- **Filtering:** apply appropriate low-pass, high-pass, band-pass, or other filters; do not assume filtering removes every source of noise.
- **Sampling and aliasing checks:** confirm sampling frequency and resolution before interpreting frequency data.
- **Calibration:** map observed instrument outputs to reference values and track uncertainty.

##### 7.3 Numerical analysis and error control

- **Bisection:** robust root-finding for a continuous function with an established sign-changing bracket; convergence is slower but predictable.
- **Newton's method:** often fast near a suitable root, but can fail with a poor initial value, small derivative, or problematic function behavior.
- **Secant method:** estimates derivatives from successive points and can avoid symbolic differentiation.
- **Brent-type bracketed methods:** combine bracketing reliability with faster interpolation steps for many scalar root problems.
- **Fixed-point iteration:** transform the problem to x=g(x); convergence requires appropriate conditions.
- **Gaussian elimination with pivoting:** general linear-system method for dense matrices; pivoting helps control numerical instability.
- **Iterative linear solvers:** useful for large sparse systems when convergence conditions and preconditioning are suitable.
- **Interpolation:** Lagrange/Newton forms for polynomials; splines for piecewise smooth approximation.
- **Least squares:** fit model parameters to overdetermined data; use QR/SVD approaches where numerical stability is important.
- **Trapezoidal and Simpson rules:** basic numerical quadrature methods.
- **Gaussian quadrature:** highly efficient for suitable smooth integrands when nodes and weights are available.
- **Adaptive quadrature:** allocate more computation to regions needing it rather than use uniformly fine steps everywhere.
- **Monte Carlo integration:** can be useful in high dimensions; convergence is probabilistic and often scales with sample count rather than dimension in the same way grid rules do.
- **Richardson extrapolation / Romberg integration:** combine approximations at different resolutions to improve accuracy when error behavior supports it.
- **Floating-point analysis:** track round-off, cancellation, overflow, underflow, conditioning, and stability.
- **Error estimates and stopping criteria:** stop based on a stated tolerance, not merely because an iteration count feels sufficient.

University numerical-methods syllabi regularly include floating-point error, conditioning, interpolation, least squares, root-finding, numerical integration, and linear systems. [8][10]

##### 7.4 Symbolic computation and computer algebra

- **Canonical simplification:** normalize expressions to expose identical subexpressions.
- **Common-subexpression elimination:** compute repeated expressions once.
- **Expression trees / directed acyclic graphs:** share repeated subexpressions rather than expand them repeatedly.
- **Polynomial factorization and exact arithmetic:** avoid premature rounding when exact symbolic results are feasible.
- **Automatic differentiation:** compute derivatives of programs efficiently, distinct from finite-difference approximation.
- **Memoization / caching:** reuse expensive results when inputs repeat.
- **Vectorization and parallelism:** process independent operations together when the software and hardware support it.
- **Use optimized libraries:** select mature arbitrary-precision, linear-algebra, FFT, and statistical libraries rather than reimplementing complex algorithms without need.

#### 8. Applied mathematics: choose the shortcut for the domain

##### 8.1 Engineering and physics

- **Dimensional analysis:** reject equations or answers with inconsistent units.
- **Scaling and nondimensionalization:** reduce parameters and expose dominant regimes.
- **Conservation laws:** use conserved mass, energy, charge, or momentum to simplify calculations when the model supports them.
- **Order-of-magnitude estimates:** establish scale before detailed calculation.
- **Small-parameter approximations:** linearize or neglect higher-order terms only when the resulting error is acceptable.
- **Symmetry reductions:** reduce a spatial or dynamical model when geometry and boundary conditions allow it.
- **Lookup tables and validated property databases:** avoid recomputing established constants; check the source, units, and conditions.
- **Numerical simulation:** use a discretization and solver suitable for the governing equations and stability requirements.

##### 8.2 Finance, business, and actuarial mathematics

- **Unit-price and unit-rate comparison:** normalize quantities before comparing offers or rates.
- **Percentage anchors:** derive common percentage values from 10%, 5%, 1%, or other easy bases.
- **Multiplicative growth factors:** compound rates period by period with clear timing conventions.
- **Present-value/annuity formulas:** use closed forms when assumptions match the cash-flow pattern.
- **Amortization formulas or spreadsheets:** for repeated loan calculations, use validated formulas and verify rate-period conversions.
- **Rule of 72:** rough doubling-time estimate, not an actuarial guarantee.
- **Sensitivity and scenario analysis:** determine which assumptions control the result rather than over-refining insignificant digits.
- **Uncertainty and risk models:** use appropriate statistical methods; do not treat a quick average as a full risk assessment.

##### 8.3 Data science, statistics, and AI

- **Vectorized array operations:** avoid unnecessary interpreted-language loops where array operations are appropriate.
- **Stable online statistics:** update means and variance as new data arrive rather than retaining every observation when storage is constrained.
- **Streaming algorithms:** estimate quantiles, counts, or sketches for large data when approximate results are acceptable.
- **Sampling:** inspect a representative subset when exploratory analysis does not require all records.
- **Sparse representations:** exploit data with many zeros.
- **Matrix factorization and optimized linear algebra:** use tested libraries and hardware acceleration.
- **Gradient methods:** scale to large parameter sets but monitor convergence and validation performance.
- **Numerical precision choice:** use float precision when error tolerances allow; use higher precision for sensitive calculations or verification.
- **Independent validation:** check code against known values, invariants, residuals, or a second implementation.

##### 8.4 Measurement science, spectroscopy, and spectrometry

This is an interdisciplinary branch. The goal is to turn measurements into valid scientific information; it is not a stand-alone “speed arithmetic” method.

###### Terminology

- **Spectroscopy:** IUPAC defines it as the study of physical systems through the electromagnetic radiation with which they interact or that they produce.
- **Spectrometry:** measurement of radiation as a way to obtain information about a system; IUPAC's spectroscopy entry also notes the term spectrometry. Terms overlap in usage, so the specific instrument and measurement should be named. [11]
- **Mass spectrometry (MS):** a distinct analytical method in which ions are measured by their mass/charge-related properties; it is not simply optical spectroscopy. NIST describes MS as using differences in ions' mass-to-charge ratios. [12][13]

###### Mathematical and computational methods commonly connected to spectral data

1. **Calibration curves:** relate instrument response to reference standards; assess fit and uncertainty.
2. **Baseline correction:** estimate and remove background signal while checking that meaningful signal is not removed.
3. **Noise characterization and filtering:** quantify noise and apply a justified filter; record filter effects on peaks and resolution.
4. **Peak detection:** locate candidate signal peaks according to an appropriate signal model and thresholds.
5. **Peak integration / area under peaks:** estimate signal area; compare integration rules and define integration boundaries consistently.
6. **Peak fitting:** fit Gaussian, Lorentzian, Voigt, or instrument-appropriate profiles when physical assumptions support them.
7. **Deconvolution:** separate overlapping contributions when the data and measurement process permit it; uncertainty may be substantial.
8. **Fourier analysis:** used in suitable signal acquisition or processing techniques; FFT is a computational tool, not a universal requirement for every spectrum.
9. **Least-squares regression:** estimate calibration or model parameters; consider weighted least squares when measurement uncertainty varies.
10. **Uncertainty propagation:** carry measurement and calibration uncertainty into the reported result.
11. **Model selection and residual analysis:** test fit quality, not just a high goodness-of-fit number.
12. **Reference-library matching / classification:** compare spectra with reference patterns; report thresholds, false positives, and domain limitations.
13. **Isotope-pattern and mass-accuracy calculations:** support identification in mass spectrometry under the relevant chemistry and instrument constraints.
14. **Multivariate analysis:** principal component analysis (PCA), partial least squares (PLS), and related methods may support classification or calibration when data structure and validation justify them.
15. **Automated batch processing:** enables fast, repeatable handling of many spectra, but must be validated against reference samples and reviewed for systematic errors.

NIST has published work on numerical algorithms that automatically locate and integrate peaks in mass-spectral data, demonstrating a direct link between measurement science, applied mathematics, and computational processing. [14] NIST's guidance on molecular-mass-distribution measurement also describes computational steps such as baseline subtraction and peak integration. [15]

**Project QAZ placement:** cross-link this material to Applied Mathematics, Statistics, Numerical Analysis, Signal Processing, Scientific Computing, Analytical Chemistry, Instrumentation, and Measurement Science. Do not file “spectrometry” under mental arithmetic or treat every spectrometric method as an FFT problem.

#### 9. International and historical calculation traditions

Methods should be recorded with historical context and tested for present-day utility without assuming one culture used only one method or that a traditional method is automatically faster.

##### 9.1 Abacus traditions

- **Chinese suanpan:** bead-based place-value calculator; historical and modern methods for addition, subtraction, multiplication, division, and related procedures.
- **Japanese soroban:** streamlined bead abacus with a distinct bead arrangement and formal calculation techniques.
- **Other regional abaci:** include Russian and other bead-counting systems where sources document their use. Record the actual device and algorithm rather than collapsing all forms into one.
- **Mental-abacus practice:** a learned visuospatial representation of bead operations; assess separately from direct device use and avoid claims of universal superiority.

The Mathematical Association of America has educational-history resources on suanpan and soroban arithmetic, and the Science Museum Group documents a Chinese suanpan in its collection. [4][5]

##### 9.2 Pattern-based modern speed-math systems

- **Trachtenberg system:** digit-based rules for selected arithmetic operations.
- **Vedic mathematics:** modern mental arithmetic techniques often organized around sutras; useful individual procedures should be taught and verified on their mathematical merits. The historical claim that the system derives from a lost Vedic mathematical appendix is disputed in scholarship, so Project QAZ must keep **method validity** separate from **historical-origin claims**. [9]
- **Mental arithmetic competitions:** often combine memorized facts, decomposition, practiced algorithms, and focus. Performance results depend on trained task, not general mathematical ability.

##### 9.3 Historical tools and written algorithms

- Counting boards and counting rods.
- Abacus and positional notation systems.
- Multiplication tables and reciprocal tables.
- Napier's bones / rods.
- Logarithm tables.
- Slide rule (approximate logarithmic computation).
- Lattice multiplication.
- Egyptian doubling and halving.
- Standard positional long arithmetic.
- Mechanical and electronic calculators.

Historical tools are useful for understanding how representation changes computational effort. Their inclusion does not imply they are the fastest option with modern technology.

#### 10. Method-selection matrix

| Task | First methods to test | When to use a different method | Key verification |
|---|---|---|---|
| Simple addition | Reorder, make a base, compensation | Use columns for long irregular sums | Estimate and inverse subtraction |
| Subtraction near a round number | Compensation or counting up | Use columns when carrying is complex | Add the difference back |
| Mental multiplication | Decompose, factor/reorder, double/halve | Use a standard method for irregular factors | Approximate magnitude and divide-check |
| Division | Simplify factors, chunking, known multiples | Use long division for general exact quotients | Multiply quotient by divisor and account for remainder |
| Fraction products | Cancel factors before multiplying | Use exact rational arithmetic for large expressions | Compare signs and approximate size |
| Percentage | Use 10%, 5%, 1% anchors or direct multiplier | Use formulas/software for repeated compound schedules | Check original base and change direction |
| Square/root estimate | Known square anchors and bounds | Use a numerical method for high precision | Square the estimate / residual |
| Algebra equation | Factor, substitute, exploit structure | Use general formula or a solver if needed | Substitute into the original equation |
| Geometry | Symmetry, similarity, exact values, coordinates | Use analytic/vector methods for complex figures | Units, diagram assumptions, independent relation |
| Counting/probability | Complement, symmetry, organized cases | Use dynamic programming or code for large state spaces | Ensure cases are exhaustive and non-overlapping |
| GCD / integer congruence | Euclidean algorithm, parity, modular arithmetic | Use advanced algorithms for huge inputs | Verify divisibility and residues |
| Huge integer multiplication | Optimized arbitrary-precision library; size-aware algorithm | Small inputs may favor schoolbook methods | Compare exact results on tests |
| Root of a numeric function | Bisection/Brent for robustness; Newton when suitable | Use a different solver if derivatives/brackets are unavailable | Residual, interval, convergence status |
| Large linear system | Exploit sparse/structured form; stable factorization or suitable iteration | Choose based on matrix properties and size | Residual norm and conditioning |
| Spectrum/measurement data | Calibrate, inspect signal, choose justified preprocessing, detect/fit peaks | Use FFT or multivariate methods only if suitable to the data | Reference standards, residuals, uncertainty, reproducibility |

#### 11. How Project QAZ should test which method is fastest

Do not rank methods from anecdotes or one carefully selected example. Use an explicit testing protocol.

1. **Define the target:** exact-answer time, approximate-answer time, machine runtime, memory use, or learning performance.
2. **Create representative input classes:** round numbers, near-base numbers, random values, negative numbers, decimals, fractions, very large values, badly conditioned numerical problems, and realistic domain data.
3. **Compare at least three baselines when applicable:** standard algorithm, structure-specific shortcut, and tool-assisted method.
4. **Measure correctness separately from time:** report accuracy rate and error type, not speed alone.
5. **Use repeated trials:** control device, software, practice, fatigue, and input order when measuring human performance.
6. **Record the learning curve:** a method requiring substantial practice may be slow at first but effective after mastery; that must be reported rather than hidden.
7. **Report median and spread:** individual fastest attempts are not representative. For computing, include hardware/software versions and input sizes.
8. **Test transfer:** check unseen problems, not only examples used during instruction.
9. **Run edge cases:** zero, negative numbers, boundaries, division by zero, near-equal numbers, overflow/underflow, and domain restrictions where relevant.
10. **Require independent validation:** inverse operations, residuals, benchmark values, unit checks, exact arithmetic, or a second implementation.
11. **Record precision:** exact vs. approximate and the tolerances accepted.
12. **Avoid overclaiming:** an algorithm that is fastest on one size range or type of spectrum should not be labeled universally fastest.

##### Suggested rating dimensions

- **S — Speed:** time/operations in a defined task class.
- **A — Accuracy:** error rate or numerical error.
- **R — Reliability:** behavior on edge cases and unusual inputs.
- **T — Transfer:** usefulness beyond memorized examples.
- **L — Learnability:** time needed to learn and maintain competence.
- **M — Memory/resource cost:** mental working memory, written space, processor time, or RAM.
- **E — Explainability:** whether the method's reasoning is transparent enough for the course's learning objective.

A method should not earn a high overall score solely because it reduces keystrokes or arithmetic operations.

#### 12. Proposed learning sequence for a QAZ Speed Mathematics pathway

##### Stage 1 — Fluent foundations

Number bonds, place value, known facts, compensation, decomposition, rounding, mental estimation, and inverse checking.

##### Stage 2 — Efficient arithmetic

Addition/subtraction strategies, distributive multiplication, factorization, doubling/halving, near-base methods, fraction reduction, percentage anchors, ratios, powers, and roots.

##### Stage 3 — Selection and explanation

Compare two or more strategies for the same question; choose one and explain why; identify the cases where another method wins.

##### Stage 4 — Secondary algebra and geometry

Identities, factorization, substitution, symmetry, equation choice, exact trigonometry, coordinate/vector strategies, counting methods, probability complements, and estimation in word problems.

##### Stage 5 — Contest and specialist problem solving

Modular arithmetic, invariants, bounding, complementary counting, recurrences, generating functions, inequalities, clever substitutions, and proof-based verification.

##### Stage 6 — Numerical and scientific computation

Floating-point arithmetic, error, conditioning, root-finding, linear systems, least squares, interpolation, integration, FFT, optimization, and complexity.

##### Stage 7 — Applied methods and measurement science

Engineering approximation, finance and compound rates, data analysis, signal processing, spectral analysis, calibration, peak detection, uncertainty, and scientific reproducibility.

##### Stage 8 — Algorithm selection and implementation

Analyze method assumptions and complexity; compare implementations; use trusted numerical libraries; test edge cases; measure runtime and error; document the result.

#### 13. Research and reference register

The catalog distinguishes curriculum guidance, formal mathematics/computation references, historical documentation, and scientific-instrument references. Links are included so that future QAZ work can expand and verify individual entries.

1. **UK Department for Education — National curriculum in England: mathematics programmes of study.** Mental and written strategies, place value, inverse operations, estimation, and arithmetic progression. https://www.gov.uk/government/publications/national-curriculum-in-england-mathematics-programmes-of-study/national-curriculum-in-england-mathematics-programmes-of-study
2. **Manitoba Education and Early Childhood Learning — Grade 5 mathematics, mental math and estimation.** https://www.edu.gov.mb.ca/k12/mychild/grade5_math.html
3. **Alloprof — Mental Math.** Flexible secondary-level methods for addition, subtraction, multiplication, division, and percentages. https://www.alloprof.qc.ca/en/students/vl/mathematics/mental-math-m1380
4. **Mathematical Association of America — Elementary Soroban Arithmetic Techniques in Edo Period Japan.** Historical description of Japanese abacus arithmetic. https://old.maa.org/press/periodicals/convergence/elementary-soroban-arithmetic-techniques-in-edo-period-japan
5. **Science Museum Group — Chinese abacus (suanpan).** Historical instrument record and place-value construction. https://collection.sciencemuseumgroup.org.uk/objects/co59717/chinese-abacus
6. **Cambridge University Press — Modern Computer Algebra, “Fast multiplication.”** Karatsuba, Fourier-transform approaches, and fast division. https://www.cambridge.org/core/books/abs/modern-computer-algebra/fast-multiplication/D3F25E526A75187A1917F91A992DB4C6
7. **IEEE Technology Navigator — Fast Fourier Transform.** DFT and FFT computational complexity overview. https://technav.ieee.org/topic/fft/
8. **Purdue University — CS 314 Numerical Methods.** Floating-point computation, error, linear systems, least squares, interpolation, root finding, and numerical ODE methods. https://www.cs.purdue.edu/academic-programs/courses/canonical/cs314.html
9. **Dattoli et al. — “Vedic Mathematics: A Mathematical Tale from the Ancient Veda to Modern Times.”** Historical-origin questions and modern use of Vedic mathematics methods. https://doi.org/10.1080/00401706.2022.2163833
10. **National Institute of Technology Karnataka — Numerical Methods (MA207).** Root finding, interpolation, numerical integration/differentiation, linear systems, and iterative methods. https://civil.nitk.ac.in/course/numerical-methods-ma207
11. **IUPAC Gold Book — Spectroscopy.** Defines spectroscopy and notes the usage of spectrometry. https://goldbook.iupac.org/terms/view/S05848
12. **National Institute of Standards and Technology — Mass spectrometry (MS).** https://www.nist.gov/glossary-term/45226
13. **American Society for Mass Spectrometry — About Mass Spectrometry.** https://www.asms.org/about-mass-spec/about-mass-spectrometry
14. **NIST — A Numerical Method for Mass Spectral Data Analysis.** Automated location and integration of mass-spectral peaks. https://www.nist.gov/publications/numerical-method-mass-spectral-data-analysis
15. **NIST Special Publication 960-21 — Molecular Mass Distribution Measurement by Mass Spectrometry.** Describes mass-spectral data processing including baseline subtraction and peak integration. https://nvlpubs.nist.gov/nistpubs/Legacy/SP/nistspecialpublication960-21.pdf

#### 14. Quality-control rules for future updates

- Preserve the difference between a course, a topic, an algorithm, a calculation trick, an instrument, and an application domain.
- Keep alternative names, translations, and cultural/historical variants rather than silently replacing them with one label.
- Treat claims about the “fastest” method as hypotheses that require defined inputs and measurements.
- Distinguish exact arithmetic from approximate mental methods and numerical approximation.
- Never imply that a scientific measurement technique is itself a calculation shortcut merely because it uses numerical algorithms.
- For scientific data, document preprocessing, calibration, model assumptions, uncertainty, and validation.
- Treat cultural-history claims separately from mathematical correctness and present-day performance.
- Update sources when curricula, software implementations, terminology, or scientific standards change.

#### 15. Final placement decision on spectrometry

**Spectrometry is a separate scientific measurement family that depends on mathematics; it is not a type of speed mathematics.** Spectroscopy/spectrometry belongs in the global subject graph as a cross-disciplinary application connected to physics, chemistry, measurement science, statistics, numerical analysis, signal processing, and scientific computing. Mass spectrometry should have its own sub-branch because it analyzes ions by mass/charge-related properties, unlike optical methods that study interactions with electromagnetic radiation.

The speed-mathematics catalog should link to spectral analysis only for the computational methods it actually uses—such as calibration, baseline correction, peak finding and integration, curve fitting, FFT where appropriate, uncertainty propagation, and batch processing—while keeping the scientific measurement method itself in the appropriate applied-science catalog.

---

## Part 3 — Mathematics Beyond the Curriculum Expansion Plan

**Consolidated from:** `Project_QAZ_Mathematics_Beyond_Curriculum_Expansion_Plan.md`

### Bishop: Project QAZ — Mathematics Beyond the Curriculum

**Document type:** Architecture and expansion plan  
**Status:** Proposed design baseline  
**Version:** 1.0  
**Date:** 2026-10-27

#### 1. Purpose

The global mathematics master list should not remain only a list of course titles. Project QAZ should become a structured, evidence-aware system for cataloging mathematical knowledge, comparing curricula, designing learning pathways, evaluating calculation methods, connecting mathematics to science and technology, and tracking what is established versus what remains an active research question.

This is an architecture proposal, not a claim that any single curriculum or organization has already adopted the whole design.

#### 2. Core design principles

1. **Preserve provenance.** Retain the original country, language, curriculum authority, course title, course code, version, age/grade or qualification level, publication date, and source URL. A normalized English label must not erase the original title.
2. **Separate levels of description.** Distinguish a domain, subdomain, concept, skill, technique, course, qualification, learning outcome, assessment, application, and research problem.
3. **Model relationships, not just lists.** Represent prerequisites, co-requisites, conceptual links, alternative routes, applications, and equivalences as different relationship types.
4. **Label confidence.** Mark each record as source-verified, cross-source corroborated, inferred equivalence, proposed taxonomy, or awaiting verification.
5. **Measure more than speed or scores.** Evaluate correctness, explanation, transfer, time, retention, strategic flexibility, accessibility, and resource requirements.
6. **Separate established knowledge from exploration.** A numerical experiment, conjecture, plausible argument, theorem, computer-assisted proof, and independently verified formal proof are not interchangeable statuses.
7. **Build in accessibility and multiple representations.** A concept may be taught with spoken explanation, writing, symbols, number lines, diagrams, manipulatives, graphs, code, or interactive simulations. Record these as learning representations, not as separate mathematical truths.
8. **Version the catalog.** Curricula and research fields change. Every important record needs a version/date and change history.

#### 3. Proposed master hierarchy

##### Layer A — Mathematical knowledge ontology

- Foundations and mathematical language
- Number systems and arithmetic
- Algebra and structures
- Geometry and spatial reasoning
- Functions and change
- Discrete mathematics and computation
- Probability, statistics, and data
- Logic, proof, and foundations
- Analysis and advanced calculus
- Differential equations and dynamical systems
- Optimization and operations research
- Topology, geometry, and modern structures
- Numerical and computational mathematics
- Applied and interdisciplinary mathematics
- Mathematical history, notation, and cultural traditions
- Emerging research directions and open problems

This is a navigational hierarchy, not an assertion that all branches are disjoint. Many concepts belong to several branches, and the database should allow multiple relationships.

##### Layer B — Concept and skill graph

For every concept, record:

- Unique ID and preferred name
- Synonyms and translated names
- Plain-language explanation and formal definition
- Symbol/notation variants and domain restrictions
- Prerequisite concepts
- Common misconceptions and error patterns
- Related concepts and generalizations
- Example problems, counterexamples, and non-examples
- Representations and explanation formats
- Expected proficiency level and evidence needed for mastery
- Source(s), review status, and version

##### Layer C — Course and curriculum registry

For every course or official curriculum unit, record:

- Country/region, authority, qualification, institution (if relevant)
- Original title, translated title, code, and curriculum version
- Grade/year/age band and pathway
- Required and optional prerequisites
- Learning outcomes and assessed content
- Contact hours or credit value where officially supplied
- Assessment types and grading conventions where available
- Equivalence links, with rationale and confidence
- Primary official source and last-checked date

Do not equate courses merely because their titles match. Compare learning outcomes, depth, prerequisites, expected independence, and assessment.

##### Layer D — Methods and strategy library

Catalog methods as reusable records separate from courses. Suggested fields:

- Method name and alternative names
- Problem families where it applies
- Preconditions and assumptions
- Step-by-step description and worked examples
- Why it works, including a proof or derivation where feasible
- Correctness guarantees and known failure modes
- Complexity/time-cost estimates where meaningful
- Mental load, writing/tool needs, and accessibility considerations
- Comparison against baseline methods
- Source and evidence classification

Include mental arithmetic, written algorithms, estimation, algebraic transformations, geometric constructions, proof strategies, numerical solvers, symbolic computation, simulation, and formal verification.

##### Layer E — Calculation and computational laboratory

For speed and efficiency comparisons, test equivalent problem sets across appropriate methods. Record:

- Problem class and difficulty
- Correct answer and independently checked solution
- Time to first answer and total completion time
- Error rate, error type, and self-correction
- Explanation quality
- Retention after delay
- Transfer to unfamiliar examples
- Tool/hardware/accessibility conditions
- Number of practice trials and participant experience

Avoid making one universal “fastest method” ranking. A strategy may be excellent for a specific number pattern and inefficient elsewhere. Report distributions and conditions rather than only averages.

##### Layer F — Reasoning, proof, and discovery

Teach a cycle such as:

1. Observe examples and patterns.
2. Form a conjecture.
3. Test cases and search for counterexamples.
4. Identify assumptions and definitions.
5. Develop a proof or valid derivation.
6. Check edge cases and independent explanations.
7. Generalize, find limitations, or formulate a stronger question.
8. Record what is proved, empirically supported, refuted, or unresolved.

A large test set or computer simulation can provide evidence but does not, by itself, prove a universal mathematical statement.

##### Layer G — Mathematical modeling and scientific measurement

Create two-way links between mathematical concepts and domains such as physics, chemistry, biology, earth science, astronomy, engineering, economics, medicine, computing, and environmental science.

Cross-cutting course families should include:

- Units, dimensions, scale, and dimensional analysis
- Measurement error, uncertainty, and significant figures
- Data quality, sampling, bias, and experimental design
- Regression, curve fitting, residual analysis, and model diagnostics
- Sensitivity analysis and uncertainty propagation
- Optimization and constrained decision-making
- Differential-equation models and simulation
- Signal processing and inverse problems
- Calibration, validation, and reproducibility

**Spectrometry relationship:** spectroscopy/spectrometry are measurement and analysis fields, not speed-calculation techniques. Their mathematical connections can include calibration curves, peak detection, regression, uncertainty analysis, numerical optimization, signal processing, and inverse problems. Preserve the relevant distinction between optical spectroscopy and mass spectrometry rather than treating every instrument as the same technique.

##### Layer H — Computation, AI, and formal mathematics

Include:

- Programming for mathematics
- Symbolic algebra and computer algebra systems
- Numerical analysis, stability, rounding, and error bounds
- Algorithm design and computational complexity
- Simulation, Monte Carlo methods, and visualization
- Data science and machine-learning mathematics
- Mathematical optimization for machine learning
- Formal logic and proof assistants
- Automated theorem proving and proof checking
- Reproducible computational notebooks
- Verification, validation, and model criticism

AI-generated results must be labeled as suggestions until independently checked. Distinguish informal explanations, numerical evidence, symbolic calculation, and machine-checked proof. Record the software/tool version and reproducibility conditions for computational claims.

##### Layer I — Mastery and learning science

Assess multiple dimensions independently:

- Conceptual understanding
- Procedural accuracy and fluency
- Strategic flexibility
- Estimation and reasonableness checks
- Mathematical communication
- Proof and justification
- Modeling and interpretation
- Transfer to unfamiliar problems
- Delayed retention
- Error diagnosis and correction

Use diagnostic assessment to locate missing prerequisites; low-stakes retrieval practice and spaced review to revisit knowledge; varied examples to test generalization; and alternate explanations when a learner is stuck. Treat these as strategies to evaluate, not guarantees that work identically for every learner.

Learning records should support different paces and accessible formats without labeling a learner's ability from a single result.

##### Layer J — History, languages, and representation

Record mathematical ideas in their historical and cultural contexts. Include:

- Historical algorithms and numeral systems
- Original names, scripts, and transliterations
- Changes in notation and definitions over time
- Contributions and transmission among mathematical cultures
- Geometry, measurement, astronomy, commerce, navigation, and engineering traditions
- What was known at a given historical point versus added later

Do not attribute a method to a culture without a reliable source. Distinguish independent development, documented transmission, and uncertain historical attribution.

##### Layer K — Research frontier and open-problem registry

Track advanced areas without presenting them as ordinary school courses. Candidate areas include:

- Mathematical foundations of AI and machine learning
- Formalized mathematics and verified proof search
- Quantum information and quantum computing mathematics
- Modern cryptography and post-quantum cryptography
- Uncertainty quantification and stochastic modeling
- Topological data analysis
- Mathematical biology and network science
- Optimization, control, and operations research
- New computational and numerical methods
- Foundations of mathematics and logic

For every open problem, record the exact statement, prerequisites, known results, current status, verified references, and date checked. “Open” must be re-verified before publication because the status may change.

#### 4. Recommended cross-cutting competences

Every appropriate course family should develop some combination of:

- Problem posing and problem solving
- Mathematical reasoning, proof, and counterexample
- Communication and critique of reasoning
- Representation: verbal, symbolic, tabular, graphical, geometric, and computational
- Connections across concepts and disciplines
- Estimation and quantitative judgment
- Modeling, interpretation, and evaluation of limitations
- Tool selection and responsible computation
- Data literacy and uncertainty
- Historical/contextual understanding where relevant

These are not replacement courses. They are competencies mapped across courses and assessments.

#### 5. Suggested record types

Use stable identifiers and separate data types rather than one giant flat table:

- `DOMAIN`
- `CONCEPT`
- `SKILL`
- `METHOD`
- `COURSE`
- `CURRICULUM_SOURCE`
- `LEARNING_OUTCOME`
- `ASSESSMENT`
- `MISCONCEPTION`
- `APPLICATION`
- `TOOL`
- `RESEARCH_AREA`
- `OPEN_PROBLEM`
- `EVIDENCE_RECORD`

Relationships should be typed, for example:

- `prerequisite_of`
- `co_requisite_with`
- `alternative_method_for`
- `generalizes`
- `special_case_of`
- `applies_to`
- `assessed_by`
- `equivalent_to` (with evidence and confidence)
- `derived_from`
- `contrasts_with`
- `verified_by`

#### 6. Quality-control protocol

Before accepting a record:

1. Verify the source is authoritative for the claim being made.
2. Check publication date and applicable curriculum/version.
3. Preserve exact quoted titles and distinguish them from translated labels.
4. Verify terminology, prerequisite claims, definitions, and mathematical examples.
5. Test examples independently, including boundary cases.
6. Check whether an apparent equivalence hides different depth or assumptions.
7. Add a reviewer note and an unresolved-questions field.
8. Log changes rather than silently overwriting prior versions.

Use a compact status vocabulary: `verified`, `corroborated`, `provisional`, `inferred`, `disputed`, `outdated`, and `needs_review`.

#### 7. Implementation sequence

##### Phase 1 — Architecture first

Approve the hierarchy, record types, identifiers, evidence labels, source policy, and relationship vocabulary before adding many more entries.

##### Phase 2 — Normalize the existing master list

Tag existing entries as course, concept, technique, application, or research topic. Remove or merge duplicates only after preserving alternate titles and provenance. Flag items that are merely topic names rather than documented official courses.

##### Phase 3 — Build the dependency graph

Start with arithmetic → fractions/ratios → proportional reasoning → algebra → functions → geometry/trigonometry → precalculus/calculus, while adding alternate routes and cross-links. Extend only where prerequisites are supported by curricula or clearly labeled pedagogical design.

##### Phase 4 — Build the methods laboratory

Begin with a controlled set of calculation families: estimation, mental arithmetic, written algorithms, algebraic shortcuts, and calculator/computer methods. Record correctness and boundary conditions before making speed claims.

##### Phase 5 — Add reasoning and modeling projects

Create project tasks where students formulate questions, select mathematics, build a model, test it against data, evaluate uncertainty, explain limitations, and revise the model.

##### Phase 6 — Add computational and proof tooling

Use code and symbolic computation to explore examples, then teach independent checking and formal verification where appropriate. Keep reproducible artifacts with the records.

##### Phase 7 — Add global coverage and frontier updates

Expand country-by-country from official source registers. Review frontier records on a scheduled basis and update open-problem status whenever strong new evidence appears.

#### 8. Proposed success measures

Project QAZ should be judged by measurable quality, not by catalog size alone:

- Percentage of curriculum records linked to valid official sources
- Percentage of concepts with defined prerequisites and outcomes
- Rate of duplicate, stale, or unverified records
- Accuracy of course-equivalence claims after expert review
- Student performance on unfamiliar transfer problems
- Delayed-retention results, not only immediate scores
- Error reduction and explanation quality for calculation methods
- Reproducibility of computational examples
- Accessibility and availability of alternative representations
- Time required to update a curriculum after an official revision

#### 9. Initial decision

**Recommendation:** Adopt the layered architecture and evidence labels before expanding the course catalog further. Keep the global course inventory, speed-mathematics library, scientific measurement connections, and research-frontier register as linked but distinct components. This prevents category confusion while allowing the whole mathematics system to be navigated as one connected knowledge graph.

#### 10. Starter references

1. OECD, *PISA 2022 Assessment and Analytical Framework — Mathematics*. Covers mathematical reasoning, modeling, content domains, interpretation, and uncertainty. https://www.oecd.org/en/publications/pisa-2022-assessment-and-analytical-framework_dfe0bf9c-en/full-report/component-3.html
2. Mathematical Association of America, *CUPM Guide*. Guidance for undergraduate mathematics curriculum planning, course reports, and program reports. https://maa.org/resource/cupm-guide/
3. Society for Industrial and Applied Mathematics (SIAM), *Guidelines for Assessment and Instruction in Mathematical Modeling Education (GAIMME), Second Edition*. https://www.siam.org/publications/reports/guidelines-for-assessment-and-instruction-in-mathematical-modeling-education/
4. National Council of Teachers of Mathematics / Common Core, *Standards for Mathematical Practice*. Includes problem solving, quantitative reasoning, argumentation, modeling, tool use, precision, structure, and repeated reasoning. https://www.nctm.org/uploadedFiles/Standards_and_Positions/Common_Core_State_Standards/Math_Standards.pdf
5. U.S. National Science Foundation, *Mathematical Sciences Research Programs*. Research categories include algebra and number theory, analysis, applied and computational mathematics, combinatorics, foundations, probability, statistics, geometry, and topology; also notes links to AI, formal verification, quantum information, and future computing. https://www.nsf.gov/funding/opportunities/mps-mathsci-mps-mathematical-sciences-research-programs/nsf26-520/
6. UNESCO, *AI Competency Framework for Students*. Relevant for responsible AI, judgment of AI solutions, and AI systems literacy that may connect to mathematics and computing education. https://www.unesco.org/en/articles/ai-competency-framework-students
7. Clay Mathematics Institute, *The Millennium Prize Problems*. A curated example of how significant open problems can be recorded and tracked. Always check current status before describing a problem as unsolved. https://www.claymath.org/millennium-problems/
8. Tsoukalas et al. (2026), *Advancing Mathematics Research with AI-Driven Formal Proof Search* (preprint). A current research example on AI-assisted formal proof search; treat preprints as research evidence, not as settled consensus. https://arxiv.org/abs/2605.22763

---

**Scope note:** This plan is intended to expand the Project QAZ mathematics architecture. It is not itself a verified country-by-country list of every mathematics course, and it does not claim that the proposed taxonomy is the only valid way to organize mathematics.

#### 11. Implementation log — Phase 1 prototype (2026-10-27)

**Status: Architecture prototype created; expert/curriculum review still required.**

The first working architecture package now includes:

- `Project_QAZ_Mathematical_Knowledge_Architecture_v1.md` — overall architecture, worked pathway, typed relationship rules, mastery framework, method-testing protocol, scientific measurement placement, and implementation sequence.
- `Project_QAZ_Math_Concept_Node_Registry_v1.csv` — 63 concept nodes with stable IDs and prerequisite lists derived from the typed graph.
- `Project_QAZ_Math_Prerequisite_and_Relationship_Edges_v1.csv` — 169 directed prerequisite/support/method relationships with rationales and validation labels.
- `Project_QAZ_Math_Calculation_Method_Registry_v1.csv` — 28 methods with preconditions, advantages, limitations, and verification strategies.
- `Project_QAZ_Math_Research_Frontier_Registry_v1.csv` — 20 topic seeds with maturity labels and starting references.
- `Project_QAZ_Math_Architecture_Manifest_v1.json` — record counts and validation summary.

**Prototype checks completed:** concept and edge IDs are unique; edge source/target IDs exist; no self-edges were found; the core/recommended prerequisite subgraph is acyclic; and concept-node prerequisite lists match the typed edge registry. These are structural checks only. They do not establish that every proposed educational dependency is universally necessary or that all listed research references fully verify every future claim.

**Next decision:** proceed to Phase 2 by mapping a limited sample of official course specifications onto these concept IDs, beginning with primary arithmetic, fractions/ratios, algebra/functions, and statistics. Preserve official titles, jurisdictions, versions, learning outcomes, and source URLs. Mark mappings as confirmed, partial, candidate, or unresolved; do not force equivalence when evidence is insufficient.

---

## Part 4 — Mathematical Knowledge Architecture and Prototype Graph

**Consolidated from:** `Project_QAZ_Mathematical_Knowledge_Architecture_v1.md`

### Bishop: Project QAZ — Mathematical Knowledge Architecture and Prototype Graph

**Document type:** Architecture implementation baseline  
**Version:** 1.0  
**Status:** Prototype ready for review; not yet a globally validated prerequisite standard  
**Date:** 2026-10-27  
**Companion source files:** concept nodes, relationship edges, calculation-method registry, research-frontier registry (CSV)

#### 1. Executive decision

Project QAZ should stop expanding the master course list until the relationships among its mathematical ideas can be represented, inspected, and tested. The course list remains important, but **concepts, courses, methods, learning outcomes, assessments, and research topics must be separate record types connected by typed links**.

This document implements the first usable prototype:

- 63 mathematical concept records with stable IDs.
- 169 directed relationships for prerequisites, support links, and method relationships.
- 28 reusable calculation and computational method records.
- 20 research-frontier records with reference URLs and explicit maturity classifications.
- A sample progression from number sense through modeling and model validation.

The prerequisite graph is a **proposed QAZ learning model**, not a universal claim that every learner or curriculum must follow one sequence. Relationships must be checked against jurisdiction-specific standards, course syllabi, assessment demands, and alternative learning pathways before they are treated as hard prerequisites.

#### 2. Evidence-informed design principles

1. **Connect concepts and procedures.** Mathematical proficiency includes conceptual understanding, procedural fluency, strategic competence, adaptive reasoning, and productive disposition, rather than speed alone. The National Research Council's *Adding It Up* describes five strands of mathematical proficiency. [R1]
2. **Include modeling as a cycle.** OECD's PISA mathematics framework explicitly distinguishes formulating a real-world situation mathematically, employing mathematics, and interpreting/evaluating the result. [R2]
3. **Model coherence across grade/course sequences.** Curriculum progressions should show how later ideas extend prior understanding rather than treating each topic as unrelated. California and Rhode Island curriculum resources describe these connections and the relation among conceptual understanding, fluency, and application. [R3][R4]
4. **Preserve course-level evidence.** The Mathematical Association of America maintains course-area and program-area reports for undergraduate mathematics, including algebra, calculus, differential equations, discrete mathematics, statistics, numerical analysis, modeling, and interdisciplinary areas. These should guide university-level crosswalks, but course equivalence must still be checked locally. [R5]
5. **Treat learning strategies as hypotheses to test.** Retrieval practice and spaced review can support retention, but QAZ should record what is measured, when it is measured, and for whom rather than claiming one study strategy always works identically. [R6]
6. **Separate mathematical truth from numerical or model evidence.** Examples, computation, simulations, and fitted models can support investigation; they do not automatically prove universal claims or validate the assumptions behind a model.

#### 3. Project QAZ master architecture

The layers below describe different aspects of one connected system, not separate silos.

| Layer | Record family | Central question | Core record IDs / fields |
|---|---|---|---|
| A | Mathematical knowledge ontology | What mathematical idea is this? | `concept_id`, canonical name, definitions, representations, branch, level |
| B | Concept and prerequisite graph | What supports, requires, or generalizes this idea? | `edge_id`, source, target, relationship type, rationale, confidence |
| C | Global course/curriculum registry | Where and how is it taught? | Original title, jurisdiction, authority, level, edition, outcomes, assessment, source |
| D | Methods and strategy library | How can a problem be solved or checked? | `method_id`, preconditions, procedure, limitation, proof/derivation, verification |
| E | Calculation/computational laboratory | Which method is useful under what conditions? | task set, accuracy, time, errors, transfer, retention, tools and participant conditions |
| F | Reasoning, proof, and discovery | What makes a claim justified? | conjecture, assumptions, counterexample, proof type, independent verification, status |
| G | Modeling and measurement | How does mathematics connect to evidence and real systems? | variables, model, units, calibration, error, uncertainty, validation, limitations |
| H | Computation and formal mathematics | How do code and software support mathematical work? | algorithm, version, test, precision, runtime, formal proof artifact, reproducibility |
| I | Mastery and learning records | What has the learner demonstrated? | skill evidence, conditions, level, date, feedback, delayed retention and transfer |
| J | History, notation, language, and culture | How did an idea and its representation develop? | original name/script, historical period, attribution, translation and source |
| K | Research-frontier register | What is active, emerging, or unsolved? | field/topic, maturity, source, last verified, open-question status and evidence |

**Architecture rule:** a course does not own a concept, and a method does not equal a course. Many courses can teach a concept; one concept can be approached by several methods; one method can serve many courses.

#### 4. Typed relationship rules

The edge registry uses explicit relationship types. These types must not be collapsed into a single generic “connected to” label.

| Relationship type | Meaning | Appropriate use |
|---|---|---|
| `prerequisite_core` | Recommended as necessary for the target in the defined path | Only use when a course specification or strong mathematical dependency supports it; audit exceptions |
| `prerequisite_recommended` | Useful prior knowledge, but a bridge or alternative route may work | Common for learning progression, not an absolute gate |
| `supports` | Improves understanding or application but is not necessarily required | Cross-branch conceptual reinforcement |
| `co_requisite` | Best learned concurrently or tightly coordinated | Only where course design supports it |
| `alternative_path` | Different route can reach comparable outcomes | Must name the equivalence and evidence, not assume titles are equivalent |
| `generalizes_to` | Target extends an earlier idea to a broader setting | Use with a clear statement of what changes |
| `applies_to` | A concept/method is used in a domain or task | E.g., uncertainty propagation applied to instrument measurements |
| `method_supports` | A method assists with a concept or skill | Do not imply the method is the only valid approach |
| `assessed_by` | Assessment evidence can demonstrate a defined outcome | State what the assessment does and does not establish |
| `curriculum_maps_to` | An official course/unit maps to QAZ concepts | Require a source and mapping rationale |

The CSV prototype currently emphasizes prerequisite and support relationships. Future releases should add course mappings, alternative paths, assessment links, and generalization edges as separate data sets after the schemas have been reviewed.

#### 5. Worked pathway: number sense to mathematical modeling

This is the first reference pathway used to test the architecture. It intentionally branches rather than forcing all mathematics through one straight line.

```mermaid
flowchart TD
  A[Quantity & counting] --> B[Numeral systems & place value]
  B --> C[Comparing & magnitude]
  B --> D[Addition/subtraction]
  B --> E[Multiplication/division]
  D --> F[Arithmetic fact relationships]
  E --> F
  C --> G[Fractions]
  E --> G
  G --> H[Decimals]
  G --> I[Percent]
  H --> I
  G --> J[Ratios & rates]
  H --> J
  J --> K[Units & dimensional analysis]
  D --> L[Variables & expressions]
  E --> L
  L --> M[Equivalent transformations]
  M --> N[Equations & inequalities]
  L --> O[Functions]
  P[Coordinate plane] --> O
  J --> Q[Linear relationships & slope]
  O --> Q
  Q --> R[Graphs & data representations]
  R --> S[Data literacy]
  S --> T[Descriptive statistics]
  T --> U[Probability]
  U --> V[Inference & uncertainty]
  O --> W[Limits]
  W --> X[Derivatives]
  X --> Y[Integrals]
  X --> Z[Differential equations]
  K --> AA[Mathematical modeling]
  O --> AA
  R --> AA
  S --> AA
  V --> AA
  Y --> AA
  Z --> AA
  AA --> AB[Model validation & sensitivity]

```

##### 5.1 Pathway stages and evidence of readiness

| Stage | Key concepts | What the learner must demonstrate before proceeding confidently | Example task family |
|---|---|---|---|
| 1. Quantity and notation | Counting, numeral systems, place value, magnitude | Explain what a digit means in position; compare values; use benchmarks | Compare 0.6 and 0.58; explain the comparison in more than one representation |
| 2. Operations | Addition, subtraction, multiplication, division, fact relationships, estimation | Choose an appropriate method; estimate and check; explain operation meaning | Compute a multi-step quantity and reject an implausible answer |
| 3. Rational and proportional reasoning | Fractions, decimals, percent, ratios, rates | Move between representations; tell proportional from non-proportional change | Scale a recipe, compare unit prices, calculate successive percentage changes |
| 4. Measurement | Units, conversions, dimensional analysis, geometry | Keep units consistent and interpret precision | Convert rates and audit a formula's units |
| 5. Algebraic representation | Variables, equivalent expressions, equations and inequalities | Translate a context into symbols; preserve equivalence; test solutions | Model a charge with fixed and per-unit costs |
| 6. Functions and representations | Coordinate plane, functions, slope, graphs, polynomial/exponential families | Translate between table, graph, equation, and words; state limitations | Compare linear and exponential growth using data and graphs |
| 7. Data and uncertainty | Data quality, descriptive statistics, probability, inference, regression | Identify data provenance and assumptions; quantify variability; inspect residuals | Fit a simple relationship and describe what it does not prove |
| 8. Change and systems | Limits, derivatives, integrals, differential equations (where pathway requires) | Interpret rate and accumulation; connect symbolic answers to units/context | Model changing speed, accumulated quantity, or population dynamics |
| 9. Modeling and validation | Variables, assumptions, fitting, computation, uncertainty, sensitivity | State model purpose and assumptions; validate against relevant evidence; test sensitivity | Build a model, compare its predictions against withheld or independent evidence |

Not every learner needs calculus before doing a good model. Introductory proportional, statistical, geometric, discrete, and simulation models can be meaningful much earlier. The advanced pathway adds calculus or other tools when the question requires them.

#### 6. Sample concept node: minimum record standard

Every new concept should be entered using the registry's stable ID and contain, at minimum:

- Canonical name and alternative names, symbols, translations, and notation variants.
- Plain-language scope and a precise definition at the appropriate level.
- Prerequisite links kept separate from helpful supporting links.
- At least one correct example, one non-example or boundary case, and a common misconception.
- Multiple representations where relevant: spoken language, written explanation, symbols, diagram, graph, table, physical object, code, or simulation.
- Observable mastery outcomes and suitable assessment evidence.
- Course/curriculum links with jurisdiction, version, exact title, official source, and mapping rationale.
- Verification status, reviewer, date, and change history.

The companion `Project_QAZ_Math_Concept_Node_Registry_v1.csv` contains the initial 63 node records. The current entries are proposed ontology records rather than claims that each has been fully reviewed by a mathematics education specialist.

#### 7. Mastery framework: assess dimensions separately

Use a profile rather than a single aggregate score. An overall level may be computed later, but retain the dimensions and raw evidence so the summary never hides a serious weakness.

| Dimension | Level 0 — Not yet evidenced | Level 1 — Emerging | Level 2 — Working | Level 3 — Flexible | Level 4 — Transfer / justify |
|---|---|---|---|---|---|
| Conceptual meaning | Cannot yet explain core idea | Recognizes examples with prompts | Explains a typical case | Connects representations and conditions | Generalizes, qualifies, or explains limits |
| Procedure | Cannot execute reliably yet | Executes with heavy prompting | Correct on familiar cases | Chooses and executes efficiently across cases | Justifies method and diagnoses unfamiliar failures |
| Strategy selection | No reliable approach yet | Uses a suggested method | Selects among known methods in common cases | Adapts to constraints and compares methods | Creates/defends a strategy for novel tasks |
| Reasoning and proof | Claim without supported reasoning | Partial explanation | Valid reasoning for routine cases | Handles conditions and counterexamples | Produces a complete proof or identifies the missing assumptions |
| Modeling and interpretation | No coherent variables/context | Partial model with key gaps | Uses a suitable model in familiar context | Tests assumptions and interprets results | Evaluates limits, uncertainty, alternatives, and transfer |
| Computation/tool use | Output cannot be reproduced | Tool used with substantial guidance | Repeatable result on familiar task | Validates output, units, and limitations | Provides reproducible, audited computation and suitable error analysis |
| Communication | Meaning unclear | Some correct terms or steps | Understandable explanation | Clear, organized, appropriately precise explanation | Adapts explanation and justifies choices for a new audience/context |
| Retention and transfer | No delayed evidence yet | Recall only after cueing | Retains key knowledge after a delay | Uses knowledge in a varied task | Transfers to a novel context and explains the connection |

**Mastery rule:** do not infer conceptual understanding from speed alone, proof skill from multiple-choice scores alone, or general competence from one context. For each level, store the task, criteria, date, assistance/tool conditions, and evidence artifact.

#### 8. Calculation-method laboratory: fair comparison protocol

The methods registry is a candidate inventory, not an experimentally validated ranking. To compare them fairly:

1. Define one problem family and exactness requirement, then generate equivalent items with balanced difficulty.
2. Include baseline methods (e.g., standard written algorithm or ordinary method) and any proposed shortcut.
3. Specify permitted tools, familiarity/practice, time limits if any, and calculator/software settings.
4. Record correct/incorrect result, time, error type, self-correction, explanation quality, and confidence.
5. On a later session, test retention; also use new input patterns to test transfer instead of repeating only practiced items.
6. Report sample size, distributions, median and spread, conditions, and uncertainty. Do not report only the fastest attempt.
7. Stop calling a method “fastest” if it increases errors or if the comparison tasks favor its pattern.

Suggested scorecard: correctness first; time second; explanation/strategy flexibility third; delayed retention and transfer fourth. If the objective is a competition event, timed speed has a different weighting from learning, scientific accuracy, or proof.

#### 9. Research frontier register: keep maturity labels honest

Use these classifications:

- **Established discipline:** mature body of definitions and methods, though subareas may still be active.
- **Active research field:** substantial ongoing work; curricula and techniques evolve.
- **Emerging interface:** newer interaction between established fields or tools.
- **Open problem:** a precisely stated question whose status has been checked against credible primary sources. An entire subject area is not itself an open problem.
- **QAZ governance record:** infrastructure that tracks verification and updates rather than a mathematical field.

The frontier CSV starts with 20 broad records: AI-assisted conjecture, formal proof verification, mathematical AI, numerical analysis, foundations of machine learning, optimization, inverse problems, scientific ML, quantum information, computational topology, mathematical biology, network science, spectral inverse problems, probabilistic programming, climate modeling, formal computational methods, high-dimensional statistics, privacy-preserving computation, category theory, and a process record for open-problem verification.

These are topic seeds, not a claim that each is novel or unresolved. The reference URL is a starting point, and every future claim about current status, specific open problems, priority, or maturity must be freshly verified from authoritative and, where appropriate, primary research sources.

#### 10. Spectrometry and scientific measurement: correct placement

Spectrometry should be represented as an **interdisciplinary application node connected to mathematical methods**, not as a speed-mathematics course. Depending on the instrument and scientific question, relevant mathematics may include:

- Measurement units, calibration, reference standards, uncertainty and propagation.
- Data quality, sampling, background/baseline estimation, noise and detection limits.
- Curve fitting, regression, residual analysis, and parameter uncertainty.
- Signal processing, transforms, smoothing, and peak detection where appropriate.
- Numerical optimization, inverse problems, and model validation.

The specific chain is **instrument and measurement context → data provenance → calibrated quantity/uncertainty → validated processing/model → interpreted scientific result**. Optical spectroscopy and mass spectrometry have different physical measurement principles, so QAZ must keep modality-specific metadata. NIST's measurement-uncertainty resource is a useful starting source for the measurement layer. [R7]

#### 11. Data quality and governance rules

- Never overwrite the exact official title with a normalized English course name; retain both.
- A curriculum guide, course, examination component, topic, and research field are different record types.
- Prerequisite edges must identify whether they are core, recommended, support, or co-requisite. No generic dependency-only edges.
- Every equivalence claim between curricula must compare scope, depth, year/level, time/credits where available, and assessment evidence.
- Keep source date, access date, version, and change history. If a source is no longer available, preserve a snapshot/provenance reference according to project policy.
- AI-generated explanations, code, or conjectures must be marked unverified until checked; a program passing tests does not establish a universal theorem.
- Do not collapse accuracy, speed, conceptual understanding, reasoning, and transfer into a single metric without preserving each component.
- For numeric/scientific work, report precision, units, input uncertainty, numerical method, software version when relevant, and validation procedure.
- Historical/cultural attribution requires source support and context; do not assign an invention to a culture on the basis of a popular unsourced claim.
- Research frontier records require status review dates; don't label a problem “open” without checking current sources.

#### 12. Next implementation sequence

##### Phase 1 — Review and validate the prototype

- Check IDs, duplicates, dangling edges, cycles, and inconsistent relation types.
- Have subject reviewers inspect the initial foundational sequence and mark exceptions or alternate routes.
- Compare proposed concept outcomes with selected official standards and sample syllabi from different regions.

##### Phase 2 — Map course families to concepts

- Use Section 3 and Sections 4–6 of the Global Mathematics Course Master List as a source of candidate mappings.
- Map one representative official course at a time using exact official titles and outcomes.
- Record exact/partial/candidate/no mapping rather than force equivalence.

##### Phase 3 — Expand the graph by branch

Build separate but interconnected pathways for statistics/probability, discrete mathematics, geometry, number theory, linear algebra, analysis/calculus, applied mathematics, computation, and measurement science. Do not route all advanced mathematics through calculus when that is not mathematically necessary.

##### Phase 4 — Test the method library

Choose a narrow representative set (e.g., addition/subtraction, mental multiplication, percent changes, systems of equations, root-finding, regression). Predefine the comparison protocol before collecting results.

##### Phase 5 — Build the assessment and evidence layer

Attach validated sample tasks, rubrics, common misconceptions, alternate solutions, and delayed-transfer checks to concept IDs. Use source-derived or teacher-reviewed problems, respecting copyright and assessment restrictions.

##### Phase 6 — Verify research/frontier records

For each advanced topic, build a bibliography and identify the distinction between a mature field, an active research area, and a verified open problem. Schedule periodic review rather than claim the catalog is permanently complete.

#### 13. Immediate quality checks on this version

- Stable unique IDs are assigned to all 63 concepts and 169 edges.
- Edge source/target IDs are validated against the node registry.
- No edge points to itself.
- CSVs are UTF-8 with a header row and use semicolons for lists inside cells.
- Each research-frontier entry has a source URL and a maturity label.
- All nodes and methods remain explicitly marked as proposed/conditional until a real syllabus, source, mathematical review, or controlled comparison establishes stronger status.

#### 14. References

**R1. National Research Council / National Academies.** *Adding It Up: Helping Children Learn Mathematics*, “Mathematical Proficiency.” Describes five intertwined strands: conceptual understanding, procedural fluency, strategic competence, adaptive reasoning, and productive disposition.  
https://www.nationalacademies.org/read/9822/chapter/2

**R2. OECD.** *PISA 2022 Assessment and Analytical Framework — Mathematics.* Covers mathematical reasoning and the formulate, employ, interpret/evaluate cycle.  
https://www.oecd.org/en/publications/pisa-2022-assessment-and-analytical-framework_dfe0bf9c-en/full-report/component-3.html

**R3. California Department of Education.** *Standards for Mathematical Practice.* Includes reasoning, proof, communication, representation, connections, procedural fluency, and strategic problem solving.  
https://www.cde.ca.gov/be/st/Ss/mathpractices.asp

**R4. Rhode Island Department of Education.** *Mathematics Curriculum Frameworks.* Describes coherent progressions and the connection among conceptual understanding, procedural fluency, and application.  
https://ride.ri.gov/instruction-assessment/curriculum/curriculum-frameworks/mathematics-curriculum-frameworks

**R5. Mathematical Association of America (MAA).** *CUPM Curriculum Guide.* Maintains course-area and program-area reports for undergraduate mathematical sciences. The page notes the comprehensive guide's 2015 edition and subsequent reports updated/added over time.  
https://maa.org/resource/cupm-guide/

**R6. National Academies.** *How People Learn II: Learners, Contexts, and Cultures*, section on retention strategies. Discusses evidence for retrieval practice and related learning strategies.  
https://www.nationalacademies.org/read/24783/chapter/7

**R7. National Institute of Standards and Technology (NIST).** *Measurement Uncertainty.* Foundational reference for interpreting measurement and uncertainty.  
https://www.nist.gov/itl/sed/topic-areas/measurement-uncertainty

**R8. U.S. National Science Foundation (NSF).** *Artificial Intelligence, Formal Methods, and Mathematical Reasoning (AIMing).* Describes research at the intersection of AI, mathematical reasoning, formal methods, and interactive theorem proving.  
https://www.nsf.gov/funding/opportunities/aiming-artificial-intelligence-formal-methods-mathematical/506242/nsf24-554/solicitation?WT_mc_ev=click

---

**Integration note:** This document is the architecture/prototype layer for the existing `Project_QAZ_Global_Mathematics_Course_Master_List.md`, `Project_QAZ_Global_Speed_Mathematics_and_Calculation_Methods.md`, and `Project_QAZ_Mathematics_Beyond_Curriculum_Expansion_Plan.md`. It should be reviewed as a connected set before the course list is expanded further.

---

## Part 5 — Concept Node Registry

**Consolidated from:** `Project_QAZ_Math_Concept_Node_Registry_v1.csv`

The complete source registry is preserved below as CSV so the exact field schema and each record can be copied into a spreadsheet or database.

```csv
concept_id,canonical_name,domain,level_band,plain_language_scope,prerequisite_ids_semicolon_delimited,mastery_outcome,common_error_or_misconception,representations,linked_course_families,record_status
QAZ-MATH-001,"Quantity, counting, and one-to-one correspondence",Foundations,Early learning–primary,"Connect quantities, counting words, and object-to-number correspondence.",,Count and compare sets reliably; explain what a numeral represents.,Treating the last counted number as one more than the set size.,Objects; fingers; dot patterns; spoken number words; numerals.,Early numeracy; number sense,proposed foundational node
QAZ-MATH-002,Numeral systems and place value,Number and arithmetic,Primary–secondary,Represent numbers using positional notation and understand the value contributed by each digit.,QAZ-MATH-001,"Compose, decompose, read, and compare numbers in the number system being studied.",Reading digits independently of place value.,Base-ten blocks; place-value charts; expanded notation; number lines.,Number systems; arithmetic; numeration,proposed foundational node
QAZ-MATH-003,"Comparing, ordering, and magnitude",Number and arithmetic,Primary–secondary,Compare quantities and locate numbers relative to one another and useful benchmarks.,QAZ-MATH-002,"Order values and justify comparisons using place value, benchmarks, or representation.",Comparing decimals by string length or ignoring negative signs.,Number line; benchmarks; scientific notation; magnitude estimates.,Number sense; real numbers,proposed foundational node
QAZ-MATH-004,Addition and subtraction structures,Number and arithmetic,Primary–secondary,"Understand addition and subtraction as combining, separating, comparison, and inverse operations.",QAZ-MATH-002,Select and explain a valid method for sums and differences.,Applying an algorithm without checking regrouping or inverse consistency.,Counters; number line; decomposition; vertical algorithm; equations.,Arithmetic; mental mathematics,proposed foundational node
QAZ-MATH-005,Multiplication and division structures,Number and arithmetic,Primary–secondary,"Understand multiplication as groups, arrays, scaling, and area, and division as sharing or measurement.",QAZ-MATH-002,Represent products and quotients with models and connect the operations.,Confusing additive and multiplicative relationships.,Arrays; area models; equal groups; number line; equations.,Arithmetic; ratios; pre-algebra,proposed foundational node
QAZ-MATH-006,Arithmetic fact relationships and inverse operations,Number and arithmetic,Primary–secondary,"Use related facts, fact families, and operation inverses to reason efficiently.",,Derive a fact from known relationships and verify using an inverse or estimate.,Treating memorization as a substitute for checking meaning.,Fact families; arrays; decompositions; mental strategy explanations.,Calculation fluency; speed mathematics,proposed foundational node
QAZ-MATH-007,"Estimation, rounding, and reasonableness",Number and arithmetic,Primary–tertiary,Choose a suitable level of precision and estimate an answer before or after calculation.,,Produce a useful estimate or bound and explain whether a result is plausible.,Rounding too early or presenting an estimate as exact.,Benchmarks; intervals; bounds; leading-digit estimates; unit checks.,Mental mathematics; measurement; numerical methods,proposed foundational node
QAZ-MATH-008,"Fractions: meaning, equivalence, and operations",Number and arithmetic,Primary–secondary,"Treat fractions as parts of a whole, quotients, ratios, and points on a number line.",QAZ-MATH-003;QAZ-MATH-005,"Compare, generate equivalent fractions, and perform operations with explanations.",Adding denominators mechanically or ignoring common units.,Area models; fraction strips; number line; quotient interpretation.,Fractions; rational numbers; algebra readiness,proposed foundational node
QAZ-MATH-009,Decimal notation and operations,Number and arithmetic,Primary–secondary,Connect decimal place value to fractions and base-ten scaling.,QAZ-MATH-002,Compute with decimals and explain why place alignment is required.,Aligning decimals by the final digit rather than place value.,Grids; place-value charts; fraction equivalence; number line.,Decimals; measurement; financial mathematics,proposed foundational node
QAZ-MATH-010,Percent and percentage change,Number and proportional reasoning,Upper-primary–secondary,Understand percent as a rate per hundred and distinguish percentage points from relative change.,QAZ-MATH-008;QAZ-MATH-009,"Convert between fractions, decimals, and percentages; model changes with multipliers.",Adding a percent change to the wrong base or confusing points with percent.,100-grids; ratio tables; tape diagrams; multiplier equations.,Percent; consumer mathematics; statistics,proposed foundational node
QAZ-MATH-011,"Ratios, rates, and proportional relationships",Proportional reasoning,Upper-primary–secondary,"Compare quantities multiplicatively and model unit rates, scale, and proportional change.",QAZ-MATH-008,Identify whether two quantities are proportional and calculate/interpret a unit rate.,Assuming every linear relationship is proportional.,Ratio tables; double number lines; unit rates; graphs; equations.,Ratios; functions; modeling; dimensional analysis,proposed foundational node
QAZ-MATH-012,Integers and signed-number operations,Number and arithmetic,Upper-primary–secondary,Extend number concepts to zero and negative values and perform operations consistently.,QAZ-MATH-003,Explain signed operations with number-line or contextual reasoning.,Treating a negative sign as a generic instruction to subtract.,Number line; debt/temperature contexts; algebra tiles.,Integers; algebra; coordinate geometry,proposed foundational node
QAZ-MATH-013,"Powers, roots, and scientific notation",Number and arithmetic,Secondary–tertiary,"Represent repeated multiplication, inverse powers, roots, and very large or small magnitudes.",QAZ-MATH-005,Apply exponent rules under stated domains and check magnitude.,Applying exponent laws to unlike operations or ignoring root/domain restrictions.,Repeated-product models; exponent tables; logarithmic scales; scientific notation.,Exponents; radicals; precalculus; numerical science,proposed foundational node
QAZ-MATH-014,"Variables, equality, and algebraic expressions",Algebra,Upper-primary–secondary,Use symbols to represent varying or unknown values and treat equality as a relationship.,QAZ-MATH-004;QAZ-MATH-005,Translate a context into an expression or equation and explain variable meaning.,Treating the equals sign as “the answer comes next” only.,Balance models; tables; verbal descriptions; algebraic notation.,Pre-algebra; algebra,proposed foundational node
QAZ-MATH-015,Equivalent expression transformations,Algebra,Secondary,Transform expressions while preserving their value or solution set under valid conditions.,QAZ-MATH-014,"Expand, factor, collect terms, and justify equivalence.",Changing only one side of an equation or cancelling non-factors.,Area models; symbolic transformations; numerical checks.,Algebra; polynomial algebra,proposed foundational node
QAZ-MATH-016,"Equations, inequalities, and solution sets",Algebra,Secondary,Solve and interpret equations and inequalities while preserving equivalence.,QAZ-MATH-015,"Solve common equation types, state restrictions, and verify solutions.",Dividing by a possible zero or reversing inequalities incorrectly.,Balance model; number line; graphs; substitution checks.,Algebra I–III; equations and inequalities,proposed foundational node
QAZ-MATH-017,Coordinate plane and ordered pairs,Geometry and representation,Secondary,Represent locations and relationships using coordinates.,,Plot and interpret ordered pairs and connect coordinates to geometric position.,Swapping axes or confusing signed coordinates.,Cartesian plane; tables; maps; dynamic geometry.,Coordinate geometry; functions,proposed foundational node
QAZ-MATH-018,Functions as relationships,Functions and change,Secondary–tertiary,Model a relationship between inputs and outputs and distinguish functions from general relations.,QAZ-MATH-014;QAZ-MATH-017,"Describe domain, range, input-output rules, and multiple representations.",Assuming every graph or equation automatically defines a function on every domain.,Mapping diagrams; tables; equations; graphs; verbal rules.,Functions; precalculus; calculus readiness,proposed foundational node
QAZ-MATH-019,"Linear relationships, slope, and rate of change",Functions and change,Secondary,"Represent constant rates of change in equations, tables, and graphs.",QAZ-MATH-011;QAZ-MATH-017;QAZ-MATH-018,Find and interpret slope/intercepts and distinguish proportional from non-proportional linear models.,Confusing slope with a coordinate or using inconsistent units.,Graph; table; equation; unit-rate context.,Algebra; analytic geometry; modeling,proposed foundational node
QAZ-MATH-020,"Graphs, tables, and data representation",Representation and data,Primary–tertiary,"Translate data and relationships among tables, graphs, diagrams, and verbal descriptions.",,Choose a representation that fits the question and interpret its scale and limitations.,"Reading a graph without inspecting scales, labels, or missing context.",Tables; bar/line/scatter plots; histograms; function graphs.,Statistics; functions; modeling,proposed foundational node
QAZ-MATH-021,"Measurement, units, and dimensional analysis",Measurement and applied mathematics,Primary–tertiary,Measure quantities and use unit conversions and dimensional consistency to audit calculations.,,Convert units correctly and identify whether an equation is dimensionally plausible.,Combining incompatible units or applying conversion factors in the wrong direction.,Unit tables; physical instruments; dimensional equations; scale models.,Measurement; physics mathematics; engineering mathematics,proposed foundational node
QAZ-MATH-022,"Geometry: shape, angle, perimeter, area, and volume",Geometry,Primary–secondary,Analyze shapes and quantify spatial properties.,,Select and justify a geometric model and use correct units and formulas.,Confusing perimeter and area or using squared/cubed units incorrectly.,Drawings; manipulatives; coordinate grids; formulas; nets.,Geometry; measurement; engineering,proposed foundational node
QAZ-MATH-023,"Triangle geometry, congruence, and similarity",Geometry,Secondary,Reason about triangle properties and proportional side relationships.,QAZ-MATH-022,Apply triangle criteria and similarity ratios with a justified correspondence.,Matching sides by visual position rather than correspondence.,Diagrams; constructions; transformations; ratio tables.,Geometry; trigonometry,proposed foundational node
QAZ-MATH-024,Pythagorean theorem,Geometry,Secondary,Relate side lengths of right triangles and use the theorem within its conditions.,QAZ-MATH-022;QAZ-MATH-023,Solve for a missing side and identify when the theorem applies.,Applying it to non-right triangles without a suitable extension.,Area-on-sides diagram; equation; coordinate distance.,Geometry; trigonometry; vectors,proposed foundational node
QAZ-MATH-025,Trigonometric ratios and functions,Functions and geometry,Secondary–tertiary,Connect angles and ratios in right triangles to circular and periodic functions.,QAZ-MATH-018;QAZ-MATH-023,Choose the correct ratio/function and respect angle units and domain.,Mixing degrees/radians or misidentifying opposite/adjacent sides.,Triangle diagrams; unit circle; graphs; tables.,Trigonometry; precalculus; calculus; signal processing,proposed foundational node
QAZ-MATH-026,Polynomial expressions and operations,Algebra,Secondary–tertiary,"Represent polynomial structures and compute with sums, products, and powers.",QAZ-MATH-015,Simplify and operate on polynomials with correct exponent rules.,Combining unlike terms or mishandling signs and powers.,Area models; symbolic expressions; coefficient tables.,Algebra II; precalculus; abstract algebra readiness,proposed foundational node
QAZ-MATH-027,Factorization and algebraic identities,Algebra,Secondary–tertiary,"Recognize and use common factors, products, and identities to reveal structure.",QAZ-MATH-015;QAZ-MATH-026,Factor common patterns and verify by expansion.,Treating a pattern as valid without checking all terms/signs.,Area models; symbolic identities; roots.,Algebra; polynomial equations; calculus,proposed foundational node
QAZ-MATH-028,Systems of linear equations,Algebra and linear systems,Secondary–tertiary,Solve simultaneous linear constraints and interpret intersection/consistency.,QAZ-MATH-016,"Solve by substitution, elimination, graphing, or matrices and interpret solution type.",Combining equations in a way that does not preserve equivalence.,Graphs; elimination tables; matrices; contextual constraints.,Algebra; linear algebra; optimization,proposed recommended node
QAZ-MATH-029,"Quadratic expressions, equations, and functions",Algebra and functions,Secondary–tertiary,"Study second-degree relationships through factoring, completing the square, formulas, and graphs.",QAZ-MATH-016;QAZ-MATH-018;QAZ-MATH-026,"Solve quadratics using a suitable method and connect roots, vertex, and graph.",Applying a method without checking real/complex solution conditions.,Parabola graphs; algebraic forms; area models; numerical checks.,Algebra II; functions; precalculus,proposed recommended node
QAZ-MATH-030,Exponential and logarithmic relationships,Functions and change,Secondary–tertiary,Model multiplicative change and use logarithms as inverse functions with domain constraints.,QAZ-MATH-013;QAZ-MATH-018,Move between exponential/log forms and interpret growth or decay parameters.,Using logarithm rules outside valid positive-domain conditions.,Tables; semilog graphs; equations; growth contexts.,Precalculus; calculus; finance; probability,proposed recommended node
QAZ-MATH-031,"Sequences, series, and recursion",Patterns and discrete mathematics,Secondary–tertiary,"Represent ordered terms using explicit rules, recurrence relations, and sums.",QAZ-MATH-014,"Identify a sequence rule, generate terms, and distinguish recurrence from closed form.",Assuming a small finite pattern proves a unique general rule.,Tables; recursive diagrams; formulas; spreadsheets/code.,Precalculus; discrete mathematics; calculus,proposed recommended node
QAZ-MATH-032,"Sets, statements, and elementary logic",Discrete mathematics and foundations,Secondary–tertiary,"Reason about membership, quantifiers, implications, conjunction, and negation.",,Translate statements into clear logical form and distinguish implication from converse.,Confusing an implication with its converse or using vague quantifiers.,Venn diagrams; truth tables; symbolic logic; language.,Discrete mathematics; proof; computer science,proposed foundational node
QAZ-MATH-033,Counting principles and combinatorics,Discrete mathematics,Secondary–tertiary,"Count configurations systematically using product/sum rules, permutations, and combinations.",QAZ-MATH-032,Select an appropriate counting model and explain whether order/repetition matters.,Double-counting or ignoring ordering constraints.,Tree diagrams; tables; set partitions; formulas; code.,Combinatorics; probability; algorithms,proposed recommended node
QAZ-MATH-034,Algorithms and computational thinking,Computation,Upper-primary–tertiary,Express a repeatable method as a finite set of precise steps and reason about correctness and cost.,QAZ-MATH-032,"Trace, explain, test, and debug a simple algorithm.",Treating a few successful test cases as proof of correctness.,Pseudocode; flowcharts; tables; code; invariants.,Discrete mathematics; computer science; numerical methods,proposed foundational node
QAZ-MATH-035,Programming for mathematical experiments,Computation,Secondary–tertiary,"Use code to calculate, visualize, simulate, and test mathematical conjectures.",QAZ-MATH-034,Write a reproducible program and distinguish empirical testing from proof.,"Ignoring numeric types, off-by-one errors, or random-seed/reproducibility conditions.",Code; notebooks; plots; test cases; assertions.,Computational mathematics; data science,proposed recommended node
QAZ-MATH-036,"Data literacy, provenance, and data quality",Statistics and data,Upper-primary–tertiary,"Interpret how data are collected, encoded, sampled, measured, and potentially biased.",,"Describe source, units, missingness, sampling limits, and plausible biases.",Treating a data set as neutral or assuming correlation establishes causation.,Tables; metadata; plots; collection protocols.,Statistics; data science; scientific measurement,proposed foundational node
QAZ-MATH-037,Descriptive statistics and distributions,Statistics and data,Secondary–tertiary,Summarize distributions with suitable numerical and graphical summaries.,QAZ-MATH-020;QAZ-MATH-036,Choose and interpret mean/median/spread/plots with attention to distribution shape.,Using a summary that hides outliers or multimodality.,Histograms; box plots; center/spread measures; empirical distributions.,Statistics; data analysis,proposed recommended node
QAZ-MATH-038,Probability and probabilistic models,Probability,Secondary–tertiary,"Quantify uncertainty through sample spaces, events, conditional probability, and random variables.",QAZ-MATH-033,"Define events and assumptions, then calculate and interpret probabilities.",Assuming independence or equally likely outcomes without justification.,Trees; tables; simulations; Venn diagrams; distributions.,Probability; statistics; stochastic processes,proposed recommended node
QAZ-MATH-039,"Sampling, inference, and uncertainty",Statistics and data,Tertiary foundations,Use samples and models to infer population properties while quantifying uncertainty.,QAZ-MATH-036;QAZ-MATH-037;QAZ-MATH-038,"Interpret estimates, intervals, tests, assumptions, and uncertainty appropriately.",Interpreting statistical significance as effect size or certainty.,Sampling distributions; intervals; simulation; study design.,Statistics; research methods; measurement science,proposed recommended node
QAZ-MATH-040,Vectors and vector operations,Linear algebra and geometry,Secondary–tertiary,Represent magnitude and direction and compute vector operations in suitable spaces.,,"Add vectors, scale them, and interpret components geometrically.",Confusing point coordinates with a vector displacement in context.,Arrows; coordinate tuples; component equations; geometry.,Vectors; physics mathematics; linear algebra,proposed recommended node
QAZ-MATH-041,Matrices and linear transformations,Linear algebra,Tertiary foundations,Represent linear systems and transformations using matrices.,QAZ-MATH-028;QAZ-MATH-040,Multiply compatible matrices and explain dimensions and transformation meaning.,Assuming matrix multiplication commutes or ignoring dimension compatibility.,Array models; linear maps; systems; geometric transformations.,Linear algebra; numerical computing,proposed recommended node
QAZ-MATH-042,Limits and continuity,Calculus and analysis,Tertiary foundations,"Understand limiting behavior and continuity with graphical, numerical, and symbolic reasoning.",QAZ-MATH-018,Evaluate elementary limits and explain behavior near points/asymptotes.,Substituting blindly into indeterminate forms or confusing value with limit.,Graphs; tables; algebraic limits; formal definitions.,Calculus; real analysis readiness,proposed recommended node
QAZ-MATH-043,Derivatives and rates of change,Calculus and analysis,Tertiary foundations,Use derivative concepts to quantify local change and tangent behavior.,QAZ-MATH-042,Differentiate common functions and interpret units and context.,"Applying rules without checking domain, units, or meaning.",Secant/tangent graphs; symbolic rules; rate contexts; numerical estimates.,Differential calculus; optimization; differential equations,proposed recommended node
QAZ-MATH-044,"Integrals, accumulation, and area",Calculus and analysis,Tertiary foundations,Connect accumulation and signed area with antiderivatives and definite integrals.,QAZ-MATH-043,Evaluate elementary integrals and interpret the accumulation quantity.,Assuming every integral is a geometric area or ignoring sign/units.,Riemann sums; area diagrams; antiderivatives; accumulation graphs.,Integral calculus; probability; differential equations,proposed recommended node
QAZ-MATH-045,Multivariable calculus,Calculus and analysis,Advanced undergraduate,Extend differentiation and integration to functions with several variables.,QAZ-MATH-041;QAZ-MATH-043;QAZ-MATH-044,"Compute and interpret partial derivatives, multiple integrals, and vector calculus operations as course-appropriate.",Treating partial derivative contexts as if all variables changed simultaneously.,Surfaces; contour maps; vector fields; computation.,Multivariable calculus; applied mathematics,proposed specialized node
QAZ-MATH-046,Differential equations and dynamical systems,Applied mathematics,Advanced secondary–tertiary,"Model quantities whose rates depend on state, time, or other variables.",QAZ-MATH-043,"Formulate and solve selected ODEs and interpret equilibrium, stability, and units.",Selecting an equation without checking assumptions/initial conditions.,Slope fields; time series; phase portraits; numerical simulation.,Differential equations; modeling; physics/biology,proposed specialized node
QAZ-MATH-047,Mathematical proof and deductive reasoning,Logic and proof,Secondary enrichment–tertiary,"Construct valid arguments from definitions, assumptions, and established results.",QAZ-MATH-032,Write a clear proof with stated assumptions and justified steps.,Using examples or diagrams as sufficient proof of a universal statement.,Direct proof; contradiction; diagrams; symbolic logic; written argument.,Proof; transitions to proof; discrete mathematics,proposed cross-cutting node
QAZ-MATH-048,"Conjectures, counterexamples, and induction",Logic and proof,Secondary enrichment–tertiary,"Discover claims, test their limits, refute false claims, and prove suitable recursive statements.",QAZ-MATH-032;QAZ-MATH-047,Separate a conjecture from a theorem and use induction with correct base and step.,Testing only examples or assuming a pattern must continue.,Tables; counterexample construction; recurrence; formal proof.,Discrete mathematics; number theory; proof,proposed specialized node
QAZ-MATH-049,"Numerical approximation, stability, and error",Numerical mathematics,Tertiary foundations,"Approximate mathematical quantities and analyze rounding, truncation, convergence, and conditioning.",QAZ-MATH-007;QAZ-MATH-035,"State an approximation, precision, method, and meaningful error/limitations.",Reporting many digits without accuracy or ignoring ill-conditioning.,Error bounds; convergence plots; interval calculations; code.,Numerical analysis; scientific computing,proposed recommended node
QAZ-MATH-050,"Regression, curve fitting, and residual analysis",Statistics and modeling,Secondary enrichment–tertiary,Estimate relationships from data and evaluate fit and assumptions.,QAZ-MATH-036;QAZ-MATH-037,"Fit and interpret a model, inspect residuals, and avoid unjustified extrapolation.",Choosing a model by fit statistic alone or equating fit with causation.,Scatterplots; residual plots; regression equations; software.,Statistics; data analysis; scientific measurement,proposed recommended node
QAZ-MATH-051,Optimization and constrained decision models,Applied mathematics,Tertiary foundations,"Identify objectives, constraints, feasible regions, and candidate optima.",QAZ-MATH-043,Define a valid objective/constraint model and justify solution and limits.,Optimizing the wrong objective or ignoring constraints/units.,Graphs; derivatives; linear programming; solver output; sensitivity.,Optimization; operations research; engineering,proposed specialized node
QAZ-MATH-052,"Eigenvalues, eigenspaces, and linear algebra applications",Linear algebra,Advanced undergraduate,"Study invariant directions, diagonalization where available, and matrix behavior.",QAZ-MATH-041,Compute/interpret eigen information and state conditions for methods used.,Assuming every matrix is diagonalizable or treating numerical output as exact.,Matrices; geometry; characteristic equations; computational tools.,Linear algebra; differential equations; data science,proposed specialized node
QAZ-MATH-053,Real and complex analysis foundations,Analysis,Advanced undergraduate–graduate,"Study limits, continuity, convergence, differentiability, and complex-valued functions rigorously.",QAZ-MATH-042;QAZ-MATH-043;QAZ-MATH-044;QAZ-MATH-047,Use definitions and theorems to justify convergence and analytic behavior.,Applying familiar calculus rules without their required hypotheses.,Formal definitions; sequences; epsilon-delta arguments; complex plane.,Real analysis; complex analysis,proposed specialized node
QAZ-MATH-054,Abstract algebraic structures,Algebra and structures,Advanced undergraduate–graduate,"Study groups, rings, fields, homomorphisms, and structural properties.",QAZ-MATH-047,Verify axioms and reason about structure-preserving maps.,Assuming familiar number operations satisfy identical rules in every structure.,Axioms; operation tables; examples/counterexamples; proofs.,Abstract algebra; algebraic structures,proposed specialized node
QAZ-MATH-055,Graph theory and networks,Discrete mathematics,Secondary enrichment–graduate,"Model entities and relationships with vertices, edges, paths, and network measures.",,Choose a graph model and apply suitable arguments/algorithms.,"Confusing direction, weighting, connectivity, or graph representation.",Network diagrams; adjacency lists/matrices; algorithms; proofs.,Graph theory; combinatorics; network science,proposed specialized node
QAZ-MATH-056,Fourier analysis and signal processing mathematics,Analysis and applied computation,Advanced undergraduate–graduate,"Represent signals through frequency components and analyze transforms, sampling, and filtering.",QAZ-MATH-049;QAZ-MATH-053,"Select and interpret a transform under stated assumptions, sampling, and boundary conditions.","Ignoring aliasing, units, normalization, or assumptions of the transform.",Time/frequency plots; complex exponentials; spectra; code.,Fourier analysis; signal processing; applied mathematics,proposed specialized node
QAZ-MATH-057,"Calibration, measurement uncertainty, and propagation",Measurement science,Secondary enrichment–tertiary,"Connect measured quantities to standards, calibration models, repeatability, and uncertainty.",QAZ-MATH-021;QAZ-MATH-036,"Report a measured result with units, calibration basis, and justified uncertainty.",Reporting instrument output as exact truth or ignoring calibration range.,Reference standards; calibration curves; uncertainty budgets; repeated measurements.,Metrology; experimental science; analytical chemistry,proposed applied node
QAZ-MATH-058,Spectral data analysis,Scientific measurement and computation,"Advanced secondary–graduate, domain-dependent","Analyze spectral or mass-spectral data using calibration, signal processing, peak identification, fitting, and uncertainty methods as appropriate to the instrument.",QAZ-MATH-036;QAZ-MATH-049;QAZ-MATH-057,"Document preprocessing, peak/model choices, calibration, uncertainties, and limits of interpretation.",Treating different instrument types as interchangeable or assigning peaks without validation.,Spectral plots; peaks; calibration standards; residual plots; validated software.,Spectroscopy; mass spectrometry; analytical chemistry; signal processing,proposed interdisciplinary node
QAZ-MATH-059,"Mathematical modeling, validation, and sensitivity",Applied mathematics,Cross-level; complexity-scaled,"Translate a question into variables, assumptions, model structure, analysis, validation, and interpretation.",,"Build a model, state assumptions, validate against relevant evidence, test sensitivity, and interpret limitations.",Confusing a convenient model with the real system or failing to test assumptions.,Diagrams; equations; data; simulation; uncertainty analysis; written interpretation.,Mathematical modeling; applied mathematics; scientific research,proposed capstone node
QAZ-MATH-060,Scientific computing and reproducible workflows,Computational mathematics,Tertiary foundations–research,"Combine code, methods, data, software versions, precision, and documentation into reproducible mathematical work.",QAZ-MATH-034;QAZ-MATH-035,"Re-run a computation and identify its inputs, assumptions, code/tool versions, and validation checks.",Keeping unrecorded transformations or relying on non-reproducible manual steps.,Notebooks; versioned code; metadata; tests; logs; deterministic examples.,Scientific computing; computational mathematics; data science,proposed recommended node
QAZ-MATH-061,Number theory and modular arithmetic,Number theory,Secondary enrichment–graduate,"Study divisibility, congruence, prime structure, and arithmetic in modular systems.",QAZ-MATH-047,Prove elementary divisibility/congruence statements and compute residues correctly.,Treating modular equality as ordinary equality or mishandling negative residues.,Remainder tables; congruence notation; proofs; computational experiments.,Number theory; discrete mathematics,proposed specialized node
QAZ-MATH-062,Stochastic processes and random systems,Probability and applied mathematics,Advanced undergraduate–graduate,Model systems evolving through random variables or probabilistic transitions.,QAZ-MATH-038,Define a stochastic model and interpret assumptions and long-run/temporal properties.,"Assuming independence, stationarity, or a distribution without evidence.",Transition diagrams; distributions; simulations; time series; equations.,Probability; stochastic processes; applied statistics,proposed specialized node
QAZ-MATH-063,"Number systems: rational, irrational, real, and complex extensions",Number and algebraic foundations,Secondary–tertiary,Compare number systems and understand which operations/solutions are possible in each.,,Classify values and state when a solution requires extending the number system.,Assuming a familiar operation always stays within the current system.,Number line; set inclusion diagrams; algebraic equations; complex plane.,Number systems; algebra; analysis,proposed foundational node
```

---

## Part 6 — Prerequisite and Relationship Edge Registry

**Consolidated from:** `Project_QAZ_Math_Prerequisite_and_Relationship_Edges_v1.csv`

The complete source registry is preserved below as CSV so the exact field schema and each record can be copied into a spreadsheet or database.

```csv
edge_id,source_node_id,target_node_id,relation_type,rationale,confidence,validation_status,design_reference
QAZ-EDGE-0001,QAZ-MATH-001,QAZ-MATH-002,prerequisite_core,Counting and object-number correspondence support interpreting numerals and place value.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0002,QAZ-MATH-002,QAZ-MATH-003,prerequisite_core,Place value supports comparison and magnitude judgments.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0003,QAZ-MATH-002,QAZ-MATH-004,prerequisite_core,Addition/subtraction meaning relies on number representations.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0004,QAZ-MATH-002,QAZ-MATH-005,prerequisite_core,Multiplication/division models rely on number representations.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0005,QAZ-MATH-004,QAZ-MATH-006,supports,Fact families exploit addition/subtraction relationships.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0006,QAZ-MATH-005,QAZ-MATH-006,supports,Fact families exploit multiplication/division relationships.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0007,QAZ-MATH-003,QAZ-MATH-007,supports,Magnitude and benchmarks support estimation.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0008,QAZ-MATH-004,QAZ-MATH-007,supports,Arithmetic structure supports estimating sums/differences.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0009,QAZ-MATH-005,QAZ-MATH-007,supports,Arithmetic structure supports estimating products/quotients.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0010,QAZ-MATH-003,QAZ-MATH-008,prerequisite_recommended,Fraction comparison depends on magnitude reasoning.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0011,QAZ-MATH-005,QAZ-MATH-008,prerequisite_recommended,Fractions are connected to division and quotient meaning.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0012,QAZ-MATH-002,QAZ-MATH-009,prerequisite_core,Decimal notation extends place-value understanding.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0013,QAZ-MATH-008,QAZ-MATH-009,supports,Fraction-decimal equivalence builds flexible rational-number representations.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0014,QAZ-MATH-008,QAZ-MATH-010,prerequisite_recommended,Percent is a denominator-100 representation and benefits from fraction understanding.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0015,QAZ-MATH-009,QAZ-MATH-010,prerequisite_recommended,Decimal notation supports percentage calculations.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0016,QAZ-MATH-008,QAZ-MATH-011,prerequisite_recommended,Ratios connect to fraction meaning.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0017,QAZ-MATH-009,QAZ-MATH-011,supports,Decimals support calculation with rates and ratios.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0018,QAZ-MATH-003,QAZ-MATH-012,prerequisite_recommended,Signed-number reasoning extends the number line and comparison.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0019,QAZ-MATH-004,QAZ-MATH-012,supports,Integer operations extend addition/subtraction structures.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0020,QAZ-MATH-005,QAZ-MATH-012,supports,Integer products and quotients extend operation meaning.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0021,QAZ-MATH-005,QAZ-MATH-013,prerequisite_recommended,Powers connect to repeated multiplication.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0022,QAZ-MATH-007,QAZ-MATH-013,supports,"Magnitude estimation helps check roots, powers, and scientific notation.",High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0023,QAZ-MATH-012,QAZ-MATH-013,supports,Signed-number understanding supports negative exponents and radicands where defined.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0024,QAZ-MATH-004,QAZ-MATH-014,prerequisite_recommended,Operational structure supports early algebraic representation.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0025,QAZ-MATH-005,QAZ-MATH-014,prerequisite_recommended,Multiplicative structure supports expressions and variables.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0026,QAZ-MATH-012,QAZ-MATH-014,supports,Signed numbers recur in algebraic expressions.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0027,QAZ-MATH-014,QAZ-MATH-015,prerequisite_core,Equivalent transformations operate on algebraic expressions.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0028,QAZ-MATH-015,QAZ-MATH-016,prerequisite_core,Equation solving relies on valid transformations.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0029,QAZ-MATH-014,QAZ-MATH-018,prerequisite_recommended,Variables and expressions provide a language for function rules.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0030,QAZ-MATH-003,QAZ-MATH-017,supports,Ordering and signed magnitude help interpret coordinate values.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0031,QAZ-MATH-012,QAZ-MATH-017,supports,Negative values are used in coordinate planes.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0032,QAZ-MATH-017,QAZ-MATH-018,prerequisite_recommended,Coordinates and graphing help represent input-output relationships.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0033,QAZ-MATH-011,QAZ-MATH-019,prerequisite_recommended,Unit rates and proportional reasoning prepare for slope/rate of change.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0034,QAZ-MATH-017,QAZ-MATH-019,prerequisite_core,Coordinate systems are needed for slope and linear graphs.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0035,QAZ-MATH-018,QAZ-MATH-019,prerequisite_recommended,Functions provide a broader setting for linear relationships.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0036,QAZ-MATH-017,QAZ-MATH-020,supports,Coordinate representations are one important form of data/relationship display.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0037,QAZ-MATH-003,QAZ-MATH-020,supports,Magnitude and scale interpretation matter when reading graphs.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0038,QAZ-MATH-007,QAZ-MATH-021,supports,Estimation and unit checks support measurement plausibility.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0039,QAZ-MATH-011,QAZ-MATH-021,supports,Conversion factors rely on multiplicative ratios.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0040,QAZ-MATH-021,QAZ-MATH-022,supports,Measurement units matter in geometric quantities.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0041,QAZ-MATH-022,QAZ-MATH-023,prerequisite_recommended,Triangle work builds on foundational geometry.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0042,QAZ-MATH-011,QAZ-MATH-023,supports,Similarity uses proportional side relationships.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0043,QAZ-MATH-023,QAZ-MATH-024,prerequisite_recommended,Right-triangle context situates the Pythagorean theorem.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0044,QAZ-MATH-022,QAZ-MATH-024,prerequisite_recommended,Area and geometric reasoning can support geometric interpretations/proofs.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0045,QAZ-MATH-023,QAZ-MATH-025,prerequisite_recommended,Triangle concepts ground initial trigonometric ratios.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0046,QAZ-MATH-024,QAZ-MATH-025,supports,Right-triangle reasoning supports trigonometric applications.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0047,QAZ-MATH-018,QAZ-MATH-025,prerequisite_recommended,Function concepts support circular trigonometric functions.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0048,QAZ-MATH-015,QAZ-MATH-026,prerequisite_recommended,Expression equivalence supports polynomial operations.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0049,QAZ-MATH-013,QAZ-MATH-026,supports,Exponent rules are used in polynomial expressions.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0050,QAZ-MATH-026,QAZ-MATH-027,prerequisite_core,Factorization structures polynomial expressions.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0051,QAZ-MATH-015,QAZ-MATH-027,prerequisite_core,Factoring is an equivalent-expression transformation.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0052,QAZ-MATH-016,QAZ-MATH-028,prerequisite_core,Systems methods use equation solving and equivalence.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0053,QAZ-MATH-019,QAZ-MATH-028,supports,Graph intersections support geometric interpretation of linear systems.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0054,QAZ-MATH-018,QAZ-MATH-029,prerequisite_recommended,Quadratics are studied as functions as well as equations.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0055,QAZ-MATH-026,QAZ-MATH-029,prerequisite_core,Quadratics are degree-two polynomials.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0056,QAZ-MATH-027,QAZ-MATH-029,supports,Factoring is one method for solving certain quadratic equations.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0057,QAZ-MATH-016,QAZ-MATH-029,prerequisite_recommended,Equation-solving fluency supports quadratic methods.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0058,QAZ-MATH-013,QAZ-MATH-030,prerequisite_recommended,Exponent knowledge grounds exponential functions.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0059,QAZ-MATH-018,QAZ-MATH-030,prerequisite_core,Exponential/logarithmic functions are function families.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0060,QAZ-MATH-019,QAZ-MATH-030,supports,Rates and graphs help compare linear and exponential change.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0061,QAZ-MATH-014,QAZ-MATH-031,prerequisite_recommended,Sequences use variables and rules.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0062,QAZ-MATH-018,QAZ-MATH-031,supports,Sequences may be represented as functions over integer indices.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0063,QAZ-MATH-013,QAZ-MATH-031,supports,Geometric sequences use powers and exponential patterns.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0064,QAZ-MATH-014,QAZ-MATH-032,supports,Variables/expressions provide symbolic language for statements.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0065,QAZ-MATH-005,QAZ-MATH-033,supports,Multiplication supports product-rule counting.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0066,QAZ-MATH-032,QAZ-MATH-033,prerequisite_recommended,Set and logic concepts support precise counting definitions.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0067,QAZ-MATH-032,QAZ-MATH-034,prerequisite_recommended,"Logic supports conditions, branching, and algorithm descriptions.",High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0068,QAZ-MATH-004,QAZ-MATH-034,supports,Arithmetic provides simple algorithmic procedures to trace.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0069,QAZ-MATH-005,QAZ-MATH-034,supports,Multiplicative algorithms provide examples of precise procedures.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0070,QAZ-MATH-034,QAZ-MATH-035,prerequisite_core,Computational thinking precedes meaningful mathematical programming.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0071,QAZ-MATH-014,QAZ-MATH-035,supports,Variables and expressions appear in mathematical code.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0072,QAZ-MATH-020,QAZ-MATH-036,supports,Data representations support data quality critique.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0073,QAZ-MATH-021,QAZ-MATH-036,supports,Units and measurement context are part of data provenance.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0074,QAZ-MATH-020,QAZ-MATH-037,prerequisite_recommended,Data displays support describing distributions.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0075,QAZ-MATH-036,QAZ-MATH-037,prerequisite_recommended,Data context supports choosing valid summaries.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0076,QAZ-MATH-007,QAZ-MATH-037,supports,Estimation and magnitude help check summaries.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0077,QAZ-MATH-032,QAZ-MATH-038,supports,Sets and logic support sample spaces and events.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0078,QAZ-MATH-033,QAZ-MATH-038,prerequisite_recommended,Counting techniques support finite probability models.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0079,QAZ-MATH-037,QAZ-MATH-038,supports,Distribution summaries connect with probabilistic models.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0080,QAZ-MATH-036,QAZ-MATH-039,prerequisite_core,Inference depends on understanding collection and quality of data.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0081,QAZ-MATH-037,QAZ-MATH-039,prerequisite_recommended,Descriptive statistics support inference.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0082,QAZ-MATH-038,QAZ-MATH-039,prerequisite_core,Statistical inference uses probability models.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0083,QAZ-MATH-017,QAZ-MATH-040,supports,Coordinates represent vector components.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0084,QAZ-MATH-013,QAZ-MATH-040,supports,Scaling and powers recur in vector/magnitude applications.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0085,QAZ-MATH-028,QAZ-MATH-041,prerequisite_recommended,Matrices provide a systematic representation of linear systems.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0086,QAZ-MATH-040,QAZ-MATH-041,prerequisite_recommended,Vectors and linear maps support matrix interpretation.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0087,QAZ-MATH-018,QAZ-MATH-042,prerequisite_core,Limits study behavior of functions.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0088,QAZ-MATH-019,QAZ-MATH-042,supports,Slope/rate ideas motivate limits and derivatives.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0089,QAZ-MATH-026,QAZ-MATH-042,supports,Algebraic functions provide common limit examples.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0090,QAZ-MATH-030,QAZ-MATH-042,supports,Exponential/log functions expand limit examples.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0091,QAZ-MATH-042,QAZ-MATH-043,prerequisite_core,Derivative definitions rely on limits.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0092,QAZ-MATH-025,QAZ-MATH-043,supports,Trigonometric derivatives require trigonometric functions.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0093,QAZ-MATH-026,QAZ-MATH-043,supports,Polynomial differentiation uses algebraic fluency.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0094,QAZ-MATH-030,QAZ-MATH-043,supports,Exponential/logarithmic functions are differentiated in calculus.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0095,QAZ-MATH-043,QAZ-MATH-044,prerequisite_recommended,Integration is linked to antiderivatives and accumulated change.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0096,QAZ-MATH-022,QAZ-MATH-044,supports,Area concepts provide one interpretation of definite integrals.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0097,QAZ-MATH-041,QAZ-MATH-045,prerequisite_recommended,Multivariable calculus commonly uses vector/matrix language.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0098,QAZ-MATH-043,QAZ-MATH-045,prerequisite_core,Partial derivatives extend differentiation to several variables.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0099,QAZ-MATH-044,QAZ-MATH-045,prerequisite_recommended,Multiple integrals extend integral ideas.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0100,QAZ-MATH-043,QAZ-MATH-046,prerequisite_core,Differential equations express derivatives of unknown functions.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0101,QAZ-MATH-044,QAZ-MATH-046,supports,Integration methods are used to solve many differential equations.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0102,QAZ-MATH-041,QAZ-MATH-046,supports,Systems of differential equations use vector/matrix forms.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0103,QAZ-MATH-032,QAZ-MATH-047,prerequisite_recommended,Logic supports the structure of valid arguments.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0104,QAZ-MATH-014,QAZ-MATH-047,supports,Symbolic expressions support formal statements and proof notation.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0105,QAZ-MATH-031,QAZ-MATH-048,supports,Sequences and recurrence provide settings for induction.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0106,QAZ-MATH-032,QAZ-MATH-048,prerequisite_recommended,Logical structure supports the base/step argument.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0107,QAZ-MATH-047,QAZ-MATH-048,prerequisite_core,Induction and counterexample construction are forms of proof reasoning.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0108,QAZ-MATH-007,QAZ-MATH-049,prerequisite_recommended,Estimation supports error magnitude and reasonableness checks.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0109,QAZ-MATH-035,QAZ-MATH-049,prerequisite_recommended,Numerical experiments commonly require programming or computation.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0110,QAZ-MATH-041,QAZ-MATH-049,supports,Numerical linear algebra is a major numerical-analysis domain.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0111,QAZ-MATH-042,QAZ-MATH-049,supports,Limits and convergence underpin many numerical methods.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0112,QAZ-MATH-019,QAZ-MATH-050,supports,Linear models provide a starting point for regression.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0113,QAZ-MATH-036,QAZ-MATH-050,prerequisite_core,Data quality and collection design are essential for fitting models.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0114,QAZ-MATH-037,QAZ-MATH-050,prerequisite_recommended,Distributional understanding supports residual/data diagnostics.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0115,QAZ-MATH-039,QAZ-MATH-050,supports,Inference connects model estimates to uncertainty.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0116,QAZ-MATH-016,QAZ-MATH-051,supports,Optimization often involves equation/inequality constraints.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0117,QAZ-MATH-019,QAZ-MATH-051,supports,Linear relationships support linear optimization models.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0118,QAZ-MATH-041,QAZ-MATH-051,supports,Matrices encode many optimization problems.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0119,QAZ-MATH-043,QAZ-MATH-051,prerequisite_recommended,Derivatives support continuous optimization.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0120,QAZ-MATH-041,QAZ-MATH-052,prerequisite_core,Eigen concepts are defined for linear transformations/matrices.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0121,QAZ-MATH-047,QAZ-MATH-052,supports,Proof helps establish matrix/eigenvalue properties.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0122,QAZ-MATH-042,QAZ-MATH-053,prerequisite_core,Analysis formalizes limits and continuity.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0123,QAZ-MATH-043,QAZ-MATH-053,prerequisite_recommended,Differentiability is developed rigorously in analysis.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0124,QAZ-MATH-044,QAZ-MATH-053,prerequisite_recommended,Integration and convergence recur in analysis.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0125,QAZ-MATH-047,QAZ-MATH-053,prerequisite_core,Proof skills are needed for rigorous analysis.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0126,QAZ-MATH-032,QAZ-MATH-054,supports,Logic supports formal algebraic definitions and axioms.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0127,QAZ-MATH-047,QAZ-MATH-054,prerequisite_core,Abstract algebra is proof-intensive.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0128,QAZ-MATH-048,QAZ-MATH-054,supports,Counterexamples and induction are common algebraic reasoning tools.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0129,QAZ-MATH-032,QAZ-MATH-055,supports,Set and logic concepts clarify graph definitions and properties.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0130,QAZ-MATH-033,QAZ-MATH-055,supports,Combinatorics connects strongly with graph theory.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0131,QAZ-MATH-034,QAZ-MATH-055,supports,Graph algorithms are a computational graph-theory application.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0132,QAZ-MATH-025,QAZ-MATH-056,supports,Periodic functions and trigonometry are central examples in Fourier analysis.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0133,QAZ-MATH-041,QAZ-MATH-056,supports,Finite transforms and signal computations use linear algebra.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0134,QAZ-MATH-049,QAZ-MATH-056,prerequisite_recommended,Practical signal processing requires numerical error awareness.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0135,QAZ-MATH-053,QAZ-MATH-056,prerequisite_recommended,Advanced Fourier analysis uses analytic foundations.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0136,QAZ-MATH-021,QAZ-MATH-057,prerequisite_core,Measurement uncertainty requires units and measured quantities.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0137,QAZ-MATH-036,QAZ-MATH-057,prerequisite_recommended,Data provenance and quality matter for calibration and measurement.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0138,QAZ-MATH-037,QAZ-MATH-057,supports,Repeated measurements use statistical summaries.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0139,QAZ-MATH-039,QAZ-MATH-057,supports,Uncertainty estimates connect measurement to statistical inference.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0140,QAZ-MATH-049,QAZ-MATH-057,supports,Numerical error and measured uncertainty are distinct but related.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0141,QAZ-MATH-036,QAZ-MATH-058,prerequisite_core,Spectral analysis requires awareness of data quality and instrument outputs.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0142,QAZ-MATH-049,QAZ-MATH-058,prerequisite_recommended,Spectral algorithms require numerical validation and error awareness.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0143,QAZ-MATH-050,QAZ-MATH-058,supports,Calibration and peak models may use regression/fitting.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0144,QAZ-MATH-056,QAZ-MATH-058,supports,Signal-processing methods may be useful for spectral data depending on instrument and task.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0145,QAZ-MATH-057,QAZ-MATH-058,prerequisite_recommended,Calibration and uncertainty are critical for quantitative spectral interpretation.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0146,QAZ-MATH-011,QAZ-MATH-059,supports,Proportional relationships support many first models.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0147,QAZ-MATH-021,QAZ-MATH-059,supports,Units and dimensions help make models coherent.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0148,QAZ-MATH-018,QAZ-MATH-059,supports,Functions express model relationships.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0149,QAZ-MATH-020,QAZ-MATH-059,supports,Graphs and tables aid model communication.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0150,QAZ-MATH-036,QAZ-MATH-059,supports,Data provenance is essential when models are fit to evidence.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0151,QAZ-MATH-050,QAZ-MATH-059,supports,Regression is one route for data-calibrated models.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0152,QAZ-MATH-034,QAZ-MATH-060,prerequisite_core,Reproducible workflows need algorithmic and computational foundations.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0153,QAZ-MATH-035,QAZ-MATH-060,prerequisite_core,Programming enables scriptable/reproducible computations.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0154,QAZ-MATH-036,QAZ-MATH-060,supports,Reproducibility requires documented data provenance.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0155,QAZ-MATH-049,QAZ-MATH-060,supports,Numerical method and precision choices must be recorded.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0156,QAZ-MATH-013,QAZ-MATH-061,supports,Powers and divisibility connect in number-theory examples.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0157,QAZ-MATH-032,QAZ-MATH-061,supports,Logic supports number-theoretic definitions/propositions.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0158,QAZ-MATH-047,QAZ-MATH-061,prerequisite_recommended,Number theory at advanced levels requires proof.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0159,QAZ-MATH-038,QAZ-MATH-062,prerequisite_core,Stochastic processes build on probability models.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0160,QAZ-MATH-039,QAZ-MATH-062,supports,Inference and uncertainty help evaluate stochastic models.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0161,QAZ-MATH-043,QAZ-MATH-062,supports,Some continuous-time stochastic models use calculus.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0162,QAZ-MATH-003,QAZ-MATH-063,supports,Magnitude and ordering support understanding number-system extensions.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0163,QAZ-MATH-008,QAZ-MATH-063,supports,Fractions help define rational numbers.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0164,QAZ-MATH-012,QAZ-MATH-063,supports,Integers form part of the number-system hierarchy.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0165,QAZ-MATH-013,QAZ-MATH-063,supports,Roots and equations motivate real/complex number extensions.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0166,QAZ-MATH-006,QAZ-MATH-007,method_supports,Flexible fact recall makes estimation and checking more efficient.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0167,QAZ-MATH-007,QAZ-MATH-059,method_supports,Reasonableness checks help validate a model output.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0168,QAZ-MATH-047,QAZ-MATH-059,supports,Formal reasoning clarifies assumptions and the validity of model derivations.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
QAZ-EDGE-0169,QAZ-MATH-060,QAZ-MATH-058,supports,Reproducible scripts and recorded tools improve spectral data analysis traceability.,High — broad progression,Proposed QAZ edge; validate against course/syllabus context,R1; R2; R3
```

---

## Part 7 — Calculation Method Registry

**Consolidated from:** `Project_QAZ_Math_Calculation_Method_Registry_v1.csv`

The complete source registry is preserved below as CSV so the exact field schema and each record can be copied into a spreadsheet or database.

```csv
method_id,canonical_name,method_type,problem_family,preconditions,potential_advantage,limitations_and_failure_modes,verification_strategy,linked_concept_ids_semicolon_delimited,evidence_status
QAZ-METHOD-001,Place-value decomposition,mental/written,"Addition, subtraction, and multiplication by parts",Place-value understanding; manage carries explicitly.,Makes value contributions visible and supports flexible regrouping.,Can create many partial sums if the number is large or strategy is poorly chosen.,Recombine parts; use inverse/estimate.,QAZ-MATH-002;QAZ-MATH-004;QAZ-MATH-005,Established method; comparative speed not universal
QAZ-METHOD-002,Compensation and adjustment,mental,Near-round numbers and convenient sums/products,Choose an adjustment that preserves equivalence.,Reduces computation for values close to a benchmark.,Adjustment errors can offset the original saving.,Reverse adjustment; independent estimate.,QAZ-MATH-004;QAZ-MATH-005;QAZ-MATH-007,Established strategy; input-dependent
QAZ-METHOD-003,Compatible numbers,mental,"Division, fractions, estimation",Identify values whose operation is easier but still relevant.,Reduces mental load and yields useful estimates.,A convenient estimate is not necessarily the exact answer.,Label approximation; check with bounds.,QAZ-MATH-003;QAZ-MATH-007;QAZ-MATH-008,Established strategy
QAZ-METHOD-004,Front-end estimation and bounds,mental/applied,"Estimates, plausibility checks, rough comparisons",Know requested precision and magnitude.,Rapidly rejects implausible answers and controls precision.,Cannot replace an exact calculation where exactness is required.,Compare lower/upper bounds or an exact baseline.,QAZ-MATH-003;QAZ-MATH-007;QAZ-MATH-049,Established strategy
QAZ-METHOD-005,Inverse-operation check,mental/written,Arithmetic and equation solutions,Operation inverses apply; account for domain/rounding.,Catches many errors with little extra work.,Can fail to detect two mutually consistent mistakes or poorly conditioned numeric error.,Substitute back and use a second check when stakes warrant.,QAZ-MATH-006;QAZ-MATH-016;QAZ-MATH-028,Established verification method
QAZ-METHOD-006,Distributive-property expansion or factoring,symbolic,"Arithmetic shortcuts, algebra, polynomial manipulation",Distributive law and expression equivalence.,Reveals common factors or converts a product into manageable parts.,Incorrect signs/factors invalidate the result.,Expand a factorization or factor an expansion.,QAZ-MATH-015;QAZ-MATH-026;QAZ-MATH-027,Established method
QAZ-METHOD-007,Fraction benchmark and cancellation,mental/symbolic,Fraction comparison and multiplication,Identify common factors and keep numerator/denominator nonzero restrictions.,Can reduce arithmetic before multiplication and make comparisons easier.,Invalid cancellation across sums or cancellation of zero is not allowed.,Rewrite as equivalent fractions; multiply back.,QAZ-MATH-008;QAZ-MATH-015,Established method; teach validity conditions
QAZ-METHOD-008,Unit-rate / ratio-table scaling,mental/written,"Rates, proportional reasoning, scaling",Relationship is proportional or a valid ratio is specified.,Makes scale factors explicit and supports transfer across units.,Misapplied when a relationship is not proportional.,Check invariance of ratio and units.,QAZ-MATH-011;QAZ-MATH-021,Established method
QAZ-METHOD-009,Percent multiplier method,mental/symbolic,"Percentage increase/decrease, compound changes",Apply multiplier to the correct starting base.,Combines repeated percentage changes cleanly.,Sequential changes usually cannot be added as simple percentages.,Compute a small test case and compare with original base.,QAZ-MATH-010;QAZ-MATH-030,Established method
QAZ-METHOD-010,Difference of squares,symbolic,"Factoring, selected products, quadratic expressions",Expression has form a²-b² over an appropriate number system.,Reveals factors and may simplify mental products.,Not the same as a²+b² in ordinary real factorization.,Expand (a-b)(a+b).,QAZ-MATH-026;QAZ-MATH-027;QAZ-MATH-029,Established identity
QAZ-METHOD-011,Completing the square,symbolic,Quadratic equations and vertex form,Quadratic coefficient handled correctly; fraction arithmetic may be needed.,"Connects roots, vertex, and geometry; derives quadratic formula.",Can be longer than factoring for some simple cases.,Expand completed form and compare coefficients.,QAZ-MATH-027;QAZ-MATH-029,Established method; no universal speed claim
QAZ-METHOD-012,Graph intersection for linear systems,graphical,Two-variable linear systems,Axes and scales are chosen appropriately; exactness requirements known.,Shows solution geometry and inconsistent/dependent cases visually.,Graph reading may be approximate; parallel lines may be hard to distinguish.,Substitute candidate into both equations or solve algebraically.,QAZ-MATH-017;QAZ-MATH-019;QAZ-MATH-028,Established method; approximate unless exact intersection derived
QAZ-METHOD-013,Dimensional analysis,symbolic/applied,"Unit conversion, physics, engineering, science",Units and relationship among quantities are known.,Detects unit mismatch and reduces conversion errors.,Dimensional consistency alone does not prove an equation physically correct.,Track units algebraically and compare dimensions of both sides.,QAZ-MATH-021;QAZ-MATH-057;QAZ-MATH-059,Established method
QAZ-METHOD-014,Logarithm laws and inverse transformation,symbolic,Exponential equations and multiplicative scales,Positive-domain conditions and base restrictions are respected.,Converts some exponential relationships into algebraically tractable forms.,Domain errors or invalid log-of-sum rules produce incorrect results.,Substitute into original equation and state domain.,QAZ-MATH-013;QAZ-MATH-030,Established method
QAZ-METHOD-015,Recurrence iteration and closed-form comparison,symbolic/computational,"Sequences, recurrence, repeated processes",Recurrence is well-defined with initial conditions.,Iteration handles local dependence; closed form can enable direct evaluation.,Iteration cost can grow; closed form may be difficult or nonexistent in useful form.,Compare initial terms by both methods; prove equivalence if claimed.,QAZ-MATH-031;QAZ-MATH-034;QAZ-MATH-035,Established approach; problem-dependent
QAZ-METHOD-016,Mathematical induction,proof,Statements over natural-number-indexed structures,Base case and inductive step match the exact proposition.,Proves entire infinite families of statements when applicable.,A pattern of examples is not induction; missing hypotheses break the proof.,"Review base case, induction hypothesis, and implication to next case.",QAZ-MATH-047;QAZ-MATH-048,Established proof method
QAZ-METHOD-017,Bisection root finding,numerical,Roots of continuous functions,A sign-changing bracket and continuity assumptions guarantee a root in interval.,Robust and easy to bound; interval shrinks predictably.,Convergence is usually slower than well-behaved Newton methods; may miss even-multiplicity roots absent sign change.,Check final bracket width and residual.,QAZ-MATH-034;QAZ-MATH-049;QAZ-MATH-060,Established numerical algorithm
QAZ-METHOD-018,Newton–Raphson iteration,numerical,Root finding and nonlinear equations,Differentiable function and suitable starting value; derivative not near zero.,Often converges rapidly near a simple root.,"Can diverge, cycle, or move to an unintended root; no global guarantee in general.","Check residual, convergence history, and compare with bracketing method.",QAZ-MATH-035;QAZ-MATH-043;QAZ-MATH-049,Established algorithm; conditional convergence
QAZ-METHOD-019,Least-squares fitting with residual diagnostics,statistical/numerical,"Calibration curves, regression, data modeling",Model form and error assumptions are justified for intended use.,Estimates model parameters from multiple observations and quantifies fit.,Good fit does not prove causality or guarantee extrapolation; outliers can dominate.,"Inspect residuals, assumptions, validation data, and uncertainty.",QAZ-MATH-039;QAZ-MATH-050;QAZ-MATH-057;QAZ-MATH-058,Established method; model assumptions must be recorded
QAZ-METHOD-020,LU/QR factorization for linear systems,numerical linear algebra,"Repeated linear systems, least squares, matrix computations",Matrix and algorithm preconditions; pivoting/conditioning considered.,Reuse factorizations for multiple right-hand sides; QR is often preferable for least squares stability.,Naive methods can be unstable or fail for singular/ill-conditioned systems.,Check residual and conditioning; use appropriate pivoting/stable routines.,QAZ-MATH-041;QAZ-MATH-049;QAZ-MATH-052,Established algorithms; selection is problem-dependent
QAZ-METHOD-021,Fast Fourier transform (FFT),computational,Discrete Fourier transforms and signal analysis,Data length/algorithm/normalization and sampling assumptions are known.,Computes a discrete Fourier transform much more efficiently than the direct algorithm for appropriate sizes.,"Does not fix aliasing, poor sampling, leakage, or incorrect interpretation.","Test on known signals; state sampling rate, normalization, and windowing.",QAZ-MATH-025;QAZ-MATH-056;QAZ-MATH-058;QAZ-MATH-060,Established algorithm family
QAZ-METHOD-022,Monte Carlo estimation,computational/statistical,"Complex expectations, uncertainty propagation, simulation",Probability model is appropriate; sampling and error estimates are specified.,Handles high-dimensional or complicated models when analytic solutions are difficult.,Finite-sample error; biased model or bad random sampling contaminates results.,Repeat with different seeds/sample sizes; estimate Monte Carlo error.,QAZ-MATH-038;QAZ-MATH-039;QAZ-MATH-049;QAZ-MATH-060,Established method; error must be reported
QAZ-METHOD-023,Adaptive numerical integration,numerical,Definite integrals when closed forms are unavailable or inconvenient,Integrand behavior and convergence criteria are addressed.,Allocates work where estimated local error is high.,"May struggle with discontinuities, singularities, or oscillation without suitable handling.",Tighten tolerances and compare with an independent method.,QAZ-MATH-044;QAZ-MATH-049;QAZ-MATH-060,Established algorithm family
QAZ-METHOD-024,Computer algebra system (CAS) with independent checks,symbolic/computational,"Algebra, calculus, symbolic transforms","Software semantics, assumptions, domains, and version recorded.",Performs large symbolic transformations and exploratory calculations.,"A plausible output may hide assumptions, branch choices, or unsupported steps.","Substitute results, inspect domain, compare with manual derivation or trusted software.",QAZ-MATH-015;QAZ-MATH-026;QAZ-MATH-043;QAZ-MATH-053,Tool-assisted method; not a substitute for understanding
QAZ-METHOD-025,Formal proof assistant / proof checking,formal computational proof,Formalized definitions and theorem statements,Theory library and formalization faithfully represent the intended theorem.,Checks each inference against formal rules and can improve reproducibility.,A proof of a mis-specified theorem does not establish the intended claim; formalization can be hard.,"Independent review of statement, definitions, dependencies, and checked proof artifact.",QAZ-MATH-032;QAZ-MATH-047;QAZ-MATH-048;QAZ-MATH-060,Established research tool class; frontier remains active
QAZ-METHOD-026,Uncertainty propagation,statistical/numerical,"Measurement, calibration, derived scientific quantities",Input uncertainties and their dependence/distribution are represented appropriately.,Connects uncertain inputs to uncertainty in derived outputs.,Linear approximations can fail for strong nonlinearity or non-Gaussian distributions.,Check assumptions; compare analytic propagation with simulation when feasible.,QAZ-MATH-039;QAZ-MATH-049;QAZ-MATH-057,Established method family
QAZ-METHOD-027,Signal preprocessing and peak detection,computational/data analysis,Spectral and time-series data,"Instrument context, sampling, baseline, noise, and peak definitions are understood.",Helps locate candidate features and standardize repeatable analysis.,Over-smoothing or threshold choices can erase/introduce peaks.,"Use reference samples, parameter sensitivity checks, and visual/raw-data comparison.",QAZ-MATH-036;QAZ-MATH-056;QAZ-MATH-058,Established methods; algorithm depends on instrument/data
QAZ-METHOD-028,Dimensional and order-of-magnitude check,mental/applied,"Scientific equations, engineering estimates, model audits",Relevant units and scale estimates known.,Quickly detects impossible units or magnitudes.,Cannot prove detailed correctness or validate a physical model alone.,Compare dimensions and independent physical bounds.,QAZ-MATH-007;QAZ-MATH-021;QAZ-MATH-059,Established method
```

---

## Part 8 — Research Frontier Registry

**Consolidated from:** `Project_QAZ_Math_Research_Frontier_Registry_v1.csv`

The complete source registry is preserved below as CSV so the exact field schema and each record can be copied into a spreadsheet or database.

```csv
frontier_id,topic,maturity_classification,connected_domains,questions_or_subareas,quality_control_rule,starting_reference_name,source_url,catalog_status
QAZ-FR-001,AI-assisted conjecture generation,Active research interface,Discrete mathematics; number theory; algebra; combinatorics,Candidate discovery; pattern mining; human-generated conjectures; reproducible tests,A generated pattern remains a conjecture until proved or refuted; benchmark against known results and record failed attempts.,NSF AI/formal methods/mathematical reasoning program,https://www.nsf.gov/funding/opportunities/aiming-artificial-intelligence-formal-methods-mathematical/506242/nsf24-554/solicitation?WT_mc_ev=click,Active field; not a standalone course by default
QAZ-FR-002,Formal proof verification and interactive theorem proving,Active research interface,Logic; foundations; algebra; analysis; computer science,Machine-checkable proofs; proof assistants; verified mathematics,"Verify statement definitions and library dependencies, not only whether a proof checker accepts a script.",NSF AIMing program,https://www.nsf.gov/funding/opportunities/aiming-artificial-intelligence-formal-methods-mathematical/506242/nsf24-554/solicitation?WT_mc_ev=click,Active research and tool development
QAZ-FR-003,AI for mathematical reasoning,Active research interface,Logic; algorithms; proof; optimization,Reasoning systems; proof search; verified agents; uncertainty in generated reasoning,Separate benchmark performance from correctness guarantees; preserve exact problem statements and reproducible evaluation.,NSF AIMing program,https://www.nsf.gov/funding/opportunities/aiming-artificial-intelligence-formal-methods-mathematical/506242/nsf24-554/solicitation?WT_mc_ev=click,Active research field
QAZ-FR-004,Numerical analysis for modern scientific computing,Established field with active research,Analysis; linear algebra; differential equations,Stability; conditioning; efficient solvers; error bounds; reproducibility,Report numerical error and conditioning; distinguish algorithmic error from uncertainty in input data.,MAA CUPM course reports,https://maa.org/resource/cupm-guide/,Established discipline; active subfields
QAZ-FR-005,Mathematical foundations of machine learning,Active interdisciplinary field,Linear algebra; probability; statistics; optimization; analysis,Generalization; high-dimensional statistics; optimization; learning theory,Do not equate empirical model performance with theoretical guarantee; record data and distribution assumptions.,"MAA CUPM program reports (data science, computational science)",https://maa.org/resource/cupm-guide/,Active interdisciplinary field
QAZ-FR-006,Optimization at scale and nonsmooth/nonconvex problems,Active research field,Analysis; linear algebra; algorithms; probability,Large-scale optimization; constrained methods; robust and stochastic optimization,"Record objective, constraints, convergence conditions, local/global guarantee, and sensitivity.",MAA CUPM course/program reports,https://maa.org/resource/cupm-guide/,Established field with active research
QAZ-FR-007,Uncertainty quantification and inverse problems,Active interdisciplinary field,Probability; statistics; numerical analysis; differential equations,Infer hidden quantities from indirect/noisy observations; propagate uncertainty,Test identifiability and sensitivity; multiple models may explain observations.,NIST measurement uncertainty,https://www.nist.gov/itl/sed/topic-areas/measurement-uncertainty,Active interdisciplinary field
QAZ-FR-008,Scientific machine learning and physics-informed models,Emerging/active interface,Differential equations; numerical analysis; statistics; optimization,Integrate data-driven models with physical or mathematical structure,Validate outside training data and test whether embedded assumptions are appropriate.,MAA applied/interdisciplinary curriculum scope,https://maa.org/resource/cupm-guide/,Emerging/active interface
QAZ-FR-009,Quantum information and quantum computation mathematics,Active interdisciplinary field,Linear algebra; probability; complex numbers; information theory,"Vector spaces, operators, probability, algorithms, error correction",Separate idealized mathematical model from hardware noise and implementation constraints.,NSF mathematical-sciences/AI research landscape starting point,https://www.nsf.gov/funding/opportunities/aiming-artificial-intelligence-formal-methods-mathematical/506242/nsf24-554/solicitation?WT_mc_ev=click,Advanced pathway
QAZ-FR-010,Topological data analysis and computational topology,Active interdisciplinary field,Topology; linear algebra; algorithms; statistics,Study shape/connectivity of complex data across scales,"Document filtration, parameters, data preprocessing, and stability limitations.",MAA topology and data-science curriculum areas,https://maa.org/resource/cupm-guide/,Advanced interdisciplinary field
QAZ-FR-011,Mathematical biology and ecological modeling,Active interdisciplinary field,Differential equations; probability; statistics; optimization,Population dynamics; networks; stochastic biology; parameter fitting,Validate biological assumptions and report parameter uncertainty; fit alone is not biological confirmation.,MAA mathematical biology program report,https://maa.org/resource/cupm-guide/,Established interdisciplinary field
QAZ-FR-012,Network science and graph dynamics,Active interdisciplinary field,Graph theory; probability; statistics; differential equations,"Large networks, temporal networks, spreading processes, network inference","Check network sampling bias, edge definitions, direction, and dynamic assumptions.","MAA discrete mathematics, combinatorics, applied mathematics reports",https://maa.org/resource/cupm-guide/,Established/active interdisciplinary field
QAZ-FR-013,Spectral data and inverse-problem methods,Established applied field with active methods,Signal processing; statistics; numerical analysis; measurement science,Calibration; peak fitting; deconvolution; spectral unmixing; inverse inference,"Instrument modalities differ; preserve calibration, resolution, baseline, detection limits, and uncertainty.",NIST measurement uncertainty,https://www.nist.gov/itl/sed/topic-areas/measurement-uncertainty,Cross-disciplinary application
QAZ-FR-014,Probabilistic programming and simulation-based inference,Active research interface,Probability; statistics; algorithms; scientific computing,Inference when likelihoods or exact integration are difficult,"Test convergence, identifiability, prior sensitivity, sampling diagnostics, and reproducibility.","MAA probability/stochastic processes, statistics and computational science reports",https://maa.org/resource/cupm-guide/,Active research interface
QAZ-FR-015,Mathematics for climate and complex environmental systems,Active interdisciplinary field,Differential equations; statistics; numerical methods; optimization,"Coupled systems, uncertainty, data assimilation, scenario models",Keep scenario assumptions separate from prediction uncertainty; validate against observations.,MAA environmental/climate sciences program reports,https://maa.org/resource/cupm-guide/,Interdisciplinary application
QAZ-FR-016,Formal methods for computational mathematics,Active research interface,Logic; numerical methods; algorithms; software engineering,"Verified algorithms, interval arithmetic, proof-carrying computations",A verified program is only as meaningful as its specification and numeric assumptions.,NSF AIMing program,https://www.nsf.gov/funding/opportunities/aiming-artificial-intelligence-formal-methods-mathematical/506242/nsf24-554/solicitation?WT_mc_ev=click,Active research interface
QAZ-FR-017,High-dimensional statistics and uncertainty,Active research field,Linear algebra; probability; statistics; optimization,"Inference with many variables, regularization, robust statistics","Track sample size, dependence assumptions, multiple comparisons, and out-of-sample performance.",MAA applied statistics and data science reports,https://maa.org/resource/cupm-guide/,Active field
QAZ-FR-018,Mathematical foundations of privacy-preserving computation,Active interdisciplinary field,Probability; optimization; discrete mathematics; algorithms,Privacy-preserving statistics and computation,State threat model and guarantee parameters; do not market a technical guarantee without assumptions.,"MAA discrete mathematics, statistics and computational sciences reports",https://maa.org/resource/cupm-guide/,Interdisciplinary field
QAZ-FR-019,Category theory and structural mathematics,Established advanced field with continuing developments,Abstract algebra; logic; topology; foundations,Unifying structures and structure-preserving mappings across fields,Do not teach abstraction without concrete examples and clear prerequisites.,MAA abstract algebra/topology curriculum areas,https://maa.org/resource/cupm-guide/,Advanced mathematical field
QAZ-FR-020,Open-problem register with verified status,QAZ governance infrastructure,Depends on problem domain,"Track precisely stated problems, known partial results, sources, and status dates",Never label a problem open from a secondary unsourced claim; check primary sources and scope/definitions.,QAZ proposed quality-control protocol,https://www.oecd.org/en/publications/pisa-2022-assessment-and-analytical-framework_dfe0bf9c-en/full-report/component-3.html,Governance record; each problem requires independent source verification
```

---

## Part 9 — Architecture Validation Manifest

**Consolidated from:** `Project_QAZ_Math_Architecture_Manifest_v1.json`

```json
{
  "project": "Bishop: Project QAZ",
  "package_version": "1.0",
  "date": "2026-10-27",
  "status": "Prototype for review; proposed relationships are not universally validated prerequisites",
  "artifacts": [
    {
      "file": "Project_QAZ_Mathematical_Knowledge_Architecture_v1.md",
      "type": "architecture_document",
      "records": null
    },
    {
      "file": "Project_QAZ_Math_Concept_Node_Registry_v1.csv",
      "type": "concept_node_registry_csv",
      "records": 63
    },
    {
      "file": "Project_QAZ_Math_Prerequisite_and_Relationship_Edges_v1.csv",
      "type": "relationship_edge_registry_csv",
      "records": 169
    },
    {
      "file": "Project_QAZ_Math_Calculation_Method_Registry_v1.csv",
      "type": "calculation_method_registry_csv",
      "records": 28
    },
    {
      "file": "Project_QAZ_Math_Research_Frontier_Registry_v1.csv",
      "type": "research_frontier_registry_csv",
      "records": 20
    }
  ],
  "validation": {
    "concept_ids_unique": true,
    "edge_ids_unique": true,
    "edge_references_valid": true,
    "no_self_edges": true,
    "prerequisite_graph_acyclic": true,
    "method_ids_unique": true,
    "frontier_ids_unique": true
  }
}
```

---

## Compilation record and integrity checks

This file consolidates the nine unique source artifacts listed above. Registry counts reported here come from the actual CSV source files read at compilation time. Source SHA-256 hashes are provided to help identify the exact source versions used. This final file has its own new checksum and is not identical byte-for-byte to any source file because the document has been composed, the Markdown heading levels nested, and registry formats wrapped in code fences.

### Recommended next revision

1. Create a global course/curriculum crosswalk that maps official course titles and learning outcomes to `concept_id` values.
2. Add evidence-backed provenance fields for every course mapping and every prerequisite relationship that may affect learner progression.
3. Extend the assessment registry so conceptual understanding, procedural fluency, strategy selection, reasoning/proof, modeling, transfer, and retention are recorded separately.
4. Run fair, reproducible comparisons of calculation methods with defined task families, accuracy checks, and delayed-retention measures.
5. Review the source URLs, publication dates, and research-frontier maturity labels on a recurring schedule.

**Canonical working filename:** `Project_QAZ_Mathematics_Master_Compendium_All_Files_v1.md`
