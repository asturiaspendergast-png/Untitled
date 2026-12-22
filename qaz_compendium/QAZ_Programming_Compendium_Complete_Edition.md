# QAZ // PROGRAMMING COMPENDIUM

## Complete Edition — Volumes I, II, and III

**QAZ Edition 1.0** · Compiled 22 December 2026 · Research snapshot 19 December 2026

*Complete Edition · Volumes I–III*

> **QAZ:** Vast in scope. Precise in execution. Uncompromising about facts.  
> — QAZ 4.0 Persona Charter

**Scope:** Volumes I, II, and III in one archive edition, with unified contents, QAZ method, and local bibliographies preserved by volume.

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

## Series map

| Volume | Question it answers | Main output | Primary evidence base |
|---|---|---|---|
| Volume I | What exists, which version is current in the snapshot, and what controls code placement? | Language landscape, version watchlist, order map, bibliography | Adoption surveys, primary language documentation, standards records |
| Volume II | Why does a definition appear to be missing? | Nine-language execution atlas and diagnostic methods | Language specifications and official references |
| Volume III | How do correct programs become reliable, secure systems? | Computer science, systems engineering, defensive security, supply chain, research method | Open curricula, specifications, RFCs, OWASP, NIST, maintained references |
| Complete Edition | How do the three volumes connect? | One archive edition with unified contents and QAZ method | All three volume bibliographies kept local to their volumes |

Reference identifiers are local to each volume. `[R01]` in Volume I, Volume II, and Volume III points to three different entries. Keep the volume name beside the identifier when you copy a claim into notes.

---

## About the Complete Edition

This archive volume binds the three QAZ Edition volumes into one reading copy. The technical content and each volume's local bibliography are preserved in order. Volume I builds the language map and source discipline; Volume II opens the execution machinery across nine languages; Volume III extends the frame to computer science, systems engineering, defensive security, supply chain, and research method.

Each volume keeps its own reference IDs. `[R01]` in Volume I, Volume II, and Volume III points to three different entries. The series map below is the shortest path through the set.

The complete edition has one cover and one unified contents list. After that, each volume opens on a fresh page with its own preface, chapter frames, bibliography, and QAZ archive note.

> **QAZ // NOTE** — Three volumes, one standard: cite the primary source, date the snapshot, name the failure stage, and do not claim what you did not test.

---

# VOLUME I — Language Landscape, Execution Order, and Name Resolution

**QAZ Edition 1.0** · Compiled 22 December 2026 · Research snapshot 19 December 2026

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

---

## 1. How the language landscape is measured

> **WHAT** — Distinguish self-reported use, public contributor activity, and search visibility as different signals.  
> **HOW** — Compare the Stack Overflow, Octoverse, TIOBE, and JetBrains snapshots, then apply a coverage rule instead of a popularity contest.  
> **WHY** — A single ranking hides the difference between usage, growth, and search attention; choosing a curriculum from that mistake produces a skewed map.

There is no single measurement that can truthfully answer "What is the most-used programming language?" Different reports count different things: developer survey responses, active contributors to public repositories, search-engine visibility, or the language ecosystems represented by a particular tool vendor's survey.

#### 1.1 Three useful signals

**Stack Overflow Developer Survey - self-reported use.** JavaScript was reported by 62.0% of respondents, SQL by 58.4%, HTML/CSS by 58.2%, Python by 58.0%, Bash/Shell by 51.3%, and TypeScript by 43.8%. Next came Java (27.6%), C# (27.1%), PowerShell (24.6%), C++ (24.3%), C (21.8%), Rust (18.0%), PHP (17.7%), Go (16.5%), Kotlin (10.8%), and other technologies. Respondents could select multiple technologies, so these figures are not shares that add to 100%. HTML/CSS and SQL are not the same kind of language as Python or C++. [R01]

**GitHub Octoverse - monthly contributors to public GitHub projects.** TypeScript ranked first, Python second, and JavaScript third. Between September 2025 and September 2026, the reported gains were 3.62 million monthly contributors for TypeScript, 3.23 million for Python, and 1.82 million for JavaScript. Rust had the fastest percentage growth among the top languages. Public GitHub contributor activity is not the whole software industry: private code, non-GitHub platforms, and non-code work are not measured in the same way. [R02]

**TIOBE Index - search-engine visibility.** The December 2026 report identifies Python, C, C++, and Java as its leading group. Its index is built from search-engine query hits for language-related terms. It is not a count of jobs, lines of production code, downloads, or active developers. Do not convert its index into a market-share claim. [R04-R05]

JetBrains' 2026 Developer Ecosystem survey adds another cross-check: its cleaned report is based on 28,945 developers and balances responses by geography, employment, programming languages, and JetBrains product use. It is useful as another survey perspective, but it has its own respondent and product-ecosystem profile. [R03]

#### 1.2 How to interpret the figures

Use the figures to choose what deserves coverage, not to decide what everyone must learn. A language may be common because it is embedded in existing business systems; another may be growing quickly because developers are starting new repositories with it. A lower survey percentage can still represent a critical specialist tool.

> **QAZ // VERIFY** — Before repeating any figure, record the survey year, respondent pool, and counting method. A number detached from its method is decoration, not evidence.

For this volume, the main selection rule is therefore a blend of:

- measured use in more than one source;
- importance to operating systems, web, mobile, data, cloud, and application development;
- educational value for learning different programming models;
- continued support by a language or platform maintainer;
- relevance to the user's existing C++, Python, Kotlin/Android, and shell-oriented work.

---

## 2. The major language families

> **WHAT** — Read a language by purpose, runtime environment, and one order rule that actually affects placement.  
> **HOW** — Traverse the profiles as an orientation map, tying each order note to its language's mechanism.  
> **WHY** — Surface familiarity hides structural differences; a Go method or a Rust `impl` block does not fit a class-shaped template.

The short profiles below give a starting orientation. They are not a quality ranking. Each language is described by what it is good at, the kind of environment that runs it, and one structural detail that matters when reading code.

> **QAZ // NOTE** — Every order note below is a compass needle, not a law for all languages. Volume II explains the full mechanism.

### 2.1 Broad-use languages and everyday development

#### JavaScript
**What it is:** A dynamic programming language standardized as ECMAScript. It is the main language of interactive web pages and is also used in server-side and desktop tooling through suitable runtimes.  
**Why it matters:** It connects browser interfaces, APIs, and many cross-platform tools.  
**Order note:** A normal function declaration can be called earlier in its scope because function declarations are instantiated before ordinary statement execution. A function stored in a `const`, and `let`/`const`/`class` bindings, must not be accessed before initialization; the temporal dead zone causes a `ReferenceError`. [R16]

#### Python
**What it is:** A high-level, general-purpose language with readable syntax and a large standard library. It is widely used in automation, data work, AI, education, testing, and web services.  
**Why it matters:** It makes program flow relatively easy to read while still supporting large applications.  
**Order note:** A Python module executes its top-level statements in order. Executing a `def` statement creates and binds the function at that point; its body does not run until called. A function body may refer to a module-level name that is assigned later, provided that assignment has happened before the function is called. [R14-R15]

#### SQL
**What it is:** A declarative language for querying and managing relational data. SQL describes the rows and results wanted; the database engine chooses an execution plan. SQL dialects differ between database products.  
**Why it matters:** Applications, analytics, reporting, and data systems all need reliable ways to store and query structured information.  
**Order note:** The logical meaning of a query is not the same as the text order in which clauses are written. A useful logical model is `FROM/JOIN -> WHERE -> GROUP BY -> HAVING -> SELECT -> ORDER BY -> LIMIT`. The database optimizer can choose a different physical execution plan while preserving the query's defined result. [R28]

#### TypeScript
**What it is:** JavaScript with a static type system and additional compile-time checks. TypeScript is normally transformed into JavaScript; the browser or JavaScript runtime executes the resulting JavaScript.  
**Why it matters:** It helps make larger JavaScript systems easier to navigate, refactor, and check before runtime.  
**Order note:** TypeScript's type declarations help the checker understand names and shapes; they do not create new runtime objects by themselves. Module imports, compiler settings, and the JavaScript runtime still determine whether the program loads and runs. TypeScript 6.0 was a transition release ahead of the native TypeScript 7.0 compiler port. [R17]

#### Java
**What it is:** A statically typed, class-based language that runs on the Java Virtual Machine or other supported runtimes.  
**Why it matters:** It is widely used in backend systems, enterprise applications, tooling, and Android-related ecosystems.  
**Order note:** Methods inside a class are generally found through the class declaration and do not need to appear above every call in the same way as a C function prototype. Static and instance field initialization, constructors, class initialization, imports, and classpath/module setup still have defined ordering rules. Nested classes can be static or inner. [R21]

#### C Sharp (C#)
**What it is:** A statically typed language in the .NET ecosystem, used for services, desktop software, enterprise systems, cloud applications, and games.  
**Why it matters:** It combines a mature runtime and libraries with strong type checking and modern application tooling.  
**Order note:** C# explicitly treats textual order as insignificant for many type members, including methods and nested types. Local variables must still be declared before use, and field initialization order can matter. [R22]

#### Go
**What it is:** A compiled, statically typed language designed for straightforward software construction, networking, concurrent services, and infrastructure tools.  
**Why it matters:** Its standard tooling, package model, and concurrency primitives make it common in cloud and backend systems.  
**Order note:** Package-level names belong to package scope, while local variables live in nested blocks and follow statement order. The package, module path, imports, build tags, and initializer dependencies still matter. [R23]

#### PHP
**What it is:** A server-side scripting language widely used to build web applications and content-driven sites.  
**Why it matters:** It remains important in existing web systems and in popular site and application platforms.  
**Order note:** The file, namespace, include/autoload path, and request/bootstrap sequence determine which declarations are available. A class can exist in the project but still be unavailable if its file is not loaded or its namespace is referenced incorrectly. [R27]

### 2.2 Systems, performance, and infrastructure

#### C
**What it is:** A procedural, compiled language with direct access to low-level data representation and platform interfaces.  
**Why it matters:** C is foundational in operating systems, embedded systems, libraries, device software, and language-runtime implementation.  
**Order note:** A declaration must be visible before a function or object is used. A function prototype can appear before a call while the full function body is provided later or in another source file; the linker then needs the matching definition. [R19-R20]

#### C++
**What it is:** A compiled, general-purpose language that extends C with classes, templates, stronger abstraction tools, exceptions, namespaces, and a large standard library.  
**Why it matters:** It is used in performance-sensitive software, game engines, desktop applications, embedded systems, and infrastructure.  
**Order note:** Distinguish declaration from definition. A function declaration tells the compiler the name and signature; the function definition supplies the body. A header often exposes declarations, while a source file supplies definitions. If the compiler accepts the call but the linker cannot find the body, the problem is later than name lookup. [R18-R20]

#### Rust
**What it is:** A compiled systems language focused on memory safety, predictable resource management, and performance.  
**Why it matters:** It is used in infrastructure, command-line tools, embedded work, and components where safety and control matter.  
**Order note:** Item declarations within a module are not generally restricted to appearing before their uses; local `let` bindings are sequential. Module paths, visibility, crate boundaries, and ownership/borrowing rules are separate concerns. [R24]

#### Bash and other shells
**What it is:** A family of command interpreters used to connect programs, automate operating-system tasks, and build scripts. Bash is one common shell; POSIX shells and other shells are not identical.  
**Why it matters:** Shell knowledge is useful for setup, deployment, diagnostics, file operations, and automation on Unix-like systems.  
**Order note:** A shell script is normally read as a sequence of commands. In a simple script, define a shell function before the first command that invokes it. Sourcing another file changes what definitions and variables are available in the current shell context. [R29]

#### PowerShell
**What it is:** An object-oriented command shell and scripting language with a pipeline that passes .NET objects rather than only plain text. It runs on Windows and is available cross-platform.  
**Why it matters:** It is especially useful for Windows administration, automation, configuration, and infrastructure tasks.  
**Order note:** Function and script scope, module import, dot-sourcing, and variable scope determine visibility. Do not assume that every pipeline element is just a text string; inspect the object's type and properties. [R30]

### 2.3 Mobile, client, data, and specialist languages

#### Kotlin
**What it is:** A statically typed language used on the JVM, for Android development, and in multiplatform projects.  
**Why it matters:** It is a major language for modern Android application development and can interoperate with Java.  
**Order note:** Top-level declarations live in package/file contexts and imports determine external names. A nested Kotlin class does not hold an outer instance unless it is marked `inner`; this is a frequent source of mistaken assumptions about nested definitions. [R25]

#### Swift
**What it is:** A compiled language designed for Apple's software platforms, with a strong emphasis on type safety and modern language features.  
**Why it matters:** It is the principal language for modern native Apple application development.  
**Order note:** Separate declarations, module imports, initialization, and runtime calls. The compiler can resolve many declarations across a module, but object initialization and property dependencies must still be valid. [R26]

#### R
**What it is:** A language and environment for statistical computing, data analysis, and visualization.  
**Why it matters:** It is widely used in statistics, research, public data, and reproducible analysis.  
**Order note:** Environments and lexical scoping determine where a name is found. Package loading and attached environments can change lookup paths, so a name that worked in one session may be absent or masked in another. [R31]

#### Ruby
**What it is:** A dynamic, object-oriented language known for readable syntax and web development ecosystems.  
**Why it matters:** It remains relevant to web applications, scripting, automation, and developer tooling.  
**Order note:** Source execution, `require`/`load`, constants, modules, and class reopening affect what has been defined at a given point. A constant can exist in a namespace different from the one being referenced.

#### Lua
**What it is:** A lightweight embeddable scripting language.  
**Why it matters:** It is used for application configuration, game scripting, embedded extensions, and automation where a small runtime is useful.  
**Order note:** Chunk execution is sequential, while functions create scopes and closures. A function name stored in a table or local variable must be bound before the code path tries to call it.

#### Dart
**What it is:** A client-focused language commonly associated with Flutter for building user interfaces across platforms.  
**Why it matters:** It can support a shared application codebase across mobile, desktop, and web targets.  
**Order note:** Libraries, imports, declarations, asynchronous operations, and widget construction are separate layers. A widget class being declared does not mean its build method has run; the framework calls lifecycle methods at defined times.

### 2.4 Web technologies that belong beside languages

**HTML** is a markup language that describes document structure. **CSS** is a style-sheet language that controls presentation. Neither should be labelled a general-purpose programming language in the same sense as JavaScript, Python, or C++. They are essential companions to JavaScript in browser development, and surveys often group HTML/CSS with programming technologies for convenience. [R16]

---

## 3. Current version and standards watchlist

> **WHAT** — Separate language standard, compiler, runtime, SDK, and library versions.  
> **HOW** — Treat each release entry as a dated snapshot and check target toolchain compatibility feature by feature.  
> **WHY** — A standard can be published while your compiler lags, and an SDK target can forbid a feature the language itself allows.

A language version, a compiler version, a runtime version, and a standard-library version are related but not interchangeable. For example, C++23 is the published language standard, while a specific GCC/Clang/MSVC release may implement only a subset of it. For mobile and web work, the runtime and deployment target can constrain available features as much as the language itself.

The following are **date-stamped research snapshots**, not permanent recommendations. Before using a feature, check the target compiler, runtime, SDK, and deployment platform.

**Python.** Python 3.15.3 was released 8 December 2026. Use the current stable release for reference; retain older project minimums when compatibility requires them. [R14]

**C++.** The published standard is C++23, ISO/IEC 14882:2024. C++26 remains a work-in-progress draft. Teach a widely supported C++20 baseline first, then label C++23 additions. Check compiler and library support feature-by-feature. [R18]

**C.** The published C standard is ISO/IEC 9899:2024 (C23). Compiler support may lag the published standard. State the selected `-std=` or compiler mode. [R19]

**Java.** JDK 27 is the current feature-release line; JDK 25 is the current LTS line in the release snapshot used for this volume. Choose an LTS runtime for stable projects unless a newer feature release is specifically required. [R21]

**C Sharp (C#).** C# 14 with .NET 10 is the current platform generation in the 2026 documentation snapshot. Match the language version to the target .NET SDK and project target framework. [R22]

**Go.** Go 1.26.12 was released 8 December 2026. Pin the toolchain in project metadata and read the relevant release notes. [R23]

**TypeScript.** TypeScript 6.0 is a transition release; TypeScript 7.0's native compiler port was announced in 2026. Confirm the exact compiler channel and compatibility before standardizing a build. [R17]

**Kotlin.** Kotlin 2.5.0 was released 2 December 2026. Android projects also depend on Android Gradle Plugin, Gradle, JDK, and Android SDK compatibility. [R25]

**Swift.** Swift 6.4.3 was announced 20 November 2026. Match the Swift toolchain to the Apple SDK/Xcode and deployment target. [R26]

**PHP.** PHP 8.6.1 was released 17 December 2026. Check each branch's active-support and security-support window. [R27]

**PostgreSQL.** PostgreSQL 19 was released 19 November 2026. This is a database-server version, not a new SQL language standard. SQL dialects remain product-specific. [R28]

**Rust.** The current Rust Book and Reference track the current stable toolchain and 2024 edition. Pin a toolchain where reproducibility matters; the edition is a language compatibility mode, not the compiler version. [R24]

**R.** R 4.6.2 is the stable release line in the dated snapshot; R 4.7.0 is a development line. Do not treat development manuals or preview packages as production-stable. [R31]

**Version discipline:** each lesson in later volumes should show (1) the language standard or edition, (2) the minimum compiler/runtime, (3) the target platform, and (4) the date checked. Mark draft, preview, experimental, or deprecated features explicitly.

> **QAZ // VERIFY** — A version number without an edition, toolchain, and platform is a rumour with better formatting. Record all four before relying on a feature.

---

## 4. The programming order map: a PEMDAS for code structure

> **WHAT** — Separate expression precedence from scope, binding, definition, initialization, and execution.  
> **HOW** — Run the six questions before moving code and follow the eight-step reading sequence on unfamiliar projects.  
> **WHY** — Moving a block upward fixes a binding problem only when binding was the failure; otherwise it just relocates the confusion.

PEMDAS helps determine how an expression is grouped. It does not explain how a compiler finds a function, how a module loads, when a variable receives a value, or why a class member is visible. Programming has several interacting orders.

### 4.1 The six questions to ask before moving code

**1. Which file, project, or build unit am I in?** The mechanism is the source file, package, module, translation unit, or project configuration. A file may not be included, a module may not be part of the build, or the wrong target may be compiled.

**2. Where is the name visible?** Check scope, namespace, package, class, import, and access modifier. Symptoms include `NameError`, `ReferenceError`, unknown identifier, inaccessible member, or unresolved import.

**3. Has the name been declared or bound yet?** Check the declaration point, `def`, assignment, import, or function/class binding. A sequential interpreter may reach a call before the binding exists.

**4. Is a full definition or implementation required now or later?** Distinguish declaration, definition, compiler, linker, and runtime loader. The compiler may know a signature while the linker cannot find the implementation.

**5. Has the required object or value been initialized?** Check constructors, field initializers, module initialization, and object lifetime. A name may exist while its value is still invalid, default, or not initialized.

**6. What actually executes next?** Follow the entry point, call graph, conditions, loops, callbacks, and asynchronous scheduling. Code may exist but the execution path never reaches it, or it may run later than expected.

These questions are a reading aid, not a rigid universal compiler pipeline. A language may resolve declarations at compile time, bind some names at runtime, and initialize modules through a separate loader. Volume II condenses this checklist into the mnemonic **NAME → SCOPE → DECLARATION → DEFINITION → INITIALIZATION → INVOCATION**.

> **QAZ // NOTE** — PEMDAS is arithmetic hygiene. The six questions are the diagnostic kit. Do not use one for the other's job.

### 4.2 Expression order is only one layer

Within a single expression, operator precedence and associativity decide how operations group. For example, multiplication is grouped before addition unless parentheses change the grouping. Parentheses do not fix a missing import, undeclared identifier, uninitialized object, or wrong module path.

Keep these concepts separate:

- **Precedence:** which operator binds more tightly.
- **Associativity:** how operators of equal precedence group.
- **Evaluation order:** when operands and subexpressions are actually evaluated; this can be language- and expression-specific.
- **Statement order:** which statement executes first in a sequential flow.
- **Declaration visibility:** where a name can be found.

### 4.3 A practical reading sequence

When opening an unfamiliar project, read in this order:

1. **Project entry point and build configuration:** find the executable target, module/package declaration, compiler version, and startup command.
2. **Imports and includes:** identify where external names are brought into the current file.
3. **Top-level declarations:** locate constants, types, class names, function signatures, and exported members.
4. **Type and object structure:** understand classes, interfaces, structs, modules, and their fields.
5. **Initialization:** determine which constructors, static initializers, module statements, or setup routines run first.
6. **Entry-point body:** follow the first executable path, not merely the first function in the file.
7. **Calls and control flow:** follow calls, branches, loops, event handlers, and asynchronous continuations.
8. **Cleanup and error flow:** identify return paths, exceptions, resource release, and shutdown.

This sequence is especially useful for code review and debugging because it follows dependencies before details.

---

## 5. Declarations, definitions, scope, imports, and nested types

> **WHAT** — Keep five ideas distinct: name, declaration, definition, binding, and scope. Imports and nesting do not collapse them.  
> **HOW** — Compare short examples across Python, C and C++, JavaScript, Java, C#, Kotlin, Go, and Rust.  
> **WHY** — "Missing" often means declared but not defined, defined but not imported, nested but not inner, or bound too late.

### 5.1 Five terms that are often confused

**Name:** the identifier written in source code, such as `build_report`.  
**Declaration:** introduces a name and tells the compiler or runtime what kind of thing it refers to. The required details vary by language.  
**Definition:** supplies the implementation or value for the declared entity. Some languages combine declaration and definition in one statement.  
**Binding:** associates a name with an object or value in a particular scope.  
**Scope:** the region in which a name can be found by the language's name-resolution rules.

An import does not magically create an implementation. It makes names from another module or package available through a language-specific lookup path. A linker does not search arbitrary folders for a function that was never declared or compiled into the program.

> **QAZ // WARNING** — An import is a lookup path, not a definition. A linker is not a search engine, and nesting is not inheritance. Keep all three sentences where you can see them.

### 5.2 Python: top-level statements execute in order

Python treats a module, function body, and class body as code blocks. At module level, statements execute in sequence. A `def` statement binds the function name when execution reaches it; defining a function does not execute the function body. [R15]

```python
# This call happens before the name is bound: NameError.
# print_status()

def print_status():
    print("ready")

print_status()  # The binding exists by this point.
```

A subtle but important distinction: this function can be defined before the function it calls, as long as the call occurs after the module has finished binding the referenced function.

```python
def start():
    show_status()  # Name looked up when start() runs.

def show_status():
    print("ready")

start()  # Both names are now bound.
```

**Why this matters:** when Python reports `NameError`, check whether execution reached the definition, whether the spelling matches, and whether the call is happening in the expected module or scope. Moving every function to the top is not always necessary; making the binding available before the call is.

### 5.3 C and C++: declaration versus definition

In C and C++, source order and translation units matter. A function needs a visible declaration at the point where it is called. The complete definition may appear later, or in another source file, provided the build and linker can connect them.

```cpp
int combine(int left, int right);  // declaration / function prototype

int main() {
    return combine(2, 3);          // compiler knows the signature
}

int combine(int left, int right) { // definition / implementation
    return left + right;
}
```

The prototype gives the compiler enough information to check the call. The linker later needs one matching function definition. If the prototype is absent, the compiler can reject the use. If the prototype exists but no implementation is linked, compilation may succeed and the linker can report an undefined reference or unresolved external.

**Headers:** a header commonly carries declarations that multiple source files need. The implementation is often placed in a `.c` or `.cpp` file. Templates and inline definitions have additional rules; do not assume every implementation can be hidden in one `.cpp` file. [R18-R20]

**Nested C++ class:** a class can declare another class inside it to group a type under an outer type's name. The nested type does not automatically contain an instance of the outer class. Access to outer object state still requires an object/reference or a suitable static design.

### 5.4 JavaScript: hoisting is not permission to use everything early

A function declaration can be referenced earlier in its scope. A function expression assigned to a variable is different: the variable's initialization still has to happen. `let`, `const`, and `class` bindings are in a temporal dead zone before their declaration is evaluated. [R16]

```javascript
start();                 // Works with a function declaration.
function start() { }

// const run = () => {}; // Do not call run() before this initializer.
```

Think of hoisting as a set of specific language rules, not as every line being physically moved to the top. The difference between a declaration and the value assigned to a variable is central.

### 5.5 Java, C#, Kotlin: class scope and local order are different

In C#, the language specification says textual order is insignificant for many type members, including methods and nested types. Local variables must still be defined before use; field initializer order can affect the values observed during construction. [R22]

Java methods are class members, so a method call does not generally require the method body to appear above the call. However, class initialization, superclass initialization, static field initialization, instance initialization, and constructor execution have specific ordering rules. Java's nested classes may be static nested classes or inner classes; an inner class has an enclosing instance. [R21]

Kotlin's nested class is static-like with respect to the outer instance: it does not implicitly keep a reference to an outer object. Marking it `inner` gives it an enclosing-instance reference and access to outer instance members. [R25]

**Important:** nested does not automatically mean inner, and inner does not mean inherited. Nesting organizes scope and access; inheritance creates a type relationship. These are separate concepts.

### 5.6 Go and Rust: package/module declarations versus local statements

In Go, a package contains multiple source files compiled together. Package-level declarations belong to package scope, but local statements and variables still follow block scope and execution flow. Import paths and the module definition (`go.mod`) determine which package is being used. [R23]

In Rust, item definitions belong to modules and crate structure; a function or type item can be organized separately from the runtime statement flow. Local `let` bindings are sequential. Visibility (`pub`), module paths, ownership, and borrowing are different checks and can each produce a different diagnostic. [R24]

---

## 6. Why a definition can appear to be missing

> **WHAT** — Identify the failed stage before editing code: parse, name resolution, import or loading, linking, initialization, or logic.  
> **HOW** — Read the first meaningful diagnostic, then run the nine-step sequence and check the frequent traps.  
> **WHY** — Diagnosis by stage turns a vague "not defined" message into a specific, testable cause.

A message such as "not defined", "unknown name", "cannot find symbol", or "undefined reference" does not identify one universal problem. The exact wording depends on the stage that failed.

> **QAZ // VERIFY** — Copy the exact diagnostic text, not your memory of it. The stage hides in the wording.

### 6.1 Identify the failure stage first

**Parse / syntax.** The source cannot be read as valid language grammar. Typical clues are a missing colon, bracket, quote, semicolon, indentation level, or malformed declaration.

**Name resolution / compile-time checking.** A name, type, member, or overload cannot be found or does not fit. Typical clues include `NameError`, `ReferenceError`, undeclared identifier, cannot find symbol, or inaccessible member.

**Import / module loading.** The requested module, package, class, or file is not found or not loadable. Typical clues include `ModuleNotFoundError`, package-not-found messages, classpath/module errors, or failed imports/includes.

**Linking.** A declaration was accepted, but the required compiled definition or symbol is absent or incompatible. Typical clues include `undefined reference`, unresolved external, or duplicate symbol.

**Initialization / runtime.** The code exists, but an object, value, resource, or dependency is not ready or valid. Typical clues include null/None access, uninitialized state, missing configuration, or initialization cycle.

**Logic / execution path.** The code is valid, but the expected branch or call never occurs. The function exists, but a breakpoint is never reached; a callback was not registered; or a condition is false.

### 6.2 A dependable diagnosis sequence

1. Read the **first meaningful diagnostic**, not just the last line in a long error cascade. Later errors can be consequences of the first missing symbol or malformed statement.
2. Confirm the exact **identifier spelling and capitalization**. Many languages distinguish `UserName`, `username`, and `userName`.
3. Confirm **scope**. Is the name local to another function, private to a class, in a namespace, in a module, or in a different package?
4. Confirm **file inclusion and import path**. Is the file part of the project/build? Is the module installed or packaged? Is the import relative to the expected working directory?
5. Confirm **declaration timing**. Does this language require the declaration before use? Has a sequential `def`, assignment, or import statement executed before the call?
6. Confirm **implementation and link**. In C/C++, is there a matching definition with the same signature and linkage? Is its source file included in the build?
7. Confirm **object initialization**. Is the constructor or setup path executed? Is the value set before it is read?
8. Confirm **runtime and build versions**. Is the interpreter/compiler/SDK the one the project expects? Is the correct build target selected?
9. Confirm **execution path**. Is the function called, or is it only declared? Does a branch, event, callback, or asynchronous operation prevent the expected line from running?

### 6.3 Frequent traps

- **A class exists but its file is not loaded.** A project folder is not automatically a module import path.
- **A method exists but is called as a free function.** A method may require an instance (`object.method()`), or may be static and called through a type, depending on the language.
- **The member is private.** Existence does not guarantee access from the current scope.
- **The type name is right but the namespace is wrong.** Fully qualify it or import the correct namespace/module.
- **A circular import exposes a partially initialized module.** Reorganize shared definitions into a lower-level module or delay a dependency where the language permits it.
- **Declaration and definition do not match.** Parameter types, namespace, calling convention, linkage, or spelling can make the implementation a different symbol.
- **A local name shadows another name.** The nearest binding may hide the one expected from an outer scope.
- **A SQL alias is referenced in the wrong logical phase.** In PostgreSQL, `WHERE` is processed before the output list is formed, so an output alias is not generally available to `WHERE`; repeat the expression or place it in a subquery/CTE. [R28]
- **A stale binary or generated file is being run.** Verify the build output and active entry point, not just the source file currently open.

---

## 7. Trusted-source and open-resource research policy

> **WHAT** — Rank sources by authority and audit the bibliography before trusting a claim.  
> **HOW** — Apply the source tiers, record provenance and licences, and collect metadata instead of copying lesson text.  
> **WHY** — Popular answers age badly, and public repositories are not automatically reusable. Provenance keeps the text honest and updateable.

This compendium will grow by combining multiple trustworthy sources. The goal is not to download every page from every site. The goal is to identify authoritative facts, preserve provenance, and write original explanations that can be updated when the language changes.

### 7.1 Source quality tiers

**Tier 1 - Primary authority**  
Language specifications, standards bodies, official language manuals, maintainer documentation, compiler/runtime release notes, and official API references. These determine what the language actually permits and what version is current.

**Tier 2 - Established educational material**  
University open courses, open textbooks, university lecture notes, and well-maintained computer-science curricula. Read the course license and the licenses of any embedded or linked third-party assets separately. Harvard CS50x 2026, for example, publishes a CC BY-NC-SA 4.0 license: attribution is required, commercial use is restricted, and adapted material must be shared under the same license. [R12-R13] Open Source Society University's computer-science curriculum is another curated map; its repository carries an MIT licence, but linked external courses may use different terms. [R11]

**Tier 3 - GitHub and other public source repositories**  
A public repository is a place to inspect code, documentation, issues, tests, release history, and project design. It is not automatically permission to reproduce the contents. GitHub explains that a repository without a license remains under default copyright: other users may view and fork it under GitHub's terms, but cannot assume general rights to reproduce, distribute, or create derivative works. [R07]

Before treating a repository as a trusted learning reference, examine:

- the exact `LICENSE` file and whether it covers the specific file being used;
- maintainers, releases, recent activity, and project ownership;
- tests, CI workflows, build reproducibility, and security advisories;
- issue quality and whether known limitations are documented;
- dependencies and whether the project is maintained or archived;
- whether bundled examples, documentation, logos, or datasets have separate licenses.

Stars and forks are discovery signals, not proof of correctness or security. The GitHub repository-languages endpoint can report language byte counts for a given repository; it is repository metadata, not a global labor-market ranking. [R06]

> **QAZ // NOTE** — A star count measures attention. A licence measures permission. Neither measures correctness. Check the primary source.

**Tier 4 - Specialist articles, books, Q&A, and community discussion**  
These are valuable for alternative explanations and discovering common problems. Verify claims against primary references before making them rules in the compendium. Community answers can describe a version-specific workaround that is no longer correct.

**Historical tier - Internet Archive / Wayback Machine**  
Use archived pages to understand how a language, framework, API, or tutorial changed over time. Record the capture timestamp and compare it with the current maintainer documentation. The Archive notes that pages may be absent because of robots exclusions, owner requests, password protection, or inaccessible content, and that JavaScript-heavy pages may not retain their original behavior. An archived page is historical evidence, not proof that its content is current or licensed for republication. [R09-R10]

### 7.2 How to make the bibliography auditable

Every source record should store:

- title, publisher/maintainer, canonical URL, access date, and publication or release date;
- source type (standard, official documentation, survey, course, repository, historical archive);
- language, tool, or concept covered;
- version/edition observed;
- license and attribution requirements where content is reused;
- short original note explaining why the source is useful;
- confidence status: primary, corroborating, historical, or community lead.

Use the SPDX License List to normalize license identifiers such as MIT, Apache-2.0, BSD-3-Clause, and CC BY-NC-SA 4.0. SPDX identification is a way to label a license consistently; it does not grant rights that the source owner did not grant. [R08]

### 7.3 Metadata-first collection without copying lesson text

For a permitted source, collect only the metadata needed to make a research index: canonical title, URL, publisher, date, version, language/topic tags, headings where allowed, and license/provenance information. Then consult the primary reference and write a new explanation in the compendium's own words. If a source prohibits automated access, do not crawl it; use its public search, documented API, downloadable open dataset, or manual citation workflow instead.

This method is more durable than a scraped mirror. It keeps the source of truth at the maintainer's site, makes revisions easier to spot, and avoids blending incompatible or outdated tutorial fragments into one large document.

---

## 8. Bibliography and reference index

> **WHAT** — Use the citation keys as a traceable evidence layer, not as decoration.  
> **HOW** — Read entries by type (signals, provenance, primary documentation), follow canonical links, and check the snapshot date.  
> **WHY** — A claim you cannot trace cannot be revised when the language or standard changes.

All links below were checked or re-confirmed for this research edition on **19 December 2026**. Version and release statements are date-specific. Always follow the live maintainer documentation for updates.

> **QAZ // ARCHIVE** — Keep the citation ID, snapshot date, and exact supported claim. In this volume, R01-R31 are local to Volume I.

### Research and adoption signals

**R01 - Stack Overflow, 2026 Developer Survey: languages data.** Survey results for programming, scripting, and markup language use; includes respondent counts and percentages. [Open survey data](https://survey.stackoverflow.co/2026/technology/data/languages)

**R02 - GitHub, Octoverse 2026.** Public GitHub contributor activity and language trends, including the TypeScript/Python/JavaScript ordering. [Read Octoverse](https://blog.github.com/news-insights/octoverse/octoverse-commits-pushes-reach-new-highs-in-2026-as-developers-build-with-agents/)

**R03 - JetBrains, State of Developer Ecosystem 2026.** Survey methodology and results based on 28,945 cleaned responses. [Read the report](https://devecosystem.jetbrains.com/)

**R04 - TIOBE, December 2026 index.** Search-visibility index and monthly language ordering. [Read the index](https://www.tiobe.com/tiobe-index/)

**R05 - TIOBE, Index definition and methodology.** Explains that the index is based on search-engine result counts for language-related queries. [Read methodology](https://www.tiobe.com/tiobe-index/programminglanguages_definition/)

### Open-source provenance and historical research

**R06 - GitHub REST API, list repository languages.** Returns language byte counts for a specified repository. [API reference](https://docs.github.com/en/rest/repos/repos#list-repository-languages)

**R07 - GitHub Docs, licensing a repository.** Explains the importance of an explicit license and the consequences of publishing without one. [Read license guidance](https://docs.github.com/en/repositories/managing-your-repositorys-settings-and-features/customizing-your-repository/licensing-a-repository)

**R08 - SPDX, License List.** Standardized license identifiers and license texts. [Browse the SPDX list](https://spdx.org/licenses/)

**R09 - Internet Archive, Wayback Machine general information.** Background on web preservation and limitations of archived dynamic pages. [Read Archive help](https://archivesupport.zendesk.com/hc/en-us/articles/360004716091-Wayback-Machine-General-Information)

**R10 - Internet Archive, using the Wayback Machine.** Explains URL/time-range lookup and why some sites/pages are not included. [Read user guide](https://archivesupport.zendesk.com/hc/en-us/articles/360004651732-Using-The-Wayback-Machine)

**R11 - Open Source Society University, Computer Science curriculum.** Curated open curriculum map; the repository has its own MIT license, while external courses linked from it may carry separate terms. [View curriculum](https://github.com/ossu/computer-science) · [View repository license](https://github.com/ossu/computer-science/blob/master/LICENSE)

**R12 - Harvard CS50x 2026.** OpenCourseWare spanning C, Python, SQL, HTML, CSS, and JavaScript, with broader computer-science foundations. [View course](https://cs50.harvard.edu/x/)

**R13 - Harvard CS50x 2026, license.** CC BY-NC-SA 4.0 terms for course material. [Read the license](https://cs50.harvard.edu/x/license/)

### Language specifications, manuals, and releases

**R14 - Python.org, documentation by version.** Versioned official Python manuals; Python 3.15.3 release record. [Browse versions](https://www.python.org/doc/versions/) · [Python 3.15.3 release](https://www.python.org/downloads/release/python-3153/)

**R15 - Python Language Reference, execution model.** Code blocks, name binding, scope, and resolution. [Read execution model](https://docs.python.org/3.15/reference/executionmodel.html)

**R16 - MDN Web Docs, JavaScript Guide and reference.** JavaScript language concepts, function declarations, lexical declarations, and temporal dead zone. [JavaScript Guide](https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide) · [Hoisting](https://developer.mozilla.org/en-US/docs/Glossary/Hoisting) · [let](https://developer.mozilla.org/en-US/docs/Web/JavaScript/Reference/Statements/let)

**R17 - TypeScript Handbook and release notes.** TypeScript 6.0 transition release and TypeScript 7 native compiler-port announcements. [TypeScript Handbook](https://www.typescriptlang.org/docs/handbook/intro.html) · [6.0 release notes](https://www.typescriptlang.org/docs/handbook/release-notes/typescript-6-0.html) · [7.0 announcement](https://devblogs.microsoft.com/typescript/announcing-typescript-7-0/)

**R18 - ISO and Standard C++, C++23.** Published C++ standard ISO/IEC 14882:2024. [ISO record](https://www.iso.org/standard/83626.html) · [Standard C++ overview](https://isocpp.org/std/the-Standard)

**R19 - ISO, C23.** Published C standard ISO/IEC 9899:2024. [ISO record](https://www.iso.org/standard/82075.html)

**R20 - cppreference, definitions and One Definition Rule.** Secondary reference for declaration/definition distinctions and linking-related rules. [Read the reference](https://en.cppreference.com/w/cpp/language/definition)

**R21 - Oracle, Java Language Specification and tutorials.** Class initialization, nested classes, and enclosing-instance rules. [JLS class chapter](https://docs.oracle.com/javase/specs/jls/se26/html/jls-8.html) · [JLS execution chapter](https://docs.oracle.com/javase/specs/jls/se26/html/jls-12.html) · [Nested classes tutorial](https://docs.oracle.com/javase/tutorial/java/javaOO/nested.html)

**R22 - Microsoft Learn, C Sharp language specification and .NET.** Declaration order, local scope, types, and current C# language documentation. [C# basic concepts](https://learn.microsoft.com/en-us/dotnet/csharp/language-reference/language-specification/basic-concepts) · [C# 14](https://learn.microsoft.com/en-us/dotnet/csharp/whats-new/csharp-14)

**R23 - The Go Authors, language specification and release history.** Packages, blocks, declarations, scope, and current release notes. [Go specification](https://go.dev/ref/spec) · [Release history](https://go.dev/doc/devel/release)

**R24 - Rust project, The Rust Reference and The Rust Programming Language.** Primary language reference, edition and module concepts. [Rust Reference](https://doc.rust-lang.org/stable/reference/) · [The Rust Book](https://doc.rust-lang.org/book/)

**R25 - Kotlin documentation.** Current 2.5.0 release notes and nested/inner class rules. [What's new in Kotlin 2.5](https://kotlinlang.org/docs/whatsnew25.html) · [Nested and inner classes](https://kotlinlang.org/docs/nested-classes.html)

**R26 - Swift.org and Swift documentation.** Swift language guide, toolchains, and release announcements. [Swift language guide](https://docs.swift.org/swift-book/documentation/the-swift-programming-language/) · [Swift 6.4.3 announcement](https://forums.swift.org/t/announcing-swift-6-4-3/90941)

**R27 - PHP.net, language manual and release history.** PHP language reference and PHP 8.6.1 release record. [PHP manual](https://www.php.net/manual/en/) · [PHP releases](https://www.php.net/releases/)

**R28 - PostgreSQL 19 documentation.** SQL tutorial and the `SELECT` command's logical processing rules. [PostgreSQL 19 tutorial](https://www.postgresql.org/docs/current/tutorial.html) · [SELECT reference](https://www.postgresql.org/docs/current/sql-select.html)

**R29 - GNU Project, Bash Reference Manual.** Bash syntax, commands, functions, and shell execution. [Bash manual](https://www.gnu.org/software/bash/manual/bash.html)

**R30 - Microsoft Learn, PowerShell documentation.** PowerShell language, cmdlets, objects, modules, and scope. [PowerShell docs](https://learn.microsoft.com/en-us/powershell/)

**R31 - The R Project, manuals and release information.** R language reference and user manuals. [R manuals](https://cran.r-project.org/manuals.html) · [R project](https://www.r-project.org/)

---

### QAZ source-use map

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

## 9. How Volume One fits into the larger compendium

> **WHAT** — Hand off from the language landscape and source order to execution mechanics in Volume II and systems in Volume III.  
> **HOW** — Use one ten-part chapter pattern and preserve existing QAZ library material as source material, not replacement.  
> **WHY** — The series only works if every volume keeps one evidence standard and a clear boundary.

This first volume establishes the research base and the shared vocabulary. It also establishes an important correction to many programming explanations: **code placement is language-specific.** Some languages require a declaration before use; some resolve type members across an entire class or module; some execute top-level statements as they are encountered; and some separate compilation from linking.

Language-specific volumes in this series use a consistent chapter pattern:

1. What the language is and where it runs.
2. The smallest useful mental model: source file, module/package, build unit, and entry point.
3. Syntax and names: identifiers, values, types, operators, and block structure.
4. Order of operations: declarations, definitions, imports, initialization, and calls.
5. Functions and scope: parameters, return values, local and outer names, closures, and recursion.
6. Types and object structure: classes, structs, interfaces, nested types, inheritance, and composition where relevant.
7. Data flow and control flow: conditions, loops, collections, exceptions/errors, and asynchronous behavior.
8. Common diagnostics: what stage failed and what the message actually means.
9. Compact reference pages: keywords, operators, syntax forms, standard-library anchors, and version notes.
10. Bibliography: primary sources first, educational sources second, clearly labelled historical/community references last.

The language chapters should remain explanatory rather than lab-based. When a code fragment is necessary, explain each line's role and why it must appear before or after another line. Examples should be short enough to read as a single mechanism, not entire projects.

### Existing Library material identified for integration

The first semantic Library scan found existing QAZ course material that should be preserved and treated as source material for future editing:

> **QAZ // NOTE** — Existing course files are source material to compare and improve, not a canon to copy. Check them against primary references and keep their provenance.

- `L19_Python_Syntax_Types_Functions_Control_Flow_and_Modules_v0.1.md` and its DOCX companion: Python syntax, types, control flow, function parameters and returns, scope, imports, packages, and entry points.
- `Modern_CPP_Design_M00_M01_Curriculum.md` and its DOCX/PDF forms: C++ declarations, types, classes, lifetime, RAII, templates, compiler/linker concepts, and a C++20 teaching baseline with selected C++23 notes.
- `Modern_CPP_Design_Updated_Notes_14_Day_Course.pdf`: a modernization-oriented reference to a 2001 C++ design text, useful as advanced material rather than a beginner starting point.
- `QAZ_Master_Release_Roadmap_L00-L25_v1.1.docx`: a corrected sequence that separates C++ foundations from the Python phase and places Python data structures, files, exceptions, classes, and integration into later units.

These files are not replaced by this volume. Later work should compare them against the current official language sources, retain useful original explanations, remove duplicate coverage, and attach version/date labels to any claims that can change. Within the QAZ estate, they remain source material for comparison and later integration, not a canon to copy.

---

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

---

# VOLUME II — Universal Programming Structure & Execution Atlas

**QAZ Edition 1.0** · Compiled 22 December 2026 · Research snapshot 19 December 2026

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

---

## 1. The universal map: from source text to a running program

> **WHAT** — A nine-gate diagnostic map from source organisation through runtime behaviour.  
> **HOW** — Ask the six questions and assign each failure to its gate before reading more code.  
> **WHY** — Toolchains differ, but a failure at parsing, lookup, loading, initialisation, or execution requires different evidence and different repairs.

A useful mental model is a sequence of gates. A language may combine, reorder, or repeat some of these gates, but the questions remain useful.

1. **Source organization** — Which files belong to the program? What is a module, package, project, crate, or translation unit?
2. **Parsing** — Does the text follow the language grammar? Are braces, indentation, punctuation, and declarations syntactically valid?
3. **Name binding and lookup** — What entity does each name refer to? Is the name visible here? Is it hidden by another declaration?
4. **Static checks** — Do types, signatures, access rules, and compile-time constraints agree?
5. **Build or loading** — Are required modules, compiled objects, libraries, and runtime dependencies available?
6. **Initialization** — Have fields, global variables, modules, objects, and other required state been established?
7. **Entry point** — What causes the program's first application-level code to run?
8. **Execution** — Which statements are reached, in what order, and with which arguments?
9. **Runtime behavior** — Does the executed code complete, return a result, or raise/throw/panic because a runtime condition failed?

This is a diagnostic map, not a claim that every language uses a traditional compiler. Python and JavaScript commonly execute through language runtimes; TypeScript adds a static type-checking and transformation layer; Java and C# commonly compile to intermediate representations; C++, Go, and Rust commonly build native executables. Build tools can add further stages.

> **QAZ // NOTE** — The map is a diagnostic sequence, not a claim that every language compiles in nine tidy steps. Collapse or reorder gates only when the language's model tells you to.

### The six questions to ask before moving code around

- **Was the name declared?** A declaration introduces a name or entity according to the language's rules.
- **Is it in scope?** Scope is the region where that name can be referred to without a different qualification mechanism.
- **Is it accessible?** Visibility/access control can restrict use even when the name is known.
- **Is a definition available?** A declaration can describe a function or type without supplying its implementation.
- **Has it been initialized?** Existing storage or a known name does not guarantee a useful value.
- **Does execution reach it?** A defined function does nothing until the program calls it or a framework invokes it.

These questions prevent a common mistake: treating every “not found” message as a demand to move a block of code upward.

---

## 2. The PEMDAS-inspired structure rule

> **WHAT** — Use NAME to SCOPE to DECLARATION to DEFINITION to INITIALIZATION to INVOCATION as a first-pass checklist.  
> **HOW** — Keep textual or declaration order, initialisation order, and runtime evaluation order separate.  
> **WHY** — Correct declaration order cannot rescue wrong initialisation order or an execution path that never arrives.

PEMDAS is a rule for interpreting mathematical expressions. Programming needs a related guide, but it is not a single rigid sequence of source-code lines. Use this **NAME → SCOPE → DECLARATION → DEFINITION → INITIALIZATION → INVOCATION** sequence as a first diagnostic pass.

- **NAME** — identify the exact identifier. Check spelling and capitalization.
- **SCOPE** — establish the region and namespace/module that contains it. Ask whether the name is visible here.
- **DECLARATION** — introduce the entity or its interface. Ask whether this language has seen a valid declaration at this point.
- **DEFINITION** — supply the complete entity or implementation where required. Ask whether the body or concrete type is available to the required build stage.
- **INITIALIZATION** — give storage or objects their starting state. Ask whether the value exists before it is read.
- **INVOCATION** — call the function, construct the object, or trigger the entry point. Ask whether control flow actually reaches it.

The sequence is a troubleshooting checklist, not a universal source-order law. Some languages make declarations visible across a whole class or module even when they appear later in the file. Others execute top-level statements in textual order. C++ can accept a function call through a prior prototype and link the implementation later. JavaScript allows certain function declarations to be called before their textual declaration but does not allow an early read of a `let` or `const` binding.

> **QAZ // WARNING** — The six-word chain is a checklist, not a source-layout law. Some languages resolve names across a whole class or module; others execute each top-level statement as they reach it.

### Three kinds of order that must not be confused

**1. Textual or declaration order:** where a name appears in source and when the language considers it in scope.

**2. Initialization order:** when fields, objects, modules, or package-level values receive their initial values. This can follow textual order, dependency order, inheritance order, or language-specific rules.

**3. Runtime evaluation order:** the order in which expressions, function calls, branches, and statements actually execute.

A program can have the correct declaration order and still have incorrect initialization order. It can initialize every value correctly and still fail because the relevant branch never calls the function.

---

## 3. The vocabulary: similar words, different jobs

> **WHAT** — Keep identifier, declaration, definition, binding, scope, visibility, lookup, initialisation, and runtime distinct.  
> **HOW** — Use these definitions as labels when reading diagnostics and documentation.  
> **WHY** — Fuzzy vocabulary produces fuzzy fixes, such as moving code to repair an access-control error.

**Identifier / name** — the written label used to refer to a variable, function, class, module, property, or other entity.

**Declaration** — introduces an entity or tells the language that an entity exists. In some languages, a declaration also defines the entity.

**Definition** — supplies the complete entity or implementation required by the language. The precise boundary differs by language.

**Binding** — connects a name to an entity or value. Python documentation uses name binding as a central term; other languages describe related processes through declarations, lookup, and name resolution.

**Scope** — the source region in which a name can be referred to. Scope is not the same as access control.

**Visibility / accessibility** — whether a part of the program is permitted to use an entity. `private`, `protected`, `public`, module exports, and Rust visibility are examples of access rules.

**Name lookup / resolution** — the process that determines which declaration a name refers to. Shadowing, namespaces, modules, imports, and overloads affect the result.

**Initialization** — establishing the initial value or state of a variable, field, object, module, or package.

**Definition site** — the place where the complete declaration or implementation is written.

**Call site** — the place where a function or method is invoked.

**Entry point** — the designated start of an application. It may be a `main` function, a module/script, an event loop, or a host-controlled entry module.

**Compile-time / static time** — a check or transformation performed before normal runtime execution. The exact compiler pipeline differs.

**Link time** — the stage that connects separately compiled code and libraries, where that model is used.

**Runtime** — the period when the program is executing.

> **QAZ // NOTE** — Scope is not access control. Link time is not load time. Definition site is not call site. If two terms merge in your head, a diagnostic will eventually exploit the confusion.

**Module / package / namespace / crate / translation unit** — organizational units that are not interchangeable. A module can be a runtime unit, a compile unit, an access boundary, or some combination depending on the language.

---

## 4. Nine-language overview

> **WHAT** — One orientation pass across the nine languages covered by this atlas.  
> **HOW** — Read each row as environment plus name rule plus warning; use the later chapters for mechanism.  
> **WHY** — The table gives you a starting point when an error crosses language boundaries.

- **Python** — interpreter/runtime; modules execute when loaded. Top-level statements execute in order; `def` and `class` bind names when reached.
- **C++** — translation units, compilation, linking, and runtime. A visible declaration can precede a later definition; name lookup and ODR/linking matter.
- **JavaScript** — script or ES module in a host runtime. Function declarations are hoisted; `let`, `const`, and class bindings have a temporal dead zone.
- **TypeScript** — type-checking and JavaScript emission/runtime. Runtime behavior follows JavaScript; type-only declarations can be erased.
- **Java** — compilation to JVM class files, loading, linking, and initialization. Class members have broad class scope, but local variables and field initializers have special rules.
- **C#** — compilation to .NET assemblies/intermediate language and runtime. Type members can be referenced before their textual declaration; local variables must be definitely assigned.
- **Kotlin** — compiler/runtime with JVM, Native, JS, and other targets. Normal file-level declarations use declaration scopes; statement scopes bind names by appearance.
- **Go** — package compilation/linking and runtime. Package-level declarations span the package; initialization follows dependency rules before `main`.
- **Rust** — crate/module compilation and linking. Module items are in scope throughout the module; local bindings follow lexical block rules.

The table is a quick orientation. The following chapters explain the exceptions that matter in practice.

> **QAZ // VERIFY** — Do not transfer a rule across rows without checking the target language and version. Rust's item scope is not Python's execution order, and TypeScript's type layer disappears before JavaScript runs.

---

## 5. Python: executed definitions, namespaces, and imports

> **WHAT** — Understand how Python binds functions and classes at statement execution and resolves names in function bodies.  
> **HOW** — Trace module execution, local-versus-global binding, imports, and the `__main__` entry convention.  
> **WHY** — `NameError`, `UnboundLocalError`, and circular-import confusion come from different runtime facts.

### 5.1 What happens when Python reads a file?

A Python module is a code block. When a script is run or a module is imported, its top-level statements execute in order. A `def` statement creates a function object and binds the function's name when execution reaches that statement. A `class` statement executes the class body and then binds the class name when that statement completes. [R01]

That gives Python an important distinction:

- Writing a function definition does not run the function body.
- Reaching the `def` statement creates/binds the function.
- Calling the function runs its body.
- Names used inside the body are generally resolved when that body executes, according to Python's scope rules.

```python

def make_message():
    return format_message()


def format_message():
    return "System ready"


print(make_message())
```

**What happens:** Python reaches the first `def` and binds `make_message`. It reaches the second `def` and binds `format_message`. It then reaches `print`, calls `make_message`, and the call to `format_message` can resolve the now-existing module-level name.

**Why this works:** The function body is not executed when Python first reaches `def make_message`. Its reference to `format_message` is looked up when `make_message` is called.

Compare that with a top-level call placed before the definition:

```python
print(make_message())  # NameError: name is not bound yet

def make_message():
    return "System ready"
```

Here the `print` statement executes before Python reaches the `def`. The later definition cannot repair a failure that has already occurred.

### 5.2 The most common Python “defined but not defined” error

```python
def calculate():
    print(total)
    total = 10

calculate()
```

This is not solved by moving the function definition higher. Because the function assigns to `total` somewhere in its body, Python treats `total` as a local name throughout that function unless declared `global` or `nonlocal`. The read occurs before the local assignment, so Python raises `UnboundLocalError`.

> **QAZ // WARNING** — Moving a function upward will not fix `UnboundLocalError`. Python already knows the name is local; the value simply does not exist yet. Fix the assignment model, not the scenery.

**Why:** Python determines local-name classification for a code block by examining name-binding operations in that block. A local variable's name can be known to the compiler while its value has not yet been assigned at runtime. [R01]

Prefer passing inputs into a function and returning results rather than relying on hidden global state:

```python
def calculate(total):
    return total + 10

result = calculate(5)
```

### 5.3 Imports and modules

A module is commonly one `.py` file. A package groups modules. An import both locates/loads a module according to Python's import system and binds the requested name in the importing scope. [R02]

```python
from calculations import add

answer = add(2, 3)
```

The import must identify the correct module and name. If the function exists in a different package, a different file, or under a different name, the import can fail even though a similarly named definition exists elsewhere.

**Circular import warning:** If module A imports B while B is still importing A, one module may observe the other before all of its top-level definitions have executed. This is one reason circular imports can produce confusing “partially initialized module” errors. Restructure shared definitions into a lower-level module or move an import into a function only when that dependency is genuinely runtime-specific. [R02]

### 5.4 Recommended Python file reading order

A readable conventional order is:

1. Module docstring and module-level purpose.
2. Standard-library imports.
3. Third-party imports.
4. Local project imports.
5. Constants and simple configuration values.
6. Class and function definitions.
7. `main()` orchestration function.
8. `if __name__ == "__main__":` entry-point guard.

This is a maintainability convention, not a requirement that every helper function must appear above every caller. The essential rule is that top-level calls must happen only after their referenced names have been bound. A `main()` function can be defined before helper functions and called after all definitions have executed.

---

## 6. C++: declarations, definitions, translation units, and linking

> **WHAT** — Separate declaration, definition, translation unit, header, and linker responsibility.  
> **HOW** — Use prototypes and headers for visibility; put definitions in compiled sources or visible template locations; check the ODR and the build inputs.  
> **WHY** — A compiler error about a name and a linker error about a symbol are different failures with different repair paths.

### 6.1 The prototype is the key to function order

C++ distinguishes a function declaration from its definition. A declaration introduces the function's name and type. A definition supplies the body. [R05][R06]

```cpp
int multiply(int left, int right); // declaration (prototype)

int main() {
    return multiply(3, 4);        // name is already declared
}

int multiply(int left, int right) { // definition
    return left * right;
}
```

**Step by step:**

1. The compiler reads the prototype and learns the function's return type, name, and parameters.
2. When it reaches `main`, the call can be checked against that declaration.
3. The later function body supplies the implementation.
4. The build must ensure the definition is part of the linked program.

**Why this matters:** In C++, a called function does not always need its complete body above the call site. It does need a suitable declaration visible at the relevant point, and a required definition must be supplied according to the One Definition Rule (ODR). [R05][R06]

### 6.2 Compile error versus linker error

These two messages mean different things:

- **Undeclared identifier / not declared in this scope:** the compiler cannot find a suitable declaration at the use site. Check spelling, namespace, header inclusion, and source order.
- **Undefined reference / unresolved external symbol:** the source call was accepted, but the linker could not find the required definition in the object files or libraries being linked. Check whether the `.cpp` file is part of the build, whether the implementation has the exact matching signature and namespace, and whether the correct library is linked.

A function body can exist on disk and still be absent from the build. “I wrote the definition” and “the linker received the definition” are two different facts.

### 6.3 Header and source-file relationship

A typical multi-file design uses a header to publish declarations and a source file to provide definitions:

```cpp
// calculator.hpp
#pragma once
int multiply(int left, int right);
```

```cpp
// calculator.cpp
#include "calculator.hpp"

int multiply(int left, int right) {
    return left * right;
}
```

```cpp
// main.cpp
#include "calculator.hpp"

int main() {
    return multiply(3, 4);
}
```

The header makes the interface visible to `main.cpp`. The build separately compiles the source files and links the resulting object code. A declaration in a header does not automatically cause `calculator.cpp` to be compiled or linked.

> **QAZ // WARNING** — `#pragma once` is common, not ISO C++. Use include guards when portability is part of the contract. And a header declaration does not drag its implementation into the link.

`#pragma once` is widely supported but is not part of the ISO C++ standard. Include guards remain the portable choice when the build must work with arbitrary conforming toolchains.

**Templates are a special case:** template definitions generally need to be visible where the compiler instantiates them, which is why template implementations are often placed in headers or included implementation files. This differs from the common non-template function declaration/definition arrangement.

### 6.4 Class member order and nested classes

A class declaration introduces a type and its members. A member function can be declared inside the class and defined later using the qualified name:

```cpp
class Device {
public:
    void start();
};

void Device::start() {
    // implementation
}
```

A nested class is a member type of the enclosing class:

```cpp
class Device {
public:
    class Port {
    public:
        int number{};
    };
};

Device::Port port;
```

**Important:** `Device::Port` is nested in the naming/access structure of `Device`, but it does not automatically contain a pointer to a particular `Device` object. Since C++11, a nested class is a member and has the same access rights to names in its enclosing class as any other member. It still has no implicit enclosing-object pointer and remains a distinct type. [R07]

### 6.5 C++ order checklist

- Include the headers that declare the names being used.
- Place a declaration before the first use when the name is not otherwise visible.
- Keep the definition in a compiled source file or visible template/header location as appropriate.
- Make sure all required source files and libraries are included in the build target.
- Use namespaces and exact signatures consistently.
- Treat global/static initialization as its own topic; initialization across translation units can be subtle and should not be used as an implicit dependency mechanism. [R08]

---

## 7. JavaScript: hoisting, temporal dead zones, and module execution

> **WHAT** — Distinguish function-declaration hoisting, `var` initialisation, lexical TDZ, and module bindings.  
> **HOW** — Inspect declaration form, script-versus-module mode, exports and imports, and the runtime path.  
> **WHY** — "Hoisted" does not mean "ready"; a binding can exist and still refuse access before initialisation.

### 7.1 Three declaration forms do not behave the same way

JavaScript has distinct rules for function declarations, `var`, and lexical declarations such as `let`, `const`, and `class`. “Hoisting” is a shorthand for parts of the language's declaration-instantiation behavior; it does not mean every declaration can be used safely before its line is reached. [R10][R11][R12]

#### Function declaration

```javascript
start();

function start() {
  console.log("Started");
}
```

A function declaration is available within its enclosing scope before its textual location, subject to the applicable script/module and block rules. [R10]

#### Function expression assigned to `const`

```javascript
start(); // ReferenceError: cannot access before initialization

const start = function () {
  console.log("Started");
};
```

The binding for `start` is lexical and is in its temporal dead zone (TDZ) before the declaration is evaluated. The function object is assigned only when execution reaches the initializer. [R11]

#### `var`

A `var` binding is created for its function or global scope and initialized to `undefined` before normal statement execution reaches its assignment. The assigned value is not hoisted. [R12]

```javascript
console.log(mode); // undefined
var mode = "ready";
```

The important lesson: a name existing in the environment does not prove that its intended value has been assigned.

> **QAZ // NOTE** — `var` gives you `undefined`; `let`, `const`, and `class` give you a TDZ error. Both say the value is not ready. Only one is polite enough to return a value.

### 7.2 Classes

Class declarations are lexical declarations and cannot be used before their declaration is evaluated. Do not treat classes like hoisted function declarations.

JavaScript's class body does not provide Java-style member nested-class syntax. A class can define a static property whose value is another class expression, or a class can be declared inside a function/block where it is local to that scope. This is different from a language feature that automatically binds a nested object to an instance of an outer class.

### 7.3 Modules

An ES module has its own scope. A name in one module is not automatically global to every other file. It must be exported by the source module and imported by the consumer. Static `import` declarations are module syntax and the runtime must load the source as a module. [R09]

```javascript
// math.js
export function add(a, b) {
  return a + b;
}
```

```javascript
// app.js
import { add } from "./math.js";

console.log(add(2, 3));
```

**Why a visible function may still be “not defined”:** it may be defined in `math.js` but not exported; exported under another name; imported from the wrong path; or consumed by a file running as a classic script rather than a module. Imported bindings are live bindings, but they remain read-only from the importer's side. [R09][R13]

### 7.4 Recommended JavaScript file organization

1. Imports.
2. Constants and configuration.
3. Small pure helper functions.
4. Classes and larger components.
5. Application setup / event registration.
6. Explicit startup call or exported entry function.

This is a readability convention. The language permits other valid arrangements. Avoid relying on hoisting to make a file hard to follow; write source in the order that makes dependencies obvious.

---

## 8. TypeScript: a type layer on top of JavaScript

> **WHAT** — Separate the static type layer from the emitted JavaScript runtime.  
> **HOW** — Use `import type` for type-only names, track declaration-merging limits, and check compiler and module settings.  
> **WHY** — A type the checker can see may leave no runtime value to call or construct.

### 8.1 The critical distinction

TypeScript adds static types, interfaces, type aliases, and compile-time checks to JavaScript. TypeScript code is normally transformed or emitted as JavaScript, and the runtime behavior is governed by the emitted JavaScript and its host. TypeScript's type system is not a second runtime that automatically creates objects for every type declaration. [R13][R14]

```typescript
interface User {
  name: string;
}

function greet(user: User): string {
  return `Hello, ${user.name}`;
}
```

`User` describes a type shape for the type checker. It does not create a JavaScript constructor named `User`.

### 8.2 Type-only imports

```typescript
import type { User } from "./user-types.js";
```

An `import type` is specifically for type positions and is erased from emitted JavaScript. It cannot provide a runtime value to construct or call. [R14]

The `.js` extension in the specifier is intentional under modern ECMAScript module resolution: the TypeScript compiler resolves it to the corresponding source file, and the emitted JavaScript keeps a valid runtime path. Confirm the project's compiler and module-resolution settings before copying the pattern.

This distinction explains an error pattern: the type checker recognizes a type name, but code later tries to use that name as if it were a runtime class or value.

> **QAZ // VERIFY** — If the type checker accepts a name and the runtime cannot find it, check whether it exists only at type level. Then check the emitted JavaScript and module-resolution settings.

A class can have both a type-side meaning and a runtime value-side meaning. An interface and a type alias are type-only constructs; they do not become JavaScript classes.

### 8.3 Declaration merging and nesting

TypeScript supports some declaration merging, such as compatible interface declarations and certain namespace combinations. It does **not** permit a class to merge with another class or with a variable in the same way. [R15]

Do not confuse declaration merging with nested classes. A namespace can group names, an interface can describe a shape, and a class creates a JavaScript runtime class value. These are different tools.

### 8.4 TypeScript order checklist

- First understand which names are type-only and which are runtime values.
- Use correct `import` versus `import type` forms.
- Confirm the module path and export name.
- Remember that JavaScript TDZ and hoisting rules still apply to emitted runtime declarations.
- Check compiler options such as module target and module resolution when imports behave differently between editor, build, and runtime.

---

## 9. Java: class scope, local variables, and initialization

> **WHAT** — Separate class-member scope from local definite assignment and class initialisation from object construction.  
> **HOW** — Trace static field initializers, instance initializers, constructors, nested versus inner classes, and launch mode.  
> **WHY** — Members can be referenced across the class while locals and initializer forward references still obey ordering rules.

### 9.1 Member declarations versus local variables

Java's class members are not generally required to appear before every method that uses them. A method can refer to another method or field declared later in the class body, subject to access, name resolution, and special forward-reference rules. Local variables have stricter rules: they must be in scope and definitely assigned before use. [R16]

```java
class Report {
    int total() {
        return calculate();
    }

    int calculate() {
        return 2 + 3;
    }
}
```

The later member method `calculate` is still a member of the same class. The compiler resolves the member within the class declaration.

By contrast, a local variable cannot simply be read before a declaration/assignment that makes it in scope and definitely assigned.

> **QAZ // NOTE** — A method may be declared below its caller because it is a class member. A local variable has no such luxury. Java keeps two rulebooks; so should you.

### 9.2 Static initialization and instance initialization

Class initialization is not the same as constructing each object. Static field initializers and static initializer blocks run as part of class initialization. Instance field initializers and instance initializer blocks participate in each new object's construction. The Java Virtual Machine initializes a class when a specified active use occurs, such as constructing an instance or invoking a static method declared by it. [R17]

```java
class Settings {
    static int base = 10;
    static { base = base + 5; }

    int limit = base * 2;
}
```

**What happens:** the class's static initialization establishes `base`. When an object is constructed, its instance field initializer computes `limit` from the then-established static value.

**Why textual order matters here:** initializer expressions execute in a defined order. A field may be in scope but still be subject to compile-time restrictions on forward references from initializers. A later field declaration is not always safe to read from an earlier initializer. [R18]

### 9.3 Nested and inner classes

Java distinguishes:

- **Static nested class:** nested in the containing class's namespace; it does not require an enclosing instance.
- **Inner class:** a non-static member class associated with an enclosing instance.
- **Local class:** declared within a block or method.

```java
class Outer {
    static class Nested { }
    class Inner { }
}
```

`new Outer.Nested()` needs no `Outer` instance. Creating `Inner` requires an enclosing `Outer` instance, such as `outer.new Inner()`.

### 9.4 Java file organization

A conventional source file uses an optional package declaration, imports, and top-level type declarations. Inside a class, arrange constants/fields, constructors, public API methods, private helpers, and nested types in a consistent style. The order is mainly for readers; it does not mean every method must precede its callers.

For application startup, inspect the exact Java launch mode and the selected class/module entry point. In the conventional launcher model, the JVM loads, links, initializes the initial class, and invokes an appropriate `main` method. [R17]

---

## 10. C#: declaration spaces, local definite assignment, and static initialization

> **WHAT** — Distinguish type and namespace member order, local definite assignment, and static initialisation order.  
> **HOW** — Read declaration space first, then field initializer order, static constructor rules, nested type access, and entry-point selection.  
> **WHY** — A valid `Main` or field can be ignored or read uninitialized when you confuse definition space with execution order.

### 10.1 Class members and local names

C# has different declaration spaces for namespaces, types, methods, and local blocks. The textual order of names in a namespace or type generally does not prevent one member from referring to another member declared later. Local variables, however, have their own lexical scope and must be definitely assigned before use. [R19]

```csharp
class Report
{
    int Total()
    {
        return Calculate();
    }

    int Calculate()
    {
        return 2 + 3;
    }
}
```

The class member `Calculate` is resolved as part of the type. A local variable inside `Total` follows local declaration and definite-assignment rules.

### 10.2 Static and instance field initialization

C# initializes fields to default values first, then runs field initializers in textual order within the applicable type part. A static constructor, when present, runs after static field initializers. A static constructor is invoked by the runtime according to type-initialization rules, not by an ordinary direct call from user code. [R20][R21]

This means code should not create hidden circular dependencies between static fields. If one initializer relies on another, put the dependency in a clear, controlled initialization routine or use a design that avoids order-sensitive global state.

> **QAZ // WARNING** — Do not build hidden dependencies between static field initializers, especially across partial declarations. If one field needs another, make the construction order explicit.

### 10.3 Nested classes

A nested C# type is declared inside another type. It can access private members of the containing type, but it does not automatically possess a reference to a particular containing object. To access instance members, it needs an instance reference.

### 10.4 C# entry-point choices

Traditional programs declare `static Main` in a type. Modern C# also supports top-level statements in the designated startup source file; these statements are transformed into an entry point by the compiler. When mixing top-level statements and explicit type declarations, respect the required source-file structure: top-level statements must precede namespace and type declarations in that file.

### 10.5 C# order checklist

- Type members can usually be read without regard to their relative textual positions.
- Local variables must be declared and definitely assigned before use.
- `using` directives and namespace qualification determine how external names are found.
- Static initialization order is separate from member name visibility.
- Check the startup project and entry point when a valid `Main` seems to be ignored.

---

## 11. Kotlin: declaration scopes, statement scopes, and `init`

> **WHAT** — Distinguish declaration scopes from statement scopes and class-body initialisation order.  
> **HOW** — Check top-level declarations, primary and secondary constructors, property initializers, `init` blocks, and nested versus `inner`.  
> **WHY** — Top-level functions can be referenced across the file while property and `init` execution still follows source order.

### 11.1 File-level declarations versus statements

Kotlin's specification distinguishes **declaration scopes** from **statement scopes**. A normal Kotlin file has a top-level declaration scope; declarations in that scope are available according to the scope rules rather than simply becoming visible only after the line where they appear. Statement scopes, such as function bodies and script top levels, bind names in order of appearance. [R22]

A function can be declared at file level without being placed inside a class. [R23]

```kotlin
fun launch(): String = prepare()

fun prepare(): String = "ready"
```

Both are top-level declarations in the file scope. This is different from local variables and statements inside a function, where a local binding becomes usable according to its statement position.

### 11.2 Class initialization order

A Kotlin primary constructor establishes constructor parameters and properties. Property initializers and `init` blocks execute in the order they appear in the class body. Secondary constructors delegate through the primary constructor when one exists. [R24]

```kotlin
class Device(val model: String) {
    val label = "Device: $model"

    init {
        println(label)
    }

    val ready = true
}
```

The property `label` is initialized before the `init` block that reads it. The later property `ready` is initialized after that block. This makes source order important for initialization even though class declarations themselves form a declaration scope.

> **QAZ // NOTE** — Top-level visibility and class-body initialisation are different clocks. File scope says the name exists; source order decides when the value does.

### 11.3 Nested versus inner classes

A nested Kotlin class is static-like by default: it does not hold an implicit reference to an instance of the outer class. Add the `inner` modifier when the nested class must access a specific outer instance. Do not confuse a nested class's lexical position with automatic object ownership.

### 11.4 Kotlin file organization

1. Package declaration (when used).
2. Imports.
3. Constants and top-level properties.
4. Top-level functions and types.
5. Application entry point or framework-facing declarations.

Within a class, place constructor/property declarations, `init` blocks, secondary constructors, functions, and nested declarations in an order that makes initialization dependencies obvious.

---

## 12. Go: package-wide declarations and initialization dependencies

> **WHAT** — Separate package scope, package initialisation order, file-scoped imports, and method declarations.  
> **HOW** — Trace imported-package initialisation, package-variable dependency order, `init` functions, and `main`.  
> **WHY** — Package-level names are visible across files, but local bindings and import lists follow different rules.

### 12.1 File and package structure

A Go source file begins with a package clause, followed by optional imports and then declarations. A package consists of one or more source files. Package-level constants, types, variables, and functions belong to the package and can be used across its files according to export and visibility rules. [R25]

```go
package main

import "fmt"

func main() {
    fmt.Println(greeting())
}

func greeting() string {
    return "ready"
}
```

`fmt` is imported explicitly because Go imports are file-scoped, not package-scoped. The example places `greeting` below `main` to show that package-level functions are not required to be textually above their callers.

> **QAZ // NOTE** — Go imports are file-scoped. A package-level declaration spans files; an import does not. That is why the complete example names `fmt` in its own file.

### 12.2 Local declarations are different

A local variable declared inside a function has a block scope that begins at its declaration point. A package-level name has package scope. Do not apply the package-level rule to a local variable inside a function. [R25]

### 12.3 Initialization order

Go initializes imported packages before the importing package. Within a package, package-level variables are initialized according to dependency rules. Then `init` functions run in the order described by the specification. The program's `main` function runs after program initialization. [R26]

This creates two separate orders:

- **Name availability:** package-level declarations are available throughout the package block.
- **Initialization:** dependency analysis determines which variable initialization expressions must be evaluated first; package initialization and `init` functions complete before `main`.

Avoid using `init` as a general replacement for explicit construction. Hidden initialization makes dependencies harder to trace.

### 12.4 Go method and type organization

Go does not have classes in the Java/C#/Kotlin sense. It uses named types, structs, interfaces, and methods with receiver declarations. A method is declared at package level with a receiver; it is not written inside the struct body. This is one reason the language's organization should not be forced into a class-based mental model.

---

## 13. Rust: module items, local bindings, and `impl`

> **WHAT** — Distinguish module items, local `let` bindings, visibility, traits, and `impl` blocks.  
> **HOW** — Check crate target, module path, `pub` visibility, associated-function versus method form, and ownership diagnostics.  
> **WHY** — Rust has item scope and lexical binding scope; neither should be read through a Java-style class lens.

### 13.1 Item order inside a module

Rust's reference defines items such as functions, structs, enums, traits, modules, constants, statics, and `impl` blocks. Items declared directly in a module have a scope that extends from the beginning to the end of that module, so they can generally refer to other module items regardless of textual order. Local `let` bindings follow block-local rules. [R27][R28]

```rust
fn main() {
    println!("{}", greeting());
}

fn greeting() -> &'static str {
    "ready"
}
```

The item `greeting` is in the module's item scope. It does not need to appear above `main`.

### 13.2 Rust does not use classes

A common object-oriented structure is expressed with:

> **QAZ // NOTE** — Rust does not have classes. `struct`, `enum`, `trait`, `impl`, and `mod` split the jobs that a class-based language may bundle into one declaration.

- `struct` for data shape,
- `enum` for a closed set of variants,
- `trait` for shared behavior contracts,
- `impl` for associated functions and methods,
- `mod` for module boundaries.

```rust
struct Device {
    model: String,
}

impl Device {
    fn new(model: String) -> Self {
        Self { model }
    }

    fn model(&self) -> &str {
        &self.model
    }
}
```

`Device` is the type. The `impl Device` block associates behavior with it. `new` is an associated function because it has no `self` parameter. `model` is a method because it receives `&self`.

### 13.3 Modules and visibility

A module organizes item paths. `use` brings paths into scope for convenient reference; it does not copy a function body into the current file. Visibility controls what can be accessed from outside a module. Rust name resolution also considers namespaces and may resolve names in multiple stages, including macro expansion and type-relative resolution. [R29]

### 13.4 Rust order checklist

- Confirm the item is declared in the correct module or imported through the correct path.
- Confirm `pub` visibility where access crosses a module boundary.
- Distinguish a module item from a local `let` binding.
- Distinguish an associated function from a method with `self`.
- Check whether the file is part of the intended crate target (`lib`, `bin`, integration test, or example).

---

## 14. Nested definitions: what “inside a class” really means

> **WHAT** — Distinguish lexical nesting, namespace membership, and object ownership across the nine languages.  
> **HOW** — Ask whether nested code is a type, helper, state, or outer-instance user, then compare language defaults.  
> **WHY** — "Nested" never automatically means "inner". If per-object state is needed, a field may be clearer than a nested class.

“Nested” can describe several different mechanisms. It does not always mean that one object owns another, that an inner type automatically sees an outer instance, or that the nested entity runs when the outer object is constructed.

- **Python:** a class statement inside another class body creates a class name in the outer class namespace. It is not automatically bound to an instance of the outer class.
- **C++:** a nested class is a member type in the enclosing class scope. It has no implicit enclosing `this` pointer.
- **Java:** a static nested class does not need an enclosing instance; a non-static inner member class is associated with one.
- **C#:** a nested type is declared within another type. It needs an instance reference to use outer instance members.
- **Kotlin:** a nested class is the default; add `inner` for an enclosing-instance reference.
- **JavaScript:** a class declaration can be local to a lexical block/function, or a class expression can be stored as a property. There is no automatic inner-class mechanism.
- **TypeScript:** it uses JavaScript class runtime structures plus a type layer. Nested runtime behavior follows JavaScript; interfaces and type aliases do not create objects.
- **Go:** it uses package-level named types, structs, interfaces, and methods; it has no member nested-class system.
- **Rust:** it uses modules and nested items/types, not classes.

### A practical decision rule

Before nesting something, ask:

> **QAZ // WARNING** — Do not choose nesting because it looks tidy in the editor. Choose it for scope, ownership, or naming, then verify how the language treats outer instances.

1. Is it a **type** that belongs in the outer type's public or private naming structure?
2. Is it a **helper function** that should only be visible inside one function or module?
3. Is it **state** that must belong to each outer object?
4. Does it need access to a particular outer instance, or only to the outer type's static/shared members?
5. Is the nesting helping the reader, or merely adding another layer to navigate?

If it needs per-object state, a field/property that stores another object may be clearer than a nested class. If it is only an implementation helper, a private module-level or local helper may be simpler.

---

## 15. Entry points: what runs first?

> **WHAT** — Locate the real startup path for each language instead of assuming `main` or the first function is magic.  
> **HOW** — Check host, launcher, startup project, module evaluation, framework registration, and top-level execution.  
> **WHY** — Code can compile and still never run because the entry path never calls it.

- **Python:** script/module execution; often a `main()` called under the `__main__` guard. Top-level module statements execute; `main()` is a convention, not a required keyword.
- **C++:** `main` for a hosted application. Global/static initialization happens as part of program startup before ordinary `main` execution, with nuanced ordering across translation units.
- **JavaScript:** the host loads a script or module, or a runtime executes a designated file. Browser, Node.js, and bundler/host conventions affect startup. A module executes its top-level code when evaluated.
- **TypeScript:** the emitted JavaScript entry module/script. TypeScript's `main` is not a special language keyword; build configuration and runtime decide the entry.
- **Java:** a launcher-selected class and accepted `main` form. JVM startup includes loading, linking, initialization, then invoking an entry method.
- **C#:** `Main` or a compiler-generated entry point from top-level statements. The startup project and compiler settings select the application entry point.
- **Kotlin:** commonly top-level `fun main()` for a command-line/JVM application. Other targets and frameworks may define startup differently.
- **Go:** the `main` package, then `func main()`. Imported packages initialize first; `main` starts after initialization.
- **Rust:** a binary crate with `fn main()` (or a supported alternative for special programs). Libraries use crate roots and do not need an application `main`.

### Function definition versus function execution

A program can contain a function definition and never execute it. It may be unreachable, unregistered with a framework, omitted from the entry path, or simply never called. When debugging, search both for the definition and for a call site or framework registration.

> **QAZ // VERIFY** — When nothing happens, confirm which entry point the build and runtime actually launched before editing a function that was never called.

---

## 16. Error-message atlas: translate the message into the failed stage

> **WHAT** — Translate diagnostics into the build or runtime stage that produced them.  
> **HOW** — Use the nine-language clue table, the first-error method, and the "definition exists but..." checklist.  
> **WHY** — Stage classification stops random edits and points to where evidence can settle the problem.

The exact wording changes by compiler/runtime version, but these families are useful.

> **QAZ // WARNING** — Read the first meaningful error. A cascade of ten errors is often one missing declaration wearing nine costumes.

- **Syntax / parse:** `SyntaxError`, C++ parse error, Java syntax error. The parser could not form a valid program structure.
- **Name missing:** Python `NameError`, JavaScript `ReferenceError`, C# CS0103, Go `undefined: x`, Rust E0425, or C++ undeclared identifier. The name could not be resolved at this site, or it is in a temporal dead zone/wrong scope.
- **Local not initialized:** Python `UnboundLocalError`, a Java definite-assignment error, or C# CS0165. The local name is recognized, but no valid assigned value is available at the read.
- **Type/signature mismatch:** TypeScript type error, Java/C# overload/type error, C++ no matching function, or Rust trait/type mismatch. The name was found, but the supplied value or requested operation does not fit its contract.
- **Access denied:** private/protected/module visibility error. The entity may exist and be in scope, but this code is not permitted to use it.
- **Module/package missing:** Python `ModuleNotFoundError`, JavaScript module-resolution error, Go import error, or Rust unresolved import. The dependency path, package, export, or build target is wrong or unavailable.
- **Link/build symbol missing:** C++ undefined reference/unresolved external or another platform linker error. Compilation accepted a reference, but the build did not supply the implementation or compatible symbol.
- **Runtime failure:** an exception, thrown error, panic, or failed assertion. The program got far enough to execute and then encountered an invalid runtime condition.

### Nine-language diagnostic clues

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

### The first-error method

1. Find the **earliest meaningful diagnostic**, not merely the last line printed by the tool. Later errors may be consequences of the first one.
2. Identify the stage: parse, name lookup, type check, module resolution, link, initialization, or runtime.
3. Copy the exact identifier from the message. Check capitalization, underscore, spelling, and singular/plural differences.
4. Identify which scope should contain it: local block, class/type, module, package, namespace, or global environment.
5. Confirm that the source file containing the definition belongs to the active project/build target.
6. Compare the call site and definition signature: parameter count, parameter types, return type, generic parameters, namespace, and static/instance form.
7. Check imports/exports and module paths. A definition in another file is not automatically visible in every language.
8. Check initialization separately from name resolution. A variable can be known but unassigned, null, `None`, or still at a default value.
9. Confirm the entry point actually calls the relevant function or constructs the object.
10. After a source/build configuration change, rebuild the correct target. Do not assume a stale executable reflects the current source.

### When you can see the definition but the tool says it cannot

The most likely explanations are:

- **Different scope:** the definition is inside a function, class, namespace, or module that the call site is outside.
- **Different spelling/case:** the call uses `buildReport`, while the actual name is `build_report` or `BuildReport`.
- **Wrong import/export:** the function exists but is not exported, is imported under another alias, or the module path is wrong.
- **Wrong overload/signature:** the name exists, but no definition matches the arguments or declared type.
- **Wrong receiver form:** a method is instance-based but called as a static member, or vice versa.
- **Declaration without implementation:** C++ prototype exists, but no linked definition matches it.
- **File excluded from build:** the IDE displays the source, but the active target does not compile/link it.
- **Type-only name:** TypeScript knows the interface/type, but JavaScript output has no runtime value with that name.
- **Initialization issue:** the variable exists but is read before assignment/initialization.
- **Circular dependency:** module loading observes an incomplete initialization state.

Do not move code randomly. Identify which explanation matches the diagnostic.

---

## 17. A consistent file layout without false rules

> **WHAT** — Use reader-friendly layouts without mistaking convention for grammar.  
> **HOW** — Apply the per-language order sketches, then verify actual scope, initialisation, and build rules.  
> **WHY** — Layout lowers navigation cost, but only semantics keep the program correct.

These are reader-friendly conventions, not compulsory language grammar. They are starting points for project organization.

> **QAZ // NOTE** — A style guide can make code predictable. It cannot make an unimported name visible. Label every convention as a convention and move on.

### Python

- module documentation;
- standard, third-party, and local imports;
- constants and configuration;
- class/function definitions;
- `main()` orchestration;
- `__main__` guard.

### C++

- header/source separation for interfaces and implementation;
- includes and declarations;
- types and function declarations;
- definitions;
- `main()` in the application source;
- explicit build target containing all required translation units.

### JavaScript / TypeScript

- imports;
- types (TypeScript), constants, and configuration;
- pure helpers;
- classes/components;
- application wiring and event registration;
- exported or host-selected entry module.

### Java / C# / Kotlin

- package/namespace and imports/usings;
- types;
- fields/properties and constructors;
- public methods;
- private helpers;
- nested types;
- entry point or framework integration.

For Java and C#, class member ordering generally affects readability more than name availability; local-variable scope and initialization still have strict rules. Kotlin's declaration scopes differ from statement scopes; class initialization blocks remain order-sensitive.

### Go

- package clause;
- imports;
- constants and variables;
- type and interface declarations;
- functions and methods;
- `main` in the `main` package.

Package-level functions can be called without textual forward prototypes. Package initialization is still ordered by dependencies.

### Rust

- crate/module documentation and attributes;
- `use` paths;
- constants and type declarations;
- structs/enums/traits;
- `impl` blocks;
- functions and tests;
- `main` for a binary crate.

Module items can be referred to across the module's item scope; local variables remain block-scoped.

---

## 18. Quick decision tree

> **WHAT** — Route a failing symptom through scope, declaration, definition, linking, initialisation, and entry-point questions.  
> **HOW** — Start with the exact diagnostic and follow the branch until one mechanism explains it.  
> **WHY** — A decision tree keeps debugging falsifiable instead of turning it into rearrangement.

**The error says “not defined / cannot find name.”**

- Is it a local variable? Check declaration position, block scope, and assignment-before-read.
- Is it a function? Check the language's function-declaration rule, then check whether it is a declaration, definition, imported symbol, or runtime value.
- Is it a class/type? Check the type's containing scope, namespace/module, and whether the language supports that kind of nesting.
- Is it in another file? Check exports/imports, include/header rules, package membership, and build target membership.
- Is it a TypeScript interface/type alias? It may have no runtime representation.
- Is the C++ message a linker error? Check the actual object/library inputs and exact matching definition.
- Is the error after startup? Check initialization and runtime control flow rather than declaration placement.

**The code compiles but nothing happens.**

> **QAZ // VERIFY** — Test one explanation at a time. If your diagnosis predicts nothing, it is a guess with confidence issues.

- Is the correct entry point configured?
- Is the function called, registered, or awaited where appropriate?
- Does a branch/condition prevent execution?
- Is the expected file/module actually loaded?
- Is output sent to a different console, process, or log stream?

---

## 19. Glossary: fast distinctions

> **WHAT** — A compact, stable vocabulary for order, scope, lookup, initialisation, and linking.  
> **HOW** — Reuse these definitions in notes, code reviews, and diagnostic write-ups.  
> **WHY** — Precise words shorten debugging and prevent category errors.

- **Declaration:** the language is told this entity/name exists.
- **Definition:** the entity or implementation is fully supplied.
- **Binding:** this name is connected to this entity/value.
- **Scope:** where the name can be referred to.
- **Visibility:** where access is permitted.
- **Lookup:** which declaration this use refers to.
- **Initialization:** what starting state/value it receives.
- **Evaluation:** which expression is computed, and when.
- **Invocation:** the function is actually called.
- **Entry point:** the application's designated starting place.
- **Translation unit:** a C++ source file after preprocessing, compiled as a unit.
- **Linker:** connects separately compiled symbols and libraries.
- **Module:** a language-specific unit of organization, loading, or visibility.
- **Package:** a named grouping of source modules/files; exact behavior depends on the language.
- **Crate:** a Rust compilation unit/package root.
- **Hoisting:** JavaScript declaration-instantiation behavior; not permission to use every value early.
- **TDZ:** the temporal dead zone before a lexical binding is initialized.
- **ODR:** C++ One Definition Rule; program-wide constraints on definitions.
- **Definite assignment:** a compiler check that a local has a value before it is read.
- **Circular import:** modules depend on each other while initialization may still be in progress.

> **QAZ // ARCHIVE** — Keep these distinctions with your language notes. The first time a diagnostic sounds impossible, one of these terms has quietly changed meaning.

---

## 20. Bibliography and authoritative references

> **WHAT** — Provide the primary authorities behind the atlas, organised by language.  
> **HOW** — Follow the reference links, match them to claims, and prefer specifications and official documentation over summaries.  
> **WHY** — A date-stamped bibliography is how the volume stays revocable rather than permanent.

**Research checked:** 19 December 2026. These links are references for further study, not copied lesson collections. Specifications and official language documentation are the primary authorities. Explanatory references are identified separately.

> **QAZ // ARCHIVE** — Reference IDs are local to this volume. `[R01]` here is not `[R01]` in Volume I or Volume III. Carry the volume name with the ID.

### Python

- **[R01]** Python Language Reference, *Execution Model* — blocks, name binding, local/global/free names, scope. [Open official reference](https://docs.python.org/3/reference/executionmodel.html)
- **[R02]** Python Language Reference, *The Import System* — module finding/loading, import state, packages. [Open official reference](https://docs.python.org/3/reference/import.html)
- **[R03]** Python Tutorial, *Modules* — practical module organization. [Open official tutorial](https://docs.python.org/3/tutorial/modules.html)

### C++

- **[R04]** C++ Working Draft, *Point of Declaration* — where a declaration's name becomes visible. [Open draft](https://eel.is/c++draft/basic.scope.pdecl)
- **[R05]** cppreference, *Function declaration* — declaration versus definition and function prototypes. [Open reference](https://en.cppreference.com/w/cpp/language/function)
- **[R06]** cppreference, *Definitions and ODR* — definitions, required definitions, One Definition Rule. [Open reference](https://en.cppreference.com/w/cpp/language/definition)
- **[R07]** cppreference, *Nested classes* — nested type scope and enclosing-object distinction. [Open reference](https://en.cppreference.com/w/cpp/language/nested_classes)
- **[R08]** C++ Working Draft, *Dynamic initialization of non-block variables* — static-storage initialization ordering. [Open draft](https://eel.is/c++draft/basic.start.dynamic)
- **[R09]** cppreference, *Name lookup* — association of names with declarations. [Open reference](https://en.cppreference.com/w/cpp/language/lookup)

### JavaScript and TypeScript

- **[R10]** MDN, *function declaration* — function declaration semantics and hoisting. [Open reference](https://developer.mozilla.org/en-US/docs/Web/JavaScript/Reference/Statements/function)
- **[R11]** MDN, *let* — lexical scope and temporal dead zone. [Open reference](https://developer.mozilla.org/en-US/docs/Web/JavaScript/Reference/Statements/let)
- **[R12]** MDN, *var* — function/global scope and hoisting. [Open reference](https://developer.mozilla.org/en-US/docs/Web/JavaScript/Reference/Statements/var)
- **[R13]** MDN, *JavaScript modules* — module scope, parsing, and execution. [Open guide](https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Modules)
- **[R14]** TypeScript Handbook, *Modules Reference* — module syntax and type-only imports/exports. [Open reference](https://www.typescriptlang.org/docs/handbook/modules/reference.html)
- **[R15]** TypeScript Handbook, *Declaration Merging* — what can and cannot merge. [Open reference](https://www.typescriptlang.org/docs/handbook/declaration-merging.html)

### Java

- **[R16]** Java Language Specification, Chapter 6, *Names* — declarations, identifiers, scope, shadowing, name resolution. [Open JLS chapter](https://docs.oracle.com/javase/specs/jls/se26/html/jls-6.html)
- **[R17]** Java Language Specification, Chapter 12, *Execution* — JVM startup, loading, linking, initialization, entry. [Open JLS chapter](https://docs.oracle.com/javase/specs/jls/se26/html/jls-12.html)
- **[R18]** Java Language Specification, Chapter 8, *Classes* — fields, initializers, and forward-reference restrictions. [Open JLS chapter](https://docs.oracle.com/javase/specs/jls/se26/html/jls-8.html)

### C#

- **[R19]** C# Language Specification, *Basic concepts* — declaration spaces, scope, textual order, and locals. [Open official specification](https://learn.microsoft.com/en-us/dotnet/csharp/language-reference/language-specification/basic-concepts)
- **[R20]** C# Language Specification, *Classes* — field initialization and class members. [Open official specification](https://learn.microsoft.com/en-us/dotnet/csharp/language-reference/language-specification/classes)
- **[R21]** Microsoft Learn, *Static constructors* — static type initialization behavior. [Open official guide](https://learn.microsoft.com/en-us/dotnet/csharp/programming-guide/classes-and-structs/static-constructors)

### Kotlin

- **[R22]** Kotlin Language Specification, *Scopes and identifiers* — declaration scopes versus statement scopes. [Open specification](https://kotlinlang.org/spec/scopes-and-identifiers.html)
- **[R23]** Kotlin Documentation, *Functions* — top-level functions and function declarations. [Open official guide](https://kotlinlang.org/docs/functions.html)
- **[R24]** Kotlin Documentation, *Classes* — constructors, initializer blocks, nested and inner classes. [Open official guide](https://kotlinlang.org/docs/classes.html)

### Go

- **[R25]** The Go Programming Language Specification, *Blocks, declarations and scope; packages and source files*. [Open official specification](https://go.dev/ref/spec)
- **[R26]** The Go Programming Language Specification, *Order of evaluation, initialization, and program execution*. [Open official specification](https://go.dev/ref/spec)

### Rust

- **[R27]** The Rust Reference, *Items* — module item kinds and crate structure. [Open official reference](https://doc.rust-lang.org/reference/items.html)
- **[R28]** The Rust Reference, *Scopes* — item scopes and local scopes. [Open official reference](https://doc.rust-lang.org/reference/names/scopes.html)
- **[R29]** The Rust Reference, *Name resolution* — paths, namespaces, visibility, resolution stages. [Open official reference](https://doc.rust-lang.org/reference/names/name-resolution.html)

---

## 21. Editorial and maintenance rules for future volumes

> **WHAT** — Freeze the rules that keep future editions accurate and readable.  
> **HOW** — Label rule versus convention versus tooling, cite primary sources, record dates and versions, and regenerate reading formats from Markdown.  
> **WHY** — Without maintenance law, a reference slowly turns into folklore.

1. Never state a language rule without naming the language and the relevant execution/build context.
2. Keep **language rule**, **common style convention**, and **project/build-tool behavior** in separate labels.
3. Prefer official specifications and maintainers' documentation for normative facts.
4. Use community material to identify common pain points, then verify the answer against primary sources.
5. Keep short examples minimal and explain every line that affects declaration, scope, initialization, or execution order.
6. Do not add labs to this series. Examples exist to explain mechanisms, not to create homework.
7. Record research date, source version, and any compatibility caveat when the rule may change.
8. Preserve the Markdown source as the editable master; generate PDF and DOCX editions from it.
9. Retain bibliographic provenance and license notes. Public visibility does not automatically grant permission to reproduce code or lesson text.

**End of Volume II.**  
**Status:** QAZ Edition 1.0. Update against the listed primary references when language versions or specifications change.

> **QAZ // ARCHIVE** — Change the Markdown first, regenerate DOCX and PDF after, and record the reason in the editorial record. Never hand-edit three versions into disagreement.

---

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

---

# VOLUME III — The Complete Programming, Computer Science & Secure Software Engineering Compendium

**QAZ Edition 1.0** · Compiled 22 December 2026 · Research snapshot 19 December 2026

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

---

## PART I — WAYS OF THINKING ABOUT PROGRAMS

## 1. Programming paradigms and mental models

> **WHAT** — Match the problem's shape to a paradigm without treating paradigms as rival tribes.  
> **HOW** — Compare imperative, declarative, object-oriented, functional, event-driven, reactive, and dataflow models; choose the simplest fit.  
> **WHY** — Structure decides which dependencies, side effects, and security boundaries stay visible.

A **programming paradigm** is a broad way of organizing computation. A language may support several paradigms at once. Paradigms are not mutually exclusive language families, and choosing one does not dictate every implementation detail.

### 1.1 The main paradigms

| Paradigm | Central idea | Typical use |
|---|---|---|
| Imperative | State the operations that should happen | Step-by-step control of a process |
| Procedural | Group imperative steps into procedures or functions | Reusable routines and structured programs |
| Object-oriented | Organize state and behavior around objects | Domain models, user interfaces, long-lived components |
| Functional | Compose transformations with functions and controlled state changes | Data transformation, predictable computation |
| Declarative | Describe the result or constraints rather than every step | Queries, configuration, UI descriptions |
| Logic | Express facts, rules, and relationships | Rule systems, constraint solving, symbolic reasoning |
| Event-driven | Run behavior in response to events | Interfaces, servers, device interactions |
| Reactive | Propagate or respond to changing values and streams | Live interfaces, data pipelines, telemetry |
| Dataflow | Describe dependencies between operations and values | Pipelines, visual workflows, parallel systems |

**Imperative versus declarative:** imperative code describes a route to the result; declarative code describes the result or rules and leaves more of the route to a runtime or engine. SQL is a familiar declarative example: it describes which rows are required, while the database optimizer chooses a query plan.

**Procedural versus object-oriented:** procedural code often organizes behavior around functions and data passed between them. Object-oriented code packages state with operations that maintain the object's rules. Both can be used in the same application.

**Functional thinking:** a function is easiest to reason about when the same inputs produce the same output and it does not modify hidden shared state. Pure functions are not the only useful functions, but they make dependencies and testing clearer.

**Event-driven and reactive thinking:** a program does not need to perform all work in one straight line. It can wait for a user event, network response, timer, or data update, then schedule the next operation.

### 1.2 Paradigms across common languages

| Language | Commonly encountered styles | Important qualification |
|---|---|---|
| Python | Procedural, object-oriented, functional, event-driven | Supports multiple styles; dynamic typing does not force one paradigm |
| C++ | Procedural, object-oriented, generic, functional | Offers low-level control and several abstraction styles |
| JavaScript | Event-driven, functional, object-oriented, imperative | Browser and server runtimes expose different event sources |
| TypeScript | JavaScript paradigms with static type checking | Types are removed during compilation; runtime behavior is JavaScript |
| Java | Object-oriented, imperative, functional features | Interfaces, classes, lambdas, and streams coexist |
| C# | Object-oriented, functional features, event-driven | LINQ and async features support declarative and asynchronous styles |
| Kotlin | Object-oriented, functional, coroutine-based | Top-level functions and extension functions are also common |
| Go | Procedural, concurrent, interface-oriented | Composition and interfaces are emphasized over class inheritance |
| Rust | Imperative, functional, trait-oriented | Ownership and borrowing rules shape safe program structure |

### 1.3 How to choose a paradigm

Start with the problem's shape. If the task is a sequence of transformations, functional or dataflow thinking may make the dependencies clear. If it is a long-lived entity with rules and state, object-oriented design may help. If many independent events arrive, event-driven or asynchronous design may fit. If the task is a query over structured data, declarative operations may be clearer.

Do not choose a paradigm because it is fashionable. Choose the simplest structure that keeps responsibilities, state changes, and failure boundaries understandable.

> **QAZ // NOTE** — A language supporting four paradigms does not require four paradigms per module. Pick the model that makes state and failure paths obvious; fashion is not an architecture argument.

**Security connection:** hidden shared state, unclear object ownership, and implicit event side effects can make security reviews harder. Prefer explicit inputs, narrow interfaces, clear authority boundaries, and predictable state transitions.

---

## 2. Programming mathematics, logic, and computational reasoning

> **WHAT** — Use logic, sets, relations, number representation, invariants, state machines, and growth intuition to describe programs precisely.  
> **HOW** — Write truth tables, identify invariants and transitions, and attach complexity budgets to untrusted input.  
> **WHY** — Precision about states and growth exposes both logic bugs and denial-of-service costs.

Programming relies on mathematical ideas that describe values, conditions, relationships, and the cost of computation. The goal is not to turn every programmer into a mathematician; it is to understand the rules that code is expressing.

### 2.1 Boolean logic

A Boolean value is either `true` or `false`. Conditions combine Boolean values using logical operators.

| Operation | Meaning | Example in plain language |
|---|---|---|
| NOT | Reverses a Boolean value | NOT ready means not ready |
| AND | True only when both sides are true | Authenticated AND permitted |
| OR | True when at least one side is true | Local mode OR approved remote mode |
| XOR | True when exactly one side is true | One of two choices, but not both |

A truth table makes the result explicit before implementation. For `A AND B`, the result is true only for `A=true` and `B=true`. For `A OR B`, it is false only when both inputs are false.

**Short-circuit evaluation:** some languages stop evaluating a Boolean expression once its result is determined. For example, in `account != null && account.isActive()`, the second expression is not evaluated when the first is false in languages with short-circuit `&&`. This can prevent invalid access, but the exact operator and evaluation rules are language-specific.

**Order matters:** `A AND B OR C` may not mean what the reader expects unless the language's precedence rules are known or parentheses make the intention explicit. Parentheses communicate grouping; they do not change the underlying Boolean logic.

### 2.2 Sets, relations, and functions

A **set** is a collection of distinct elements. Union combines elements, intersection keeps shared elements, and difference keeps elements found in one set but not the other. These ideas appear in permission groups, filtering, duplicate removal, and query operations.

A **relation** describes which elements are connected. A relation can represent dependencies, friendship, prerequisites, ownership, or database associations.

A **function** maps an input from a domain to an output in a codomain. A function may be partial when not every possible input has a defined result. A function can also map many inputs to the same output. This is the mathematical foundation behind function definitions, lookup operations, and transformations.

### 2.3 Binary and hexadecimal representation

Computers represent information using bits. A bit has two possible states, commonly written 0 and 1. Eight bits form a byte. Hexadecimal uses sixteen symbols (`0` to `9`, `A` to `F`) and is a compact way to write groups of four bits.

| Representation | Example | Explanation |
|---|---|---|
| Binary | `1010` | Base 2; each position is a power of 2 |
| Decimal | `10` | Base 10; familiar human counting notation |
| Hexadecimal | `0xA` | Base 16; compact representation of binary values |

A programmer should recognize binary and hexadecimal when reading bit masks, memory dumps, color values, network addresses, file signatures, and diagnostic output.

### 2.4 Number representation and precision

Unsigned integers represent non-negative values within a fixed bit width. Signed integer formats represent positive and negative values. In common two's-complement systems, the highest-order bit participates in representing the sign. Fixed-width arithmetic can overflow; the behavior depends on the language and operation. Do not assume signed overflow wraps safely in every language.

Floating-point numbers represent a wide range of approximate real values. Many decimal fractions cannot be represented exactly in binary floating-point. Therefore, a comparison such as `0.1 + 0.2 == 0.3` may not behave like exact decimal arithmetic. Use tolerances for approximate numeric comparisons and decimal-oriented types for financial quantities when appropriate.

### 2.5 Discrete mathematics

Discrete mathematics studies countable structures. Particularly useful topics include:

- Propositions, predicates, and logical equivalence.
- Sets, relations, functions, and mappings.
- Counting, permutations, combinations, and discrete probability.
- Graphs, trees, paths, and connectivity.
- Induction, invariants, and proof by contradiction.
- Recurrences and asymptotic growth.
- Modular arithmetic and elementary number theory.
- State machines and transition systems.

MIT's Mathematics for Computer Science course covers logic, sets, relations, graphs, state machines, invariants, induction, recurrences, asymptotic notation, counting, probability, and elementary number theory [R1].

### 2.6 Invariants and state machines

An **invariant** is a condition that must remain true at a defined point or throughout an object's valid lifetime. For a bank account model, an invariant might prohibit a negative balance if the product rules require that. For a queue, the invariant might state that the front index and count remain within the allocated capacity.

A **state machine** describes a system through states and permitted transitions. An application session might move through `Unauthenticated → Authenticated → Expired`. The transitions should define what event is accepted, what state changes, and what is rejected.

State machines are especially valuable for authorization and security-sensitive workflows because they prevent an application from accepting a transition simply because a screen or function was reached.

> **QAZ // VERIFY** — A state machine that allows an undocumented transition is an authorization bug in waiting. List permitted transitions, then test the rejected ones.

### 2.7 Complexity intuition

Computational complexity asks how resource use grows as input size grows. Big-O notation describes an upper growth class, not a stopwatch reading. `O(1)` is constant growth, `O(log n)` grows logarithmically, `O(n)` linearly, `O(n log n)` commonly appears in efficient comparison sorting, and `O(n²)` grows quadratically.

The same algorithm can be fast on small inputs and poor on very large ones. Complexity analysis helps identify which designs remain practical as data grows.

**Security connection:** unbounded work on untrusted input can make a program unavailable even when no memory corruption occurs. Bound input sizes, processing time, recursion depth, concurrency, and expensive query operations. Complexity is therefore also a reliability and denial-of-service consideration.

---

## PART II — INFORMATION, DATA, AND COMPUTATION

## 3. Data structures and the shape of information

> **WHAT** — Select data structures by required operations, ordering, scale, and untrusted-input exposure.  
> **HOW** — Compare linear, hash, tree, heap, graph, and trie structures against access patterns.  
> **WHY** — Data shape controls both speed and attack surface; average-case claims are not guarantees.

A data structure organizes values so that common operations can be performed efficiently and predictably. The best structure depends on which operations are frequent: lookup, insertion, deletion, ordering, traversal, or relationship discovery.

### 3.1 Core structures

| Structure | Shape | Strength | Limitation or consideration |
|---|---|---|---|
| Array | Contiguous indexed sequence | Fast indexed access | Inserting in the middle may shift elements |
| Dynamic array / vector | Resizable indexed sequence | Fast indexed access and efficient append in typical use | Resizing can occasionally move elements |
| Linked list | Nodes linked by references | Local insertion/deletion when node position is known | Finding a position requires traversal |
| Stack | Last in, first out | Function call tracking, undo, parsing | Only the top is directly accessible |
| Queue | First in, first out | Scheduling and ordered work | Access is constrained to front/back operations |
| Deque | Double-ended queue | Efficient work at both ends | Middle access is not its central strength |
| Hash table / map | Key-to-value lookup | Expected fast lookup with suitable hashing | Ordering and worst-case behavior vary by implementation |
| Set | Unique elements | Membership and duplicate elimination | Does not necessarily preserve insertion order |
| Tree | Parent/child hierarchy | Hierarchical data and ordered relationships | Performance depends on tree shape and balancing |
| Heap / priority queue | Parent-child priority order | Efficient access to highest- or lowest-priority item | Not a fully sorted collection |
| Graph | Vertices and edges | Networks, dependencies, routes, relationships | Traversal and storage need deliberate design |
| Trie | Prefix-based tree | Prefix and string lookup | Can use substantial memory for sparse alphabets |

### 3.2 Linear structures

An array stores elements in a sequence. When elements have a fixed-size representation, contiguous storage improves locality and allows efficient index calculation. A linked list stores elements in separate nodes connected by references; it can insert or remove a known node without shifting a sequence, but traversal may require following many links.

A stack exposes push, pop, and peek operations. It is used by function-call machinery, expression evaluation, undo systems, and depth-first traversal. A queue exposes enqueue and dequeue operations. It is useful for task scheduling, message buffers, and breadth-first traversal.

**Do not confuse the stack data structure with the call stack or stack memory.** A stack is an abstract last-in, first-out collection. A call stack is runtime machinery used to track active function calls. They share a concept but are not identical topics.

### 3.3 Hash tables and maps

A hash table uses a hash function to map a key to a location or bucket. It can provide expected constant-time lookup when the hash distribution and implementation are suitable. Collisions occur when keys map to the same bucket; implementations use strategies such as chaining or probing to resolve them.

A hash table is not automatically sorted. If stable order is required, choose a data structure whose documented behavior preserves the needed ordering.

> **QAZ // WARNING** — A hash table is not sorted, a heap is not fully sorted, and expected O(1) is not a promise to your adversary. If order or input control matters, say so explicitly.

**Security connection:** inputs can be selected to stress resource-intensive lookup behavior or inflate memory use. Use trusted library implementations, sensible key and input limits, and platform-provided mitigations. Do not treat an average-case complexity claim as a guarantee against every input.

### 3.4 Trees and heaps

A tree represents hierarchical relationships. A binary tree gives each node at most two child nodes. A binary search tree maintains an ordering relationship between values; a balanced tree attempts to prevent the structure from becoming an inefficient chain. A heap maintains a priority condition, making it useful for priority queues and scheduling.

A tree's height matters. Searching a balanced search tree is typically logarithmic in the number of nodes. An unbalanced tree can degrade toward linear behavior.

### 3.5 Graphs and tries

A graph consists of vertices and edges. Edges may be directed or undirected, weighted or unweighted. Graphs model road networks, package dependencies, social relationships, build dependencies, and communication paths.

A trie organizes keys by prefixes. It is useful for autocomplete, routing prefixes, dictionaries, and string indexing. Memory consumption can be higher than a hash table when many branches are sparse.

### 3.6 Selecting a structure

Ask five questions:

1. Is order meaningful?
2. Is fast lookup more important than fast insertion?
3. Are duplicates allowed?
4. Is the data naturally hierarchical or networked?
5. How large can the input become, and who controls it?

A simple structure with clear semantics is often better than a clever structure whose invariants are difficult to maintain.

---

## 4. Algorithms and computational complexity

> **WHAT** — Treat algorithms as preconditions plus representation plus procedure plus resource budget.  
> **HOW** — Check inputs, edge cases, time and space growth, and bounded work on untrusted data.  
> **WHY** — Choosing a textbook algorithm without its preconditions creates wrong results or avoidable exhaustion.

An **algorithm** is a finite, well-defined procedure for producing a result. Data structures organize information; algorithms describe what is done with it. The two are designed together.

### 4.1 Search algorithms

A linear search examines elements one by one. It works on unsorted data and takes time proportional to the number of elements in the worst case. Binary search repeatedly narrows a search interval and runs in logarithmic time, but it requires sorted data and an access pattern that supports efficient midpoint selection.

A common error is applying binary search to unsorted data or assuming it is faster for tiny inputs. Preconditions matter as much as the algorithm itself.

> **QAZ // VERIFY** — Binary search on unsorted data is not a speed upgrade; it is a random answer generator. Verify the precondition before admiring the complexity.

### 4.2 Sorting algorithms

| Algorithm | Typical time | Extra-space notes | Core idea |
|---|---|---|---|
| Insertion sort | `O(n²)` worst case | Often in-place | Insert each next item into the sorted prefix |
| Selection sort | `O(n²)` | Often in-place | Select the next smallest or largest item |
| Merge sort | `O(n log n)` | Commonly `O(n)` for arrays | Divide, sort halves, merge |
| Quicksort | Average `O(n log n)`, worst `O(n²)` in simple variants | Often in-place apart from recursion | Partition around a pivot |
| Heapsort | `O(n log n)` | Often in-place | Use a heap to select the next element |
| Counting / radix families | Depends on key range and representation | Often additional storage | Use properties of discrete keys rather than comparisons |

The best practical choice depends on input size, memory constraints, stability requirements, data distribution, and the language's standard library. Prefer a well-maintained standard implementation unless there is a measured reason not to.

### 4.3 Recursion and iteration

Recursion solves a problem by defining a smaller version of the same problem. A recursive function needs a base case and a progress rule that moves toward that base case. Without them, the calls may continue until a resource limit is reached.

Iteration repeats work through a loop. Iteration can avoid deep call-stack use, while recursion can express tree and divide-and-conquer problems clearly. Neither is universally superior.

### 4.4 Graph traversal

Breadth-first search explores outward in layers and is useful for shortest paths in unweighted graphs. Depth-first search follows one path deeply before backtracking and is useful for reachability, cycle detection, and dependency analysis. Both depend on tracking visited vertices so that cycles do not cause endless traversal.

### 4.5 Greedy, divide-and-conquer, and dynamic programming

A greedy algorithm makes a locally preferred choice at each step. It is correct only when the problem has properties that make those local decisions lead to a globally valid result.

Divide and conquer splits a problem into smaller subproblems, solves them, and combines their results. Dynamic programming stores results of overlapping subproblems so the same work is not repeated. It is useful when a problem has overlapping subproblems and an appropriate optimal-substructure relationship.

### 4.6 Time and space complexity

| Class | Intuition | Example pattern |
|---|---|---|
| `O(1)` | Input size does not materially change the operation count | Access a known array index |
| `O(log n)` | Each step removes a constant fraction of remaining work | Binary search |
| `O(n)` | Work grows with the number of items | Scan a sequence |
| `O(n log n)` | Divide-and-conquer sorting growth | Efficient comparison sorting |
| `O(n²)` | Nested comparisons over pairs | Compare every pair |
| `O(2^n)` | Work doubles with each added input unit | Some exhaustive subset searches |
| `O(n!)` | Number of orderings grows factorially | Exhaustive permutation search |

Space complexity asks how additional memory grows. A recursive algorithm may use memory for its call stack even when it does not allocate a separate collection.

**Security connection:** algorithmic complexity is part of input validation. A service should not accept arbitrary-size documents, deeply nested structures, unbounded graph traversal, or unlimited parallel work without resource budgets. OWASP's secure product guidance stresses validating types, formats, lengths, and business constraints; limits are a practical part of that discipline [R18].

### 4.7 Algorithm design order

A useful reasoning sequence is:

**Define the input → define the output → state the preconditions → choose the representation → choose the algorithm → estimate time and space → handle edge cases → verify the result.**

This is a conceptual order, not a requirement that every language place code in this sequence. It is a way to prevent the algorithm from silently depending on assumptions that were never stated.

---

## 5. Types, data representation, and memory

> **WHAT** — Separate names, values, types, references, objects, and storage lifetimes.  
> **HOW** — Distinguish static and dynamic checking, inference and generics, ownership, stack and heap, layout, and resource cleanup.  
> **WHY** — Type checking and memory safety are layers, not synonyms, and neither replaces explicit lifecycle handling.

A name, a value, a type, an object, and a memory location are related but distinct. Confusing them leads to errors such as using a value after its lifetime, expecting a type annotation to enforce runtime behavior, or assuming a reference owns the object it refers to.

### 5.1 Types and values

A type describes the set of values and operations associated with a value. Primitive or built-in types often include integers, floating-point numbers, Booleans, and characters. Composite types combine other values into arrays, records, classes, tuples, maps, and other structures.

A variable name is a way to refer to a value or storage location according to the language's rules. In Python, names are bound to objects. In C++, variables have declared types and object lifetimes. TypeScript checks types during development and compilation, while emitted JavaScript performs the runtime work.

### 5.2 Static and dynamic typing

**Static type checking** determines type compatibility before execution, usually during compilation or a separate analysis stage. **Dynamic typing** associates type information with runtime values and checks many operations as the program executes.

These are not the same as “strong” and “weak” typing. Strong/weak typing is an imprecise informal spectrum, not one universally agreed measurement. A safer comparison asks specific questions: Does the language permit implicit conversions? When are types checked? Can a value be reinterpreted? What runtime checks occur? Which errors are rejected before execution?

### 5.3 Type inference, generics, and interfaces

Type inference means that a compiler or analyzer determines a type from context. Generics allow a function or data structure to work with multiple types while preserving defined type relationships. Constraints describe the operations or capabilities required of a type parameter.

An interface is a contract describing operations a value must provide. In nominal type systems, a type typically declares that it implements an interface or belongs to a named type family. In structural type systems, compatibility can be based on the shape of the available members. Real language rules vary, and some languages use both ideas in different contexts.

Algebraic data types model combinations and alternatives. A product type combines fields; a sum type represents one of several alternatives. These types can make invalid states harder to represent when designed carefully.

Nullable types and option/result types make absence or failure explicit. They help prevent accidental use of a missing value, but the programmer must still handle the absent case correctly.

### 5.4 Values, references, pointers, and ownership

A value is the data itself. A reference is an access path to an existing value. A pointer is a value that represents an address or a nullable address-like reference according to language rules. A reference or pointer does not automatically own the object.

Ownership answers who is responsible for the lifetime of a resource. Borrowing permits temporary access without transferring ownership. Rust makes ownership and borrowing rules central to its type system. C++ expresses ownership through object lifetime and library types such as smart pointers. Python and Java use managed object lifetime with garbage collection, although resource handles still need explicit lifecycle management.

**Important distinction:** an address is not proof that the object at that address is still alive or valid. A pointer can become dangling when the referenced object's lifetime ends.

### 5.5 Stack, heap, and call frames

The **call stack** tracks active function calls and commonly stores call-frame information such as return locations and local execution state. The **heap** is a general term for a memory area used for dynamically allocated objects. The exact physical implementation depends on the runtime and platform.

Do not confuse the heap memory region with the heap data structure described in Chapter 3. They are different concepts that share a name.

A program can also use static storage, thread-local storage, memory-mapped regions, runtime-managed heaps, and specialized allocators. The simple stack/heap model is useful for learning but is not the complete memory map of every runtime.

### 5.6 Allocation, alignment, and padding

Allocation reserves storage. Deallocation releases it. Alignment describes address-boundary requirements for particular types or instructions. Padding bytes may be inserted between fields so that data meets alignment requirements. These details can affect object size, binary compatibility, cache behavior, and data exchange across language boundaries.

Never assume the in-memory layout of a class or structure is identical across compilers, versions, or languages unless a documented ABI or serialization contract says so.

### 5.7 Garbage collection and reference counting

Garbage collection identifies objects that are no longer reachable under the collector's rules and reclaims their memory. Reference counting tracks references to an object and can reclaim it when the count reaches zero. Cycles can make simple reference-counting systems retain objects unless a cycle-handling strategy exists.

Garbage collection reduces some manual memory-management burdens, but it does not automatically close files, release locks, finish transactions, or cancel network activity. Deterministic resource management—such as `with` in Python, `using` in C#, or scoped resource patterns in other languages—remains important.

> **QAZ // NOTE** — Garbage collection reclaims unreachable objects. It does not close your file handles, release your locks, or finish your transaction. Somebody still has to write the cleanup.

### 5.8 Cache and memory hierarchy

CPU registers, caches, main memory, and persistent storage differ in capacity, latency, and access behavior. Programs often run faster when data used together is laid out together, because nearby memory locations can be fetched efficiently. This is called locality.

Memory access patterns can matter as much as instruction count. Pointer-heavy structures may involve less predictable access than contiguous arrays. Performance should be measured on the target workload rather than assumed from a diagram.

### 5.9 Mutability and immutability

Mutable data can change after creation. Immutable data cannot be modified in place under the language's model; an apparent update creates a new value or object. Immutability helps reasoning because other parts of a program cannot unexpectedly change the same data. Mutation can still be appropriate for performance or stateful components when the ownership and access rules are clear.

### 5.10 Memory safety as defensive engineering

Use bounds-checked operations where available, keep object lifetimes explicit, avoid unsafe casts and manual pointer arithmetic unless required and reviewed, prefer safe standard-library abstractions, and run supported memory diagnostics during development. In C and C++, use compiler warnings and appropriate address/undefined-behavior sanitizers where available. In Rust, keep unsafe code small, justified, and audited; safe Rust does not remove the need to validate logic, permissions, or external data.

Memory safety is one layer of software security, not a complete security model. A memory-safe program can still have authorization flaws, insecure defaults, data leaks, or unsafe business logic.

---

## PART III — BUILDING COMPLETE SOFTWARE SYSTEMS

## 6. Data movement, formats, APIs, and protocols

> **WHAT** — Treat every exchange as a versioned contract across a trust boundary.  
> **HOW** — Validate serialized input, define API inputs and outputs, trace HTTP, and apply authentication, transport security, timeouts, retries, and idempotency.  
> **WHY** — Malformed data, ambiguous retries, and blurred trust boundaries break systems even when each component appears to be working.

Programs rarely operate alone. They exchange data with files, databases, operating systems, services, browsers, and other applications. Every exchange needs a defined representation and a defined contract.

### 6.1 Serialization and deserialization

Serialization converts an in-memory value into a representation that can be stored or transmitted. Deserialization reads that representation and reconstructs a value. The representation is a contract: field names, types, required fields, optional fields, encoding, versioning, and error rules must be understood by both sides.

| Format | Typical role | Considerations |
|---|---|---|
| JSON | Web APIs and configuration | Human-readable; limited built-in data types |
| CSV | Tabular interchange | Quoting, delimiters, encoding, and type inference matter |
| XML | Structured documents and some protocols | Schema, namespaces, and parser configuration matter |
| YAML | Human-edited configuration | Parser behavior and implicit typing need care |
| CBOR | Compact binary data interchange | Requires an agreed data model and tooling |
| Protocol Buffers | Schema-driven binary messages | Schema evolution and generated code are important |

A format is not automatically safe because it is widely used. Validate the shape, size, nesting depth, and semantics of incoming data. Use maintained parsers and avoid evaluating serialized data as executable code.

### 6.2 APIs and contracts

An application programming interface (API) defines how one component requests functionality from another. The contract includes accepted inputs, outputs, errors, authentication requirements, authorization rules, limits, and compatibility expectations.

A good API has clear names, stable data shapes, meaningful error responses, predictable versioning, and documented behavior for invalid input. The API should not expose internal implementation details that callers do not need.

### 6.3 HTTP request and response flow

HTTP defines semantics for requests and responses. A client identifies a target resource and sends a request with a method, headers, and optional content. A server interprets the request and returns a response with status information, headers, and optional content [R12].

A simplified sequence is:

1. The client prepares a request for a resource.
2. The client establishes the required transport and security context.
3. The request is transmitted.
4. The server parses and validates the request.
5. The server checks authentication and authorization where required.
6. The application performs the requested operation.
7. The server returns a response and relevant status information.
8. The client interprets the result and handles success, failure, or retry conditions.

A status code alone does not explain the entire failure. The response body, server logs, request identifiers, and surrounding conditions may also matter.

### 6.4 REST, WebSockets, RPC, and gRPC

REST is an architectural style that commonly uses HTTP resource representations and methods. WebSockets provide a persistent, two-way communication channel after an initial handshake. RPC makes a remote operation resemble a function call, even though transport failures, latency, timeouts, and partial failures still exist. gRPC is an RPC framework commonly paired with Protocol Buffers.

These mechanisms are not interchangeable. Choose based on communication pattern, latency needs, message size, browser compatibility, streaming requirements, operational complexity, and security controls.

### 6.5 Authentication and authorization

**Authentication** establishes who or what is making a request. **Authorization** decides what that identity is permitted to do. A successfully authenticated user is not automatically authorized to read every record or perform every operation.

A correct sequence is: authenticate the principal → identify the requested resource and action → evaluate policy → allow or deny → record appropriate security-relevant events. Authorization should be checked server-side at the point where the protected action occurs, not only in a user interface.

### 6.6 Transport security

TLS protects communication between peers by providing properties such as authentication and confidentiality/integrity protections. The IETF published RFC 9846 in July 2026 as an update that obsoletes RFC 8446 for TLS 1.3 [R13]. A current implementation should follow the latest supported platform and protocol guidance rather than copying old sample configurations.

Use maintained TLS libraries, validate certificates and hostnames, keep private keys secret, and avoid disabling verification as a troubleshooting shortcut. TLS protects a communication channel; it does not make an application request authorized or its data valid.

### 6.7 Timeouts, retries, idempotency, and rate limits

Networks fail partially. A timeout means the caller's waiting budget expired; it does not necessarily mean the remote operation did nothing. Retrying a request can duplicate a state change unless the operation is idempotent or protected by an idempotency mechanism.

> **QAZ // WARNING** — A timeout is not proof that the server did nothing. If retrying the request can duplicate the effect, you do not have a retry rule; you have a bug with backoff.

A robust client needs bounded timeouts, retry rules, backoff, and clear handling of ambiguous outcomes. A server needs resource limits and rate controls appropriate to its workload. Repeated retries can amplify an outage if every client retries immediately.

**Security connection:** apply request size limits, schema validation, authentication, server-side authorization, rate limits, safe error messages, secure transport, and careful logging. Keep secrets and sensitive personal data out of logs. OWASP's secure code review guidance recommends tracing input sources through processing to the sinks where data reaches databases, files, output, logs, or external APIs [R19].

---

## 7. Databases and data modeling

> **WHAT** — Model facts and constraints deliberately, then choose transaction and isolation semantics to match.  
> **HOW** — Use keys and constraints, deliberate normalisation, measured indexes, parameterized queries, and tested backup and restore.  
> **WHY** — Application correctness collapses when concurrency, migrations, or cross-system side effects escape the transaction.

A database stores information so that it can be retrieved, updated, related, and preserved. A good data model expresses the facts of the domain without unnecessary duplication or ambiguous ownership.

### 7.1 Relational fundamentals

A relational database organizes data into tables. Rows represent records and columns represent attributes. A primary key identifies a row; a foreign key expresses a relationship to another table. Constraints define valid states, such as non-null fields, unique values, and references that must exist.

A database schema defines the structure and constraints. The application should not assume that a field exists or has a particular meaning merely because one sample row contains it.

### 7.2 Normalization

Normalization is a set of principles for organizing relational data to reduce undesirable duplication and update anomalies. It helps separate facts that belong to different entities. Over-normalization or premature denormalization can make systems harder to understand; the right design follows the real access patterns and consistency needs.

### 7.3 Joins and indexes

A join combines related rows using a defined relationship. Inner joins keep matching pairs; outer joins can preserve unmatched rows from one side. The meaning of a join depends on the keys and filter conditions.

An index is an additional data structure that helps the database locate rows. It can speed up reads but consumes storage and adds work to inserts, updates, and deletes. Index choice should follow measured query behavior and query plans, not guesswork.

### 7.4 Transactions and ACID

A transaction groups database operations into a logical unit. The ACID properties are:

- **Atomicity:** the transaction is all-or-nothing within the database's defined guarantees.
- **Consistency:** constraints and rules remain valid when a transaction commits.
- **Isolation:** concurrent transactions are controlled according to the selected isolation behavior.
- **Durability:** committed changes persist according to the database's durability guarantees.

SQLite documents automatic and explicit transaction behavior, including commit and rollback [R14]. Different database engines expose different transaction and concurrency details.

### 7.5 Isolation and concurrency

When multiple transactions access the same data, the database must manage visibility and conflicts. Isolation levels describe which concurrent effects can be observed. MVCC (multi-version concurrency control), locks, and other mechanisms help implement those semantics. The precise behavior differs between engines and settings.

Do not assume that a transaction makes every application-level operation atomic. For example, an email sent during a transaction cannot normally be rolled back by the database. Applications often need an outbox or compensating-action design for effects that cross system boundaries.

### 7.6 SQLite, PostgreSQL, and MySQL

| Database | Typical fit | Key considerations |
|---|---|---|
| SQLite | Embedded and local application storage | Serverless architecture; concurrency and deployment model differ from a network database |
| PostgreSQL | General-purpose relational systems | Rich SQL features, transactions, indexing, extensibility, and concurrency controls |
| MySQL | Common web and application database deployments | Engine, SQL mode, isolation, and configuration affect behavior |

These are not rankings. Selection depends on deployment, concurrency, data size, operational needs, ecosystem, and reliability requirements.

### 7.7 Document and key-value databases

A document database stores records as structured documents. A key-value database maps keys to values. These models can fit flexible or access-pattern-driven data, but they do not remove the need for data modeling, validation, authorization, consistency rules, and backup planning.

### 7.8 Migrations, backup, and recovery

A migration changes the schema or data model over time. It should be versioned, reviewed, and planned for both successful execution and failure recovery. A backup is only useful when it can be restored. Recovery planning should identify recovery point and recovery time expectations, encryption, access controls, retention, and restore verification.

> **QAZ // VERIFY** — A backup you have never restored is a hope with a storage bill. Verify restore, permissions, and recovery time before calling it a backup.

**Security connection:** use parameterized queries so user input remains data rather than becoming SQL syntax. Do not concatenate untrusted input into a query. Apply least-privilege database accounts, protect credentials, encrypt sensitive data where appropriate, and log access without exposing secrets. OWASP recommends parameterized queries and allow-lists for structural SQL choices that cannot be parameterized [R20].

---

## 8. Software architecture and design engineering

> **WHAT** — Define components, responsibilities, contracts, and trust boundaries before implementation drifts.  
> **HOW** — Trade off monolith, modular, and distributed styles; manage coupling and cohesion; choose composition; state authority and compatibility rules.  
> **WHY** — Architecture is where security requirements and change costs become visible or get buried.

Software architecture describes the major components of a system, their responsibilities, and the rules governing their communication. It is the bridge between individual code constructs and an application that can be maintained over time.

### 8.1 Common architecture styles

| Style | Description | Trade-off |
|---|---|---|
| Monolith | One deployable application contains multiple features | Simple deployment initially; internal boundaries need discipline |
| Modular monolith | One deployable application with clear internal modules | Strong internal organization without distributed operations |
| Layered | Separates presentation, application, domain, and infrastructure responsibilities | Clear direction of dependencies when enforced |
| Client-server | Clients request services from server components | Requires network, identity, and availability design |
| Event-driven | Components communicate through events | Loose coupling can increase tracing and ordering complexity |
| Microservices | Independently deployable services own bounded responsibilities | Operational, network, data consistency, and observability costs increase |
| Data pipeline | Components transform and pass data through stages | Useful for repeatable processing; failure and backpressure need design |

A microservice architecture is not automatically more scalable or maintainable than a modular monolith. Distributed systems introduce latency, partial failure, versioning, observability, and data consistency problems.

> **QAZ // WARNING** — Microservices do not grant scalability or security by existing. They add network boundaries, partial failure, version skew, and more places to log in. Draw the trust boundaries before the diagrams get exciting.

### 8.2 Coupling and cohesion

**Cohesion** describes how closely related the responsibilities inside a component are. **Coupling** describes how much one component depends on another. Good designs aim for clear, focused responsibilities and controlled dependencies.

A component with one clear responsibility is easier to explain, test, replace, and secure. A component that knows too much about another component's internal details is fragile when either changes.

### 8.3 Composition, inheritance, and interfaces

Composition builds a component from other components. Inheritance creates a subtype relationship and can share or specialize behavior. Interfaces define capabilities without requiring the caller to depend on a concrete implementation.

Prefer composition when the relationship is “has a” or behavior can be assembled. Use inheritance when the subtype relationship is conceptually valid and substitutability is preserved. Avoid deep inheritance trees that make behavior difficult to trace.

### 8.4 Dependency injection

Dependency injection supplies a component's dependencies from outside rather than having the component construct or locate every dependency internally. This makes dependencies visible and permits alternative implementations, such as a real storage service versus a test double.

Dependency injection is a design technique, not a security boundary by itself. The injected object must still enforce authorization and validate data.

### 8.5 Design patterns

Design patterns are recurring solutions to recurring design problems. Common examples include Strategy (interchangeable behavior), Factory (controlled object creation), Adapter (interface translation), Observer or Pub/Sub (notification), Decorator (behavior extension), and State (behavior tied to an explicit state).

Patterns are vocabulary, not mandatory templates. Applying a pattern without a real problem can add unnecessary layers.

### 8.6 Domain modeling and contracts

Domain-driven design focuses software around the business or problem domain. A bounded context defines where a model and its vocabulary have a particular meaning. A contract defines what a component promises: input, output, side effects, errors, security requirements, and compatibility.

A contract should also state invariants and authority. For example, a UI component may request a change, but only a service with the relevant authority should approve and commit it.

### 8.7 Versioning and compatibility

An API or data format can evolve in ways that are additive, breaking, or behavior-changing. Backward compatibility means that existing clients continue to work under documented conditions. Use explicit versions where needed, deprecate before removing important behavior, and test both old and new consumers during transitions.

**Security connection:** define trust boundaries in the architecture. Keep secrets in appropriate secret-management facilities, separate user-facing UI from privileged services, apply least privilege between components, and keep authorization checks close to protected resources. Security requirements belong in the architecture before code is written.

---

## 9. Compilers, runtimes, build systems, and software delivery

> **WHAT** — Follow source from parsing through linking and loading, and reproduce the exact inputs of a build.  
> **HOW** — Identify pipeline stages, distinguish interpreter, JIT, and AOT, use build systems and lockfiles, and automate CI with narrow permissions.  
> **WHY** — Most "it exists but cannot be found" failures occur in a stage you skipped, and unreviewed build steps are supply-chain code.

A source file is not automatically an executable program. Depending on the language, a toolchain may parse, check, transform, compile, assemble, link, load, interpret, or execute the program through a virtual machine.

### 9.1 A simplified compiled-language pipeline

**Source text → preprocessing (where applicable) → parsing → semantic analysis → intermediate representation → optimization → code generation → assembly/object files → linking → loading → execution.**

The exact stages differ by language and toolchain. Clang's command guide describes parsing and semantic analysis, code generation and optimization, assembly, and linking as distinct stages [R15].

### 9.2 What each stage does

- **Preprocessing:** expands directives and handles source transformations where the language uses them.
- **Lexing and parsing:** recognizes tokens and organizes them into grammatical structures such as an abstract syntax tree.
- **Semantic analysis:** checks whether names, types, operations, and language rules are valid.
- **Intermediate representation:** converts source-level meaning into a lower-level representation suitable for analysis and transformation.
- **Optimization:** changes the implementation while preserving required program behavior.
- **Code generation:** produces machine instructions or a form consumed by another execution layer.
- **Assembly:** converts assembly notation into object code on toolchains that use a separate assembler.
- **Linking:** resolves references between object files and libraries and produces an executable or library.
- **Loading:** maps required program components into the process environment and prepares execution.

### 9.3 Interpreters, bytecode, virtual machines, JIT, and AOT

An interpreter executes a program or intermediate form through a runtime. A virtual machine provides an abstract execution environment for bytecode or another intermediate representation. Just-in-time compilation converts code during execution; ahead-of-time compilation performs compilation before the program runs.

Many modern languages combine techniques. It is inaccurate to label every language simply “compiled” or “interpreted” without specifying the implementation and deployment model.

> **QAZ // NOTE** — "Compiled" and "interpreted" describe an implementation, not a moral hierarchy. Name the pipeline stage that failed and the argument ends quickly.

### 9.4 Why a definition can exist but still be unresolved

Different failures point to different stages:

| Message or symptom | Likely stage | What it means |
|---|---|---|
| Syntax error | Parsing | The source does not match the grammar |
| Name not defined / unresolved name | Name or semantic analysis, or runtime lookup | The name is unavailable in the relevant scope or execution path |
| Type error | Semantic analysis or runtime type check | The operation does not satisfy the language's type rules |
| Undefined reference / unresolved external | Linking | A declaration or reference exists, but the linker cannot find the required definition or symbol |
| Missing module / package | Import or runtime loading | The requested module is not available in the configured environment or search path |
| Missing shared library | Loading | A required runtime library cannot be found or loaded |
| Exception / panic | Execution | The program started but an operation failed during execution |

A definition can exist in the wrong namespace, wrong module, wrong build target, wrong configuration, or a file excluded from the build. The word “exists” is not enough; the toolchain must be able to see and connect the definition under the language's rules.

### 9.5 Build systems and dependency managers

A build system describes inputs, outputs, and dependencies so that the correct files are compiled or packaged in the correct order. Common examples include CMake, Gradle, Maven, Cargo, and Go's built-in tooling. Their configuration models differ, but they all express a relationship between source, generated artifacts, tools, dependencies, and build options.

A package manager resolves and installs library or tool dependencies. A lockfile records a particular dependency resolution so different machines can reproduce a compatible environment. Version pinning helps control change, but pinned dependencies still need updates when security or correctness issues are found.

### 9.6 Reproducible builds and CI/CD

A reproducible build aims to produce the same output from the same declared inputs and environment. A continuous integration pipeline automates checks such as formatting, compilation, tests, static analysis, and artifact creation. Continuous delivery/deployment adds controlled release and deployment stages.

A pipeline is only as trustworthy as its source, dependencies, credentials, runners, and artifact handling. Keep build permissions narrow, isolate secrets, protect release branches, and preserve build provenance.

**Security connection:** do not execute unknown build scripts or install arbitrary packages merely because a tutorial recommends them. Review project ownership, maintenance, license, release provenance, and dependency behavior. Produce a software bill of materials (SBOM) when appropriate and preserve a chain of custody for release artifacts.

---

## PART IV — CORRECTNESS, EXECUTION, AND PERFORMANCE

## 10. Debugging, testing, and software reliability

> **WHAT** — Classify failures, build meaningful evidence, and design tests with real oracles.  
> **HOW** — Use the first-error method, debugger concepts, test levels, assertions and invariants, observability, and blameless postmortems.  
> **WHY** — A test without an oracle proves activity, not correctness; an unread alert proves nothing at all.

Debugging is the process of locating and explaining a fault. Testing provides evidence that defined behavior holds under selected conditions. Reliability engineering asks whether a system continues to provide its intended service over time and under expected stress or failure.

### 10.1 Classify the failure first

1. **Source or syntax failure:** the source cannot be parsed.
2. **Semantic or type failure:** the code violates a language rule or type contract.
3. **Build or link failure:** required compilation products or symbols cannot be connected.
4. **Load or environment failure:** the runtime cannot find a module, library, configuration, or resource.
5. **Runtime failure:** an exception, panic, crash, or failed system call occurs.
6. **Logic failure:** the program runs but produces the wrong result.
7. **Operational failure:** the system is too slow, unavailable, misconfigured, or missing required resources.
8. **Security failure:** the system allows an action, exposure, or state that policy should prevent.

### 10.2 The first-meaningful-error method

Start with the earliest meaningful diagnostic. Later messages may be consequences of the first failure. Identify the failing stage, locate the exact file and line, inspect the relevant declaration and use, trace the input and dependency, and reproduce the issue with the smallest understandable context.

Do not change several unrelated things at once. A correction is more trustworthy when its cause and effect can be explained.

### 10.3 Debugger concepts

A breakpoint pauses execution at a selected location. Stepping lets the developer advance through the program by statement or function. A watch expression displays a value or expression as execution changes. A call stack shows the chain of active calls. A stack trace records call information associated with an error or diagnostic event.

A debugger shows what happened in one execution. It does not prove that all possible executions are correct.

> **QAZ // VERIFY** — A debugger shows one execution. A test suite samples selected executions. Neither proves all behaviour. State what your evidence covers and what it does not.

### 10.4 Testing levels

| Test type | Primary question |
|---|---|
| Unit | Does a small function or component behave as specified? |
| Integration | Do connected components exchange information correctly? |
| System | Does the complete system meet its requirements? |
| Acceptance | Does the product satisfy the intended user or business needs? |
| Regression | Did a change break behavior that previously worked? |
| Property-based | Does a general property hold across many generated inputs? |
| Fuzz testing | Does the component remain robust when given varied or malformed input? |

Mocks and stubs replace dependencies so a component can be tested in isolation. They are useful, but excessive mocking can test the assumptions in the mock rather than the real integration.

### 10.5 Assertions, invariants, and test oracles

An assertion checks a condition the program expects to be true. An invariant is a condition that should remain true across defined operations. A test oracle determines whether the observed result is correct. A test without a meaningful expected result may confirm that code ran, but not that it did the right thing.

### 10.6 Logging and observability

Logs record selected events. Metrics summarize numerical behavior over time. Traces show a request's path through components. Together, they support observability: the ability to infer internal behavior from system outputs.

Use stable event names, timestamps, severity, correlation identifiers, and useful context. Do not log passwords, access tokens, private keys, session cookies, or unnecessary personal information. OWASP recommends selecting security logging based on risk and context, rather than logging everything indiscriminately [R21].

### 10.7 Root-cause analysis and postmortems

A root-cause analysis looks for the conditions that allowed a failure, not merely the line where it appeared. A useful postmortem records impact, timeline, detection, contributing factors, resolution, and prevention work. A blameless approach encourages accurate reporting and process improvement.

### 10.8 A universal troubleshooting sequence

**Observe → classify → reproduce → isolate → inspect dependencies → form one explanation → make one controlled correction → verify → record the result.**

**Security connection:** logs and diagnostics can contain sensitive information. Protect them with access controls and retention rules; keep error responses informative enough for legitimate users without exposing secrets, internal paths, or sensitive implementation details. Security-relevant events should be reviewable, but logging should be proportionate [R21].

---

## 11. Concurrency, asynchronous programming, and parallelism

> **WHAT** — Distinguish concurrency, parallelism, asynchronous work, shared-state hazards, and cancellation lifetimes.  
> **HOW** — Define ownership, synchronisation, structured lifetimes, cancellation, shutdown, and error propagation.  
> **WHY** — Races, deadlocks, and stale authorisation checks appear when timing crosses state you did not protect.

Concurrency describes multiple operations making progress over overlapping periods. Parallelism means operations execute at the same time on multiple execution resources. Asynchronous programming lets an operation pause or complete later without requiring the caller to block while waiting.

### 11.1 Process and thread

A process is an operating-system execution environment with its own process-level resources and address space under the operating system's model. A thread is an execution path inside a process. Threads in one process commonly share memory, which makes communication efficient but requires coordination.

### 11.2 Concurrency versus parallelism

One processor can interleave multiple tasks, producing concurrency without simultaneous execution. Multiple cores can execute tasks in parallel. A system can be concurrent without being parallel, and parallel execution is one form of concurrency.

### 11.3 Asynchronous execution and event loops

An asynchronous operation can yield control while waiting for I/O or another event. An event loop schedules callbacks or tasks when their work can proceed. This model is common in JavaScript runtimes and available through libraries and runtime facilities in other languages.

Kotlin coroutines provide suspending functions and structured concurrency abstractions; the coroutine documentation distinguishes coroutine suspension from blocking a thread [R11]. The exact model and supported APIs depend on the runtime and library version.

### 11.4 Futures, promises, and cancellation

A future or promise represents a result that may become available later. It allows the caller to describe what should happen when the result is ready. Cancellation communicates that work is no longer needed, but cancellation is cooperative in many systems; the operation must reach a point where it can observe and act on the cancellation request.

Structured concurrency groups related asynchronous work under a defined lifetime. It makes it easier to reason about which tasks belong to which operation and when they should finish or be cancelled.

### 11.5 Shared-state hazards

A race condition occurs when the result depends on uncontrolled timing between operations. A data race is a specific kind of conflict involving unsynchronized access to shared memory, commonly with at least one write. A deadlock occurs when operations wait in a cycle and none can progress.

A mutex protects a critical section. An atomic operation provides a defined indivisible update under the language's memory model. Channels and message passing can reduce direct shared-state coordination.

Go's memory model explains when one goroutine's writes can be observed by another and advises synchronizing shared access [R10]. C++ and other languages have their own memory-model rules; do not transfer assumptions between them.

### 11.6 Safe concurrency order

A good reasoning order is: identify the shared state → define ownership → define the synchronization rule → define cancellation and shutdown → define error propagation → measure resource use → test interleavings.

Do not use more threads merely because a task can be divided. Scheduling, coordination, memory, and synchronization have costs.

**Security connection:** shared mutable state can create authorization races, stale permission checks, and inconsistent audit records. Re-check security-critical conditions at the point of state change, use transaction boundaries where appropriate, and do not assume that a UI check or earlier permission result remains valid forever.

> **QAZ // WARNING** — Shared mutable state is not the villain. Unsynchronised shared mutable state is. And an authorisation check performed before a race is just a historical opinion.

---

## 12. Performance and optimization engineering

> **WHAT** — Measure resource use against a stated target and representative workload before changing code.  
> **HOW** — Track latency, throughput, and capacity; profile and benchmark; inspect locality and power costs; bound untrusted work.  
> **WHY** — Intuition is a poor profiler, and performance safeguards often double as availability and denial-of-service controls.

Performance engineering measures how efficiently a system uses time, memory, CPU, storage, network capacity, and energy. It starts with a stated target and a representative workload.

### 12.1 Latency, throughput, and capacity

Latency measures how long one operation takes. Throughput measures how much work is completed in a time interval. Capacity is the load a system can sustain while meeting its requirements. Improving throughput can sometimes worsen latency, and a design that performs well at low load may degrade when shared resources become saturated.

### 12.2 Common performance costs

- Algorithmic complexity and repeated work.
- Memory allocation and copying.
- Poor cache locality and unpredictable access patterns.
- Branch behavior and instruction-level costs.
- Serialization and parsing overhead.
- Disk and database I/O.
- Network round trips and payload size.
- Lock contention and scheduling overhead.
- Excessive logging or unnecessary background activity.
- Battery and thermal limits on mobile devices.

### 12.3 Profiling and benchmarking

A profiler samples or records execution to identify where resources are being used. A benchmark measures a defined operation under controlled conditions. Both require representative inputs, stable settings, repeated observations, and attention to warm-up, caching, concurrency, and environmental variation.

Do not optimize a function merely because it looks complicated. Measure first, identify the bottleneck, change one thing, and measure again.

### 12.4 Vectorization and cache locality

Vectorization performs operations on multiple data elements using vector instructions or optimized libraries. Cache locality improves when data used close together in time or space is stored in a way the processor can access efficiently. Both depend on data layout, compiler/runtime behavior, and hardware support.

### 12.5 Performance and power

On mobile and portable systems, CPU use, memory use, wakeups, network polling, background work, and screen activity affect energy consumption. Efficient software avoids unnecessary work and uses platform mechanisms for scheduling and background execution.

**Security connection:** performance safeguards are security safeguards when they bound untrusted work. Apply request limits, pagination, queue bounds, concurrency limits, deadlines, and cancellation. Avoid creating a performance optimization that bypasses validation, authorization, or logging.

> **QAZ // WARNING** — Do not trade validation for throughput. A faster path that skips authorisation or bounds is just a more efficient way to fail.

---

## PART V — APPLICATION PLATFORMS AND SECURE ENGINEERING

## 13. Web and mobile application engineering

> **WHAT** — Understand platform lifecycle, storage, permissions, IPC, UI state, and release constraints on web and mobile.  
> **HOW** — Trace browser events, Android components and sandboxing, Compose state, Gradle, FFI and ABI boundaries, IPC contracts, and supported targets.  
> **WHY** — Platform rules decide what is possible and what is safe; hidden frontend controls never replace backend authority.

Web and mobile platforms provide runtimes, lifecycle rules, permission systems, storage models, and UI frameworks. A language reference alone does not explain how an application behaves on a platform.

### 13.1 Browser and web application model

The browser parses HTML into a Document Object Model (DOM), applies CSS rules, and runs JavaScript in the page environment. Events represent user actions, network responses, timers, and other occurrences. Event propagation determines how handlers receive events through the interface structure.

The frontend handles presentation and user interaction. The backend performs trusted application logic, data access, authorization, and server-side operations. A user interface may hide a control for convenience, but the backend must still enforce whether the action is allowed.

> **QAZ // VERIFY** — A UI control is a convenience, not a security gate. The trusted side enforces the rule; the client merely reports the user's intent.

Browser storage options include cookies, local storage, session storage, IndexedDB, and other platform-managed facilities. They differ in scope, lifetime, access rules, and security characteristics. Do not store high-value secrets in storage accessible to arbitrary page scripts.

### 13.2 CSS, layout, and rendering

CSS describes visual presentation. Layout systems such as normal flow, Flexbox, and Grid define how elements occupy available space. The rendering engine calculates style, layout, painting, and compositing according to the browser's implementation.

A layout defect can result from the box model, intrinsic sizing, overflow, stacking context, viewport changes, font metrics, or responsive rules. Knowing the rendering stages makes visual bugs easier to classify.

### 13.3 Android application model

Android applications run under an application identity and sandbox. The system manages components such as activities and services, application lifecycle callbacks, permissions, storage, and inter-process communication. A regular application does not automatically have authority over the operating system or other applications.

An APK is an Android application package artifact. It contains compiled code, resources, manifest information, and other files required for installation. Signing establishes package identity and artifact integrity according to Android's signing model; it does not prove that the application is benign or free of vulnerabilities.

### 13.4 Kotlin, coroutines, Flow, and Jetpack Compose

Kotlin is used for Android development and other platforms. Coroutines provide structured asynchronous work. Flow represents asynchronous streams of values. Jetpack Compose is a declarative UI toolkit in which UI is described from application state.

A Compose interface should display state and send user intentions to appropriate state holders or application components. State changes then cause relevant UI to update. UI state is not a substitute for backend authority or durable storage.

### 13.5 Gradle and native interfaces

Gradle describes build tasks, plugins, dependencies, variants, and packaging. Build configuration is executable configuration and must be treated as part of the project's trusted code.

A foreign-function interface (FFI) allows code written in one language to call code written in another under a defined ABI. A native bridge needs explicit rules for calling conventions, memory ownership, data layout, error mapping, and version compatibility. A C-compatible interface can be useful as a narrow boundary, but it does not make arbitrary language objects binary-compatible.

### 13.6 Inter-process communication and storage

Inter-process communication (IPC) allows separate processes to exchange messages or share defined resources. Examples include sockets, pipes, Binder on Android, shared memory, and other operating-system mechanisms. IPC requires a contract and permission model; a local process boundary is still a trust boundary.

Application storage may include private internal storage, user-selected files, databases, caches, or remote storage. Choose the least exposed storage scope that satisfies the feature. Define backup, migration, encryption, retention, and deletion behavior.

### 13.7 Platform compatibility and release

Compatibility depends on OS version, API level, CPU architecture, ABI, runtime, permissions, available hardware, and dependency support. A program that compiles on one system may fail to load or behave differently on another.

State the supported platforms and minimum versions. Test the actual target environments, keep platform-specific code behind narrow adapters, sign release artifacts, and preserve release notes and checksums.

**Security connection:** use platform permissions, application sandboxing, secure storage, safe IPC contracts, certificate validation, and up-to-date dependencies. Do not treat root access, a virtual machine, or an application sandbox as a universal guarantee; each has a distinct authority boundary.

---

## 14. Secure software development and defensive cybersecurity

> **WHAT** — Build security into design, implementation, testing, release, monitoring, and recovery.  
> **HOW** — Use threat modelling, secure defaults, least privilege, complete mediation, context-correct encoding, parameterized queries, safe authentication and authorisation, secret handling, and fail-closed states.  
> **WHY** — A control that fails open or a secret in a log turns a small defect into a system compromise.

Security is a property of the entire software lifecycle, not a feature that can be added at the end. It begins with identifying assets and trust boundaries, continues through design and implementation, and remains active during testing, release, monitoring, and recovery.

### 14.1 Security vocabulary

| Term | Meaning |
|---|---|
| Asset | Data, service, device, or capability worth protecting |
| Threat | A circumstance or actor that could cause harm |
| Vulnerability | A weakness that could be used or triggered to violate a security property |
| Risk | A combination of likelihood and impact under stated assumptions |
| Control | A safeguard intended to prevent, detect, or reduce harm |
| Trust boundary | A point where data or authority crosses between components or privilege levels |
| Attack surface | The set of interfaces and paths through which a system can be interacted with |
| Least privilege | Give each component only the permissions required for its job |
| Defense in depth | Use multiple complementary safeguards rather than relying on one control |

### 14.2 Threat modeling

Threat modeling is a structured way to think about what can go wrong before implementation. A beginner-friendly sequence is:

1. Identify the system, its purpose, and its important assets.
2. Draw the components and data flows.
3. Mark trust boundaries and privileged components.
4. Identify who or what can provide input and what actions each identity is allowed to perform.
5. Consider misuse cases and failure conditions.
6. Select controls that reduce likelihood or impact.
7. Record assumptions and revisit the model when the architecture changes.

Threat modeling is not a prediction that every risk has been found. It is a repeatable way to make security assumptions visible.

### 14.3 Secure design principles

- **Least privilege:** reduce permissions and authority to the minimum required.
- **Secure defaults:** new installations begin in a safe configuration.
- **Fail securely:** denied or unavailable security checks do not silently grant access.
- **Complete mediation:** check authorization at every protected operation, not only at the user interface.
- **Separation of duties:** sensitive release or approval actions should not depend on one uncontrolled identity.
- **Minimize attack surface:** do not expose functionality or interfaces that are not needed.
- **Defense in depth:** combine prevention, detection, and recovery safeguards.
- **Privacy by design:** collect and retain only information needed for a stated purpose.

### 14.4 Input validation and output encoding

Input validation checks that received data matches the expected type, format, size, range, and business rules. It should happen at the boundary where untrusted data enters a component. Validation does not replace safe handling at later destinations.

Output encoding ensures that data is interpreted as data, not syntax, in the destination context. HTML, JavaScript, URLs, CSS, shell commands, and SQL each have different parsing rules. A generic escape function is not appropriate for every context.

For browser output, use framework defaults and safe text APIs, and apply context-appropriate encoding. OWASP's Cross-Site Scripting Prevention guide emphasizes that the output context determines the correct defense [R22].

### 14.5 Injection prevention

Injection happens when untrusted data is interpreted as part of a command or query language. The defensive design is to separate structure from data:

- Use parameterized database queries.
- Use safe APIs instead of constructing command strings.
- Avoid evaluating input as code.
- Use allow-lists for choices that select identifiers or operations.
- Apply context-specific output encoding.
- Give processes narrow permissions and avoid unnecessary shell invocation.

These are prevention principles, not a recipe for constructing or testing attacks. OWASP's SQL Injection Prevention Cheat Sheet identifies parameterized queries as a primary defense [R20].

### 14.6 Authentication and authorization

Use established identity and authentication libraries and protocols rather than inventing password or token schemes. Protect credentials with suitable password hashing functions, secure transport, and controlled recovery flows. Use multi-factor authentication where appropriate, with phishing-resistant methods for high-value accounts when supported.

Authorization should be based on an explicit policy: identity, requested action, target resource, context, and decision. Apply it on the trusted side of the boundary. Avoid relying on a hidden UI button, client-side flag, or user-supplied role field as proof of permission.

### 14.7 Secrets and cryptography

A secret is a value that grants access or authority, such as a password, API key, private key, or signing credential. Keep secrets out of source repositories, screenshots, logs, and ordinary configuration files. Use a secret store or platform facility, set narrow access rights, rotate credentials when exposed, and avoid embedding long-lived secrets in distributed applications.

Cryptography provides tools such as encryption, hashing, message authentication codes, digital signatures, and key exchange. Use established algorithms and maintained libraries with safe defaults. Do not invent a new cipher, protocol, password storage function, or key format for application use.

Encryption does not solve authorization. A correctly encrypted record can still be exposed by an application that grants the wrong user access.

### 14.8 Common defensive web and API controls

| Risk area | Defensive technique |
|---|---|
| Broken access control | Enforce server-side authorization for every protected operation |
| Injection | Parameterized queries, safe APIs, allow-lists, context-specific encoding |
| Cross-site scripting | Safe rendering APIs, framework escaping, context-aware output encoding |
| Cross-site request forgery | Anti-CSRF tokens or suitable same-site and origin controls for cookie-authenticated flows |
| Authentication failures | Established authentication libraries, protected credentials, MFA where appropriate |
| Security misconfiguration | Secure defaults, minimal features, reviewed configuration, safe error behavior |
| Sensitive-data exposure | Data minimization, encryption where appropriate, access controls, retention limits |
| Insecure deserialization | Use safe parsers, validate schemas, avoid executing serialized content |
| API abuse and resource exhaustion | Authentication, authorization, quotas, size limits, timeouts, pagination |
| Inadequate logging | Risk-based security events, protected logs, alert review and incident procedures |

The OWASP Top 10:2025 is the current released awareness list identified by OWASP at the research date [R23]. It is useful for awareness and prioritization, but it is not a complete security verification standard. OWASP ASVS 5.0.0, published 30 May 2025, provides a more detailed set of requirements for designing, developing, and verifying web application security controls [R24].

### 14.9 Security testing and code review

Defensive review should examine input handling, database access, file paths, authentication, authorization, cryptographic use, error handling, configuration, and logging. Follow data from its source through transformation to its destination. Ask what happens when values are missing, malformed, too large, stale, or supplied by a different identity than expected.

Use static analysis, dependency scanning, tests, code review, and configuration review as appropriate. Tools produce evidence and alerts; a qualified person must interpret their scope and limitations. A clean scan does not prove that a system is secure.

### 14.10 Security lifecycle and risk management

NIST Cybersecurity Framework 2.0 groups cybersecurity outcomes into six concurrent functions: Govern, Identify, Protect, Detect, Respond, and Recover [R25]. This is a useful lifecycle view:

- **Govern:** define responsibilities, policy, risk tolerance, and oversight.
- **Identify:** understand assets, dependencies, data, and risks.
- **Protect:** apply access controls, secure configuration, training, and safeguards.
- **Detect:** monitor for indicators and unexpected behavior.
- **Respond:** coordinate containment, communication, and investigation.
- **Recover:** restore services, learn from the event, and improve controls.

NIST SP 800-218 SSDF 1.1 remains the finalized baseline listed by NIST. NIST's publications page listed SSDF 1.2 (SP 800-218 Rev. 1) as a draft undergoing final editorial review at the research date; this compendium does not represent that draft as final [R26].

**Core rule:** never grant permission because a check failed, a backend was unavailable, or a result was ambiguous. Record `denied`, `unavailable`, and `unsupported` as distinct states. Security controls should fail closed when the protected action cannot be safely authorized.

> **QAZ // WARNING** — Denied, unavailable, and unsupported are three different answers. None of them means "sure, proceed." If a check cannot decide, it fails closed.

---

## 15. Software supply-chain integrity and operational resilience

> **WHAT** — Treat dependencies, build tools, repositories, artifacts, and signing keys as part of the trusted system.  
> **HOW** — Manage dependency provenance, SBOMs, lockfiles, repository hygiene, signed releases, licence records, and tested recovery.  
> **WHY** — A verified source cannot protect you from an unreviewed dependency, a modified pipeline, or an untested restore.

Modern software is assembled from source code, third-party libraries, compilers, build tools, package repositories, CI runners, signing systems, and release infrastructure. Each component can affect the integrity of the final artifact.

### 15.1 Dependency management

A dependency is code or a tool that a project relies on. A transitive dependency is included through another dependency. Record dependency names, versions, sources, and licenses. Review whether a project is maintained, whether releases are signed or otherwise verifiable, whether known vulnerabilities exist, and whether the dependency is needed.

Use lockfiles where supported. Keep a process for security updates instead of pinning a version indefinitely. A vulnerable old version may be reproducible but still unsafe.

### 15.2 SBOM and provenance

A software bill of materials is a structured inventory of the components included in a software artifact. It helps teams understand what is present and evaluate component risk. SPDX is an open standard for communicating software bill-of-material information, including provenance, licensing, and security data [R27].

On 29 July 2026, CISA and partner agencies released updated minimum elements for an SBOM. The announcement identifies refinements such as component hashes, license information, SBOM tool name, and generation context [R28]. The exact required fields should be checked against the current official document before implementing a compliance process.

Provenance describes where an artifact came from and how it was produced. A signature helps verify that an artifact matches the identity and signing key associated with the signature. A hash detects changes when compared against a trusted reference. None of these alone proves that the source code is safe; they establish different pieces of integrity evidence.

### 15.3 Repository hygiene

- Do not commit secrets or private keys.
- Use multi-factor authentication on important code-hosting accounts.
- Protect important branches and require review for sensitive changes.
- Limit who can modify workflows, release settings, and signing credentials.
- Back up repositories and verify recovery.
- Record license and origin information for third-party code.
- Review generated files and release artifacts before publishing.

### 15.4 Build and release integrity

A trustworthy release process should identify its source revision, dependency set, toolchain, build configuration, test results, and artifact digest. Keep production credentials out of ordinary build logs. Use scoped, short-lived credentials when available. Sign release artifacts with protected keys, and verify signatures through a trusted channel.

> **QAZ // ARCHIVE** — Keep the source revision, lockfile, SBOM, build inputs, test results, and artifact digest with every release. When provenance is missing, the artifact is a claim, not evidence.

Do not rebuild separately for every environment if the release process can safely promote the same verified artifact. This reduces uncertainty about whether development, staging, and production received different binaries.

### 15.5 Licensing and provenance

Open source does not mean public domain. A repository license defines permitted use, modification, distribution, and attribution conditions. If a repository has no clear license, do not assume its contents may be copied into a new project. Preserve attribution and license notices as required.

Keep a bibliography record for source material: title, author or organization, canonical URL, release/version, date checked, license, and the specific concept for which it was used. Separate direct facts from original explanations and your own interpretations.

### 15.6 Incident readiness and recovery

Operational resilience includes backups, recovery procedures, monitoring, support contacts, communication plans, and post-incident learning. A recovery plan should state what to restore first, which data may be lost, who can approve the action, and how the restored state will be verified.

Practice response through tabletop scenarios and synthetic data. Keep routine learning exercises separate from live systems and real user data. After an incident, preserve relevant evidence under the appropriate policy and fix the conditions that allowed the event.

---

## PART VI — RESEARCH, SYNTHESIS, AND QUICK-REFERENCE MAPS

## 16. Technical research, documentation, and source evaluation

> **WHAT** — Read and evaluate specifications, official documentation, repositories, standards, and archives with appropriate skepticism.  
> **HOW** — Apply the source hierarchy, inspect repositories and licences, record version and date, and label historical archives.  
> **WHY** — A stale or popular source can be confidently wrong; a traceable method lets you revise without drama.

Good programmers learn to locate and interpret primary technical sources. Search results and tutorials can help locate a concept, but they do not replace the language specification, official documentation, standard, release notes, or maintained project source.

### 16.1 Source hierarchy

| Source category | Best use | Verification question |
|---|---|---|
| Language specification / standard | Exact language rules | Which edition and amendments apply? |
| Official language documentation | Supported behavior and examples | Which language/runtime version is documented? |
| Compiler/runtime documentation | Toolchain and implementation behavior | Which toolchain version and platform? |
| Standards and RFCs | Protocol and interchange requirements | Is the document current, updated, or obsoleted? |
| Maintained project repository | Implementation, issues, releases, tests | Is it official, active, licensed, and reviewed? |
| Academic course / open textbook | Conceptual foundations | What are its prerequisites and publication date? |
| Specialist article | Practical explanation | Does it cite primary sources and match current versions? |
| Community discussion | Troubleshooting context | Is the answer version-specific and independently confirmed? |
| Web archive | Historical behavior and old documentation | Is this an archived snapshot rather than current guidance? |

### 16.2 Reading specifications and documentation

A specification defines required behavior within its scope. An implementation may have extensions, limitations, or platform-specific behavior. When a tutorial contradicts the specification, verify the version, terminology, and context before trusting the tutorial.

> **QAZ // VERIFY** — A tutorial contradicting a specification is not automatically wrong, but it is now a claim that needs a version, a citation, and a test. Popularity is not the tie-breaker.

Read examples with four questions: What assumptions are made? Which version is used? Which errors are handled? Which behavior is guaranteed versus incidental?

### 16.3 Reading GitHub repositories

Inspect the license, README, release history, maintenance activity, issue tracker, pull requests, tests, supported versions, dependency manifests, and security policy. Repository popularity is not proof of safety, correctness, or suitability.

For code reuse, record the license and exact source revision. For learning, small isolated examples can help explain a concept, but do not assume that an entire repository can be republished.

### 16.4 Version and deprecation awareness

A tutorial can be technically correct for an older version and wrong for a current one. Record the documentation version, runtime/compiler version, platform, date checked, and any known deprecation. Re-check fast-changing APIs before making a release decision.

### 16.5 Historical archives

The Internet Archive and other web archives can preserve older versions of manuals and websites. They are valuable for tracing how a tool or language evolved. An archived page should be labeled historical and must not be presented as current operational guidance. The archive does not automatically change the copyright or license status of the original material.

---

## 17. One connected model: following a request through a secure program

> **WHAT** — Follow one request end to end through UI, identity, validation, authorisation, data access, transport, rendering, logging, and recovery.  
> **HOW** — Map each stage to its computer-science concept, engineering concern, and defensive control.  
> **WHY** — Real failures live at boundaries; seeing the whole chain shows where to place the check.

The following example ties the subjects together without requiring a lab or a specific language. Imagine a user asks an application to display one record from a database.

### 17.1 The complete conceptual sequence

1. **Interface event:** a user selects a record. The UI event handler receives an event and sends a request through an application interface.
2. **Identity:** the application identifies the caller using its established authentication mechanism.
3. **Validation:** the application checks that the record identifier has the expected type and format and that request size and rate are within limits.
4. **Authorization:** a trusted service checks whether this identity can view this particular record.
5. **Data access:** the service uses a parameterized database query and a database account with limited permissions.
6. **Transaction:** where a consistent multi-step read or update is required, the operation follows the database's transaction and isolation rules.
7. **Transformation:** the returned data is mapped into an application data type and serialized according to a versioned API contract.
8. **Transport:** the response is sent through a protected channel with suitable timeouts and error handling.
9. **Presentation:** the UI displays the result as data, using framework-safe rendering and context-appropriate output handling.
10. **Observation:** the application records a useful event with a request identifier and outcome, while excluding passwords, tokens, and unnecessary sensitive data.
11. **Recovery:** if an operation fails, the application returns a defined error, preserves consistent state, and leaves enough protected diagnostic evidence for troubleshooting.

### 17.2 What each subject contributes

| Stage | Computer-science concept | Engineering concern | Defensive control |
|---|---|---|---|
| UI event | Event-driven paradigm | Event ordering and state | Validate state transitions |
| Identity | Type and data modeling | Caller representation | Established authentication |
| Input | Logic and algorithms | Bounded processing | Validation and size limits |
| Permission | State machines and policy | Authority and resource scope | Server-side authorization |
| Query | Data structures and databases | Correct lookup and consistency | Parameterized query, least privilege |
| Transaction | Concurrency | Consistent state | Transaction and isolation rules |
| Serialization | Types and representation | Compatible contracts | Schema validation and versioning |
| Transport | Protocols and networking | Latency and partial failure | Current TLS, timeouts, safe retries |
| Rendering | Browser/mobile platform | Data versus executable syntax | Safe APIs and output encoding |
| Logs | Observability | Diagnosis and privacy | Protected, proportionate logging |
| Recovery | Reliability engineering | Restore and service continuity | Backups and tested recovery |

### 17.3 Where bugs and security failures appear

- A UI may display stale permission state even though the server denies the request.
- A name or type may be unavailable in the module or scope where it is used.
- A query may return the wrong record because the relationship or key was modeled incorrectly.
- Concurrent updates may overwrite one another if the transaction design is inadequate.
- A timeout may occur after the server has already committed a change.
- A serialization version may no longer match the receiving application.
- Untrusted data may be interpreted as markup instead of text.
- A log may disclose a token that should have remained secret.
- A build may contain an unreviewed dependency or artifact that differs from the verified source.

The important point is that these are not isolated “syntax problems.” They are failures at particular boundaries in a larger chain. Classify the boundary first, then investigate the mechanism involved.

> **QAZ // NOTE** — A failure at one boundary often surfaces at another. Classify the boundary first; the stack trace is just one witness, not the whole story.

---

## 18. Cross-language recognition tables

> **WHAT** — Recognise common function and type, memory, concurrency, and error patterns across nine languages.  
> **HOW** — Use the tables as orientation, then verify each mechanism in the language specification and active toolchain.  
> **WHY** — Pattern recognition shortens onboarding; unverified transfer creates confident nonsense.

These tables are orientation aids, not substitutes for each language's specification or current official documentation. The names shown are common idioms; actual behavior depends on version, runtime, libraries, and platform.

> **QAZ // NOTE** — A recognition table gives you a question to ask the language. It does not answer the question for you. Open the specification before making a rule.

### 18.1 Function and type styles

| Language | Typical function/type mechanism | Recognition clue |
|---|---|---|
| Python | `def`, classes, annotations, modules | Indentation defines suites; names bind to objects |
| C++ | Free functions, classes, templates, namespaces | Headers/declarations, definitions, translation units, linker |
| JavaScript | `function`, arrow functions, classes, modules | Function declarations differ from lexical `let`/`const` bindings |
| TypeScript | JavaScript runtime plus static type annotations/interfaces | Type checking is separate from emitted runtime JavaScript |
| Java | Methods, classes, interfaces, packages, generics | Class members and package imports; JVM execution model |
| C# | Methods, classes, records, interfaces, generics | .NET type system and runtime; properties and async methods |
| Kotlin | Functions, classes, interfaces, data classes, top-level declarations | Nullability and coroutine APIs are prominent |
| Go | Functions, methods, structs, interfaces, packages | Package declarations; interfaces satisfied by method sets |
| Rust | Functions, structs, enums, traits, modules, generics | Ownership, borrowing, and trait bounds shape interfaces |

### 18.2 Memory and resource models

| Language | Main model to learn | Important caution |
|---|---|---|
| Python | Managed objects and references; garbage collection | External resources still need explicit cleanup |
| C++ | Object lifetime, values, pointers/references, RAII, smart pointers | Lifetime and ownership must be understood precisely |
| JavaScript | Managed objects and garbage collection | Closures and retained references can keep objects reachable |
| TypeScript | Same runtime memory model as JavaScript | Static annotations do not add runtime memory safety |
| Java | Managed heap and garbage collection | Resource handles such as files and connections need closing |
| C# | Managed memory and garbage collection; value/reference types | Deterministic disposal is distinct from garbage collection |
| Kotlin | JVM/Android managed model or platform-specific target model | Resource lifetime and coroutine lifecycle remain explicit design concerns |
| Go | Garbage-collected runtime and goroutines | Shared data still requires synchronization |
| Rust | Ownership, borrowing, lifetimes, and controlled unsafe operations | Safe memory management does not guarantee correct business logic |

### 18.3 Concurrency recognition

| Language | Common model | Study focus |
|---|---|---|
| Python | Threads, processes, `asyncio` and runtime-specific scheduling | Runtime/version details, blocking calls, shared-state protection |
| C++ | Threads, mutexes, atomics, futures, coroutines | Memory model, lifetime, synchronization, cancellation |
| JavaScript | Event loop, tasks, promises, workers | Microtasks/tasks, event-loop blocking, worker communication |
| TypeScript | Same runtime concurrency as JavaScript | Types do not change event-loop semantics |
| Java | Threads, executors, futures, virtual threads where supported | Thread lifecycle, synchronization, executor policy |
| C# | Tasks, async/await, threads, synchronization primitives | Async is not automatically parallel; cancellation and context |
| Kotlin | Coroutines, dispatchers, Flow, threads | Structured concurrency and cancellation |
| Go | Goroutines, channels, mutexes, atomics | Data races and synchronization rules |
| Rust | Threads, ownership-aware sharing, async runtimes | `Send`/`Sync`, borrowing, synchronization primitives |

### 18.4 Errors and where they usually surface

| Error stage | Common symptom | First question |
|---|---|---|
| Parsing | Unexpected token, indentation, missing delimiter | Does the source match the grammar? |
| Name resolution | Not defined, unknown symbol, cannot find name | Is the name in scope and imported or declared correctly? |
| Type checking | Incompatible type, invalid operation | Do the actual values and declared types match the operation? |
| Template/generic checking | Constraint or instantiation failure | Does the supplied type meet the required operations? |
| Linking | Undefined reference, missing external symbol | Is the definition included in the build and compatible with the declaration? |
| Import/loading | Module not found, library missing | Is the dependency installed and visible to this runtime/build? |
| Runtime | Exception, panic, crash | What state and input reached the failing operation? |
| Logic | Wrong output without a crash | Which assumption or invariant is incorrect? |
| Operational | Timeout, unavailable resource, degraded service | Which dependency, limit, or platform condition failed? |
| Security | Unexpected access or disclosure | Which trust boundary or authorization rule was missing? |

### 18.5 A compact decision sequence

When the program says a definition cannot be found, do not immediately move the code. Ask in order:

1. Which stage emitted the message: parser, compiler, linker, loader, or runtime?
2. Is this language's name lookup textual, lexical, module-based, class-based, or package-based?
3. Is the name declared in the required namespace or scope?
4. Is the defining file part of the build or package?
5. Is the symbol exported or visible under the module system?
6. Is the correct version and dependency path active?
7. Is a local variable shadowing another name?
8. Does the call occur before a runtime binding or initialization is available?
9. Does the definition match the declaration's type, signature, linkage, or generic constraints?
10. Is the observed message only a downstream consequence of an earlier failure?

Only after identifying the actual rule should the code be moved, imported, declared, exported, or rebuilt.

---

## 19. Glossary of essential terms

> **WHAT** — A shared technical vocabulary for the systems, security, and reliability concepts in this volume.  
> **HOW** — Use the terms consistently in documentation, reviews, and incident notes.  
> **WHY** — Precise language reduces ambiguity when systems fail and stakes rise.

| Term | Concise meaning |
|---|---|
| Abstraction | Exposing useful behavior while hiding implementation detail |
| Algorithm | A defined procedure for solving a problem |
| API | A contract for interaction with a component or service |
| AST | Abstract syntax tree; a structured representation produced by parsing |
| Atomic operation | An operation that is indivisible under defined memory-model rules |
| Authentication | Establishing an identity or principal |
| Authorization | Deciding whether a principal may perform an action |
| Backpressure | A way for a slower consumer to limit incoming work |
| Borrowing | Temporary access to a value without taking ownership |
| Cache locality | Reusing nearby or recently accessed data efficiently |
| Call stack | Runtime structure tracking active function calls |
| Cohesion | How closely related a component's responsibilities are |
| Concurrency | Overlapping progress of multiple operations |
| Data race | Conflicting unsynchronized access to shared memory under the language model |
| Deadlock | A circular wait that prevents operations from proceeding |
| Dependency | A component or tool required by another component |
| Deserialization | Converting a stored/transmitted representation into program data |
| Event loop | Runtime mechanism that schedules event and asynchronous work |
| FFI | Foreign-function interface between language/runtime boundaries |
| Garbage collection | Automatic reclamation of unreachable managed objects |
| Hash function | A function that maps input to a fixed-size or bounded representation |
| Heap | Either a priority data structure or a dynamic-memory region, depending on context |
| Idempotency | Repeating an operation has the same intended effect as performing it once |
| Immutability | A value cannot be modified in place under its model |
| Invariant | A condition that must remain true at defined points |
| JIT | Just-in-time compilation during execution |
| Latency | Time taken by an operation or request |
| Linker | Tool that resolves symbols and combines object files/libraries |
| Memory model | Rules governing memory operations and visibility between execution paths |
| Module | A named unit of source organization and visibility |
| MVCC | Multi-version concurrency control for managing concurrent database access |
| Normalization | Relational design principles that reduce data anomalies |
| Observability | Ability to infer system behavior from outputs such as logs, metrics, and traces |
| Ownership | Responsibility for a resource's lifetime and release |
| Paradigm | A broad approach to organizing computation |
| Parameterized query | Query whose structure and data values are supplied separately |
| Profiling | Measuring where program resources are consumed |
| Provenance | Record of where an artifact or data came from and how it was produced |
| Race condition | Outcome depends on uncontrolled timing or order |
| Serialization | Converting program data into a transferable or persistent representation |
| SBOM | Software bill of materials; inventory of software components |
| Scope | Region in which a name can be referenced under language rules |
| Throughput | Amount of work completed per unit of time |
| TLS | Transport Layer Security; protocol for protecting communication |
| Transaction | Logical group of database operations with defined commit/rollback behavior |
| Trust boundary | Point where information or authority crosses between components |
| Type inference | Determining types from program context |
| Vectorization | Processing multiple data elements using vector operations |

> **QAZ // ARCHIVE** — Archive definitions with the edition and date. Concepts look stable until context makes them ambiguous.

---

## 20. Bibliography and maintained reference sources

> **WHAT** — Expose the primary and maintained sources behind Volume III, with citation numbers tied to the text.  
> **HOW** — Check by section, follow primary links, record versions and dates, and treat additional reading separately from claim support.  
> **WHY** — A dated, traceable bibliography makes the volume correctable.

**Source policy:** this compendium uses original explanations and brief illustrative examples. The sources below are references for further reading and verification, not material copied wholesale into this document. Always check the version/date appropriate to the project. URLs were checked on 19 December 2026 unless a source states a publication date.

> **QAZ // ARCHIVE** — Reference IDs are local to Volume III. Keep the edition date with each citation; a current-fact claim without a date is already stale.

### A. Computer science curriculum and mathematical foundations

**[R1] MIT OpenCourseWare — Mathematics for Computer Science (Spring 2024).** Logic, sets, relations, graphs, state machines, invariants, induction, recurrences, asymptotic notation, algorithm analysis, number theory, counting, and probability.  
https://ocw.mit.edu/courses/6-1200j-mathematics-for-computer-science-spring-2024/

**[R2] ACM/IEEE-CS/AAAI — CS2023 Knowledge Areas.** Broad computing curriculum areas including algorithms, architecture, AI, data management, programming languages, mathematics, networking, operating systems, security, software development, and software engineering.  
https://csed.acm.org/knowledge-areas/

**[R3] MIT OpenCourseWare — Computation Structures.** Digital systems, procedures, processors, memory hierarchy, caches, virtual memory, communication, and concurrency.  
https://ocw.mit.edu/courses/6-004-computation-structures-spring-2017/

### B. Data structures and algorithms

**[R4] Princeton University — Algorithms, Part I.** Fundamental data types, stacks, queues, sorting, searching, priority queues, trees, and hash tables.  
https://online.princeton.edu/algorithms-part-i

**[R5] Princeton University — Algorithms, Part II.** Graph- and string-processing algorithms.  
https://online.princeton.edu/algorithms-part-ii

### C. Language and runtime references

**[R6] Python Documentation — Execution Model.** Name binding, scopes, blocks, and runtime execution rules.  
https://docs.python.org/3/reference/executionmodel.html

**[R7] MDN Web Docs — JavaScript Guide and Execution Model references.** JavaScript functions, objects, modules, events, and browser/runtime behavior.  
https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide

**[R8] ISO C++ and C++ reference resources.** Use the current standard and implementation documentation for exact language rules, object lifetime, templates, concurrency, and library behavior.  
https://www.open-std.org/jtc1/sc22/wg21/

**[R9] Rust Project — The Rust Programming Language.** Ownership, borrowing, types, error handling, concurrency, and modules.  
https://doc.rust-lang.org/book/

**[R10] Go Project — The Go Memory Model.** Synchronization and visibility rules for concurrent goroutines.  
https://go.dev/ref/mem

**[R11] Kotlin Documentation — Coroutines.** Suspending functions, coroutine builders, concurrency, streams, and structured asynchronous work.  
https://kotlinlang.org/docs/coroutines-overview.html

### D. Protocols and data systems

**[R12] IETF RFC 9110 — HTTP Semantics.** Requests, responses, resource semantics, methods, status codes, and representation metadata.  
https://www.rfc-editor.org/rfc/rfc9110.html

**[R13] IETF RFC 9846 — The Transport Layer Security (TLS) Protocol Version 1.3.** Published July 2026; obsoletes RFC 8446. Confirm current platform/library implementation guidance as well.  
https://www.rfc-editor.org/rfc/rfc9846.html

**[R14] SQLite Documentation — Transactions.** Transaction control, automatic and explicit transactions, commit, rollback, and savepoints.  
https://www.sqlite.org/lang_transaction.html

**[R15] LLVM/Clang — Clang Command Guide.** Parsing, semantic analysis, code generation, optimization, assembly, and linking stages.  
https://clang.llvm.org/docs/CommandGuide/clang.html

### E. Security, secure development, and supply chain

**[R18] OWASP — Secure Product Design Cheat Sheet.** Input validation, error handling, authentication, authorization, and cryptographic protection.  
https://cheatsheetseries.owasp.org/cheatsheets/Secure_Product_Design_Cheat_Sheet.html

**[R19] OWASP — Secure Code Review Cheat Sheet.** Code-pattern analysis and data-flow review across inputs, transformations, sinks, and trust zones.  
https://cheatsheetseries.owasp.org/cheatsheets/Secure_Code_Review_Cheat_Sheet.html

**[R20] OWASP — SQL Injection Prevention Cheat Sheet.** Parameterized queries, allow-lists, and safe handling of dynamic query structure.  
https://cheatsheetseries.owasp.org/cheatsheets/SQL_Injection_Prevention_Cheat_Sheet.html

**[R21] OWASP — Logging Cheat Sheet.** Security-relevant event selection, protected logs, and monitoring considerations.  
https://cheatsheetseries.owasp.org/cheatsheets/Logging_Cheat_Sheet.html

**[R22] OWASP — Cross Site Scripting Prevention Cheat Sheet.** Safe rendering, contextual output encoding, and sanitization guidance.  
https://cheatsheetseries.owasp.org/cheatsheets/Cross_Site_Scripting_Prevention_Cheat_Sheet.html

**[R23] OWASP — Top 10:2025.** Current released awareness document for common critical web application security risk categories.  
https://owasp.org/Top10/

**[R24] OWASP — Application Security Verification Standard (ASVS) 5.0.0.** Stable release published 30 May 2025; requirements for designing, developing, and verifying web application security.  
https://asvs.owasp.org/

**[R25] NIST — Cybersecurity Framework 2.0.** Govern, Identify, Protect, Detect, Respond, and Recover functions.  
https://www.nist.gov/cyberframework

**[R26] NIST — Secure Software Development Framework (SSDF).** SP 800-218 version 1.1 is final; SP 800-218 Rev. 1 / version 1.2 was listed as draft under final editorial review at the research date.  
https://csrc.nist.gov/Projects/ssdf/publications

**[R27] SPDX — Specification and Overview.** Open standard for software bill-of-material information, including provenance, licensing, and security.  
https://spdx.dev/about/overview/

**[R28] CISA and partner agencies — 2026 Minimum Elements for a Software Bill of Materials.** Published 29 July 2026; updated SBOM field guidance.  
https://www.cisa.gov/resources-tools/resources/2026-minimum-elements-software-bill-materials-sbom

### F. Reliability and operations

**[R29] Google — Site Reliability Engineering.** Reliability, latency, capacity, monitoring, alerting, incident response, and operations treated as engineering problems.  
https://sre.google/

**[R30] Google — Site Reliability Engineering Books.** Includes Site Reliability Engineering, The Site Reliability Workbook, and Building Secure & Reliable Systems.  
https://sre.google/books/

### G. Series cross-references and existing learning materials

**[S1] Volume One — Programming Language Bibliography Compendium.** Language landscape, language introductions, source bibliography, licensing and provenance principles.  
**[S2] Volume Two — Universal Programming Structure & Execution Atlas.** Language-specific declaration, definition, scope, module, execution-order, and diagnostic comparisons.  
**[S3] Existing QAZ L00–L25 corrected curriculum.** Linux/Bash, C++, Python, JSON, PowerShell, systems context, and integrated progression.  
**[S4] Existing QAZ L19 Python Foundations.** Python values, control flow, functions, scope, imports, modules, and package entry points.  
**[S5] Existing QAZ networking and diagnostic references.** Interfaces, routes, DNS, sockets, logs, timeouts, and host/guest scope boundaries.  
**[S6] Existing Modern C++ Design notes and course material.** Advanced C++ design, templates, ownership, concurrency, and design-pattern comparisons.

---

### QAZ part-to-source map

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

### Editorial and version note

This is a consolidated educational reference, not a language specification, legal opinion, security certification, or substitute for platform-specific documentation. Some references change frequently. The date on the cover records the research snapshot; check the linked primary source before applying a version-sensitive rule or security recommendation to a production project.

No mandatory labs, graded exercises, or attack demonstrations are included. The illustrative code and scenarios exist only to explain programming mechanisms and defensive engineering concepts.

**End of Volume III.**

---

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

---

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
