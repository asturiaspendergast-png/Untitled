# The CI-02 unit crosswalk, carried over

Seventeen rows mapping the QAZ Academy's programming **Units 00–16** to CI-02
subcategories, each with a `strength` and a `boundary_note`. Carried verbatim from
the v2.3 lesson pack; the CSV beside this note is the archive's file, unchanged.

`CI02_UNIT_CROSSWALK.csv` — 3,255 bytes, 17 data rows, SHA-256 `23c3b6e1f051e932…`.
The archive's file uses CRLF line endings, so the digest recorded here is of the
archive's bytes; this repository normalizes line endings on commit, which means the
blob in history is the LF form of the same 17 rows.

## Why it lives in `catalog/`

It is provenance, not curriculum. The rows say where CI-02 candidates came from and
which QAZ domain owns each unit's subject matter. Two homes were ruled out:

- `academy.json` is generated, and it holds what is taught, not where it came from.
- `data/lesson_resources.json` refuses unfamiliar rows by design: its loader requires
  a map that describes the syllabus exactly, every lesson once, no strangers.

`catalog/` is where the other intake evidence already sits, so the crosswalk is
citable from the triage note and the salvage decision without touching a generator.

## The rows

| Unit | Source title | CI-02 mapping | Category | Strength | Boundary note |
|---|---|---|---|---|---|
| 00 | Barebones Linux Build & Terminal Literacy | `CI-02-SC-08` | Build tools, version control and documentation | partial | Build/rebuild procedure, source verification, evidence record. Keep systems content in CI-01/CI-12. |
| 01 | Shell Foundations & System Hardening | `CI-02-SC-08` | Build tools, version control and documentation | partial | Shell as a language, scripts, Git archive; permissions/security remain CI-07/CI-12 too. |
| 02 | Reconnaissance, Scanning & Enumeration | `CI-02-SC-01` | Computational thinking and problem framing | adjacent | Scope and evidence mindset only; active scanning belongs to authorized CI-07/CI-06 learning. |
| 03 | Python Systems & Security Engineering | `CI-02-SC-01..08` | Multiple programming subcategories | **strong** | CLI, parsing, tests, packaging, file I/O, sockets. Network labs stay authorized/local. |
| 04 | C, C++, Memory & Low-Level Systems | `CI-02-SC-02..06` | Types, functions, errors, data models | **strong** | Language-specific memory/lifetime belongs additionally to CI-12. |
| 05 | Shell Scripting Across Platforms | `CI-02-SC-08` | Build tools and run scripts | **strong** | Shell syntax is language-specific; compare POSIX shells and PowerShell carefully. |
| 06 | Networking, Protocols & Packet Analysis | `CI-02-SC-04..06` | Interfaces, error handling, structured data | adjacent | Networking protocol content primarily CI-06; use local examples for programming contracts. |
| 07 | Web, API & Application Security | `CI-02-SC-04..06` | API design, trust boundaries, defensive programming | **strong** | Application security also CI-07/CI-08; never test unauthorized targets. |
| 08 | Reverse Engineering & Binary Analysis | `CI-02-SC-07` | Testing/debugging concepts | adjacent | Keep advanced binary analysis in separate authorized and age-appropriate modules. |
| 09 | Cryptography & Trust Systems | `CI-02-SC-05..07` | Data validation, errors, tests | adjacent | Cryptographic algorithms and trust systems are specialized topics; do not substitute home-made crypto for vetted libraries. |
| 10 | Windows Internals & PowerShell | `CI-02-SC-08` | Scripting/build workflow | adjacent | Windows operating-system internals is CI-12; PowerShell semantics need distinct lessons. |
| 11 | Android, Termux & AOSP Foundations | `CI-02-SC-04..08` | Interfaces, modules, build and version control | adjacent | Android platform/security/storage belongs to CI-12; mobile app coding may also CI-08. |
| 12 | Linux Kernel & OS Internals | `CI-02-SC-02..09` | Types, state, interfaces, concurrency | adjacent | Kernel and operating system internals remain CI-12. |
| 13 | Embedded, IoT, RF & Hardware Security | `CI-02-SC-02..09` | Programming concepts across constraints | adjacent | Hardware and embedded systems primarily CI-11/CI-12; physical labs require supervision and low-voltage controls. |
| 14 | Cloud, Containers & DevSecOps | `CI-02-SC-08` | Build and reproducibility | **strong** | CI/CD practices cross CI-08/CI-07; cloud/containers remain separate expertise. |
| 15 | Digital Forensics & Incident Response | `CI-02-SC-06..08` | Error reports, immutable artifacts and testing | adjacent | Forensics/incident response belongs in a separate defensive specialty. |
| 16 | Detection Engineering & SIEM | `CI-02-SC-05..08` | Data models, validation, reproducible toolchain | adjacent | Detection and SIEM remain specialized CI-07/CI-06 content. |

**5 strong · 2 partial · 10 adjacent.** Only seven of the seventeen units are
primarily programming content; the ten adjacent rows each name the domain that owns
the subject and the safety boundary that applies. That ratio is the crosswalk's own
argument against treating CI-02 as a general computing curriculum.

## What it is and is not

- It is a **unit-level** map: it relates course units to subcategories, not lessons
  to lessons. It supplies no academy lesson ids.
- It is **not** a dependency graph. The pack's gap register makes the same point in
  its own words: *"lesson order is navigation, not automatically a hard dependency."*
- The `strength` values are the pack's judgements, carried unchanged. Nothing here
  re-scores them.

Reproduce the row count and digest with:

```bash
python3 -c "import csv; print(len(list(csv.reader(open('catalog/CI02_UNIT_CROSSWALK.csv')))) - 1, 'rows')"
sha256sum catalog/CI02_UNIT_CROSSWALK.csv
```
