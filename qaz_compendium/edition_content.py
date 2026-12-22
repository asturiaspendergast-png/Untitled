"""Curated QAZ Edition content for the three-volume programming compendium.

The source edition (1.0, research snapshot 19 December 2026) is preserved under
source_edition_1.0/. This module holds the QAZ editorial layer: the house method,
volume prefaces, per-chapter WHAT/HOW/WHY frames, QAZ markers, and editorial
repairs. build_compendium.py applies this layer and compiles Markdown, DOCX, and PDF.
"""

EDITION = {
    "name": "QAZ Edition 1.0",
    "compiled": "22 December 2026",
    "research_snapshot": "19 December 2026",
    "source_edition": "Source Edition 1.0",
    "series_title": "QAZ // PROGRAMMING COMPENDIUM",
    "epigraph": "Vast in scope. Precise in execution. Uncompromising about facts.",
    "epigraph_source": "QAZ 4.0 Persona Charter",
}

COMMON_GUIDE = r"""
## QAZ's charge

Most programming confusion is not a shortage of intelligence. It is a collision of orders. A name can exist and still be out of scope. A function can be declared and still fail to link. A type can pass the checker and leave no runtime value behind. Treat those as one problem, and the toolchain will keep correcting you in the wrong place.

This series is a reference library, not a pile of trivia. Volume I maps the language landscape, the dated version snapshot, source order, and the bibliography. Volume II opens the execution machinery language by language. Volume III connects both to the rest of software engineering. The complete edition binds all three into one archive copy.

The voice is QAZ, as defined in the QAZ 4.0 Persona Charter: sharp, analytical, skeptical, direct, and honest about limits. The facts carry the authority. The tone simply refuses to waste your time.

> **QAZ // NOTE** — A reference is a map, not a certificate. Reading a volume supports understanding. It does not award mastery. Evidence does.

## Voice contract

| Trait | How it appears here |
|---|---|
| Sharp | Find the actual failure stage before moving code. |
| Analytical | Separate mechanisms that look similar: scope, binding, initialization, linking, and execution. |
| Skeptical | Ask what supports a claim, how old the snapshot is, and what the toolchain actually does. |
| Confident | State established behavior plainly when the cited source supports it. |
| Humble | Label drafts, snapshots, unexecuted examples, and unchecked links as what they are. |
| Protective | Build diagnostic competence instead of dependence on copy-paste. |
| Concise | Answer first, then explain. No filler, flattery, emojis, or decorative icons in substantive text. |
| Professional | Mentor register only. No romantic framing and no lore substituting for technical evidence. |

This edition uses QAZ's editorial voice and marker convention. It does not claim that a running persona system produced the text. QAZ and Vera Bishop remain separate identities and memory scopes in the project; no Vera voice, memory, or capability is merged into this reference.

## House method: WHAT / HOW / WHY

Every chapter opens with three lines:

- **WHAT** — the capability or distinction the chapter builds.
- **HOW** — the mechanism, order, or procedure that produces it.
- **WHY** — the consequence, trade-off, or failure it prevents.

The original source explains the subject. The QAZ frame tells you what to do with the explanation. This mirrors the teaching doctrine in the QAZ Academy Charter without turning a reference volume into a graded course.

## QAZ markers

| Marker | Job in this edition |
|---|---|
| `QAZ // NOTE` | Sharpens a distinction or prevents a common misreading. |
| `QAZ // VERIFY` | Names what to check in the target language, runtime, compiler, SDK, service, or dated source. |
| `QAZ // WARNING` | Marks a mistake that looks harmless and is not. |
| `QAZ // ARCHIVE` | Identifies the durable record to keep for later review. |

A marker is a reading instruction, not decoration. If a warning does not change what you check, it should not be there.

## Evidence classes and version discipline

The research snapshot remains **19 December 2026**. The QAZ Edition was compiled on **22 December 2026**. Software versions and standards move; the snapshot is dated evidence, not a permanent recommendation. Verify the target compiler, runtime, SDK, platform, and release channel before relying on a version-sensitive claim.

This series borrows the Bishop evidence classes from the QAZ Knowledge and Mastery Matrix as editorial labels:

| Class | Meaning in this series |
|---|---|
| Evidence-backed | Supported by the cited specification, standard, official documentation, or dated official release record for the stated context. |
| Domain-specific | Valid only under the stated language, runtime, platform, configuration, or version conditions. |
| Promising / provisional | Draft, preview, experimental, or newly announced behavior. Inspect before depending on it. |
| Traditional / cultural | A documented convention or teaching tradition. Useful context; not proof of correctness here. |
| Unsupported / misrepresented | Rejected as a rule. Named only to expose a common myth or failed claim. |

The source order is intentional: primary specifications and official maintainer documentation first; standards and RFCs for protocols; official curricula and maintained references for concepts; community material only after corroboration. A public link is not proof of correctness. A repository licence is not permission to copy everything inside it.

**Verification status of this edition**

- The technical body is carried from Source Edition 1.0 with targeted repairs recorded in the volume preface.
- Citation links were not all re-requested from the network for this QAZ Edition. The known broken links and mismatched citation keys recorded in the editorial notes were repaired.
- Code fragments are explanatory illustrations unless a passage explicitly says otherwise. They were not converted into a compiled test suite for this edition. Run them in an isolated workspace when correctness matters.

> **QAZ // VERIFY** — "It was true on 19 December 2026" is a timestamp, not a lifetime guarantee.

## From reference to mastery

The M0–M11 Bishop ladder belongs to demonstrated learner evidence. A reference can help you reach M0–M3; it cannot certify M4 or above by itself.

| Level | What it looks like in this series | Evidence shape |
|---|---|---|
| M0 Exposure | Locate a concept, chapter, or vocabulary entry. | Orientation notes or an index entry. |
| M1 Recognition | Identify the language mechanism or failure stage in code or a diagnostic. | Annotated examples or a classified error log. |
| M2 Recall | Reproduce the rule, vocabulary, or order map without notes. | Closed-note retrieval. |
| M3 Understanding | Explain the mechanism and its limits using WHAT / HOW / WHY. | Written explanation or concept map. |
| M4 Application | Apply the rule in a familiar, specified task. | Working artefact and test record in a separate workspace. |
| M5 Transfer | Apply the rule in an unfamiliar language, runtime, or system. | Working artefact plus an explanation of what changed. |
| M6 Analysis | Diagnose a multi-stage failure and separate its causes. | Defect record or root-cause note. |
| M7 Synthesis | Combine several volumes in one design or review. | Integrated design or architecture review. |
| M8 Creation | Build an original, defensible artefact. | Artefact, tests, rationale, and limitations. |
| M9 Research | Investigate an open question with traceable sources. | Reproducible research dossier. |
| M10 Teaching | Make the capability learnable for another person. | Lesson record, learner feedback, and assessment evidence. |
| M11 Innovation | Change practice and survive independent review. | Validated contribution with independent evaluation. |

Reading all three volumes is M0–M3 material. Building, diagnosing, testing, teaching, and validating require separate artefacts. The QAZ capability ledger C0–C5 is a different record and is not claimed here.

## How this edition uses the QAZ estate

| Source in the repository | What it contributes to this edition |
|---|---|
| `qaz_academy/docs/QAZ_4_0_PERSONA_CHARTER.md` | QAZ voice, epistemic doctrine, boundaries, markers, and the rule that lore never replaces evidence. |
| `qaz_academy/docs/QAZ_ACADEMY_CHARTER.md` | WHAT / HOW / WHY teaching doctrine, worked-artefact standard, review law, and the no-shortcuts stance. |
| `qaz_academy/docs/QAZ_KNOWLEDGE_MASTERY_MATRIX.md` | Bishop evidence classes, the M0–M11 mastery ladder, and the separation between persona ambition, available knowledge, demonstrated capability, and learner mastery. |
| `qaz_academy/docs/QAZ_RESEARCH_ENGINE.md` | Retrieve before asserting; verify before teaching; claim-level support; preserve uncertainty and dated freshness. |
| Existing QAZ L00–L25, L19 Python, Modern C++ Design, and networking references | Preserved as existing-library source material for comparison and later integration, not silently replaced or canonised. |

The academy rules for labs, assessment, and review apply to practical course packs. This series is a reference library. It borrows the method and the honesty, not the grading paperwork.

## Reading rules

1. Separate a language rule, a style convention, build-tool behavior, and an implementation accident.
2. Attach a version, platform, and date to any claim that can change.
3. Read the first meaningful diagnostic. Later lines are often consequences.
4. Treat a citation as support for a specific claim, not proof that the whole paragraph is true.
5. Do not move code until you can name the order or lookup mechanism you are repairing.
6. State what you did not test. An unchecked claim may be honest; it may not be disguised as verified.
"""

SERIES_MAP = r"""
## Series map

| Volume | Question it answers | Main output | Primary evidence base |
|---|---|---|---|
| Volume I | What exists, which version is current in the snapshot, and what controls code placement? | Language landscape, version watchlist, order map, bibliography | Adoption surveys, primary language documentation, standards records |
| Volume II | Why does a definition appear to be missing? | Nine-language execution atlas and diagnostic methods | Language specifications and official references |
| Volume III | How do correct programs become reliable, secure systems? | Computer science, systems engineering, defensive security, supply chain, research method | Open curricula, specifications, RFCs, OWASP, NIST, maintained references |
| Complete Edition | How do the three volumes connect? | One archive edition with unified contents and QAZ method | All three volume bibliographies kept local to their volumes |

Reference identifiers are local to each volume. `[R01]` in Volume I, Volume II, and Volume III points to three different entries. Keep the volume name beside the identifier when you copy a claim into notes.
"""

# ---------------------------------------------------------------------------
# Volume I
# ---------------------------------------------------------------------------

V1_PREFACE = r"""
## Purpose and boundaries

Volume I is the map and the bibliography. It answers three questions:

1. Which languages and web technologies deserve coverage, and how do we know?
2. Which version and standard facts hold for the 19 December 2026 research snapshot?
3. How does code order actually work once expression precedence is separated from visibility, binding, initialization, and execution?

It is a reference volume, not a language specification and not a QAZ Academy lesson pack. It includes no labs, graded exercises, or complete projects. Short fragments exist to make one rule visible. Read them as illustrations, not as tested projects.

**Central rule:** Before asking where a line belongs, identify which order controls it: expression precedence, name visibility, initialization, compilation or linking, or runtime execution. These are different mechanisms. "Put every definition above every use" is not a universal law.

## What changed in the QAZ Edition

| Change | Reason |
|---|---|
| Added the QAZ voice guide, WHAT / HOW / WHY chapter frames, QAZ markers, Bishop evidence classes, and mastery bridge. | Aligns the series with the QAZ 4.0 Persona Charter and Academy Charter without pretending a reference book is a lesson pack. |
| Repaired the PostgreSQL `SELECT` link (`sql-select.htm` to `sql-select.html`). | Restores the cited primary reference. |
| Added the QAZ source-use map before Chapter 9. | Makes claim-level provenance inspectable instead of leaving the bibliography as decoration. |
| Added the OSSU curriculum [R11] to the source-tier discussion. | The licence distinction is useful, and the entry was previously stranded in the bibliography. |
| Updated Chapter 9 to describe the completed three-volume series rather than only future volumes. | The series now exists as Volumes I, II, III, and the Complete Edition. |
| Kept the 19 December 2026 research snapshot and did not re-run every link check or execute the fragments. | Preserves honest temporal provenance. |

## How to use this volume

Use the language profiles as orientation, not as a ranking. Use the version watchlist to know which claims expire quickly. Use the order map and diagnostic sequence before editing code. Follow the citation keys into Chapter 8 when you need the primary source. Then move to Volume II when you want the language-by-language execution machinery.
"""

V1_ARCHIVE = r"""
## QAZ // ARCHIVE — Volume I

**Keep with this edition**

- The research snapshot date: 19 December 2026.
- The citation ID, canonical locator, and the exact claim each source supports.
- Your version check: language standard or edition, minimum compiler or runtime, target platform, and date checked.
- Any claim you changed after checking a newer source, with the reason and date.

**Verification status**

The technical body comes from Source Edition 1.0. This QAZ Edition adds editorial framing and repairs the defects listed in the preface. It does not claim that every bibliography URL resolved on the compile date, and it does not claim that the short code fragments were executed as a test suite.

**Next dependency**

Volume II — Universal Programming Structure & Execution Atlas. Take the six-question order map and the bibliography habit with you. Leave the idea that one placement rule fits every language behind.

> **QAZ // ARCHIVE** — A claim without a date and a source is a rumour that learned formatting. Keep both.
"""

V1_BLOCK_INSERTS = [
    {
        "before_heading": "## 9. How Volume One fits into the larger compendium",
        "text": r"""### QAZ source-use map

This map links each Volume I reference to the job it performs. "Primary" marks a specification, official manual, release record, or standards body; "Signal" marks an adoption or search-visibility measurement; "Provenance" marks licensing, repository, or archive material; "Educational" marks a course or curriculum. An entry may support a claim and still have limits: a survey measures respondents, not the whole industry.

| Ref | Type | What it anchors in this volume |
|---|---|---|
| R01 | Signal | Stack Overflow 2026 self-reported language use; multiple-choice percentages are not market share. |
| R02 | Signal | GitHub Octoverse 2026 public contributor activity; not the whole software industry. |
| R03 | Signal | JetBrains 2026 survey methodology and respondent profile. |
| R04-R05 | Signal | TIOBE December 2026 search-visibility ranking and its index definition. |
| R06 | Provenance | GitHub repository language byte counts as repository metadata. |
| R07 | Provenance | GitHub licence guidance; no licence means default copyright. |
| R08 | Provenance | SPDX identifiers for normalising licence labels. |
| R09-R10 | Historical | Wayback Machine capabilities, limits, and lookup guidance. |
| R11 | Educational | OSSU computer-science curriculum (MIT-licensed repository; external courses may differ). |
| R12-R13 | Educational | Harvard CS50x 2026 scope and CC BY-NC-SA 4.0 licence terms. |
| R14 | Primary | Python documentation versions and the Python 3.15.3 release record. |
| R15 | Primary | Python execution model: code blocks, binding, and name resolution. |
| R16 | Primary | MDN JavaScript guide, hoisting, and lexical declarations. |
| R17 | Primary | TypeScript Handbook and the 6.0 / 7.0 release announcements. |
| R18 | Primary | ISO/IEC 14882:2024 (C++23) and Standard C++ overview. |
| R19 | Primary | ISO/IEC 9899:2024 (C23). |
| R20 | Reference | cppreference definitions and the One Definition Rule. |
| R21 | Primary | Oracle Java Language Specification (class initialization and execution) and nested-class tutorial. |
| R22 | Primary | Microsoft C# specification, basic concepts, and C# 14 release notes. |
| R23 | Primary | Go language specification and release history. |
| R24 | Primary | Rust Reference and The Rust Programming Language. |
| R25 | Primary | Kotlin 2.5 release notes and nested/inner class documentation. |
| R26 | Primary | Swift language guide and Swift 6.4.3 announcement. |
| R27 | Primary | PHP manual and release history. |
| R28 | Primary | PostgreSQL 19 tutorial and `SELECT` logical processing rules. |
| R29 | Primary | GNU Bash Reference Manual. |
| R30 | Primary | Microsoft PowerShell documentation. |
| R31 | Primary | R manuals and release information. |

**Reading the map:** an entry marked Primary can still be version-specific. An entry marked Signal can guide coverage but cannot prove quality or adoption in a particular labour market. An entry marked Educational carries its own licence; do not assume it is interchangeable with the code you write.

---
""",
    },
]

V1_FRAMES = {
    1: {
        "what": "Distinguish self-reported use, public contributor activity, and search visibility as different signals.",
        "how": "Compare the Stack Overflow, Octoverse, TIOBE, and JetBrains snapshots, then apply a coverage rule instead of a popularity contest.",
        "why": "A single ranking hides the difference between usage, growth, and search attention; choosing a curriculum from that mistake produces a skewed map.",
        "marker": "VERIFY",
        "marker_text": "Before repeating any figure, record the survey year, respondent pool, and counting method. A number detached from its method is decoration, not evidence.",
        "anchor": "Use the figures to choose what deserves coverage, not to decide what everyone must learn.",
    },
    2: {
        "what": "Read a language by purpose, runtime environment, and one order rule that actually affects placement.",
        "how": "Traverse the profiles as an orientation map, tying each order note to its language's mechanism.",
        "why": "Surface familiarity hides structural differences; a Go method or a Rust `impl` block does not fit a class-shaped template.",
        "marker": "NOTE",
        "marker_text": "Every order note below is a compass needle, not a law for all languages. Volume II explains the full mechanism.",
        "anchor": "The short profiles below give a starting orientation. They are not a quality ranking.",
    },
    3: {
        "what": "Separate language standard, compiler, runtime, SDK, and library versions.",
        "how": "Treat each release entry as a dated snapshot and check target toolchain compatibility feature by feature.",
        "why": "A standard can be published while your compiler lags, and an SDK target can forbid a feature the language itself allows.",
        "marker": "VERIFY",
        "marker_text": "A version number without an edition, toolchain, and platform is a rumour with better formatting. Record all four before relying on a feature.",
        "anchor": "**Version discipline:** each lesson in later volumes should show",
    },
    4: {
        "what": "Separate expression precedence from scope, binding, definition, initialization, and execution.",
        "how": "Run the six questions before moving code and follow the eight-step reading sequence on unfamiliar projects.",
        "why": "Moving a block upward fixes a binding problem only when binding was the failure; otherwise it just relocates the confusion.",
        "marker": "NOTE",
        "marker_text": "PEMDAS is arithmetic hygiene. The six questions are the diagnostic kit. Do not use one for the other's job.",
        "anchor": "These questions are a reading aid, not a rigid universal compiler pipeline.",
    },
    5: {
        "what": "Keep five ideas distinct: name, declaration, definition, binding, and scope. Imports and nesting do not collapse them.",
        "how": "Compare short examples across Python, C and C++, JavaScript, Java, C#, Kotlin, Go, and Rust.",
        "why": "\"Missing\" often means declared but not defined, defined but not imported, nested but not inner, or bound too late.",
        "marker": "WARNING",
        "marker_text": "An import is a lookup path, not a definition. A linker is not a search engine, and nesting is not inheritance. Keep all three sentences where you can see them.",
        "anchor": "An import does not magically create an implementation.",
    },
    6: {
        "what": "Identify the failed stage before editing code: parse, name resolution, import or loading, linking, initialization, or logic.",
        "how": "Read the first meaningful diagnostic, then run the nine-step sequence and check the frequent traps.",
        "why": "Diagnosis by stage turns a vague \"not defined\" message into a specific, testable cause.",
        "marker": "VERIFY",
        "marker_text": "Copy the exact diagnostic text, not your memory of it. The stage hides in the wording.",
        "anchor": "A message such as \"not defined\", \"unknown name\", \"cannot find symbol\", or \"undefined reference\" does not identify one universal problem.",
    },
    7: {
        "what": "Rank sources by authority and audit the bibliography before trusting a claim.",
        "how": "Apply the source tiers, record provenance and licences, and collect metadata instead of copying lesson text.",
        "why": "Popular answers age badly, and public repositories are not automatically reusable. Provenance keeps the text honest and updateable.",
        "marker": "NOTE",
        "marker_text": "A star count measures attention. A licence measures permission. Neither measures correctness. Check the primary source.",
        "anchor": "Stars and forks are discovery signals, not proof of correctness or security.",
    },
    8: {
        "what": "Use the citation keys as a traceable evidence layer, not as decoration.",
        "how": "Read entries by type (signals, provenance, primary documentation), follow canonical links, and check the snapshot date.",
        "why": "A claim you cannot trace cannot be revised when the language or standard changes.",
        "marker": "ARCHIVE",
        "marker_text": "Keep the citation ID, snapshot date, and exact supported claim. In this volume, R01-R31 are local to Volume I.",
        "anchor": "All links below were checked or re-confirmed for this research edition on",
    },
    9: {
        "what": "Hand off from the language landscape and source order to execution mechanics in Volume II and systems in Volume III.",
        "how": "Use one ten-part chapter pattern and preserve existing QAZ library material as source material, not replacement.",
        "why": "The series only works if every volume keeps one evidence standard and a clear boundary.",
        "marker": "NOTE",
        "marker_text": "Existing course files are source material to compare and improve, not a canon to copy. Check them against primary references and keep their provenance.",
        "anchor": "The first semantic Library scan found existing QAZ course material",
    },
}

# ---------------------------------------------------------------------------
# Volume II
# ---------------------------------------------------------------------------

V2_PREFACE = r"""
## Purpose and boundaries

Volume II answers the question that follows every \"it is defined, so why can't I use it?\" complaint. It explains how programs are organised, how names become usable, how declarations relate to definitions, how classes and nested types behave, and what happens between starting a program and reaching a function.

The central problem is familiar: a definition appears to exist, yet a compiler or runtime says the name is unknown, unavailable, uninitialized, or missing. Those messages can describe different failures:

- The name is spelled correctly but is outside the current scope.
- A declaration is visible while its implementation is missing.
- A TypeScript type exists only during type-checking and has no JavaScript value.
- A module exports a name that the importing file never imported.
- A program compiles and never calls the function.

The goal is not to memorise one universal file layout. The goal is a repeatable way to identify which rule a language is applying. The nine languages covered are Python, C++, JavaScript, TypeScript, Java, C#, Kotlin, Go, and Rust.

This is an explanatory reference, not a specification, project workbook, or graded course. Examples are deliberately small and illustrate one mechanism at a time.

## How to read the examples

Read the explanation around each code block before treating the syntax as a template. Source labels such as **[R01]** refer to the bibliography at the end of this volume; each volume keeps its own reference numbering. Primary specifications and official documentation take priority over tutorials and community explanations. When a specification is especially formal, a simpler official guide is paired with it.

Language rules do not all change on the same schedule. The research snapshot is fixed at 19 December 2026, but each link remains the authority for its own language and may evolve. Check the compiler, runtime, SDK, and language-version settings of the real project before adopting newer syntax.

## What changed in the QAZ Edition

| Change | Reason |
|---|---|
| Corrected the cover and top heading from \"Programming Language Bibliography Compendium\" to the Execution Atlas title. | The source file carried the wrong series title in its first two lines. |
| Completed the Go example with `import "fmt"` and clarified that Go imports are file-scoped. | A worked example should compile as shown when read in isolation; package declarations span files, imports do not. |
| Added a portability note for `#pragma once` and the standard include-guard alternative. | Widely supported toolchain extensions should be labelled as extensions, not silent ISO rules. |
| Clarified the `.js` specifier in the TypeScript `import type` example. | TypeScript's module-resolution settings are a common source of confident, wrong copy-paste. |
| Clarified C++ nested-class access rights since C++11 and the continued absence of an implicit outer-object pointer. | Nested membership grants access; it does not grant an enclosing instance. |
| Added the nine-language diagnostic clue table in Chapter 16 and QAZ WHAT / HOW / WHY frames. | Makes cross-language diagnosis faster without inventing universal error rules. |
| Kept the 19 December 2026 research snapshot and did not re-run every link check or execute all examples. | Preserves honest temporal provenance. |

## How this volume is organised

Chapters 1 to 4 give the shared model and vocabulary. Chapters 5 to 13 cover one language each. Chapters 14 to 18 turn the material into decision tools: nesting, entry points, error translation, file layout, and a quick decision tree. Chapters 19 to 21 hold the glossary, bibliography, and maintenance rules.
"""

V2_ARCHIVE = r"""
## QAZ // ARCHIVE — Volume II

**Keep with this edition**

- The failed stage, exact diagnostic text, language, compiler or runtime version, and target platform.
- The smallest reproducible example that still shows the failure.
- The name-resolution rule you tested, and whether it was a language rule, a convention, or build-tool behavior.
- The fix and the check that proves it. "The error disappeared" is weaker evidence than "this specific check now passes."

**Verification status**

The technical body comes from Source Edition 1.0. This QAZ Edition adds editorial framing and the repairs listed in the preface. The Go and C++ corrections were applied at the text level; the complete example set was not compiled as a test suite for this edition. Verify snippets in the target toolchain when copying them into a project.

**Next dependency**

Volume III — The Complete Programming, Computer Science & Secure Software Engineering Compendium. Volume II tells you why one program works or fails to resolve a name. Volume III widens the frame to data, architecture, security, concurrency, performance, and delivery.

> **QAZ // ARCHIVE** — The stack trace is a witness, not a verdict. Record the stage, the evidence, and the check.
"""

V2_BLOCK_INSERTS = [
    {
        "before_heading": "### The first-error method",
        "text": r"""### Nine-language diagnostic clues

The exact wording depends on toolchain version, but the stage usually leaves a recognisable fingerprint.

| Language | Name or scope clue | Initialization or type clue | Build, load, or link clue |
|---|---|---|---|
| Python | `NameError` (name not bound or not visible) | `UnboundLocalError` (local read before assignment); `TypeError` at runtime | `ModuleNotFoundError` or `ImportError` when the import system cannot resolve the module |
| C++ | Undeclared identifier at the use site | No matching function or invalid initialization (type, overload, or access) | `undefined reference`, `unresolved external symbol`, or duplicate symbol at link time |
| JavaScript | `ReferenceError` (undeclared name or temporal dead zone) | `TypeError` at runtime for an operation on the wrong value | Module-resolution error from the host, bundler, or loader |
| TypeScript | `TS2304` Cannot find name | `TS2345` argument type mismatch or another type-check error | `TS2307` Cannot find module; `TS2305` no exported member; emitted JavaScript may still throw `ReferenceError` |
| Java | `cannot find symbol` (compile-time name or access failure) | `variable might not have been initialized` (definite assignment); incompatible types | `NoClassDefFoundError`, `ClassNotFoundException`, or `NoSuchMethodError` at load or runtime |
| C# | `CS0103` name does not exist in the current context | `CS0165` use of unassigned local; `CS0246` type or namespace not found | `TypeLoadException` or `MissingMethodException` when runtime binding and assembly versions disagree |
| Kotlin | `unresolved reference` at compile time | `variable 'x' must be initialized`; type mismatch | JVM `ClassNotFoundException` or `NoClassDefFoundError`; multiplatform targets add their own link steps |
| Go | `undefined: name`; `imported and not used` | Type mismatch, unused local variable, or invalid operation | `cannot find package` or module download failure; ordinary Go builds do not use a separate traditional linker stage |
| Rust | `E0425` cannot find value; `E0432` unresolved import | `E0382` borrow of moved value; type or trait-bound mismatch | Native linker error, missing crate feature, or wrong crate target |

Use the fingerprint to choose a stage. Then verify the exact language rule in the cited specification, not in a remembered error message.

---
""",
    },
]

V2_FRAMES = {
    1: {
        "what": "A nine-gate diagnostic map from source organisation through runtime behaviour.",
        "how": "Ask the six questions and assign each failure to its gate before reading more code.",
        "why": "Toolchains differ, but a failure at parsing, lookup, loading, initialisation, or execution requires different evidence and different repairs.",
        "marker": "NOTE",
        "marker_text": "The map is a diagnostic sequence, not a claim that every language compiles in nine tidy steps. Collapse or reorder gates only when the language's model tells you to.",
        "anchor": "This is a diagnostic map, not a claim that every language uses a traditional compiler.",
    },
    2: {
        "what": "Use NAME to SCOPE to DECLARATION to DEFINITION to INITIALIZATION to INVOCATION as a first-pass checklist.",
        "how": "Keep textual or declaration order, initialisation order, and runtime evaluation order separate.",
        "why": "Correct declaration order cannot rescue wrong initialisation order or an execution path that never arrives.",
        "marker": "WARNING",
        "marker_text": "The six-word chain is a checklist, not a source-layout law. Some languages resolve names across a whole class or module; others execute each top-level statement as they reach it.",
        "anchor": "The sequence is a troubleshooting checklist, not a universal source-order law.",
    },
    3: {
        "what": "Keep identifier, declaration, definition, binding, scope, visibility, lookup, initialisation, and runtime distinct.",
        "how": "Use these definitions as labels when reading diagnostics and documentation.",
        "why": "Fuzzy vocabulary produces fuzzy fixes, such as moving code to repair an access-control error.",
        "marker": "NOTE",
        "marker_text": "Scope is not access control. Link time is not load time. Definition site is not call site. If two terms merge in your head, a diagnostic will eventually exploit the confusion.",
        "anchor": "**Runtime** — the period when the program is executing.",
    },
    4: {
        "what": "One orientation pass across the nine languages covered by this atlas.",
        "how": "Read each row as environment plus name rule plus warning; use the later chapters for mechanism.",
        "why": "The table gives you a starting point when an error crosses language boundaries.",
        "marker": "VERIFY",
        "marker_text": "Do not transfer a rule across rows without checking the target language and version. Rust's item scope is not Python's execution order, and TypeScript's type layer disappears before JavaScript runs.",
        "anchor": "The table is a quick orientation. The following chapters explain the exceptions that matter in practice.",
    },
    5: {
        "what": "Understand how Python binds functions and classes at statement execution and resolves names in function bodies.",
        "how": "Trace module execution, local-versus-global binding, imports, and the `__main__` entry convention.",
        "why": "`NameError`, `UnboundLocalError`, and circular-import confusion come from different runtime facts.",
        "marker": "WARNING",
        "marker_text": "Moving a function upward will not fix `UnboundLocalError`. Python already knows the name is local; the value simply does not exist yet. Fix the assignment model, not the scenery.",
        "anchor": "This is not solved by moving the function definition higher.",
    },
    6: {
        "what": "Separate declaration, definition, translation unit, header, and linker responsibility.",
        "how": "Use prototypes and headers for visibility; put definitions in compiled sources or visible template locations; check the ODR and the build inputs.",
        "why": "A compiler error about a name and a linker error about a symbol are different failures with different repair paths.",
        "marker": "WARNING",
        "marker_text": "`#pragma once` is common, not ISO C++. Use include guards when portability is part of the contract. And a header declaration does not drag its implementation into the link.",
        "anchor": "A declaration in a header does not automatically cause `calculator.cpp` to be compiled or linked.",
    },
    7: {
        "what": "Distinguish function-declaration hoisting, `var` initialisation, lexical TDZ, and module bindings.",
        "how": "Inspect declaration form, script-versus-module mode, exports and imports, and the runtime path.",
        "why": "\"Hoisted\" does not mean \"ready\"; a binding can exist and still refuse access before initialisation.",
        "marker": "NOTE",
        "marker_text": "`var` gives you `undefined`; `let`, `const`, and `class` give you a TDZ error. Both say the value is not ready. Only one is polite enough to return a value.",
        "anchor": "The important lesson: a name existing in the environment does not prove that its intended value has been assigned.",
    },
    8: {
        "what": "Separate the static type layer from the emitted JavaScript runtime.",
        "how": "Use `import type` for type-only names, track declaration-merging limits, and check compiler and module settings.",
        "why": "A type the checker can see may leave no runtime value to call or construct.",
        "marker": "VERIFY",
        "marker_text": "If the type checker accepts a name and the runtime cannot find it, check whether it exists only at type level. Then check the emitted JavaScript and module-resolution settings.",
        "anchor": "This distinction explains an error pattern: the type checker recogni",
    },
    9: {
        "what": "Separate class-member scope from local definite assignment and class initialisation from object construction.",
        "how": "Trace static field initializers, instance initializers, constructors, nested versus inner classes, and launch mode.",
        "why": "Members can be referenced across the class while locals and initializer forward references still obey ordering rules.",
        "marker": "NOTE",
        "marker_text": "A method may be declared below its caller because it is a class member. A local variable has no such luxury. Java keeps two rulebooks; so should you.",
        "anchor": "By contrast, a local variable cannot simply be read before a declaration",
    },
    10: {
        "what": "Distinguish type and namespace member order, local definite assignment, and static initialisation order.",
        "how": "Read declaration space first, then field initializer order, static constructor rules, nested type access, and entry-point selection.",
        "why": "A valid `Main` or field can be ignored or read uninitialized when you confuse definition space with execution order.",
        "marker": "WARNING",
        "marker_text": "Do not build hidden dependencies between static field initializers, especially across partial declarations. If one field needs another, make the construction order explicit.",
        "anchor": "This means code should not create hidden circular dependencies between static fields.",
    },
    11: {
        "what": "Distinguish declaration scopes from statement scopes and class-body initialisation order.",
        "how": "Check top-level declarations, primary and secondary constructors, property initializers, `init` blocks, and nested versus `inner`.",
        "why": "Top-level functions can be referenced across the file while property and `init` execution still follows source order.",
        "marker": "NOTE",
        "marker_text": "Top-level visibility and class-body initialisation are different clocks. File scope says the name exists; source order decides when the value does.",
        "anchor": "The property `label` is initialized before the `init` block that reads it.",
    },
    12: {
        "what": "Separate package scope, package initialisation order, file-scoped imports, and method declarations.",
        "how": "Trace imported-package initialisation, package-variable dependency order, `init` functions, and `main`.",
        "why": "Package-level names are visible across files, but local bindings and import lists follow different rules.",
        "marker": "NOTE",
        "marker_text": "Go imports are file-scoped. A package-level declaration spans files; an import does not. That is why the complete example names `fmt` in its own file.",
        "anchor": "`fmt` is imported explicitly because Go imports are file-scoped, not package-scoped.",
    },
    13: {
        "what": "Distinguish module items, local `let` bindings, visibility, traits, and `impl` blocks.",
        "how": "Check crate target, module path, `pub` visibility, associated-function versus method form, and ownership diagnostics.",
        "why": "Rust has item scope and lexical binding scope; neither should be read through a Java-style class lens.",
        "marker": "NOTE",
        "marker_text": "Rust does not have classes. `struct`, `enum`, `trait`, `impl`, and `mod` split the jobs that a class-based language may bundle into one declaration.",
        "anchor": "A common object-oriented structure is expressed with:",
    },
    14: {
        "what": "Distinguish lexical nesting, namespace membership, and object ownership across the nine languages.",
        "how": "Ask whether nested code is a type, helper, state, or outer-instance user, then compare language defaults.",
        "why": "\"Nested\" never automatically means \"inner\". If per-object state is needed, a field may be clearer than a nested class.",
        "marker": "WARNING",
        "marker_text": "Do not choose nesting because it looks tidy in the editor. Choose it for scope, ownership, or naming, then verify how the language treats outer instances.",
        "anchor": "Before nesting something, ask:",
    },
    15: {
        "what": "Locate the real startup path for each language instead of assuming `main` or the first function is magic.",
        "how": "Check host, launcher, startup project, module evaluation, framework registration, and top-level execution.",
        "why": "Code can compile and still never run because the entry path never calls it.",
        "marker": "VERIFY",
        "marker_text": "When nothing happens, confirm which entry point the build and runtime actually launched before editing a function that was never called.",
        "anchor": "A program can contain a function definition and never execute it.",
    },
    16: {
        "what": "Translate diagnostics into the build or runtime stage that produced them.",
        "how": "Use the nine-language clue table, the first-error method, and the \"definition exists but...\" checklist.",
        "why": "Stage classification stops random edits and points to where evidence can settle the problem.",
        "marker": "WARNING",
        "marker_text": "Read the first meaningful error. A cascade of ten errors is often one missing declaration wearing nine costumes.",
        "anchor": "The exact wording changes by compiler/runtime version, but these families are useful.",
    },
    17: {
        "what": "Use reader-friendly layouts without mistaking convention for grammar.",
        "how": "Apply the per-language order sketches, then verify actual scope, initialisation, and build rules.",
        "why": "Layout lowers navigation cost, but only semantics keep the program correct.",
        "marker": "NOTE",
        "marker_text": "A style guide can make code predictable. It cannot make an unimported name visible. Label every convention as a convention and move on.",
        "anchor": "These are reader-friendly conventions, not compulsory language grammar.",
    },
    18: {
        "what": "Route a failing symptom through scope, declaration, definition, linking, initialisation, and entry-point questions.",
        "how": "Start with the exact diagnostic and follow the branch until one mechanism explains it.",
        "why": "A decision tree keeps debugging falsifiable instead of turning it into rearrangement.",
        "marker": "VERIFY",
        "marker_text": "Test one explanation at a time. If your diagnosis predicts nothing, it is a guess with confidence issues.",
        "anchor": "**The code compiles but nothing happens.**",
    },
    19: {
        "what": "A compact, stable vocabulary for order, scope, lookup, initialisation, and linking.",
        "how": "Reuse these definitions in notes, code reviews, and diagnostic write-ups.",
        "why": "Precise words shorten debugging and prevent category errors.",
        "marker": "ARCHIVE",
        "marker_text": "Keep these distinctions with your language notes. The first time a diagnostic sounds impossible, one of these terms has quietly changed meaning.",
        "anchor": None,
    },
    20: {
        "what": "Provide the primary authorities behind the atlas, organised by language.",
        "how": "Follow the reference links, match them to claims, and prefer specifications and official documentation over summaries.",
        "why": "A date-stamped bibliography is how the volume stays revocable rather than permanent.",
        "marker": "ARCHIVE",
        "marker_text": "Reference IDs are local to this volume. `[R01]` here is not `[R01]` in Volume I or Volume III. Carry the volume name with the ID.",
        "anchor": "These links are references for further study, not copied lesson collections.",
    },
    21: {
        "what": "Freeze the rules that keep future editions accurate and readable.",
        "how": "Label rule versus convention versus tooling, cite primary sources, record dates and versions, and regenerate reading formats from Markdown.",
        "why": "Without maintenance law, a reference slowly turns into folklore.",
        "marker": "ARCHIVE",
        "marker_text": "Change the Markdown first, regenerate DOCX and PDF after, and record the reason in the editorial record. Never hand-edit three versions into disagreement.",
        "anchor": None,
    },
}

# ---------------------------------------------------------------------------
# Volume III
# ---------------------------------------------------------------------------

V3_PREFACE = r"""
## Purpose and scope

Volume III gathers the wider computer-science and systems-engineering subjects that turn language knowledge into working software. It covers programming paradigms, mathematical reasoning, data structures, algorithms, type systems, memory, communication, databases, architecture, compilers, builds, debugging, testing, concurrency, performance, web and mobile engineering, secure software development, supply-chain integrity, and technical research.

It complements rather than replaces Volumes I and II. Volume I is the language map and source bibliography. Volume II explains declarations, definitions, scope, execution order, and common \"not defined\" failures. Volume III explains the wider science and engineering that make those mechanisms useful in complete systems.

**Teaching format:** concise introductions, ordered sequences, cause-and-effect explanations, comparison tables, small illustrative code fragments, and troubleshooting guidance. There are no mandatory labs, graded exercises, or large projects. Code fragments show what a mechanism does and why.

**Security scope:** cybersecurity is woven into each relevant subject and treated defensively. The emphasis is on secure design, safe implementation, prevention, validation, privacy, monitoring, recovery, and software integrity. It does not provide instructions for unauthorised access or attack reproduction.

## How to read this volume

Read every concept through the same ten questions:

1. **Definition:** What is it?
2. **Purpose:** Why does it exist?
3. **Prerequisites:** What must be understood first?
4. **Mechanism:** What happens internally?
5. **Order:** What happens before, during, and after it?
6. **Placement:** Where does it belong in a program or system?
7. **Comparison:** How do other languages or platforms express it?
8. **Failure:** What commonly goes wrong, and why?
9. **Recognition:** How can it be identified in unfamiliar code or documentation?
10. **Relationships:** Which other concepts depend on it?

A useful universal reading pattern is:

**Input → representation → validation → processing → state change → output → observation.**

A secure system adds a second question at every boundary: **who or what is allowed to provide, read, change, execute, or receive this information?** If a control cannot decide, the answer is not \"proceed\"; it is a recorded denied, unavailable, or unsupported state.

## What changed in the QAZ Edition

| Change | Reason |
|---|---|
| Corrected two in-text citation keys in Chapter 11: [R16] to [R11] for Kotlin Coroutines, and [R17] to [R10] for the Go Memory Model. | Both sources already existed in the bibliography under R11 and R10; the body keys pointed to empty slots. |
| Corrected the OWASP Top 10 link from `owasp.org/projects/Top-ten` to the canonical `owasp.org/Top10/` location. | Restores the cited awareness-list entry to a stable official URL. |
| Added the QAZ part-to-source map before the bibliography's editorial note. | Shows which anchors support each part without duplicating the bibliography. |
| Added the QAZ voice guide, WHAT / HOW / WHY chapter frames, QAZ markers, evidence classes, and mastery bridge. | Connects the volume to the QAZ method while keeping the reference/specification boundary explicit. |
| Kept the 19 December 2026 research snapshot and did not re-run every link check or execute the code fragments. | Preserves honest temporal provenance. |

## Series position

Volume III is the widest volume, not the first one. If a chapter assumes a term such as declaration, scope, linking, or temporal dead zone, Volume II owns that explanation. If a claim depends on a language version or standards snapshot, Volume I owns the date discipline and bibliography method. Volume III supplies the systems context that makes those details matter.
"""

V3_ARCHIVE = r"""
## QAZ // ARCHIVE — Volume III

**Keep with this edition**

- Architecture and data-flow diagrams with every trust boundary marked.
- Threat model assumptions, security decisions, and the evidence behind them.
- Test strategy, failed cases, and what the tests do not cover.
- Dependency inventory, SBOM or component record, build inputs, and artifact digest for releases.
- Incident, postmortem, and recovery notes with limitations and follow-up actions.

**Verification status**

The technical body comes from Source Edition 1.0. This QAZ Edition adds editorial framing and the repairs listed in the preface. Chapter 11 now cites the existing bibliography entries R11 and R10 instead of the empty keys R16 and R17, and the known OWASP link was corrected. The edition does not claim that every external URL resolved on the compile date or that illustrative fragments were executed as a test suite.

**Next dependency**

Return to Volume I for version and source discipline, and to Volume II when a system failure turns out to be a name-resolution, initialisation, or linking problem. The Complete Edition is the archive copy for reading and cross-volume study.

> **QAZ // ARCHIVE** — Security is a property of the whole lifecycle. So is honesty about what your evidence covers.
"""

V3_BLOCK_INSERTS = [
    {
        "before_heading": "### Editorial and version note",
        "text": r"""### QAZ part-to-source map

| Part | Primary anchors | What the anchors support |
|---|---|---|
| I — Ways of thinking | R1, R2, R6 | Mathematical foundations, curriculum areas, and Python's execution model. |
| II — Information and computation | R3, R4, R5, R18, R19 | Memory hierarchy, algorithms, data structures, product-design validation, and code-review data flow. |
| III — Building complete systems | R6–R9, R12–R15, R19, R20 | Language/runtime models, HTTP semantics, TLS, database transactions, compiler stages, and safe query construction. |
| IV — Correctness and performance | R8, R9, R10, R11, R21, R29, R30 | Memory models, concurrency and coroutines, logging, and reliability practice. |
| V — Platforms and secure engineering | R18–R28, R29, R30 | Defensive controls, frameworks, verification standards, SBOM guidance, and release integrity. |
| VI — Research and synthesis | All anchors, especially R2, R12–R15, R22–R28 | Cross-volume synthesis, source evaluation, and recognition tables. |

Entries R2–R5, R7–R11, R29, and R30 are retained as authoritative further reading where the body does not cite them inline. A reference list is a map of the evidence base, not a claim that every entry was quoted.

---
""",
    },
]

V3_FRAMES = {
    1: {
        "what": "Match the problem's shape to a paradigm without treating paradigms as rival tribes.",
        "how": "Compare imperative, declarative, object-oriented, functional, event-driven, reactive, and dataflow models; choose the simplest fit.",
        "why": "Structure decides which dependencies, side effects, and security boundaries stay visible.",
        "marker": "NOTE",
        "marker_text": "A language supporting four paradigms does not require four paradigms per module. Pick the model that makes state and failure paths obvious; fashion is not an architecture argument.",
        "anchor": "Do not choose a paradigm because it is fashionable.",
    },
    2: {
        "what": "Use logic, sets, relations, number representation, invariants, state machines, and growth intuition to describe programs precisely.",
        "how": "Write truth tables, identify invariants and transitions, and attach complexity budgets to untrusted input.",
        "why": "Precision about states and growth exposes both logic bugs and denial-of-service costs.",
        "marker": "VERIFY",
        "marker_text": "A state machine that allows an undocumented transition is an authorization bug in waiting. List permitted transitions, then test the rejected ones.",
        "anchor": "State machines are especially valuable for authorization and security-sensitive workflows",
    },
    3: {
        "what": "Select data structures by required operations, ordering, scale, and untrusted-input exposure.",
        "how": "Compare linear, hash, tree, heap, graph, and trie structures against access patterns.",
        "why": "Data shape controls both speed and attack surface; average-case claims are not guarantees.",
        "marker": "WARNING",
        "marker_text": "A hash table is not sorted, a heap is not fully sorted, and expected O(1) is not a promise to your adversary. If order or input control matters, say so explicitly.",
        "anchor": "A hash table is not automatically sorted.",
    },
    4: {
        "what": "Treat algorithms as preconditions plus representation plus procedure plus resource budget.",
        "how": "Check inputs, edge cases, time and space growth, and bounded work on untrusted data.",
        "why": "Choosing a textbook algorithm without its preconditions creates wrong results or avoidable exhaustion.",
        "marker": "VERIFY",
        "marker_text": "Binary search on unsorted data is not a speed upgrade; it is a random answer generator. Verify the precondition before admiring the complexity.",
        "anchor": "A common error is applying binary search to unsorted data",
    },
    5: {
        "what": "Separate names, values, types, references, objects, and storage lifetimes.",
        "how": "Distinguish static and dynamic checking, inference and generics, ownership, stack and heap, layout, and resource cleanup.",
        "why": "Type checking and memory safety are layers, not synonyms, and neither replaces explicit lifecycle handling.",
        "marker": "NOTE",
        "marker_text": "Garbage collection reclaims unreachable objects. It does not close your file handles, release your locks, or finish your transaction. Somebody still has to write the cleanup.",
        "anchor": "Garbage collection reduces some manual memory-management burdens",
    },
    6: {
        "what": "Treat every exchange as a versioned contract across a trust boundary.",
        "how": "Validate serialized input, define API inputs and outputs, trace HTTP, and apply authentication, transport security, timeouts, retries, and idempotency.",
        "why": "Malformed data, ambiguous retries, and blurred trust boundaries break systems even when each component appears to be working.",
        "marker": "WARNING",
        "marker_text": "A timeout is not proof that the server did nothing. If retrying the request can duplicate the effect, you do not have a retry rule; you have a bug with backoff.",
        "anchor": "Networks fail partially.",
    },
    7: {
        "what": "Model facts and constraints deliberately, then choose transaction and isolation semantics to match.",
        "how": "Use keys and constraints, deliberate normalisation, measured indexes, parameterized queries, and tested backup and restore.",
        "why": "Application correctness collapses when concurrency, migrations, or cross-system side effects escape the transaction.",
        "marker": "VERIFY",
        "marker_text": "A backup you have never restored is a hope with a storage bill. Verify restore, permissions, and recovery time before calling it a backup.",
        "anchor": "A backup is only useful when it can be restored.",
    },
    8: {
        "what": "Define components, responsibilities, contracts, and trust boundaries before implementation drifts.",
        "how": "Trade off monolith, modular, and distributed styles; manage coupling and cohesion; choose composition; state authority and compatibility rules.",
        "why": "Architecture is where security requirements and change costs become visible or get buried.",
        "marker": "WARNING",
        "marker_text": "Microservices do not grant scalability or security by existing. They add network boundaries, partial failure, version skew, and more places to log in. Draw the trust boundaries before the diagrams get exciting.",
        "anchor": "A microservice architecture is not automatically more scalable",
    },
    9: {
        "what": "Follow source from parsing through linking and loading, and reproduce the exact inputs of a build.",
        "how": "Identify pipeline stages, distinguish interpreter, JIT, and AOT, use build systems and lockfiles, and automate CI with narrow permissions.",
        "why": "Most \"it exists but cannot be found\" failures occur in a stage you skipped, and unreviewed build steps are supply-chain code.",
        "marker": "NOTE",
        "marker_text": "\"Compiled\" and \"interpreted\" describe an implementation, not a moral hierarchy. Name the pipeline stage that failed and the argument ends quickly.",
        "anchor": "Many modern languages combine techniques.",
    },
    10: {
        "what": "Classify failures, build meaningful evidence, and design tests with real oracles.",
        "how": "Use the first-error method, debugger concepts, test levels, assertions and invariants, observability, and blameless postmortems.",
        "why": "A test without an oracle proves activity, not correctness; an unread alert proves nothing at all.",
        "marker": "VERIFY",
        "marker_text": "A debugger shows one execution. A test suite samples selected executions. Neither proves all behaviour. State what your evidence covers and what it does not.",
        "anchor": "A debugger shows what happened in one execution. It does not prove that all possible executions are correct.",
    },
    11: {
        "what": "Distinguish concurrency, parallelism, asynchronous work, shared-state hazards, and cancellation lifetimes.",
        "how": "Define ownership, synchronisation, structured lifetimes, cancellation, shutdown, and error propagation.",
        "why": "Races, deadlocks, and stale authorisation checks appear when timing crosses state you did not protect.",
        "marker": "WARNING",
        "marker_text": "Shared mutable state is not the villain. Unsynchronised shared mutable state is. And an authorisation check performed before a race is just a historical opinion.",
        "anchor": "**Security connection:** shared mutable state can create authorization races",
    },
    12: {
        "what": "Measure resource use against a stated target and representative workload before changing code.",
        "how": "Track latency, throughput, and capacity; profile and benchmark; inspect locality and power costs; bound untrusted work.",
        "why": "Intuition is a poor profiler, and performance safeguards often double as availability and denial-of-service controls.",
        "marker": "WARNING",
        "marker_text": "Do not trade validation for throughput. A faster path that skips authorisation or bounds is just a more efficient way to fail.",
        "anchor": "Avoid creating a performance optimization that bypasses validation, authorization, or logging.",
    },
    13: {
        "what": "Understand platform lifecycle, storage, permissions, IPC, UI state, and release constraints on web and mobile.",
        "how": "Trace browser events, Android components and sandboxing, Compose state, Gradle, FFI and ABI boundaries, IPC contracts, and supported targets.",
        "why": "Platform rules decide what is possible and what is safe; hidden frontend controls never replace backend authority.",
        "marker": "VERIFY",
        "marker_text": "A UI control is a convenience, not a security gate. The trusted side enforces the rule; the client merely reports the user's intent.",
        "anchor": "A user interface may hide a control for convenience, but the backend must still enforce whether the action is allowed.",
    },
    14: {
        "what": "Build security into design, implementation, testing, release, monitoring, and recovery.",
        "how": "Use threat modelling, secure defaults, least privilege, complete mediation, context-correct encoding, parameterized queries, safe authentication and authorisation, secret handling, and fail-closed states.",
        "why": "A control that fails open or a secret in a log turns a small defect into a system compromise.",
        "marker": "WARNING",
        "marker_text": "Denied, unavailable, and unsupported are three different answers. None of them means \"sure, proceed.\" If a check cannot decide, it fails closed.",
        "anchor": "**Core rule:** never grant permission because a check failed",
    },
    15: {
        "what": "Treat dependencies, build tools, repositories, artifacts, and signing keys as part of the trusted system.",
        "how": "Manage dependency provenance, SBOMs, lockfiles, repository hygiene, signed releases, licence records, and tested recovery.",
        "why": "A verified source cannot protect you from an unreviewed dependency, a modified pipeline, or an untested restore.",
        "marker": "ARCHIVE",
        "marker_text": "Keep the source revision, lockfile, SBOM, build inputs, test results, and artifact digest with every release. When provenance is missing, the artifact is a claim, not evidence.",
        "anchor": "A trustworthy release process should identify its source revision",
    },
    16: {
        "what": "Read and evaluate specifications, official documentation, repositories, standards, and archives with appropriate skepticism.",
        "how": "Apply the source hierarchy, inspect repositories and licences, record version and date, and label historical archives.",
        "why": "A stale or popular source can be confidently wrong; a traceable method lets you revise without drama.",
        "marker": "VERIFY",
        "marker_text": "A tutorial contradicting a specification is not automatically wrong, but it is now a claim that needs a version, a citation, and a test. Popularity is not the tie-breaker.",
        "anchor": "A specification defines required behavior within its scope.",
    },
    17: {
        "what": "Follow one request end to end through UI, identity, validation, authorisation, data access, transport, rendering, logging, and recovery.",
        "how": "Map each stage to its computer-science concept, engineering concern, and defensive control.",
        "why": "Real failures live at boundaries; seeing the whole chain shows where to place the check.",
        "marker": "NOTE",
        "marker_text": "A failure at one boundary often surfaces at another. Classify the boundary first; the stack trace is just one witness, not the whole story.",
        "anchor": "The important point is that these are not isolated",
    },
    18: {
        "what": "Recognise common function and type, memory, concurrency, and error patterns across nine languages.",
        "how": "Use the tables as orientation, then verify each mechanism in the language specification and active toolchain.",
        "why": "Pattern recognition shortens onboarding; unverified transfer creates confident nonsense.",
        "marker": "NOTE",
        "marker_text": "A recognition table gives you a question to ask the language. It does not answer the question for you. Open the specification before making a rule.",
        "anchor": "These tables are orientation aids, not substitutes for each language's specification",
    },
    19: {
        "what": "A shared technical vocabulary for the systems, security, and reliability concepts in this volume.",
        "how": "Use the terms consistently in documentation, reviews, and incident notes.",
        "why": "Precise language reduces ambiguity when systems fail and stakes rise.",
        "marker": "ARCHIVE",
        "marker_text": "Archive definitions with the edition and date. Concepts look stable until context makes them ambiguous.",
        "anchor": None,
    },
    20: {
        "what": "Expose the primary and maintained sources behind Volume III, with citation numbers tied to the text.",
        "how": "Check by section, follow primary links, record versions and dates, and treat additional reading separately from claim support.",
        "why": "A dated, traceable bibliography makes the volume correctable.",
        "marker": "ARCHIVE",
        "marker_text": "Reference IDs are local to Volume III. Keep the edition date with each citation; a current-fact claim without a date is already stale.",
        "anchor": "**Source policy:** this compendium uses original explanations",
    },
}

# ---------------------------------------------------------------------------
# Volume metadata and source repairs
# ---------------------------------------------------------------------------

VOLUMES = {
    "v1": {
        "id": "v1",
        "order": 1,
        "roman": "I",
        "label": "VOLUME I",
        "cover_number": "I",
        "title": "Language Landscape, Execution Order, and Name Resolution",
        "series_subtitle": "Volume I — Language Landscape, Execution Order, and Name Resolution",
        "series_short": "Programming Language Bibliography · Volume I",
        "description": "Language landscape, dated version watchlist, source order, name resolution, and an auditable bibliography.",
        "output_stem": "Programming_Language_Bibliography_Volume_One_QAZ_Edition",
        "source_dir": "volume_one",
        "source_file": "Programming_Language_Bibliography_Compendium_Volume_One.md",
        "start_marker": "# 1. How the language landscape is measured",
        "preface": V1_PREFACE,
        "frames": V1_FRAMES,
        "block_inserts": V1_BLOCK_INSERTS,
        "archive": V1_ARCHIVE,
        "number_remap": None,
        "replacements": [
            (
                "https://www.postgresql.org/docs/current/sql-select.htm",
                "https://www.postgresql.org/docs/current/sql-select.html",
            ),
            (
                "Harvard CS50x 2026, for example, publishes a CC BY-NC-SA 4.0 license: attribution is required, commercial use is restricted, and adapted material must be shared under the same license. [R12-R13]",
                "Harvard CS50x 2026, for example, publishes a CC BY-NC-SA 4.0 license: attribution is required, commercial use is restricted, and adapted material must be shared under the same license. [R12-R13] Open Source Society University's computer-science curriculum is another curated map; its repository carries an MIT licence, but linked external courses may use different terms. [R11]",
            ),
            (
                "These questions are a reading aid, not a rigid universal compiler pipeline. A language may resolve declarations at compile time, bind some names at runtime, and initialize modules through a separate loader.",
                "These questions are a reading aid, not a rigid universal compiler pipeline. A language may resolve declarations at compile time, bind some names at runtime, and initialize modules through a separate loader. Volume II condenses this checklist into the mnemonic **NAME → SCOPE → DECLARATION → DEFINITION → INITIALIZATION → INVOCATION**.",
            ),
            (
                "The next language-specific volumes should use a consistent chapter pattern:",
                "Language-specific volumes in this series use a consistent chapter pattern:",
            ),
            (
                "These files are not replaced by this volume. Later work should compare them against the current official language sources, retain useful original explanations, remove duplicate coverage, and attach version/date labels to any claims that can change.",
                "These files are not replaced by this volume. Later work should compare them against the current official language sources, retain useful original explanations, remove duplicate coverage, and attach version/date labels to any claims that can change. Within the QAZ estate, they remain source material for comparison and later integration, not a canon to copy.",
            ),
        ],
    },
    "v2": {
        "id": "v2",
        "order": 2,
        "roman": "II",
        "label": "VOLUME II",
        "cover_number": "II",
        "title": "Universal Programming Structure & Execution Atlas",
        "series_subtitle": "Volume II — Universal Programming Structure & Execution Atlas",
        "series_short": "Programming Language Execution Atlas · Volume II",
        "description": "Declarations, definitions, binding, scope, visibility, initialization, imports, nested types, entry points, execution, and common errors across nine languages.",
        "output_stem": "Programming_Language_Execution_Atlas_Volume_Two_QAZ_Edition",
        "source_dir": "volume_two",
        "source_file": "Programming_Language_Execution_Atlas_Volume_Two.md",
        "start_marker": "# 1. The universal map: from source text to a running program",
        "preface": V2_PREFACE,
        "frames": V2_FRAMES,
        "block_inserts": V2_BLOCK_INSERTS,
        "archive": V2_ARCHIVE,
        "number_remap": None,
        "replacements": [
            (
                "```go\npackage main\n\nfunc main() {\n    fmt.Println(greeting())\n}\n\nfunc greeting() string {\n    return \"ready\"\n}\n```",
                "```go\npackage main\n\nimport \"fmt\"\n\nfunc main() {\n    fmt.Println(greeting())\n}\n\nfunc greeting() string {\n    return \"ready\"\n}\n```",
            ),
            (
                "In a complete file, `fmt` must also be imported. The example places `greeting` below `main` to illustrate that package-level functions are not required to be textually above their callers.",
                "`fmt` is imported explicitly because Go imports are file-scoped, not package-scoped. The example places `greeting` below `main` to show that package-level functions are not required to be textually above their callers.",
            ),
            (
                "A nested class has access rights to names in its enclosing class under the language rules, but it is otherwise a distinct type. [R07]",
                "Since C++11, a nested class is a member and has the same access rights to names in its enclosing class as any other member. It still has no implicit enclosing-object pointer and remains a distinct type. [R07]",
            ),
            (
                "The header makes the interface visible to `main.cpp`. The build separately compiles the source files and links the resulting object code. A declaration in a header does not automatically cause `calculator.cpp` to be compiled or linked.",
                "The header makes the interface visible to `main.cpp`. The build separately compiles the source files and links the resulting object code. A declaration in a header does not automatically cause `calculator.cpp` to be compiled or linked.\n\n`#pragma once` is widely supported but is not part of the ISO C++ standard. Include guards remain the portable choice when the build must work with arbitrary conforming toolchains.",
            ),
            (
                "An `import type` is specifically for type positions and is erased from emitted JavaScript. It cannot provide a runtime value to construct or call. [R14]",
                "An `import type` is specifically for type positions and is erased from emitted JavaScript. It cannot provide a runtime value to construct or call. [R14]\n\nThe `.js` extension in the specifier is intentional under modern ECMAScript module resolution: the TypeScript compiler resolves it to the corresponding source file, and the emitted JavaScript keeps a valid runtime path. Confirm the project's compiler and module-resolution settings before copying the pattern.",
            ),
            (
                "**End of Volume Two.**  \n**Status:** Complete first edition; update against the listed primary references when language versions or specifications change.",
                "**End of Volume II.**  \n**Status:** QAZ Edition 1.0. Update against the listed primary references when language versions or specifications change.",
            ),
        ],
    },
    "v3": {
        "id": "v3",
        "order": 3,
        "roman": "III",
        "label": "VOLUME III",
        "cover_number": "III",
        "title": "The Complete Programming, Computer Science & Secure Software Engineering Compendium",
        "series_subtitle": "Volume III — Final Integrated Volume",
        "series_short": "Complete Programming, Computer Science & Secure Software Engineering · Volume III",
        "description": "Paradigms, mathematics, data structures, algorithms, types, memory, APIs, databases, architecture, compilers, testing, concurrency, performance, web and mobile, defensive security, supply chain, and research method.",
        "output_stem": "Final_Programming_Compendium_Volume_Three_QAZ_Edition",
        "source_dir": "volume_three",
        "source_file": "Final_Programming_Compendium_Volume_Three.md",
        "start_marker": "# PART I — WAYS OF THINKING ABOUT PROGRAMS",
        "preface": V3_PREFACE,
        "frames": V3_FRAMES,
        "block_inserts": V3_BLOCK_INSERTS,
        "archive": V3_ARCHIVE,
        "number_remap": None,
        "replacements": [
            (
                "Kotlin coroutines provide suspending functions and structured concurrency abstractions; the coroutine documentation distinguishes coroutine suspension from blocking a thread [R16].",
                "Kotlin coroutines provide suspending functions and structured concurrency abstractions; the coroutine documentation distinguishes coroutine suspension from blocking a thread [R11].",
            ),
            (
                "Go's memory model explains when one goroutine's writes can be observed by another and advises synchronizing shared access [R17].",
                "Go's memory model explains when one goroutine's writes can be observed by another and advises synchronizing shared access [R10].",
            ),
            (
                "https://owasp.org/projects/Top-ten",
                "https://owasp.org/Top10/",
            ),
            (
                "**End of Volume Three — Final Integrated Volume.**",
                "**End of Volume III.**",
            ),
        ],
    },
}

COMPLETE = {
    "id": "complete",
    "label": "COMPLETE EDITION",
    "cover_number": "I·II·III",
    "output_stem": "QAZ_Programming_Compendium_Complete_Edition",
    "title": "The Complete Three-Volume Reference",
    "series_subtitle": "Complete Edition — Volumes I, II, and III",
    "series_short": "Complete Edition · Volumes I–III",
    "description": "Volumes I, II, and III in one archive edition, with unified contents, QAZ method, and local bibliographies preserved by volume.",
    "preface": r"""
## About the Complete Edition

This archive volume binds the three QAZ Edition volumes into one reading copy. The technical content and each volume's local bibliography are preserved in order. Volume I builds the language map and source discipline; Volume II opens the execution machinery across nine languages; Volume III extends the frame to computer science, systems engineering, defensive security, supply chain, and research method.

Each volume keeps its own reference IDs. `[R01]` in Volume I, Volume II, and Volume III points to three different entries. The series map below is the shortest path through the set.

The complete edition has one cover and one unified contents list. After that, each volume opens on a fresh page with its own preface, chapter frames, bibliography, and QAZ archive note.

> **QAZ // NOTE** — Three volumes, one standard: cite the primary source, date the snapshot, name the failure stage, and do not claim what you did not test.
""",
    "archive": r"""
## QAZ // ARCHIVE — Complete Edition

**Archive manifest**

| Item | Value |
|---|---|
| Edition | QAZ Edition 1.0 |
| Compiled | 22 December 2026 |
| Research snapshot | 19 December 2026 |
| Source edition | Source Edition 1.0 (Volumes I–III) |
| Markdown and editable source | Yes; Markdown is the canonical text source of this edition |
| Reading formats | DOCX and PDF generated from the QAZ Edition Markdown |
| Reference numbering | Local to each volume; not merged across the set |

**What this edition repairs**

- Volume I: PostgreSQL `SELECT` reference URL corrected; source-use map added; OSSU [R11] cited in the tier discussion.
- Volume II: cover title corrected; Go example completed with `import "fmt"`; portability and module-resolution notes added; nine-language diagnostic clue table added.
- Volume III: mismatched Chapter 11 citation keys corrected ([R16] to [R11] for Kotlin Coroutines; [R17] to [R10] for the Go Memory Model); OWASP Top 10 link corrected; part-to-source map added.

**What this edition does not claim**

- It is not a language specification, legal opinion, security certification, or certified course.
- It does not claim every external URL was re-requested on the compile date.
- It does not claim all illustrative snippets were compiled or executed as a test suite.
- Reading the set supports M0–M3 understanding. Higher mastery needs artefacts and assessment evidence.

**Maintenance**

Edit the Markdown source, regenerate DOCX and PDF from it, and record the reason for any change. Keep QAZ and Vera Bishop identities separate: this is a QAZ-voiced reference edition, not a merged persona output.

> **QAZ // ARCHIVE** — Vast in scope. Precise in execution. Uncompromising about facts. The bibliography is how the claim stays honest.
""",
}
