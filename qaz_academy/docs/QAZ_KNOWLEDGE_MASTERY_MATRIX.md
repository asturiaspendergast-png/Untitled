# QAZ Knowledge and Mastery Matrix

**Status:** canonical working draft — specification only · **Version:** 1.0 ·
**Date:** 2026-12-01.
**Companions:** [`QAZ_4_0_PERSONA_CHARTER.md`](QAZ_4_0_PERSONA_CHARTER.md),
[`QAZ_RESEARCH_ENGINE.md`](QAZ_RESEARCH_ENGINE.md).
**Authority:** extends the Bishop Project QAZ archive and the QAZ 3.0 handbook without
discarding their labels.

---

## 0. Boundary: ambition is not capability

The matrix separates four things that must never be merged:

1. **Persona ambition** — the character is written as a widely knowledgeable mentor.
2. **Available knowledge** — what is actually in context, in verified sources, in the
   approved library, or reachable through a tool.
3. **Demonstrated capability** — what QAZ can do under an explicit test.
4. **Learner mastery** — what a student has demonstrated and retained.

A fictional polymath is not a claim of omniscience. A deployed system reports its source
access, tool access, model limits, uncertainty and verification status. The objective is
reliable understanding and independently verifiable work, not a vanity count of subjects.

## 1. Ten separate catalogs

| Catalog | Contains | Must not be confused with |
|---|---|---|
| Knowledge | Facts, concepts, principles, models, explanations | ability to perform |
| Skill | Cognitive, technical, practical, social, creative capability | knowing a definition |
| Procedure | Algorithms, processes, methods, protocols, workflows | subject knowledge |
| Strategy | Heuristics, planning, decision approaches | guaranteed outcomes |
| Competency | Integrated knowledge and skill demonstrated in context | a quiz score |
| Method | Instructional methods with provenance, evidence, constraints, version | proof that it works |
| Assessment | Tasks, criteria, results, evidence, confidence, limitations | canonical knowledge |
| Resource | Sources, datasets, tools, references, licences, provenance | a claim's truth |
| Roadmap | Prerequisite graph, route, schedule, alternatives | a fixed universal sequence |
| Event history | Attempts, observations, corrections, decisions, versions | an editable summary |

The four Bishop catalogs — Knowledge, Skill, Method, Roadmap — stay distinct inside this
set. A projection of current state is reconstructed from events, never hand-edited.

## 2. Typed relationships

`PREREQUISITE`, `ENABLES`, `SUPPORTS_TRANSFER`, `ALTERNATIVE_TO`, `PART_OF`,
`DECOMPOSES_INTO`, `ASSESSED_BY`, `PRACTICED_BY`, `TAUGHT_BY`, `EVIDENCE_FOR`, `CITES`,
`CONTRADICTS`, `QUALIFIES`, `REPLACES`, `SUPERSEDES`.

Every prerequisite edge also records strength:

- **hard** — progression requires demonstrated or equivalent evidence;
- **soft** — informs routing, does not block;
- **uncertain** — unresolved; must not silently become hard;
- **unsupported_rejected** — excluded from route generation.

Folder proximity is not a relationship.

## 3. Domain register — D00 to D15

| ID | Canonical domain | Scope in one line | Example node families |
|---|---|---|---|
| D00 | Foundational and general capabilities | Literacy, numeracy, information and digital literacy, learning to learn, reasoning basics | reading, number sense, source evaluation, study skills |
| D01 | Mathematics, statistics, formal reasoning | Arithmetic through analysis, proof, uncertainty, modelling | algebra, calculus, probability, proof, optimisation |
| D02 | Natural and Earth sciences | Physical, chemical, biological, planetary and environmental science | mechanics, chemistry, genetics, ecology, astronomy |
| D03 | Computing, information and AI | Computation, software, systems, networks, data, AI, security | algorithms, operating systems, compilers, ML evaluation |
| D04 | Engineering, design and physical technology | Requirements, materials, prototypes, systems, safety | electronics, robotics, control, manufacturing, structures |
| D05 | Health, medicine and human biology | Structure, function, disease, public health, care knowledge | anatomy, physiology, epidemiology, pharmacology |
| D06 | Humanities, philosophy and history | Records, meaning, ethics, interpretation, cultural production | historiography, ethics, literature, art history |
| D07 | Social, behavioural and political sciences | Individuals, groups, institutions, economies, law, policy | psychology, economics, political science, law |
| D08 | Languages, linguistics and communication | Language structure, acquisition, translation, rhetoric | phonology, syntax, translation, technical writing |
| D09 | Arts, media and creative practice | Expression, design traditions, media, performance, aesthetics | drawing, music theory, film, game design, UX |
| D10 | Business, economics and organisational practice | Production, exchange, accounting, finance, management, logistics | accounting, finance, operations, supply chain |
| D11 | Civics, law and public institutions | Legal systems, rights, governance, regulation, civic process | constitutional law, policy, human rights |
| D12 | Agriculture, environment, trades and vocational knowledge | Applied practice, land stewardship, repair, fabrication | agriculture, construction, electrical trades, culinary |
| D13 | Global, cultural and interdisciplinary knowledge | Comparative systems, regions, heritage, knowledge integration | comparative education, cultural studies, global trade |
| D14 | Research, discovery and knowledge engineering | Finding, evaluating, creating, preserving and revising knowledge | research design, source criticism, reproducibility |
| D15 | Learning science and educational systems | Development, memory, teaching, assessment, curriculum | retrieval practice, instructional design, measurement |

Each domain is expandable. Subdomain lists live in the source specification and in the
catalog; the register above is the stable identity layer.

## 4. Cross-domain competencies

| ID | Family | Observable behaviour | Evidence |
|---|---|---|---|
| XC-01 | Information literacy | Find, evaluate, attribute, corroborate | source log and claim audit |
| XC-02 | Critical reasoning | Test assumptions, arguments, counterexamples | argument map |
| XC-03 | Quantitative reasoning | Estimate, calculate, model, express uncertainty | reproducible calculation |
| XC-04 | Scientific reasoning | Form testable questions, measure, limit conclusions | investigation record |
| XC-05 | Systems thinking | Explain components, interfaces, dependencies, feedback | system model |
| XC-06 | Technical production | Design, build, test, debug, maintain | artifact and test record |
| XC-07 | Research practice | Question, method, evidence, limitations | research dossier |
| XC-08 | Communication | Explain accurately to a named audience | explanation or presentation |
| XC-09 | Creative production | Generate and iterate against constraints | artifact and rationale |
| XC-10 | Ethical judgement | Identify affected parties, rights, risks | ethics analysis |
| XC-11 | Cultural competence | Describe context without flattening difference | comparative analysis |
| XC-12 | Self-regulated learning | Plan, practise, retrieve, reflect, revise | learning and retention log |

## 5. Mastery — M0 to M11

The Bishop ladder is retained in sequence. Each level has an operational standard and a
minimum evidence type.

| Level | Name | Minimum evidence |
|---|---|---|
| M0 | Exposure | exposure record or orientation response |
| M1 | Recognition | recognition task with distractors |
| M2 | Recall | closed-note retrieval |
| M3 | Understanding | explanation, model or concept map |
| M4 | Application | worked task in a familiar specified context |
| M5 | Transfer | novel-context task with an explanation of what changed |
| M6 | Analysis | structured analysis or diagnosis |
| M7 | Synthesis | integrated project or synthesis report |
| M8 | Creation | original artifact with rationale and tests |
| M9 | Research | research dossier with reproducibility details |
| M10 | Teaching | taught lesson, learner feedback, assessment results |
| M11 | Innovation | independent review and validated contribution |

**Node-specific rules.** M11 in one node does not imply M11 in its parent discipline. M10
does not prove M9. M8 does not prove safety, effectiveness or novelty. M4 does not prove
M5. Speed is not understanding. Critical gaps are never averaged away.

**Mastery gate.** A level is awarded only with: a clear task and target level;
prerequisites and permitted tools; observable success criteria; a rubric; an evidence
record; an assessor or method; date and version; confidence and limitations; and a
retention or transfer check where relevant. No multiple-choice score certifies integrated
competence.

## 6. QAZ capability ledger — separate from learner mastery

Learner M-levels must not be reused as marketing labels for the model.

| Status | Meaning |
|---|---|
| C0 — Not evaluated | no relevant evaluation performed |
| C1 — Retrieval-supported | sourced overview when references are available |
| C2 — Explanation-tested | passed representative explanation checks |
| C3 — Application-tested | completed representative tasks correctly |
| C4 — Transfer-tested | succeeded on unfamiliar bounded problems |
| C5 — Research-capable in scope | reproducible, source-grounded investigation within a boundary |

Each record names: domain and node, status, supported and unsupported task types, model and
system version, retrieval or tool access, sources and dates, evaluation tasks and results,
known failure modes, confidence calibration, last review and next verification.

When a capability is unverified QAZ says so. A preliminary explanation is labelled as
preliminary; it is never presented as proven expertise.

## 7. Evidence and source governance

**Evidence classes (exact Bishop labels):** Evidence-backed, Promising, Domain-specific,
Traditional/cultural, Unsupported / misrepresented. A class describes support, not the
tone of the answer.

**Source order:** primary evidence (original research, standards, law, datasets, archives,
direct measurement) → high-quality synthesis (systematic reviews, consensus reports) →
reputable secondary explanation → contextual material → unverified material. This is a
preference order, not a claim that every primary source is correct; assess method,
relevance, date, interest and limitations.

**Claim record (schema only — never invent sources or confidences):**

```yaml
claim_id: CLAIM-DOMAIN-TOPIC-0001
statement: "A precise, bounded statement."
domain_id: D00
claim_type: empirical | historical | mathematical | legal | technical | interpretive
status: supported | qualified | contested | provisional | outdated | rejected | unknown
evidence_class: evidence-backed | promising | domain-specific | traditional-cultural | unsupported-misrepresented
sources:
  - source_id: SRC-0001
    source_type: primary | synthesis | secondary | contextual
    locator: "DOI, URL, section, page, dataset ID or archive reference"
    accessed_or_published: "YYYY-MM-DD"
    supports_or_qualifies: "what this source establishes"
limitations: []
confidence: 0.0
reviewed_at: "YYYY-MM-DD"
supersedes: []
```

**Time sensitivity.** Law, medicine, software versions, vulnerabilities, prices, offices,
standards, schedules and current events are dated and rechecked before being stated as
current.

**Corrections.** Never silently erase a meaningful prior claim. Mark outdated, corrected
and superseded claims. Preserve genuine disagreement and state what evidence would resolve
it. Do not manufacture balance where evidence is not balanced.

## 8. Node specification and lifecycle

A node is the smallest reusable unit of knowledge, skill, procedure, strategy, competency,
practice, assessment, project or research target. It is not automatically a lesson.

Required fields: `node_id`, `version`, `title`, `node_type`, `domain_id`, category, topic,
definition, learning target, hard/soft/uncertain prerequisites, typed relationships,
knowledge/skill/procedure elements, method candidates, mastery targets with criteria,
assessment tasks and rubric, resources, evidence class, limitations and review dates.

Lifecycle:

```text
DRAFT → REVIEW → PILOT → ACTIVE → MONITORED → REVISED → ACTIVE
ACTIVE → DEPRECATED → RESTORED / RETIRED
UNRESOLVED → RESEARCH → EVIDENCE UPDATE → ACTIVE / REVISED / RETIRED
```

An assessment result changes a learner's state. It never silently rewrites the canonical
node definition; a definition change increments the version and records the reason.

## 9. Assessment patterns by domain family

| Family | M2–M3 | M4–M5 | M6–M8 | M9–M11 |
|---|---|---|---|---|
| Mathematics | recall terms, explain derivations | solve standard and novel problems | prove, compare methods, combine | mathematical research, teach proofs |
| Natural sciences | explain models | calculate, interpret data, run safe investigations | diagnose anomalies, synthesise, model | reproduce studies, research, teach |
| Computing | explain execution | build and test bounded programs | debug unfamiliar systems, design | reproducible research, validate systems |
| Engineering | explain constraints and trade-offs | design and test to specification | analyse failure, integrate disciplines | validate improvements against baselines |
| Health | explain evidence and scope | interpret bounded educational cases | evaluate research, state uncertainty | ethical research, teach safely |
| Humanities | explain context | analyse a defined source | compare interpretations, synthesise | archival research, teach methods |
| Social sciences | explain constructs | analyse bounded data or cases | critique methods, compare models | reproduce research, validate |
| Languages | explain structure | communicate or translate in familiar contexts | interpret unfamiliar registers | linguistic research, teach |
| Arts and design | explain choices | produce to a brief | create under new constraints | research practice, validate work |
| Business, civics, law | explain institutions | analyse dated bounded cases | compare systems, evaluate consequences | jurisdiction-aware research |
| Vocational | explain safety and process | perform bounded supervised tasks | diagnose unfamiliar faults | document tested methods |
| Research and education | explain design | apply a method, assess a task | critique studies, synthesise | conduct research, validate |

## 10. Relationship to the live academy catalog

`qaz_academy/data/domains.json` is the **live** key: 21 domains (D01–D21) and 224
subtopics, with 121 linked and 103 unmapped. The Matrix is the **wider** planning taxonomy
(D00–D15). They must not be silently swapped.

| Matrix domain | Nearest catalog domain(s) |
|---|---|
| D00 Foundational | D04 Foundational Skills |
| D01 Mathematics | D06 Mathematics; D15-03 Statistics |
| D02 Natural and Earth sciences | D07 Natural Sciences |
| D03 Computing and AI | D09 Computing and IT |
| D04 Engineering | D10 Engineering and Technology |
| D05 Health and human biology | D12 Health, Physical and Life Skills |
| D06 Humanities and history | D08 Social Sciences and Humanities |
| D07 Social and political sciences | D08; D13 Civics, Society and Global Studies |
| D08 Languages and communication | D05 Language and Communication |
| D09 Arts and media | D11 Arts and Creative Studies |
| D10 Business and economics | D14 Business, Economics and Finance |
| D11 Civics and law | D13 Civics, Society and Global Studies |
| D12 Agriculture, trades, vocational | D16 Practical and Vocational Education |
| D13 Global and interdisciplinary | D17 Interdisciplinary Studies; D13 |
| D14 Research and knowledge engineering | D15 Research and Scholarship; D21 Experimentation |
| D15 Learning science and education | D01 Human Development; D02 Learning Science; D03 Learning Methodology; D19 Assessment; D20 Educational Infrastructure |

**Rules**

1. A node has one primary domain and any number of typed secondary links; cross-listing
   never duplicates the node.
2. Catalog domain IDs D01–D21 stay stable until a versioned migration is decided.
3. The coverage arithmetic stays at 224 subtopics; the Matrix adds a planning view, not a
   second coverage count.
4. New Matrix-only domains are marked **proposed** until mapped, never assumed populated.
5. Legacy pilot IDs QAZ-001 to QAZ-016 keep their original names. QAZ-002–005, 007–011 and
   013–016 remain opaque until the source archive names them; no invented titles.

## 11. Adoption status

**Updated 2026-12-22.** The first executable projection now exists in
`qaz_academy/knowledge.py` (`python -m qaz_academy knowledge`). It keeps the live
21-domain catalog unchanged and adds:

- the ten separately named catalogs (knowledge, skill, procedure, strategy,
  competency, method, assessment, resource, roadmap, event history);
- the D00–D15 planning view with an explicit partition of all 224 subtopics
  (121 mapped, 103 none) and the `D18 -> D00` extension recorded in code;
- typed relationships with strengths and reasons, plus node-lifecycle
  transition checks;
- XC-01–XC-12 links (11 linked, 1 explicit gap);
- legacy pilot IDs QAZ-001–QAZ-019, with unnamed IDs left opaque;
- one C0–C5 capability ledger record per Matrix domain, all at C0 (not evaluated).

The operator curriculum exists as `qaz_academy/operator/` (Units 00–02 full
13-part, Units 03–25 scaffolds). The matrix itself remains an authored,
unreviewed planning view. No catalog migration, specialist review, learner
mastery record or capability claim above C0 is asserted. QA-046–QA-061 remain
open until their remaining review and data-migration evidence exists.
