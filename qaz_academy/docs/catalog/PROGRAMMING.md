# Programming — QAZ Academy 5.2.0

**Computational thinking to systems, security and AI**

A six-level computing ladder from algorithms and representation through Python, software engineering, C and memory, concurrency, networks, security, architecture, cloud and advanced algorithms, compilers, distributed systems and AI. Every file example is isolated.

> This track supersedes the candidate CI-02 v2.3 content for new learners while preserving v2.3 as a historical release. The unsafe relative-path file example identified in the v2.4 review is not reproduced; see docs/CI02_REMEDIATION.md.

## Progression

- L0 — algorithms, patterns, data representation, first programs
- L1 — Python values, functions, files, testing
- L2 — data structures, OOP, web/HTTP, databases
- L3 — C/memory, Linux, Git, concurrency
- L4 — networks, security, architecture, cloud
- L5 — algorithms, compilers, distributed systems, AI

## Modules

### PROG-L0-01 — Algorithms and Sequence

**Level:** L0 · **Strand:** computational-thinking · **Status:** authored

**Big idea.** A program is an ordered procedure precise enough for a machine and clear enough for a human to audit.

**Outcomes**

- Write an algorithm as ordered steps.
- Trace a procedure and predict its output.
- Find the first step where a broken procedure diverges.
- Explain why order matters.

**Laboratory.** Write a ten-step routine for a daily task, then swap two steps and document the failure.

**Acceptance task.** A procedure, a trace table, a deliberately broken variant and a repair note.

**Sources.** `cs2023`, `python-docs`

| Lesson | Title | Focus | Task | Evidence | Min | Pack |
|---|---|---|---|---|---|---|
| PROG-L0-01-01 | Everyday Algorithms | An algorithm is a finite, ordered, unambiguous procedure that transforms an input into an output. | Write an algorithm for making tea, then mark the input, the output and the decision points. | A numbered algorithm with input/output/decision labels. | 35 | yes |
| PROG-L0-01-02 | Pseudocode and Trace Tables | Pseudocode removes syntax so the logic can be inspected; a trace table makes execution visible. | Convert a five-line pseudocode routine into a trace table for three inputs. | A trace table with every variable value at every step. | 40 | yes |
| PROG-L0-01-03 | Find the First Broken Step | Debugging is a search for the earliest divergence between expected and actual state. | Receive a broken routine, predict the output, then find and repair the first faulty step. | A prediction, a trace and a repair that restores the expected output. | 40 | yes |

### PROG-L0-02 — Patterns and Abstraction

**Level:** L0 · **Strand:** computational-thinking · **Status:** authored

**Big idea.** Decomposition makes a problem small enough to solve; abstraction removes detail that does not change the answer.

**Outcomes**

- Break a problem into independent subproblems.
- Recognise a repeated pattern across examples.
- Name an abstraction and state what it hides.
- Generalise a solution without overfitting.

**Laboratory.** Build three different towers from the same ten blocks and write the one rule that generates all three.

**Acceptance task.** A rule, three examples and one counterexample that breaks the rule.

**Sources.** `cs2023`, `python-docs`

| Lesson | Title | Focus | Task | Evidence | Min | Pack |
|---|---|---|---|---|---|---|
| PROG-L0-02-01 | Decomposition | A good decomposition produces pieces that can be tested and understood separately. | Break “plan a class trip” into five subproblems and draw the dependency arrows. | A decomposition diagram and a note on which piece is riskiest. | 35 | yes |
| PROG-L0-02-02 | Pattern Recognition | A pattern is a claim that two situations share a structure worth reusing. | Find the shared pattern in three number or shape sequences, then state the next item. | Three pattern claims with one counterexample tested. | 35 | yes |
| PROG-L0-02-03 | Abstraction and What It Hides | Every abstraction is a trade: it removes detail to make a problem tractable, and that removed detail can matter. | Design a simple map abstraction for a school and list two details it hides. | An abstraction, a use case and a failure case caused by the hidden detail. | 40 | yes |

### PROG-L0-03 — Data and Representation

**Level:** L0 · **Strand:** data · **Status:** authored

**Big idea.** Computers do not store meaning; they store representations, and every representation has a range, a precision and a failure mode.

**Outcomes**

- Represent small numbers in binary.
- Choose a variable type for a stated purpose.
- Explain how text is encoded as numbers.
- Identify one limitation of a representation.

**Laboratory.** Encode a short word in ASCII/Unicode, decode a partner's hex string, and explain one character that does not fit ASCII.

**Acceptance task.** A binary/hex worksheet and a one-paragraph representation-limits note.

**Sources.** `cs2023`, `unicode`, `python-docs`

| Lesson | Title | Focus | Task | Evidence | Min | Pack |
|---|---|---|---|---|---|---|
| PROG-L0-03-01 | Binary and Place Value | Binary is base-2 place value; each position represents a power of two. | Convert five numbers between binary and decimal, then add two binary numbers. | A conversion table with the place-value columns shown. | 40 | yes |
| PROG-L0-03-02 | Variables and Types | A type is a contract about representation, operations and valid values. | Choose a type for six values and test one choice that fails at a boundary. | A type table and a boundary failure example. | 40 | yes |
| PROG-L0-03-03 | Encoding Text and Images | Text and images are numbers plus an agreed convention; change the convention and the meaning changes. | Encode your initials in code points, then describe how one pixel's colour is represented. | A code-point list and a three-channel colour explanation. | 40 | yes |

### PROG-L0-04 — First Programs

**Level:** L0 · **Strand:** programming · **Status:** authored

**Big idea.** A first program is a complete input–process–output loop, not a collection of syntax exercises.

**Outcomes**

- Build a program from input, process and output.
- Use a block or text environment to express a sequence.
- Test a program with normal and boundary inputs.
- Explain what the program does without reading the code.

**Laboratory.** Build a number-guessing game with a secret number, a limited number of guesses and clear win/lose messages.

**Acceptance task.** The program, three test runs and a short explanation of the game loop.

**Sources.** `python-docs`, `cs2023`

| Lesson | Title | Focus | Task | Evidence | Min | Pack |
|---|---|---|---|---|---|---|
| PROG-L0-04-01 | Input, Process, Output | The input–process–output frame is the smallest complete program design. | Design and run a program that asks for a name and prints a greeting with a character count. | The program and three runs with different names. | 45 | yes |
| PROG-L0-04-02 | Blocks and Text | Blocks make structure visible; text makes precision visible. Both are programming. | Recreate the same three-step interaction in a block environment and in Python. | Both versions and a note on which was easier to debug. | 45 | yes |
| PROG-L0-04-03 | Guessing-Game Mini-Project | A game loop combines state, comparison, feedback and termination. | Build a number-guessing game with five guesses and feedback after every attempt. | The program, a test log and one improvement for a second version. | 50 | yes |

### PROG-L1-01 — Python: Values and Control

**Level:** L1 · **Strand:** python · **Status:** authored

**Big idea.** Python programs are built from values, expressions and control flow; mastery means predicting behaviour before running it.

**Outcomes**

- Use Python's core types and operators correctly.
- Write conditionals with complete branch coverage.
- Choose between for and while loops.
- Trace a loop's state across iterations.

**Laboratory.** Write a grade classifier with explicit boundary tests, then trace it for scores 59, 60, 89 and 90.

**Acceptance task.** The program, a boundary table and a trace for each boundary.

**Sources.** `python-docs`, `cs2023`

| Lesson | Title | Focus | Task | Evidence | Min | Pack |
|---|---|---|---|---|---|---|
| PROG-L1-01-01 | Types and Operators | Operators are type-specific; the same symbol can mean different things for different values. | Test +, -, *, /, //, %, and ** on integers, floats and strings; record one surprising result. | An operator table and a note on one type error. | 45 | yes |
| PROG-L1-01-02 | Conditionals and Boundary Cases | A conditional is only correct if its boundaries are correct. | Write a grade classifier, then test exactly the values at every boundary. | The program and a boundary test table with expected and actual results. | 50 | yes |
| PROG-L1-01-03 | Loops and Accumulators | A loop needs an invariant: the statement that stays true after every iteration. | Write a loop that sums even numbers to 100 and state its invariant. | The program, the invariant and a trace of the first three iterations. | 50 | yes |
| PROG-L1-01-04 | Numeric Precision | Binary floating point cannot represent every decimal fraction exactly; comparing and accumulating money-like values needs a deliberate numeric type. | Show that 0.1 + 0.2 is not 0.3, then recompute a five-item total with Decimal at two places and a tolerance-based comparison. | A float-versus-Decimal transcript, a table of the absolute error at each step and a written rule for when each type is acceptable. | 60 | yes |

### PROG-L1-02 — Python: Functions and Data

**Level:** L1 · **Strand:** python · **Status:** authored

**Big idea.** Functions turn repeated code into named contracts; data structures turn separate values into a shape that can be operated on.

**Outcomes**

- Define functions with clear inputs and outputs.
- Explain local scope and avoid hidden state.
- Use lists, tuples and dictionaries for the right purpose.
- Import and use a standard-library module.

**Laboratory.** Build a small vocabulary quiz that stores questions in a dictionary and scores answers in a function.

**Acceptance task.** The program, a function contract table and three test runs including an empty quiz.

**Sources.** `python-docs`, `cs2023`

| Lesson | Title | Focus | Task | Evidence | Min | Pack |
|---|---|---|---|---|---|---|
| PROG-L1-02-01 | Functions and Scope | A function's signature is a contract; its local names should not leak into the caller. | Write three functions with one input and one output, then demonstrate a scope error. | The functions, a call log and a short scope explanation. | 50 | yes |
| PROG-L1-02-02 | Lists, Tuples and Dictionaries | The choice of container encodes what the program needs: order, uniqueness, lookup or immutability. | Model a small inventory in a list, a set and a dictionary, then choose one and justify it. | Three models and a written trade-off. | 50 | yes |
| PROG-L1-02-03 | Modules and Imports | Imports are dependencies; every import adds a surface the program must trust. | Use pathlib, random and statistics in one script and list what each dependency provides. | A script and a dependency table with one standard-library alternative considered. | 45 | yes |
| PROG-L1-02-04 | Recursion and Base Cases | A recursive function solves a problem by calling itself on a smaller input; it is correct only when a base case is reached and every call makes measurable progress. | Write recursive and iterative versions of a countdown and a tree-depth function, then remove the base case deliberately and explain the failure. | Both implementations, a call trace three levels deep and the traceback from the version with no base case. | 60 | yes |
| PROG-L1-02-05 | Pure and Impure Functions | A pure function's output depends only on its arguments and it changes nothing outside itself; naming the impurity is what makes caching, testing and concurrency tractable. | Classify ten functions as pure, read-only impure or mutating, then rewrite one mutating function as a pure core with a thin shell around it. | The classification table, both versions of the rewritten function and tests showing the pure core never touches shared state. | 60 | yes |

### PROG-L1-03 — Python: Files and Errors

**Level:** L1 · **Strand:** python · **Status:** authored

**Big idea.** File operations are consequential: they touch the learner's real machine, so isolation and cleanup are part of correctness.

**Outcomes**

- Read and write files inside an isolated temporary directory.
- Catch specific exceptions and preserve the cause.
- Round-trip JSON and CSV data.
- Explain why relative-path writes are unsafe in examples.

**Laboratory.** Build a notes program that writes JSON only inside a temporary workspace and proves cleanup afterward.

**Acceptance task.** The program, a test proving the directory is gone, and a short unsafe-pattern analysis.

**Sources.** `python-docs`, `nist-ssdf`

| Lesson | Title | Focus | Task | Evidence | Min | Pack |
|---|---|---|---|---|---|---|
| PROG-L1-03-01 | Isolated File I/O | A file example must never assume the caller's current directory is disposable. | Run the safe temporary-directory example, then rewrite it to use pathlib and verify cleanup. | The running script plus proof that the workspace no longer exists. | 55 | yes |
| PROG-L1-03-02 | Exceptions and Causes | Catch only what you can handle; re-raise or chain what you cannot. | Trigger three exceptions, catch two specifically, and let one propagate with a clear message. | The script and an exception table naming the handled and unhandled cases. | 50 | yes |
| PROG-L1-03-03 | JSON and CSV Round-Trip | Serialisation is a contract; a round-trip test proves the contract holds for the data you actually use. | Write a record to JSON and CSV, read both back and compare with the original. | The round-trip script and a diff table showing any type changes. | 50 | yes |

### PROG-L1-04 — Testing and Craft

**Level:** L1 · **Strand:** testing · **Status:** authored

**Big idea.** A test is an executable claim about behaviour; a good test suite records the boundaries and the failure paths, not only the happy path.

**Outcomes**

- Write assertions for normal, boundary and failure cases.
- Use unittest or pytest to organise tests.
- Debug from a failing test rather than guessing.
- Package a small CLI with a README and exit codes.

**Laboratory.** Turn the vocabulary quiz into a tested CLI with at least nine tests across three categories.

**Acceptance task.** The CLI, the test suite, a coverage note and a README a stranger can follow.

**Sources.** `python-docs`, `nist-ssdf`, `cs2023`

| Lesson | Title | Focus | Task | Evidence | Min | Pack |
|---|---|---|---|---|---|---|
| PROG-L1-04-01 | Assertions and Boundaries | An assertion turns an expected behaviour into a failure that cannot be ignored. | Write normal, boundary and failure assertions for a name-normalising function. | The test file and a table mapping each assertion to a risk. | 50 | yes |
| PROG-L1-04-02 | Debugging from a Failure | A failing test is evidence; the first task is to locate the smallest reproduction. | Take a failing test, reduce it to three lines and repair the cause without weakening the assertion. | The reduced reproduction, the repair and the passing suite. | 50 | yes |
| PROG-L1-04-03 | CLI Mini-Project | A CLI is an interface contract: arguments, output, exit status and documentation must agree. | Package the quiz as a CLI with --help, a non-zero failure exit and a README. | The package, a command transcript and an exit-status test. | 60 | yes |
| PROG-L1-04-04 | Test Doubles and Fixtures | A test double stands in for a dependency so a test can control time, failure and cost; a fixture builds the state a test needs and tears it down. | Test a function that charges a payment gateway without touching the network, using one stub for success, one stub for timeout and a spy that records its calls. | The test file, the double definitions, a passing run and one assertion that would fail if the double were removed. | 60 | yes |

### PROG-L2-01 — Data Structures and Complexity

**Level:** L2 · **Strand:** data-structures · **Status:** authored

**Big idea.** Choosing a data structure is choosing which operations are cheap and which are expensive.

**Outcomes**

- Implement a stack and a queue.
- Use sets and maps for membership and lookup.
- Estimate time complexity from a loop structure.
- Choose a structure from an access pattern.

**Laboratory.** Benchmark list search, set membership and dictionary lookup on 100,000 items, then explain the difference.

**Acceptance task.** A benchmark script, a results table and a complexity explanation that matches the measurements.

**Sources.** `python-docs`, `cs2023`

| Lesson | Title | Focus | Task | Evidence | Min | Pack |
|---|---|---|---|---|---|---|
| PROG-L2-01-01 | Stacks and Queues | A stack is last-in-first-out; a queue is first-in-first-out. The discipline is the structure. | Implement both with lists and with collections.deque, then test the same sequence. | Two implementations, a shared test suite and a performance note. | 55 | yes |
| PROG-L2-01-02 | Sets and Maps | A set answers membership; a map answers lookup by key. Both trade memory for speed. | Deduplicate a word list with a set and count frequencies with a dictionary. | The script and a table of the operations each structure makes cheap. | 50 | yes |
| PROG-L2-01-03 | Complexity from Loops | Complexity is a claim about growth, not a stopwatch reading. | Classify five functions by their loop structure, then confirm one with a measurement. | A classification table and one measured growth plot or table. | 55 | yes |

### PROG-L2-02 — Object-Oriented Design

**Level:** L2 · **Strand:** design · **Status:** authored

**Big idea.** Objects bundle state and behaviour; good design keeps the boundary small enough to reason about.

**Outcomes**

- Define a class with a clear invariant.
- Use composition before inheritance.
- Apply encapsulation to protect invariants.
- Use dataclasses or protocols for lightweight contracts.

**Laboratory.** Model a library loan system with three classes, one invariant each and a test that tries to break each invariant.

**Acceptance task.** The model, an invariant table and three adversarial tests.

**Sources.** `python-docs`, `cs2023`

| Lesson | Title | Focus | Task | Evidence | Min | Pack |
|---|---|---|---|---|---|---|
| PROG-L2-02-01 | Classes and Invariants | An invariant is a statement that must remain true for every valid object. | Write a BankAccount class whose balance cannot go negative without an explicit overdraft rule. | The class, its invariant and two tests that attempt to violate it. | 55 | yes |
| PROG-L2-02-02 | Composition over Inheritance | Inheritance couples a subclass to its parent's implementation; composition couples it to a smaller interface. | Refactor an inheritance hierarchy into composition and list what became easier to change. | Both versions and a change-impact note. | 55 | yes |
| PROG-L2-02-03 | Dataclasses and Protocols | A dataclass removes boilerplate; a protocol describes behaviour without forcing a base class. | Replace a hand-written record class with a dataclass and define a protocol for its storage backend. | The refactor and a test using two different protocol implementations. | 55 | yes |
| PROG-L2-02-04 | State Machines and Transitions | A state machine names a finite set of states and the legal transitions between them; anything absent from the table is refused rather than silently allowed. | Model an order as draft, submitted, paid, shipped and delivered with one cancellation path, implement the transition table and refuse an illegal jump with a raised error. | The state diagram, the transition table, the implementation and tests for one legal and one illegal transition out of every state. | 60 | yes |

### PROG-L2-03 — Web and HTTP

**Level:** L2 · **Strand:** web · **Status:** authored

**Big idea.** The web is a request–response protocol with explicit methods, status codes and representations; every framework is a convenience over that contract.

**Outcomes**

- Explain the request–response cycle.
- Read and write HTTP methods, headers and status codes.
- Build a semantic HTML page with CSS.
- Serve a small JSON API from a local process.

**Laboratory.** Build a local JSON API with one GET and one POST route, then exercise it with a client and a status-code table.

**Acceptance task.** The server, a client transcript, a status-code table and a note on one failure path.

**Sources.** `mdn`, `owasp`, `python-docs`

| Lesson | Title | Focus | Task | Evidence | Min | Pack |
|---|---|---|---|---|---|---|
| PROG-L2-03-01 | Requests, Responses and Status Codes | A status code is a contract about what happened, not decoration. | Map eight scenarios to the correct 2xx/4xx/5xx status and explain one ambiguous choice. | A status-code table and a short ambiguity note. | 50 | yes |
| PROG-L2-03-02 | Semantic HTML and CSS | Semantic markup describes meaning; CSS describes presentation. Mixing them makes both harder to maintain. | Rebuild a page using landmarks, headings and labels, then style it without changing the markup. | The HTML/CSS and a note on one accessibility improvement. | 55 | yes |
| PROG-L2-03-03 | A Local JSON API | An API is a versioned contract with inputs, outputs and failures. | Serve one GET and one POST route on loopback, validate the input and return 400 on bad JSON. | The server, a client transcript and two failure tests. | 60 | yes |

### PROG-L2-04 — Databases and SQL

**Level:** L2 · **Strand:** databases · **Status:** authored

**Big idea.** A database is a set of constraints that keeps data true across concurrent operations.

**Outcomes**

- Design a normalised schema with keys and constraints.
- Write SELECT, INSERT, UPDATE and DELETE statements.
- Use joins and indexes for a stated query.
- Explain transaction boundaries and parameterised queries.

**Laboratory.** Design a study-log schema, implement it in SQLite and answer five questions with SQL.

**Acceptance task.** The schema, five queries with results and a note on one index that changed the plan.

**Sources.** `sqlite-docs`, `owasp`, `cs2023`

| Lesson | Title | Focus | Task | Evidence | Min | Pack |
|---|---|---|---|---|---|---|
| PROG-L2-04-01 | Schema, Keys and Constraints | Constraints are executable rules that prevent bad states, not suggestions in a diagram. | Design a study-log schema with a primary key, a foreign key and one CHECK constraint. | The schema and two inserts that the constraints correctly reject. | 55 | yes |
| PROG-L2-04-02 | Joins and Indexes | A join combines relations by a matching rule; an index changes the cost of finding rows. | Write a two-table join and compare the query plan before and after adding an index. | The queries, the plans and a one-paragraph interpretation. | 55 | yes |
| PROG-L2-04-03 | Transactions and Injection | A transaction groups changes into one atomic decision; parameterisation keeps data out of the SQL grammar. | Demonstrate a rollback and rewrite a string-built query as a parameterised query. | The transaction log and the before/after query with a security note. | 55 | yes |

### PROG-L3-01 — C and Memory

**Level:** L3 · **Strand:** systems · **Status:** authored

**Big idea.** C exposes the machine's memory model; safety comes from explicit ownership, bounds and lifetime discipline.

**Outcomes**

- Explain the difference between values, pointers and arrays.
- Allocate and free heap memory with a clear owner.
- Use a sanitizer to find a memory error.
- Diagnose a buffer overrun or use-after-free.

**Laboratory.** Write a small C program with a deliberate off-by-one, detect it with AddressSanitizer, then repair it.

**Acceptance task.** The failing program, the sanitizer output and the repaired program with a passing run.

**Sources.** `cpp-core`, `cs2023`

| Lesson | Title | Focus | Task | Evidence | Min | Pack |
|---|---|---|---|---|---|---|
| PROG-L3-01-01 | Values, Pointers and Arrays | A pointer is an address with a type; an array name is not a pointer, even when it decays to one. | Draw the memory layout of an array and two pointers, then predict three expressions. | A memory diagram and a prediction table verified by running the program. | 60 | yes |
| PROG-L3-01-02 | Heap Lifetime and Ownership | Every allocation needs one clear owner and one clear free path. | Implement a growable buffer with an explicit owner and a cleanup function. | The code, an ownership table and a leak check. | 65 | yes |
| PROG-L3-01-03 | Sanitizers and Undefined Behaviour | Undefined behaviour is not a wrong answer; it is the absence of any guarantee. | Compile a buggy program with AddressSanitizer, explain the first report and repair the cause. | The sanitizer transcript and a repair note. | 65 | yes |

### PROG-L3-02 — Linux Processes and Shell

**Level:** L3 · **Strand:** systems · **Status:** authored

**Big idea.** A Unix process is a program with an address space, file descriptors, a signal mask and a parent.

**Outcomes**

- Explain process creation and exit status.
- Use signals and job control safely.
- Reason about permissions and file descriptors.
- Build a shell pipeline that fails closed.

**Laboratory.** Write a shell script that processes a log, handles a missing file and exits non-zero on failure.

**Acceptance task.** The script, a shellcheck pass or review note, and transcripts for success and failure.

**Sources.** `python-docs`, `nist-ssdf`, `cs2023`

| Lesson | Title | Focus | Task | Evidence | Min | Pack |
|---|---|---|---|---|---|---|
| PROG-L3-02-01 | Processes and Exit Status | An exit status is the smallest report a process can make to its parent. | Run three commands, capture their statuses and explain one non-zero result. | A command transcript with `$?` values and an explanation. | 55 | yes |
| PROG-L3-02-02 | Signals and Job Control | Signals are asynchronous notifications; handling one changes what the program promises. | Send SIGINT to a long-running loop, handle it cleanly and verify the cleanup path. | The script and a transcript showing graceful shutdown. | 60 | yes |
| PROG-L3-02-03 | Pipelines That Fail Closed | A pipeline's exit status is only as trustworthy as the shell options around it. | Build a three-stage pipeline with pipefail and a missing-input test. | The script and a failure transcript proving the pipeline stops. | 55 | yes |

### PROG-L3-03 — Git and Collaboration

**Level:** L3 · **Strand:** tooling · **Status:** authored

**Big idea.** Version control is a history of decisions; a good history makes review and rollback possible.

**Outcomes**

- Create small, coherent commits.
- Use branches for isolated change.
- Resolve a merge conflict deliberately.
- Review a diff for correctness and risk.

**Laboratory.** Take a messy working tree, split it into three logical commits and review a peer's diff.

**Acceptance task.** A commit graph, three commit messages and a structured review with one blocking comment.

**Sources.** `git-book`, `nist-ssdf`

| Lesson | Title | Focus | Task | Evidence | Min | Pack |
|---|---|---|---|---|---|---|
| PROG-L3-03-01 | Commits and History | A commit should be one reversible decision with a message that explains why. | Split a mixed change into three commits and write messages that survive `git log --oneline`. | The commit graph and the three messages. | 50 | yes |
| PROG-L3-03-02 | Branches and Conflicts | A conflict is a disagreement the human must resolve; Git only marks the overlap. | Create two branches that edit the same function, merge them and resolve the conflict. | The merge transcript and a note on which behaviour was kept. | 55 | yes |
| PROG-L3-03-03 | Code Review and CI | Review is a risk conversation, not a style contest; CI is the repeatable part of the same conversation. | Review a diff using correctness, security, tests and readability, then add one CI check. | A review with severity labels and a passing CI configuration. | 55 | yes |

### PROG-L3-04 — Concurrency

**Level:** L3 · **Strand:** concurrency · **Status:** authored

**Big idea.** Concurrency is interleaving; correctness requires identifying shared state and controlling the interleavings that can break it.

**Outcomes**

- Distinguish concurrency from parallelism.
- Protect shared state with a lock.
- Recognise a race condition.
- Choose between threads and async I/O.

**Laboratory.** Reproduce a race condition with two threads, fix it with a lock, then measure the cost.

**Acceptance task.** The failing and fixed programs, a race timeline and a short trade-off note.

**Sources.** `python-docs`, `cs2023`

| Lesson | Title | Focus | Task | Evidence | Min | Pack |
|---|---|---|---|---|---|---|
| PROG-L3-04-01 | Threads and Shared State | A thread is an independent execution path that shares memory with its siblings. | Write two threads that increment a shared counter and observe the lost update. | The program, a run log and a race explanation. | 60 | yes |
| PROG-L3-04-02 | Locks and Critical Sections | A lock makes a critical section atomic at the cost of contention. | Add a lock to the counter, prove correctness and measure the slowdown. | The corrected program and a before/after timing table. | 60 | yes |
| PROG-L3-04-03 | Async I/O and the Event Loop | Async concurrency multiplexes waiting; it does not make CPU-bound work faster. | Fetch three simulated resources with asyncio.gather and compare with sequential waits. | The program and a timing comparison that explains the difference. | 60 | yes |

### PROG-L4-01 — Networks and Protocols

**Level:** L4 · **Strand:** networking · **Status:** authored

**Big idea.** A protocol is an agreed vocabulary plus a state machine; reliability is a design property, not a library feature.

**Outcomes**

- Explain TCP and UDP trade-offs.
- Write a loopback client and server.
- Reason about TLS and certificate validation.
- Design a small application protocol with explicit states.

**Laboratory.** Implement a length-prefixed loopback protocol, then write a state table for normal and malformed messages.

**Acceptance task.** The client/server pair, a state table and malformed-input tests.

**Sources.** `mdn`, `python-docs`, `cs2023`

| Lesson | Title | Focus | Task | Evidence | Min | Pack |
|---|---|---|---|---|---|---|
| PROG-L4-01-01 | Sockets and Transport | TCP provides ordered bytes, not messages; the application must frame them. | Send three messages over a loopback TCP socket and demonstrate a frame boundary bug. | The programs and a short framing explanation. | 65 | yes |
| PROG-L4-01-02 | TLS and Certificate Trust | TLS protects a channel only if the endpoint identity is verified. | Inspect a certificate chain and explain one validation failure. | A certificate note and a client configuration that refuses an invalid hostname. | 65 | yes |
| PROG-L4-01-03 | Protocol Design | A protocol needs explicit states, error codes and version negotiation. | Design a three-state request protocol and draw its state machine. | A state diagram, message table and malformed-message policy. | 65 | yes |

### PROG-L4-02 — Security Engineering

**Level:** L4 · **Strand:** security · **Status:** authored

**Big idea.** Security is a property of the whole system: assets, boundaries, adversaries and the assumptions that connect them.

**Outcomes**

- Build a threat model with assets and trust boundaries.
- Validate input at the boundary where trust changes.
- Store and compare credentials safely.
- Audit dependencies and secrets.

**Laboratory.** Threat-model a small local service, then implement two controls and one test for each.

**Acceptance task.** A threat model, controls with tests and a residual-risk note.

**Sources.** `owasp`, `nist-ssdf`, `python-docs`

| Lesson | Title | Focus | Task | Evidence | Min | Pack |
|---|---|---|---|---|---|---|
| PROG-L4-02-01 | Threat Modelling | A threat model names what is valuable, who can reach it and where trust changes. | Draw a data-flow diagram for a local service and apply STRIDE to three boundaries. | The diagram and a threat table with mitigations. | 65 | yes |
| PROG-L4-02-02 | Input Validation and Authentication | Validation belongs at the boundary; authentication is a claim about identity that must be verified. | Add schema validation and a constant-time credential comparison to a small API. | The code, tests for malformed input and a timing note. | 70 | yes |
| PROG-L4-02-03 | Secrets and Dependency Risk | A secret in a repository is compromised the moment it is committed; a dependency is code you did not write. | Scan a project for secrets and vulnerable dependencies, then write a remediation plan. | A scan report and a prioritized remediation table. | 65 | yes |
| PROG-L4-02-04 | Fuzzing and Randomised Inputs | A fuzzer generates inputs nobody thought to write, and treats a crash or an unhandled exception as a finding rather than noise. | Fuzz a small parser with ten thousand seeded random byte strings, triage every failure into crash, refusal or accepted, and repair the one that escapes the contract. | The harness with a fixed seed, a failure table by category, the repaired parser and a regression test built from the smallest failing input. | 60 | yes |

### PROG-L4-03 — Architecture and APIs

**Level:** L4 · **Strand:** architecture · **Status:** authored

**Big idea.** Architecture is the set of boundaries that make change local, failure contained and behaviour observable.

**Outcomes**

- Define module boundaries and contracts.
- Version an API without breaking clients.
- Design for failure and observability.
- Write an architecture decision record.

**Laboratory.** Refactor a monolith into three modules with explicit contracts, then write the ADR and a failure-mode table.

**Acceptance task.** The module map, contract tests, ADR and failure-mode table.

**Sources.** `nist-ssdf`, `cs2023`, `mdn`

| Lesson | Title | Focus | Task | Evidence | Min | Pack |
|---|---|---|---|---|---|---|
| PROG-L4-03-01 | Boundaries and Contracts | A boundary is useful only if both sides can change independently. | Map a small program's modules and mark one boundary that leaks implementation detail. | A module map and a refactor that removes the leak. | 65 | yes |
| PROG-L4-03-02 | API Versioning and Failure | A version is a promise about compatibility; a failure mode is a promise about behaviour when the promise breaks. | Add a v2 response to an API while keeping v1 clients working, then test a timeout. | The two versions, a client compatibility test and a timeout behaviour note. | 70 | yes |
| PROG-L4-03-03 | Observability and ADRs | Logs, metrics and traces answer different questions; an ADR records why a boundary exists. | Add structured logging and one metric, then write an ADR for the change. | The instrumented code, a sample log and the ADR. | 65 | yes |
| PROG-L4-03-04 | Dependency Injection and Test Seams | Injection passes a dependency in from outside instead of constructing it inside; the seam it creates is where a test can substitute behaviour without patching internals. | Refactor a service that builds its own clock and HTTP client to accept both as constructor arguments, then test the timeout path with a stub and no network. | Before and after constructors, the composition root that wires the real dependencies, two tests using stubs and a note on what patching used to hide. | 60 | yes |

### PROG-L4-04 — Cloud and DevOps

**Level:** L4 · **Strand:** devops · **Status:** authored

**Big idea.** Deployment is a repeatable, reversible process, not a manual event; infrastructure must be described and tested like code.

**Outcomes**

- Build a reproducible container.
- Write a CI pipeline with a test gate.
- Describe infrastructure declaratively.
- Plan a deployment and rollback.

**Laboratory.** Containerise a small service, add a CI test gate and write a rollback runbook.

**Acceptance task.** The Dockerfile, CI configuration, runbook and a local end-to-end run.

**Sources.** `docker-docs`, `k8s-docs`, `nist-ssdf`

| Lesson | Title | Focus | Task | Evidence | Min | Pack |
|---|---|---|---|---|---|---|
| PROG-L4-04-01 | Containers and Reproducibility | A container is a packaged filesystem and process contract, not a virtual machine. | Write a minimal Dockerfile, pin the base image and run the service locally. | The Dockerfile, image size note and a clean build transcript. | 65 | yes |
| PROG-L4-04-02 | CI/CD and Infrastructure as Code | A pipeline is executable policy; IaC is executable infrastructure. | Add a test gate and a declarative service definition to a sample project. | The pipeline, the declaration and a failed-gate transcript. | 70 | yes |
| PROG-L4-04-03 | Deployment and Rollback | A deployment is not complete until rollback is rehearsed. | Write a deployment plan with health checks, a rollback trigger and a data migration rule. | The runbook and a tabletop rollback exercise. | 65 | yes |

### PROG-L5-01 — Algorithms and Optimisation

**Level:** L5 · **Strand:** algorithms · **Status:** authored

**Big idea.** Algorithm design is the search for a structure that makes the hard case tractable.

**Outcomes**

- Recognise overlapping subproblems and optimal substructure.
- Implement dynamic programming and graph traversal.
- Explain NP-hardness and the role of heuristics.
- Measure and justify an optimisation.

**Laboratory.** Solve a shortest-path or scheduling problem twice: exact and heuristic, then compare quality and runtime.

**Acceptance task.** Both implementations, benchmarks and an argument for when each is appropriate.

**Sources.** `cs2023`, `python-docs`

| Lesson | Title | Focus | Task | Evidence | Min | Pack |
|---|---|---|---|---|---|---|
| PROG-L5-01-01 | Dynamic Programming | Dynamic programming trades memory for repeated work by storing subproblem results. | Implement a memoised and a tabulated solution to the same recurrence. | Both solutions, a trace and a complexity comparison. | 75 | yes |
| PROG-L5-01-02 | Graphs and Traversal | A graph is a set of relations; traversal is a policy for exploring those relations. | Implement BFS and DFS, then use one to find the shortest unweighted path. | The implementations and a test graph with expected orders. | 75 | yes |
| PROG-L5-01-03 | Hard Problems and Heuristics | NP-hardness is a claim about worst-case structure; a heuristic is a bet about the instances you actually face. | Build a greedy heuristic for a small scheduling problem and compare it with exhaustive search. | The heuristic, an optimality gap table and a limitation note. | 75 | yes |

### PROG-L5-02 — Compilers and Programming Languages

**Level:** L5 · **Strand:** compilers · **Status:** authored

**Big idea.** A language is a grammar plus a semantics; a compiler is a pipeline of representations that preserves meaning.

**Outcomes**

- Tokenise and parse a small expression language.
- Build an AST and an evaluator.
- Explain type checking and scope.
- Identify one optimisation and its safety condition.

**Laboratory.** Build a calculator language with a lexer, parser, AST, evaluator and ten tests.

**Acceptance task.** The five-stage implementation, a grammar, a test suite and one optimisation note.

**Sources.** `cs2023`, `python-docs`

| Lesson | Title | Focus | Task | Evidence | Min | Pack |
|---|---|---|---|---|---|---|
| PROG-L5-02-01 | Lexing and Parsing | Lexing recognises tokens; parsing imposes hierarchical structure. | Write a lexer for integers, operators and parentheses, then a recursive-descent parser. | The lexer/parser and a token-to-tree trace. | 80 | yes |
| PROG-L5-02-02 | AST and Evaluation | The AST is the program's meaning made explicit; evaluation is a traversal of that structure. | Build an AST evaluator with clear errors for division by zero and malformed input. | The evaluator and tests for normal, boundary and failure cases. | 80 | yes |
| PROG-L5-02-03 | Types, Scope and Optimisation | A type system rules out some programs; an optimisation is only valid if it preserves observable behaviour. | Add variable binding and one constant-folding pass, then prove equivalence on five programs. | The extended language and an equivalence test table. | 80 | yes |

### PROG-L5-03 — Distributed Systems

**Level:** L5 · **Strand:** distributed · **Status:** authored

**Big idea.** Distribution makes failure normal: messages are delayed, processes disagree and the network can partition.

**Outcomes**

- Explain consistency and availability trade-offs.
- Reason about replication and idempotency.
- Describe consensus at a level that supports design decisions.
- Test a system under injected failure.

**Laboratory.** Build a two-process key-value store with replication and an injected partition, then document the observed behaviour.

**Acceptance task.** The system, a failure-injection log and a consistency analysis.

**Sources.** `cs2023`, `nist-ssdf`

| Lesson | Title | Focus | Task | Evidence | Min | Pack |
|---|---|---|---|---|---|---|
| PROG-L5-03-01 | Consistency and Replication | Replication improves availability and durability but creates disagreement about the current state. | Simulate two replicas with delayed writes and classify the observed reads. | A timeline, a read classification and a consistency choice. | 80 | yes |
| PROG-L5-03-02 | Idempotency and Queues | At-least-once delivery requires idempotent consumers; exactly-once is usually a system property, not a message property. | Build a consumer that processes the same message twice without duplicating the effect. | The consumer, a duplicate-delivery test and a deduplication key. | 75 | yes |
| PROG-L5-03-03 | Failure Injection | A failure test is only meaningful if the system is expected to detect, contain or recover from it. | Inject latency, a dropped message and a process crash, then record the system's response. | A failure matrix and a recovery note. | 80 | yes |

### PROG-L5-04 — AI and Data Systems

**Level:** L5 · **Strand:** ai · **Status:** authored

**Big idea.** A model is a compressed statistical claim; evaluation, provenance and failure analysis determine whether it is usable.

**Outcomes**

- Frame a supervised learning problem.
- Build a baseline and a held-out evaluation.
- Audit a model for bias and leakage.
- Integrate an LLM with explicit limits and human review.

**Laboratory.** Build a small classifier with a baseline, a held-out test and an error analysis by subgroup.

**Acceptance task.** The pipeline, evaluation table, error analysis and a deployment-risk memo.

**Sources.** `cs2023`, `nist-ssdf`, `arxiv`, `python-docs`

| Lesson | Title | Focus | Task | Evidence | Min | Pack |
|---|---|---|---|---|---|---|
| PROG-L5-04-01 | Learning Problems and Baselines | A baseline is the cheapest prediction that a model must beat to justify its complexity. | Frame a classification task, build a majority-class baseline and split the data before training. | The problem statement, baseline score and split protocol. | 75 | yes |
| PROG-L5-04-02 | Evaluation, Leakage and Bias | A score is only as meaningful as the split and the subgroup analysis behind it. | Audit a dataset for leakage, then compare model errors across two subgroups. | A leakage checklist and an error table by subgroup. | 80 | yes |
| PROG-L5-04-03 | LLM Integration and Human Review | An LLM is an untrusted generator; the system around it must constrain, verify and record. | Design an LLM-assisted feature with input limits, output validation and a human escalation path. | A design memo, a threat model and three adversarial prompts. | 80 | yes |

### PROG-L3-05 — Cryptography and Trust

**Level:** L3 · **Strand:** security · **Status:** authored

**Big idea.** Cryptography is adversarial engineering: the primitive is only one layer, and key lifecycle, randomness, protocol context and misuse decide safety.

**Outcomes**

- Distinguish hashing, encryption, authentication and signatures.
- Explain why a hash is not encryption and a MAC is not a signature.
- Trace a certificate chain and name the trust anchor.
- Design a key-rotation and recovery plan with an explicit threat model.

**Laboratory.** Build a hash-and-HMAC tamper check over synthetic bytes, then write a key-lifecycle plan for a small service.

**Acceptance task.** A tamper-detection transcript, a primitive-selection table and a key-lifecycle threat model.

**Sources.** `owasp`, `nist-ssdf`, `python-docs`, `arxiv`

| Lesson | Title | Focus | Task | Evidence | Min | Pack |
|---|---|---|---|---|---|---|
| PROG-L3-05-01 | Hashing and Integrity | A cryptographic hash is a fixed-size digest; it detects accidental or malicious change but does not hide the input. | Hash a synthetic byte string, change one bit, hash again, and record both digests and the verification result. | A transcript with both digests and a one-paragraph explanation of why the change was detected. | 55 | yes |
| PROG-L3-05-02 | Symmetric and Public-Key Crypto | Symmetric crypto shares one secret; public-key crypto separates public verification from private capability, but neither solves key trust by itself. | Compare AES-GCM, HMAC and Ed25519 for confidentiality, integrity and authenticity; state one misuse for each. | A primitive-selection table with a concrete misuse and a mitigation for each row. | 60 | yes |
| PROG-L3-05-03 | TLS, PKI and Key Management | TLS combines key exchange, authentication and record protection; PKI is a trust system whose failures are often operational, not mathematical. | Trace a certificate chain in an isolated lab, identify the trust anchor, and design a rotation and revocation plan. | A chain diagram, a failure analysis and a rotation plan with an owner and rollback. | 65 | yes |

### PROG-L4-05 — Reverse Engineering and Binary Analysis

**Level:** L4 · **Strand:** systems · **Status:** authored

**Big idea.** Reverse engineering is evidence-driven reading of a compiled artifact: formats, calling conventions, control flow and dynamic behaviour must agree before a claim is made.

**Outcomes**

- Identify ELF/PE sections and the information each exposes.
- Read disassembly alongside source-level intent.
- Use a debugger to test a hypothesis about control flow.
- Write a bounded lab report that separates observation from inference.

**Laboratory.** Analyse a purpose-built teaching binary in an isolated VM; map one function, test one hypothesis and report the evidence.

**Acceptance task.** A annotated disassembly, a debugger transcript, a behaviour table and a lab report with limitations.

**Sources.** `ghidra`, `linux-kernel`, `microsoft-learn`, `nist-ssdf`

| Lesson | Title | Focus | Task | Evidence | Min | Pack |
|---|---|---|---|---|---|---|
| PROG-L4-05-01 | ELF, PE and Toolchains | A binary format is a contract: headers, sections, symbols and relocations tell the loader and the analyst different things. | Inspect a teaching binary with file, readelf or objdump and map four sections to their purpose. | A section map with command output and a note on what is stripped or missing. | 65 | yes |
| PROG-L4-05-02 | Disassembly and Debugging | Disassembly is not source code; the analyst reconstructs control flow and data flow from instructions and observed state. | Trace one function in a debugger, annotate the calling convention and predict the return value before stepping. | An annotated function listing and a prediction that was confirmed or corrected by the debugger. | 75 | yes |
| PROG-L4-05-03 | Controlled Binary Lab and Reporting | A reverse-engineering claim is only as good as the isolation, the recorded evidence and the stated uncertainty. | Run the teaching binary in an isolated VM, record its inputs and observable behaviour, and write a report with one open question. | A lab report, a behaviour table and a signed scope statement. | 80 | yes |

### PROG-L4-06 — Windows, Android and Kernel Foundations

**Level:** L4 · **Strand:** systems · **Status:** authored

**Big idea.** Most real systems are not a Linux shell: Windows, Android and the kernel each expose different process, identity, storage and boot boundaries.

**Outcomes**

- Map a Windows process, service and registry key.
- Explain the Android sandbox and the limits of Termux without root.
- Trace a Linux boot chain from firmware to userspace.
- Compare the security boundary each system relies on.

**Laboratory.** Build a three-column boundary table for Windows, Android and Linux, then trace one operation across each boundary.

**Acceptance task.** A boundary table, one operation trace per system and a failure-mode note.

**Sources.** `microsoft-learn`, `android-docs`, `linux-kernel`, `cs2023`

| Lesson | Title | Focus | Task | Evidence | Min | Pack |
|---|---|---|---|---|---|---|
| PROG-L4-06-01 | Windows Processes, Registry and Services | Windows separates user processes, services and kernel objects; the registry is configuration and attack surface, not a database of truth. | Inspect a process, its token and one service configuration; explain which boundary each object crosses. | A process/service map and a least-privilege note. | 65 | yes |
| PROG-L4-06-02 | Android Sandbox, Termux and AOSP | Android runs each app under a Linux UID and a permission model; Termux is a userspace environment, not a bypass of the Android sandbox. | Map an Android app's storage and permission boundaries, then explain one thing Termux cannot do without root. | A sandbox diagram and a capability-boundary note. | 65 | yes |
| PROG-L4-06-03 | Linux Kernel and Boot Chain | Booting is a chain of trust and handoff: firmware, bootloader, kernel, initramfs and userspace each assume a different contract. | Trace a boot log from firmware to userspace and mark where the kernel hands off to init. | An annotated boot trace and a table of failure modes. | 70 | yes |

### PROG-L4-07 — Performance, Profiling and Reliability

**Level:** L4 · **Strand:** performance · **Status:** authored

**Big idea.** Performance is a measurement discipline, and reliability is designed: a fast system that fails without a bound is not an engineering result.

**Outcomes**

- Build a benchmark that reports a distribution, not one lucky run.
- Profile CPU and memory to locate a real hotspot.
- Add timeouts, bounded retries and backpressure without hiding failures.
- Prove that an optimisation preserves behaviour.

**Laboratory.** Take a deliberately slow Python function, benchmark it, profile it, optimise one hotspot and prove correctness with tests.

**Acceptance task.** A benchmark harness, a profile report, a patch with tests and a before/after table with variance and limitations.

**Sources.** `python-docs`, `mit-ocw-math`, `nist-ssdf`

| Lesson | Title | Focus | Task | Evidence | Min | Pack |
|---|---|---|---|---|---|---|
| PROG-L4-07-01 | Measure Before Optimising | A benchmark is an experiment: it needs a workload, a warm-up, repeated trials and a reported distribution. | Write a benchmark harness for three implementations of the same function; run five trials and report median and range. | The harness, a results table and one sentence on why the fastest single run is not the result. | 65 | yes |
| PROG-L4-07-02 | Profile CPU and Memory | A profiler attributes cost to functions and lines; the first hotspot is a hypothesis to verify, not a verdict. | Profile a slow script with cProfile and tracemalloc, then explain the top three costs with evidence. | A profile excerpt, a hotspot table and a one-line change that reduces the dominant cost without changing output. | 70 | yes |
| PROG-L4-07-03 | Timeouts, Retries and Backpressure | Retries help only when the failure is transient and the operation is safe to repeat; timeouts and backpressure stop a local failure becoming a cascade. | Wrap a simulated flaky operation with a timeout, a bounded retry with exponential backoff and jitter, and a queue limit; test success, exhaustion and cancellation. | The implementation, three passing tests and a failure-mode table naming what is retried and what is not. | 75 | yes |
| PROG-L4-07-04 | Coverage and Its Limits | Coverage measures which lines or branches executed, not which behaviours were checked; a high number can coexist with an unasserted, wrong program. | Write a function with three branches, run an assertion-free test suite under coverage, then add the missing assertion and show the percentage unchanged while the test's strength changes. | Two coverage reports with the same percentage, the assertion that distinguishes them and a written rule for the evidence coverage cannot replace. | 60 | yes |

### PROG-L5-05 — Forensics, Detection and Incident Response

**Level:** L5 · **Strand:** security · **Status:** authored

**Big idea.** Defensive work is an evidence discipline: collect without contaminating, detect without flooding, respond without destroying the record.

**Outcomes**

- Build a timeline from heterogeneous evidence.
- Write a detection rule with a measurable false-positive cost.
- Run a tabletop incident response with explicit authority.
- Write a post-incident report that separates fact, inference and recommendation.

**Laboratory.** Run a tabletop intrusion on synthetic logs, produce a timeline, one detection rule and an incident report.

**Acceptance task.** A timeline, a tested detection rule, an incident timeline and a report with a corrective action.

**Sources.** `nist-csf`, `mitre-attack`, `nist-ssdf`, `owasp`

| Lesson | Title | Focus | Task | Evidence | Min | Pack |
|---|---|---|---|---|---|---|
| PROG-L5-05-01 | Evidence, Timelines and Chain of Custody | Forensic evidence must be identifiable, preserved and reproducible; a timeline is a hypothesis built from many clocks. | Build a timeline from three synthetic sources with different time zones and one missing event. | A normalized timeline, a provenance table and a note on the missing evidence. | 75 | yes |
| PROG-L5-05-02 | Detection Engineering and SIEM | A detection is a testable claim about behaviour; precision and recall cost analyst attention, so the rule needs a measurable trade-off. | Write one detection rule for a synthetic log source, then measure its true and false positives on a labelled set. | The rule, a confusion matrix and a tuning decision. | 80 | yes |
| PROG-L5-05-03 | Incident Response and Reporting | Incident response is a sequence of authority-bound decisions under incomplete information, not a script. | Run a tabletop exercise with a written authority matrix, then write a post-incident report with one corrective action. | A tabletop log, an authority matrix and a report separating fact, inference and recommendation. | 85 | yes |

### PROG-L5-06 — Game Engines, Simulation and RPG Systems

**Level:** L5 · **Strand:** systems · **Status:** authored

**Big idea.** A game engine is a real-time system: the frame budget, state ownership and determinism decide what can be simulated and saved.

**Outcomes**

- Explain the engine loop and frame budget.
- Separate fixed-step simulation from variable rendering.
- Design RPG state that can be saved, migrated and tested.
- Contain a subsystem failure without corrupting the save.

**Laboratory.** Build a tiny fixed-step simulation with a deterministic seed and a save/load round-trip, then inject one subsystem failure.

**Acceptance task.** A running simulation, a frame-budget note, a save schema and a failure-containment test.

**Sources.** `cs2023`, `python-docs`, `mdn`, `arxiv`

| Lesson | Title | Focus | Task | Evidence | Min | Pack |
|---|---|---|---|---|---|---|
| PROG-L5-06-01 | Engine Loop, Rendering and Input | The loop separates input, simulation and presentation; a frame budget is a resource contract, not a target. | Instrument a small loop, measure time per stage and explain one frame-budget decision. | A timing table, a frame-budget note and one measured regression. | 70 | yes |
| PROG-L5-06-02 | Physics, Animation and Simulation | A simulation is deterministic only when the step, order and numeric representation are controlled. | Compare a fixed-step and a variable-step update for the same motion; record divergence. | Two traces, a divergence measurement and a recommendation. | 75 | yes |
| PROG-L5-06-03 | RPG State, Quests and Save Systems | RPG state is a schema with migrations: quests, inventory and world flags must survive version changes and partial failure. | Design a save schema, run a save/load round-trip and migrate one field from v1 to v2. | A schema, a round-trip test, a migration note and a rollback plan. | 80 | yes |

### PROG-L5-07 — Embedded, Real-Time and Safety-Critical Systems

**Level:** L5 · **Strand:** systems · **Status:** authored

**Big idea.** When software touches the physical world, timing, memory and failure are safety properties; a missed deadline can be a broken machine, not a slow page.

**Outcomes**

- Explain memory-mapped I/O, volatile access and why ordinary optimisation can break a device driver.
- Analyse task deadlines and utilisation for a fixed-priority real-time system.
- Write a safety case with hazards, mitigations, evidence and residual risk.
- Model one safety invariant and explain what the model does not cover.

**Laboratory.** Design a watchdog-supervised sensor loop with a fixed time budget and a fail-safe state, then audit the design against one hazard.

**Acceptance task.** A memory map, a response-time analysis, a safety case and a model of one invariant with an explicit limitation.

**Sources.** `cpp-core`, `rust-book`, `linux-kernel`, `nist-ssdf`, `cs2023`

| Lesson | Title | Focus | Task | Evidence | Min | Pack |
|---|---|---|---|---|---|---|
| PROG-L5-07-01 | Memory-Mapped I/O and Volatile | A device register is memory with side effects; the compiler must be told that every access matters. | Write an annotated C snippet that polls a status register through volatile, then explain what breaks if the qualifier is removed. | The snippet, a register map and a compiler-reordering failure explanation. | 80 | yes |
| PROG-L5-07-02 | Real-Time Scheduling and WCET | A real-time system is correct only when every task completes before its deadline under the stated assumptions. | Compute utilisation and response time for three fixed-priority periodic tasks, then identify the first missed deadline. | A task table, a schedule diagram, a response-time calculation and one assumption that could invalidate the result. | 85 | yes |
| PROG-L5-07-03 | Safety Cases and Formal Methods | A safety case is a structured argument that a system is acceptably safe in a defined context; formal methods strengthen specific claims but do not prove the whole system. | Write a safety case for the sensor loop with hazard, cause, mitigation, evidence and residual risk; model one invariant and state what the model omits. | A safety case, an invariant model and a limitations note reviewed against a hazard checklist. | 90 | yes |
