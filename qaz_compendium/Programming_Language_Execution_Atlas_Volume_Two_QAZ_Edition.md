# QAZ // PROGRAMMING COMPENDIUM

## Volume II — Universal Programming Structure & Execution Atlas

**QAZ Edition 1.0** · Compiled 22 December 2026 · Research snapshot 19 December 2026

*Programming Language Execution Atlas · Volume II*

> **QAZ:** Vast in scope. Precise in execution. Uncompromising about facts.  
> — QAZ 4.0 Persona Charter

**Scope:** Declarations, definitions, binding, scope, visibility, initialization, imports, nested types, entry points, execution, and common errors across nine languages.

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
