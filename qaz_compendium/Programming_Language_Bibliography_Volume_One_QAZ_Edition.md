# QAZ // PROGRAMMING COMPENDIUM

## Volume I — Language Landscape, Execution Order, and Name Resolution

**QAZ Edition 1.0** · Compiled 22 December 2026 · Research snapshot 19 December 2026

*Programming Language Bibliography · Volume I*

> **QAZ:** Vast in scope. Precise in execution. Uncompromising about facts.  
> — QAZ 4.0 Persona Charter

**Scope:** Language landscape, dated version watchlist, source order, name resolution, and an auditable bibliography.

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
