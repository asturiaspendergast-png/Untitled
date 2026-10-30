# Programming Ladder — computational thinking to systems, security and AI

## 1. Relationship to the 26-unit QAZ computing charter

The QAZ 3.0 charter's Units 00–25 remain the engineering spine for the StitchReaper project and the
security curriculum. This track is the general programming ladder that sits inside the academy; it
does not delete or replace the charter. The mapping is:

| Programming level | Charter overlap |
|---|---|
| L0 | computational thinking, representation, first programs |
| L1 | Unit 03 Python systems, testing and packaging |
| L2 | Unit 04 C/C++ concepts, Unit 07 web/API, databases |
| L3 | Units 00–01 Linux/shell, Unit 04 memory, Unit 05 scripting, Git, Unit 09 cryptography |
| L4 | Unit 06 networking, Unit 07 security, Unit 08 reverse engineering, Units 10–12 Windows/Android/kernel, Unit 14 cloud/DevOps |
| L5 | Units 15–16 forensics/detection, Units 19 AI, 20–21 game/RPG systems, 22 compilers, 23 mathematics, distributed systems |

## 2. Level map

| Level | Modules | Capability |
|---|---|---|
| **L0** | Algorithms and Sequence; Patterns and Abstraction; Data and Representation; First Programs | precise procedures, decomposition, binary/encoding, input–process–output |
| **L1** | Python: Values and Control; Functions and Data; Files and Errors; Testing and Craft | Python fundamentals, isolated file I/O, exceptions, tests, CLI |
| **L2** | Data Structures and Complexity; Object-Oriented Design; Web and HTTP; Databases and SQL | structures, invariants, request/response, schema and transactions |
| **L3** | C and Memory; Linux Processes and Shell; Git and Collaboration; Concurrency; Cryptography and Trust | pointers, lifetime, sanitizers, processes, signals, review, races, hashing, PKI, key lifecycle |
| **L4** | Networks and Protocols; Security Engineering; Architecture and APIs; Cloud and DevOps; Reverse Engineering and Binary Analysis; Windows, Android and Kernel Foundations; Performance, Profiling and Reliability | sockets, TLS, threat modelling, boundaries, containers, rollback, ELF/PE, debuggers, OS sandboxes, boot chain, benchmarking, profiling, timeouts, bounded retries, backpressure |
| **L5** | Algorithms and Optimisation; Compilers and Programming Languages; Distributed Systems; AI and Data Systems; Forensics, Detection and Incident Response; Game Engines, Simulation and RPG Systems; Embedded, Real-Time and Safety-Critical Systems | DP, graphs, parsing, types, consensus, failure injection, ML evaluation, LLM safety, evidence timelines, SIEM, incident response, engine loops, deterministic simulation, save schemas, memory-mapped I/O, WCET, safety cases, formal invariants |

## 3. Safety rules for examples

- File examples use `tempfile.TemporaryDirectory()` and never a caller-provided relative path.
- Network examples bind loopback (`127.0.0.1`) or use port 0 for a free local port.
- SQL examples use parameterised queries and an in-memory database.
- No example requires elevated privileges, credentials, a live target or a destructive command.
- The validator scans all `code` fields for the CI-02 unsafe patterns.

## 4. CI-02 v2.3 relationship

The Notion CI-02 v2.3 pack is preserved as a historical candidate release. v5 does not copy it.
The independent review's findings are treated as requirements:

- 67 records / 35 distinct worked-code bodies: v5.2 writes 93 topic-specific lessons instead of
  duplicating code; the eight CI-02 gap lessons added in 5.4.0 bring the track to 101;
- unsafe relative `example.txt` write/delete: v5 uses isolated temporary directories;
- Python syntax parsing is not execution: v5 marks code by runtime and requires execution in
  review;
- duplicate placements need a pedagogical reason: v5 lessons have distinct tasks and evidence.

See [`CI02_REMEDIATION.md`](CI02_REMEDIATION.md).

## 5. What remains open

- Compile and run the C, Rust, Java and shell examples in their declared toolchains. v5 only
  guarantees the Python examples are isolated and syntactically valid; the rest are lesson
  specifications, not a tested polyglot suite.
- Add a CI runner for the Python examples.
- Pilot the CLI, web and database labs with learners.
- Add a secure-by-default dependency example with a real lockfile and audit output.
