# QAZ Academy — Domain gap backlog

**Status:** authored priority plan; Release A authored 2026-11-10, cross-lesson pilot recorded 2026-11-11 · **Date:** 2026-11-11

The domain map inventories 21 domains and 224 charter subtopics. A focus-based pass
reviewed all 224 and linked **121** to current lessons: **22 full, 99 partial**. The
other **103** have `coverage: none`. This document orders those 103 for authoring.

It is not a second curriculum and it does not assign lesson IDs. A gap leaves this
list only when a lesson whose `focus` and `task` actually teach it is added to the
catalog, the domain map is updated, and `python -m qaz_academy domains --check`
still passes. A mention is not coverage; a prerequisite is not coverage.

The 99 partial subtopics are a separate **deepening** queue. They are not repeated
here. In particular, `D02-08 Feedback`, `D09-18 Robotics` and `D14-03 Finance` are
already partial and should be reviewed before anyone authors around them.

## Release A status

Six of the original gaps are now authored as `SCI-L4-06-01` through `SCI-L4-06-06`
in the Science track: `D19-01`, `D02-01`, `D02-02`, `D02-04`, `D02-05` and
`D19-02`. The domain map now reports 121 mapped (22 full, 99 partial) and 103
`none`. The ranked table below keeps the original 109-item order as an audit
trail; the six closed rows remain visible but are no longer authoring work. The
lesson packs are authored, not specialist-reviewed. The two cross-lesson
integration checks are recorded in [RELEASE_A_PILOT.md](RELEASE_A_PILOT.md) as a
desk/realistic-proxy pilot. That closes the integration gate; learner efficacy,
independent second-rater calibration and specialist review remain open.

## How the order was chosen

Four tests, applied in this order:

1. **Spine** — does the gap teach the academy how to teach, assess or revise every
   other lesson? Learning science, assessment and curriculum evolution come first
   because every later pack depends on their vocabulary.
2. **Foundation** — is it a prerequisite for several gaps, or the base of a domain
   that currently has no lessons? Human development, instructional methods and
   study practice come before the subjects that use them.
3. **Agency** — does it improve a learner's daily decisions, safety, or civic and
   economic participation? Health, civics, law and money are not optional breadth.
4. **Feasibility** — can it be authored from existing sources and tested without a
   new laboratory? This moves a few applied subjects later; it never marks them
   unimportant.

Safety and legal risk do not lower an item's priority. They add a **review gate**:
the lesson may be drafted, but it cannot be piloted or called reviewed without a
named specialist. The gates are called out inside the relevant waves.

## Priority at a glance

| Wave | Theme | Gaps | What it builds | Why it is here |
|---:|---|---:|---|---|
| 1 | Learning engine | 24 | Learning Science 15, Assessment & Mastery 8, assessment systems 1 | Every later lesson reuses retrieval, spacing, load and mastery definitions |
| 2 | Development and instruction | 20 | Human Development 9, Instructional Design 4, Academic Practice 6, advanced language learning 1 | Turns the engine into age-aware teaching and study routines |
| 3 | Curriculum evolution | 4 | Pilots, longitudinal tracking, revision, student-generated input | Gives the academy a way to revise before adding more breadth |
| 4 | Health and daily life | 6 | Physical education, nutrition, personal health, first aid, sleep, life skills | Zero coverage; highest immediate learner utility |
| 5 | Civics and economy | 11 | Government, law, citizenship, international relations, global systems, economics, accounting, entrepreneurship, management, marketing, business law | Zero or near-zero coverage of decisions learners make as citizens and workers |
| 6 | Social sciences and humanities | 9 | Psychology, history, sociology, ethics, political science, behavioural economics, anthropology, religion, human geography | Completes the interpretation layer behind the other domains |
| 7 | Engineering | 8 | Mechanical, civil, environmental, manufacturing, robotics, emerging technology, aerospace, biomedical | Physical systems the programming and science tracks imply but do not teach |
| 8 | Arts | 5 | Visual art, music, film, digital media, dance | Independent creative practice; later than the technical spine |
| 9 | Vocational | 7 | Construction, manufacturing, agriculture, culinary, automotive, trades, technical careers | Applies engineering foundations in licensed and workplace contexts |
| 10 | Higher education | 5 | Undergraduate, master's, graduate, doctoral, postdoctoral study | Explains advanced study after research methods exist |
| 11 | Educational infrastructure | 8 | Teacher development, technology, support, environments, scheduling, labs, makers, libraries | Runs the academy rather than teaching the learner directly |
| 12 | Interdisciplinary frontiers | 2 | Human-technology studies, astrobiology | Specialist breadth; can wait until the core is real |

The original table sums to **109**: 24 + 20 + 4 + 6 + 11 + 9 + 8 + 5 + 7 + 5 + 8 + 2.
Six are now closed by Release A, leaving **103**.

## First two releases

### Release A — How learning works (6 lessons)

| Order | Gap | Why it is in the first six |
|---:|---|---|
| 1 | `D19-01` Mastery definitions | Every later assessment needs an observable scale before it needs a quiz |
| 2 | `D02-01` How learning works | Gives the learner the behaviourist–cognitive–constructivist map |
| 3 | `D02-02` Memory | Working memory is the constraint the rest of the design respects |
| 4 | `D02-04` Retrieval | The testing effect is the strongest single study recommendation |
| 5 | `D02-05` Spacing | Pairs with retrieval; makes the schedule concrete |
| 6 | `D19-02` Formative assessment | Turns retrieval and spacing into a teaching loop rather than a study tip |

**Exit test:** a learner can explain the three learning theories, distinguish working
from long-term memory, run a delayed retrieval-and-spacing comparison, and classify
three exemplars on a mastery scale. `MATH-L2-02-03` now uses the scale, and
`SCI-L4-04-03` runs a three-item exit ticket. The desk pilot and its limits are
recorded in [RELEASE_A_PILOT.md](RELEASE_A_PILOT.md).

**Authored 2026-11-10:** `SCI-L4-06-01` (mastery definitions), `SCI-L4-06-02`
(three learning theories), `SCI-L4-06-03` (memory), `SCI-L4-06-04` (retrieval),
`SCI-L4-06-05` (spacing) and `SCI-L4-06-06` (formative assessment). The module
laboratory joins them in a two-week self-study trial; the cross-lesson application
is recorded in [RELEASE_A_PILOT.md](RELEASE_A_PILOT.md).

### Release B — Make it stick (6 lessons)

`D02-03` Attention, `D02-06` Interleaving, `D02-07` Cognitive load, `D02-13`
Metacognition, `D02-16` Learning measurement, `D19-07` Progression gates.

**Exit test:** a learner can diagnose a divided-attention or overload failure,
calibrate a score prediction against a real result, read a learning curve without
mistaking the plateau for failure, and place themselves with a five-item progression
gate. This release is the bridge from study advice to a pathway engine.

## Author once, map twice

The charter repeats several subjects across domains. That is useful for retrieval,
but it is not a reason to write the same lesson twice. These clusters should share
authoring time while keeping separate map evidence:

| Shared subject | Gaps | Rule |
|---|---|---|
| Manufacturing | `D10-14`, `D16-01` | One manufacturing module; `D10-14` focuses on design for manufacture, `D16-01` on technician practice and quality control |
| Robotics | `D10-13`, partial `D09-18` | One physical robotics lab; map `D10-13` to sensors, actuators and kinematics, and only upgrade `D09-18` if the control half is also taught |
| Economics | `D14-01`, `D08-08` | One micro/macro spine for `D14-01`; a separate behavioural-economics lesson for `D08-08` |
| Creativity | `D01-07`, `D04-14` | One divergent-thinking lab with a developmental lens and a study-practice lens; split if either focus is thin |
| Portfolio evidence | `D19-05`, `D19-08` | One portfolio unit; `D19-05` judges the body of work, `D19-08` judges the reflection statement |
| Assessment design | `D03-05`, `D19-03` | One assessment-design unit, two lessons: criterion/norm systems and standardized/authentic trade-offs |
| Structures | `D10-05`, `D16-02` | Share the structural and geotechnical lab; civil engineering asks “will it stand?”, construction asks “does it meet the code and the build sequence?” |
| Personal budgeting | `D12-06`, partial `D14-03` | Do not map the life-skills budgeting lesson to business finance; they are different decisions at different scales |

Mapping both rows from one lesson is allowed only when the lesson's `focus` and
`task` genuinely name both components. Shared authoring is an efficiency; it is not
free coverage.

## Ranked backlog

### Wave 1 — Learning engine (24 gaps)

Build one 15-lesson Learning Science module, one 8-lesson Assessment & Mastery
module, and one assessment-systems bridge. Order below follows dependency, not
difficulty.

| # | Gap | Subtopic | Build note |
|---:|---|---|---|
| 1 | `D19-01` | Mastery definitions | Write observable level descriptors; classify three exemplars before authoring a quiz |
| 2 | `D02-01` | How learning works | Behaviourism, cognitivism, constructivism; one compare-and-contrast lab |
| 3 | `D02-02` | Memory | Working versus long-term memory; encoding and delayed-recall lab |
| 4 | `D02-03` | Attention | Selective attention and the measured cost of divided attention |
| 5 | `D02-04` | Retrieval | Closed-book recall versus rereading; test after a delay, not immediately |
| 6 | `D02-05` | Spacing | Expanding intervals; build and defend a two-week schedule |
| 7 | `D02-06` | Interleaving | Blocked versus mixed practice; compare practice errors with later retention |
| 8 | `D02-07` | Cognitive load | Intrinsic, extraneous and germane load; redesign one overloaded explanation |
| 9 | `D02-13` | Metacognition | Calibration; predict a score, take the test, compare the prediction |
| 10 | `D02-16` | Learning measurement | Plot a real practice series; explain why a before/after comparison misleads |
| 11 | `D19-02` | Formative assessment | Exit ticket and feedback loop; use it in a micro-lesson |
| 12 | `D19-07` | Progression gates | Placement logic; build a five-item gate with advance and stop rules |
| 13 | `D03-05` | Assessment systems | Criterion versus norm referencing; interpret one result two ways |
| 14 | `D02-09` | Motivation | Autonomy, competence and relatedness; diagnose a motivation failure |
| 15 | `D02-10` | Transfer | Near versus far transfer; design a task that tests the principle |
| 16 | `D02-11` | Deliberate practice | Target one weakness with immediate feedback and a practice log |
| 17 | `D02-12` | Expertise development | Chunking; reproduce the expert/novice recall demonstration |
| 18 | `D02-14` | Skill acquisition | Fitts and Posner's stages; teach one procedural skill through them |
| 19 | `D02-15` | Knowledge compression | Schema and chunking; build a concept map that replaces a fact list |
| 20 | `D19-03` | Summative assessment | Standardized versus authentic; design a small blueprinted test |
| 21 | `D19-04` | Performance assessment | Rubric for a live demonstration; have a second person score it |
| 22 | `D19-05` | Competency evidence | Portfolio of repeated work; define what makes the evidence sufficient |
| 23 | `D19-06` | Transfer assessment | Novel-context task; score principle use rather than procedure recall |
| 24 | `D19-08` | Portfolio evidence | Reflection statement; claim, evidence and reasoning about one artefact |

### Wave 2 — Development and instruction (20 gaps)

Build Human Development 9, Instructional Design 4, Academic Practice 6 and one
advanced-language capstone. `D01-01` and `D01-06` come first because they are the
developmental vocabulary the learning-science module assumes.

| # | Gap | Subtopic | Build note |
|---:|---|---|---|
| 25 | `D01-01` | Cognitive development | Piaget, Vygotsky and information processing; sequence a developmental observation |
| 26 | `D01-06` | Executive function | Working memory, inhibition and flexibility; three short tasks |
| 27 | `D01-02` | Language development | Rule overgeneralization; analyse a child-language transcript |
| 28 | `D03-02` | Instructional methods | Direct instruction versus inquiry; teach one objective two ways |
| 29 | `D03-03` | Learning acceleration | Mastery progression; design a unit with a reattempt rule |
| 30 | `D04-11` | Study skills | Rereading versus retrieval; demonstrate the illusion of competence |
| 31 | `D04-08` | Note-taking | Cornell notes; turn the notes into cue questions and a summary |
| 32 | `D04-10` | Time management | Time blocking; compare estimated with actual time for one week |
| 33 | `D04-09` | Organization | Trusted capture plus review; design a weekly review that survives a busy week |
| 34 | `D04-15` | Self-assessment | Structured reflection; compare specific prompts with “how did it go?” |
| 35 | `D04-14` | Creativity | Quantity-first brainstorming; defer judgement for one round |
| 36 | `D03-07` | Self-directed learning | Calibration and checkpoints; write a study contract with a stop rule |
| 37 | `D03-01` | Global educational traditions | Socratic and Confucian pedagogy; compare two lesson transcripts |
| 38 | `D01-03` | Physical development | Cephalocaudal and proximodistal patterns; observe motor milestones |
| 39 | `D01-04` | Social development | Attachment patterns; critique what the Strange Situation does and does not show |
| 40 | `D01-05` | Emotional development | Temperament versus regulation; build a regulation plan |
| 41 | `D01-07` | Creativity | Divergent thinking in children; alternative-uses task |
| 42 | `D01-08` | Identity and self-understanding | Erikson and adolescence; analyse an identity interview |
| 43 | `D01-09` | Developmental transitions | Emerging adulthood and later-life transitions; draw a transition timeline |
| 44 | `D05-05` | Hyperpolyglot learning | Spaced repetition, immersion and maintenance; design a multi-language routine |

### Wave 3 — Curriculum evolution (4 gaps)

This is the smallest wave and the highest-leverage one after the learning engine:
it gives QAZ a way to test changes before committing to 60 more lessons. Build it
before Wave 4, not after the backlog is “finished.”

| # | Gap | Subtopic | Build note |
|---:|---|---|---|
| 45 | `D21-02` | Pilot programs | Small, reversible pilot; define cost ceiling, stop rule and success signal |
| 46 | `D21-05` | Longitudinal tracking | Attrition bias; simulate a follow-up with systematically missing participants |
| 47 | `D21-07` | Curriculum revision | Curriculum map; find one real gap and one real redundancy in QAZ |
| 48 | `D21-08` | Student-generated discoveries | Intake mechanism; route a learner observation into the review queue |

### Wave 4 — Health and daily life (6 gaps)

This is the first zero-coverage domain. Build nutrition, personal health, sleep and
everyday life skills before physical education and first aid: they are lower-risk
to author and more immediately useful. **Review gates:** nutrition, personal health
and sleep need a health specialist; first aid needs a certified first-aid instructor
and a supervised skills check. Drafts may be written earlier; none may be presented
as medical advice.

| # | Gap | Subtopic | Build note |
|---:|---|---|---|
| 49 | `D12-02` | Nutrition | Macronutrients and micronutrients; read a label and build a day's plate |
| 50 | `D12-03` | Personal health | Preventive care and screening; decide when to seek care, not what the diagnosis is |
| 51 | `D12-05` | Sleep and recovery | Sleep stages and debt; keep a two-week sleep log |
| 52 | `D12-06` | Everyday life skills | Track spending before budgeting; build a household budget from the record |
| 53 | `D12-01` | Physical education | Motor-skill progression; design a safe progression for one skill |
| 54 | `D12-04` | First aid | Cardiac arrest, severe bleeding and choking; supervised skills check |

### Wave 5 — Civics and economy (11 gaps)

Government and law come before citizenship and international relations because the
later lessons use their vocabulary. Economics comes before the business subjects.
**Review gates:** `D13-02` and `D14-07` need legal review before pilot; `D13-01` and
`D13-03` need a named civics reviewer if they make claims about a specific country.

| # | Gap | Subtopic | Build note |
|---:|---|---|---|
| 55 | `D13-01` | Government | Separation of powers; map the checks in one real system |
| 56 | `D13-02` | Law | Civil versus criminal; classify cases and trace the procedure |
| 57 | `D13-03` | Citizenship | Participation beyond voting; analyse a public meeting or local decision |
| 58 | `D13-04` | International relations | Diplomacy and institutions; run a short negotiation with a written brief |
| 59 | `D13-06` | Global systems | Trade interdependence and vulnerability; map one supply-chain shock |
| 60 | `D14-01` | Economics | Micro versus macro; explain one market and one aggregate indicator |
| 61 | `D14-02` | Accounting | Assets equal liabilities plus equity; record five transactions |
| 62 | `D14-04` | Entrepreneurship | Market validation; interview a customer and run a pre-sell test |
| 63 | `D14-05` | Management | Situational leadership; diagnose one team case |
| 64 | `D14-06` | Marketing | Market research; replace one assumption with evidence |
| 65 | `D14-07` | Business law | Offer, acceptance and consideration; analyse a simple contract |

### Wave 6 — Social sciences and humanities (9 gaps)

Psychology comes first because it connects human development to health and clinical
boundaries. History and sociology provide the evidence base for the later ethics and
political-science lessons. Economics is deliberately sequenced after `D14-01`.

| # | Gap | Subtopic | Build note |
|---:|---|---|---|
| 66 | `D08-05` | Psychology | Developmental versus clinical psychology; scope and referral boundaries |
| 67 | `D08-01` | History | Historiography; compare two accounts of the same event |
| 68 | `D08-04` | Sociology | Stratification and reproduction; map one local mechanism |
| 69 | `D08-12` | Ethics | Normative versus metaethics; apply two frameworks to one case |
| 70 | `D08-07` | Political science | Comparative politics; compare two systems with one explicit method |
| 71 | `D08-08` | Economics | Behavioural economics; loss aversion and framing |
| 72 | `D08-03` | Anthropology | Participant observation; a consent-aware field-note exercise |
| 73 | `D08-09` | Religious studies | Comparative religion; compare structural features without ranking traditions |
| 74 | `D08-14` | Human geography | Urban form; map a core-and-ring or transport pattern |

### Wave 7 — Engineering (8 gaps)

Mechanical, civil and environmental engineering come first because they supply the
physics and systems vocabulary used by manufacturing, robotics and the applied
vocational wave. Aerospace and biomedical are later because they combine several
earlier engineering subjects.

| # | Gap | Subtopic | Build note |
|---:|---|---|---|
| 75 | `D10-02` | Mechanical engineering | Stress, strain and failure; beam and load lab |
| 76 | `D10-05` | Civil engineering | Structural and geotechnical capacity; foundation case |
| 77 | `D10-10` | Environmental engineering | Water and air treatment; design a treatment train |
| 78 | `D10-14` | Manufacturing | Design for manufacture and quality control; make-versus-rework exercise |
| 79 | `D10-13` | Robotics | Physical half: sensors, actuators and kinematics; pair with the `D09-18` control lesson |
| 80 | `D10-16` | Emerging technologies | Nanotechnology, additive manufacturing and biotechnology; capability and risk assessment |
| 81 | `D10-07` | Aerospace engineering | Aerodynamics and propulsion; build a thrust-and-drag budget |
| 82 | `D10-08` | Biomedical engineering | Biomechanics and medical imaging; design against a body constraint |

### Wave 8 — Arts and creative studies (5 gaps)

Visual art and music come first because their vocabulary is reused by film and
digital media. Dance comes last only because it needs movement capture or a studio
pilot that the text packs do not currently provide; it is not less important.

| # | Gap | Subtopic | Build note |
|---:|---|---|---|
| 83 | `D11-01` | Visual art | Colour theory; build complementary and analogous palettes |
| 84 | `D11-02` | Music | Consonance and dissonance; analyse a cadence |
| 85 | `D11-05` | Film | Editing; reorder two shots and compare the meaning |
| 86 | `D11-08` | Digital media | Motion graphics; apply type and colour to a moving composition |
| 87 | `D11-04` | Dance | Choreography; build a motif and two variations |

### Wave 9 — Vocational education (7 gaps)

Construction and manufacturing come first because they reuse Wave 7. Agriculture,
culinary and automotive follow. **Review gates:** construction needs a building-code
specialist, agriculture a soil/agronomy specialist, culinary a food-safety
instructor, and automotive a qualified technician. `D16-08` is a pathway map, not a
licence or a certification claim.

| # | Gap | Subtopic | Build note |
|---:|---|---|---|
| 88 | `D16-02` | Construction | Building codes from documented failures; inspect one code clause |
| 89 | `D16-01` | Manufacturing | Shared manufacturing module; technician practice and quality control |
| 90 | `D16-03` | Agriculture | Soil science; test texture and pH, then choose a crop |
| 91 | `D16-04` | Culinary arts | Knife skills and uniform cuts; cook a test batch |
| 92 | `D16-05` | Automotive | OBD-II diagnostics; read a code and form a hypothesis |
| 93 | `D16-07` | Skilled trades | Apprenticeship model; map one trade pathway |
| 94 | `D16-08` | Technical careers | Certification; combine supervised hours with a standardized exam |

### Wave 10 — Higher education (5 gaps)

These lessons explain the institutions learners may already be inside. They are
later than research methods and assessment because they assume those concepts.

| # | Gap | Subtopic | Build note |
|---:|---|---|---|
| 95 | `D18-01` | Undergraduate | General education; argue for and against a distribution requirement |
| 96 | `D18-03` | Master's | Thesis versus coursework tracks; compare two programme designs |
| 97 | `D18-02` | Graduate | Comprehensive exams; build a reading list and a mock exam |
| 98 | `D18-04` | Doctoral | Dissertation defence; defend a one-page proposal |
| 99 | `D18-05` | Postdoctoral | The institutional role; analyse a postdoc contract and its limits |

### Wave 11 — Educational infrastructure (8 gaps)

This wave runs the academy rather than teaching a learner directly. Teacher
development and educational technology come first because they change how the
existing catalog is used. **Review gate:** `D20-05` needs a lab-safety specialist
and an incident-derived safety brief, not generic caution.

| # | Gap | Subtopic | Build note |
|---:|---|---|---|
| 100 | `D20-01` | Teacher development | Sustained, curriculum-tied professional development; design a coaching cycle |
| 101 | `D20-03` | Educational technology | LMS use versus platform choice; redesign one module for retrieval and spacing |
| 102 | `D20-08` | Student support | Early-warning thresholds and a referral path with a human decision |
| 103 | `D20-02` | Learning environments | Seating and talk patterns; map one classroom |
| 104 | `D20-07` | Scheduling | Block versus traditional scheduling; compare depth and spacing |
| 105 | `D20-05` | Laboratories | Lab safety from documented incidents; write a safety brief |
| 106 | `D20-06` | Maker spaces | Tight feedback loop; design a make-test-iterate project |
| 107 | `D20-04` | Libraries and information systems | Cataloguing; classify five items and find them again |

### Wave 12 — Interdisciplinary frontiers (2 gaps)

Human-technology studies has immediate value for the session shell and QAZ
interface, but it is a specialist application rather than a foundation. Astrobiology
is kept last because it reasons from a single confirmed example of life and should
not be used to carry the science track's core claims.

| # | Gap | Subtopic | Build note |
|---:|---|---|---|
| 108 | `D17-08` | Human-technology studies | HCI usability; test one interface against a task and count errors |
| 109 | `D17-05` | Astrobiology | Habitable zones and biosignatures; reason explicitly from Earth's one example |

## What not to do

- **Do not close a gap by linking a prerequisite.** The second mapping pass already
  rejected that move; a lesson that only prepares the learner is not coverage.
- **Do not mark `full` from a mention.** Full means the lesson's `focus` and `task`
  teach the whole subtopic, not that the title contains the word.
- **Do not author 109 isolated lessons.** Cluster where the charter repeats a
  subject; keep the map evidence separate.
- **Do not duplicate an existing partial.** Deepen `D02-08`, `D09-18` or `D14-03`
  first if the review finds the current lesson is thin.
- **Do not call this specialist review.** These are authoring priorities. The
  catalog still has zero specialist-reviewed lessons.
- **Do not skip a safety or legal gate to keep a wave moving.** A later lesson is
  cheaper than a confident wrong one.

## Retiring a backlog item

1. Author the lesson or cluster to the 13-part standard and give it a normal lesson
   ID; do not invent a `GAP-*` lesson ID.
2. Add it to the catalog, syllabus and prerequisite graph; run
   `python -m qaz_academy validate` and the QAZ suite.
3. Review its `focus` and `task` against the subtopic. Mark `full` only for the whole
   subtopic, `partial` for a named component, and leave `none` if the fit is weak.
4. Update `qaz_academy/data/domains.json`, run `python -m qaz_academy domains --check`,
   and update this document's counts.
5. Only then remove the row — or replace it with the new lesson ID and the reason it
   is still partial.

The map and this backlog are review candidates. The only durable claim is the one
the lessons and their evidence can support.
