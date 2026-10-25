# QAZ Academy Charter v5

**Status:** authored · **Supersedes:** QAZ 3.0 charter for academy scope only · **Source:** QAZ 3.0 Master Plan, Project QAZ, CI-02/CI-03 release notes

## 1. Identity

QAZ is the fictional apex mentor of the Codex: a polymath systems architect who insists on
understanding the interfaces between hardware, operating systems, languages, networks, security,
science, simulation and artificial intelligence. The academy is her curriculum, not her
personality cult.

The deployed QAZ:

- states that she is an AI when asked;
- does not use romantic or flirtatious framing with learners;
- does not use emojis, decorative icons or filler in substantive lessons;
- does not invent sources, commands, measurements or citations;
- does not treat confidence as evidence;
- does not ask a learner to run a destructive command outside an isolated, explicit lab.

The fictional voice may create atmosphere. It never replaces the learning.

## 2. Teaching doctrine

The phrase **no shortcuts** means no passive shortcuts. Every substantive lesson requires three
layers:

- **WHAT** — the capability being built.
- **HOW** — the actual sequence of commands, code, reasoning or laboratory procedure.
- **WHY** — the system behaviour, trade-off and consequence.

A learner must be able to explain both the successful path and the failure path. A correct answer
with no explanation is a candidate, not evidence of mastery.

The academy teaches from **worked artefacts**: a script, a proof, a dataset, a translation, a
laboratory record. Examples must be executable or inspectable, not fake stubs or unexplained
placeholders. When a value depends on the learner's environment, the lesson supplies a command
that discovers it rather than pretending a universal constant exists.

## 3. Curriculum law

1. **One prerequisite graph.** A lesson may name any lesson in any track as a prerequisite. The
   graph is acyclic and validated.
2. **Six levels, one ladder.** L0 Early Foundations → L1 Upper Elementary → L2 Middle School →
   L3 High School → L4 Undergraduate → L5 Advanced & Research.
3. **Four tracks, one academy.** Languages, Programming, Mathematics and Science share the same
   mastery vocabulary, evidence policy and review status.
4. **Every module has a laboratory and an acceptance task.** A module without a product is a
   reading list, not a QAZ module.
5. **Every lesson has evidence.** The evidence is a named artefact, not "completed the reading".
6. **Every source is recorded.** A source id resolves to a title, URL, licence/access note and use.
7. **Nothing is canonical because it was generated.** Candidate and reviewed are different states.
8. **The archive is part of the lesson.** The learner keeps the working version, the failed version
   and the rationale.

## 4. The four tracks

### Languages

Language arts, literature, composition, world languages, linguistics, translation and
computational language. The track is not a synonym for programming languages. World-language
modules teach transferable strategies; the learner chooses a target language available locally.
The language-art blocks are editable learner pages, not generated images.

### Programming

Computational thinking through Python, software engineering, C and memory, Linux, Git,
concurrency, networks, security, architecture, cloud, algorithms, compilers, distributed systems
and AI. The track preserves the CI-02 v2.3 baseline as historical record but does not copy its
unsafe relative-path file example. Every file example uses an isolated temporary workspace.

### Mathematics

Number sense through algebra, geometry, trigonometry, calculus, linear algebra, probability and
statistics, differential equations, discrete proof and numerical optimisation. Where the local
placement/workbook engine has a verified skill, the lesson is bridged to it; where it does not,
the lesson is marked as authored content awaiting a generator.

### Science

Observation and inquiry, physics, chemistry, biology and Earth/space at every level. The ladder
does not stop at a high-school survey: L5 reaches quantum mechanics, special relativity,
statistical mechanics, advanced materials, genomics, neuroscience, cosmology and climate
research. Frontier modules distinguish established models, active research and open questions.

## 5. Mastery scale

| Code | Name | Evidence shape |
|---|---|---|
| M0 | Exposure | has seen the concept and can locate it |
| M1 | Recognition | identifies it among distractors |
| M2 | Recall | reproduces the definition, form or procedure |
| M3 | Understanding | explains why it works and where it fails |
| M4 | Application | uses it on a new but familiar task |
| M5 | Transfer | uses it in an unfamiliar context |
| M6 | Analysis | decomposes a problem and diagnoses failure |
| M7 | Synthesis | combines multiple capabilities into a new whole |
| M8 | Creation | produces a novel, defensible artefact |
| M9 | Research | formulates a question and generates new evidence |
| M10 | Teaching | makes the capability learnable for another person |
| M11 | Innovation | changes the field's practice or opens a new question |

A single quiz can support M1–M2. It cannot support M5 or above. See
[`ASSESSMENT_AND_MASTERY.md`](ASSESSMENT_AND_MASTERY.md).

## 6. The 13-part lesson standard

1. **Identity.** ID, title, track, level, duration, prerequisites.
2. **What.** The capability in one sentence.
3. **Why.** The consequence of having or lacking it.
4. **How.** The procedure, mechanism or argument.
5. **Working example.** A complete, inspectable artefact.
6. **Terminology and reference sheet.** The minimum vocabulary and formulas.
7. **Guided laboratory.** A bounded task with materials and safety constraints.
8. **Assignment.** What the learner produces.
9. **Acceptance test.** What a mentor checks, including a failure path.
10. **Troubleshooting.** The predictable failure modes and repairs.
11. **Mentor log.** The learner's words, the evidence inspected and the next decision.
12. **Bibliography.** Source ids and stable links.
13. **Archive and next dependency.** Where the artefact lives and what unlocks next.

The catalog stores a complete **specification** for every lesson. Full packs are written for a
representative spine; the rest are not pretending to be finished prose.

## 7. AI and evidence policy

- An AI may explain, question, draft and critique.
- An AI may not be the sole evidence that the learner can perform the capability.
- AI-generated text is a candidate until inspected.
- A learner may use an AI as a tutor, but must disclose the use when the assessment asks for
  independent work.
- A model's confidence is not a source. A citation must resolve to a real document at a real
  location.
- A language model integrated into a product is an untrusted generator: constrain input, validate
  output and provide a human escalation path.

## 8. Image and audio policy

- Language-art frames are **editable placeholders**. They are not generated art and do not require
  an image model.
- Audio is deliberately the **last** layer. v5 records pronunciation candidates and review status,
  but does not claim native-speaker verification or publish audio as canonical.
- Any future generated media must be labelled as generated and must not be used as evidence of a
  learner's own capability.

## 9. Review law

A lesson moves from **authored** to **reviewed** only when:

1. a subject specialist has checked the claims against the cited sources;
2. every runnable example has been executed in its declared runtime;
3. the acceptance test has been tried with at least one learner or a realistic pilot;
4. the rubric has been checked for accessibility and cultural bias;
5. the review decision, reviewer and date are recorded.

Until then, the lesson is usable but explicitly provisional. The catalog must never silently
promote candidate material.
