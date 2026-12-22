# QAZ Operator Curriculum — QAZ-U00 to QAZ-U25

**Status:** Units 00–02 authored to the 13-part standard as candidates; Units 03–25 scaffolds · **Date:** 2026-12-22
**Location:** [`qaz_academy/operator/`](../operator/) · **Data:** [`operator_units.json`](../data/operator_units.json)

## 1. What this is

The 26-unit computing charter carried in the QAZ 3.0 Master Plan is now a real,
validated overlay across the academy. It is **not** a fifth track and it does not
replace the four existing tracks. It sequences systems, security and engineering
capability from bare-metal literacy to a capstone.

| Unit | Title | Status | Hard prerequisites |
|---|---|---|---|
| [QAZ-U00](../operator/units/QAZ-U00.md) | Barebones Linux Build & Terminal Literacy | full 13-part | — |
| [QAZ-U01](../operator/units/QAZ-U01.md) | Shell Foundations & System Hardening | full 13-part | QAZ-U00 |
| [QAZ-U02](../operator/units/QAZ-U02.md) | Reconnaissance, Scanning & Enumeration | full 13-part | QAZ-U01 |
| [QAZ-U03](../operator/units/QAZ-U03.md) | Python Systems & Security Engineering | scaffold | QAZ-U01 |
| [QAZ-U04](../operator/units/QAZ-U04.md) | C, C++, Memory & Low-Level Systems | scaffold | QAZ-U03 |
| [QAZ-U05](../operator/units/QAZ-U05.md) | Shell Scripting Across Platforms | scaffold | QAZ-U01 |
| [QAZ-U06](../operator/units/QAZ-U06.md) | Networking, Protocols & Packet Analysis | scaffold | QAZ-U03, QAZ-U05 |
| [QAZ-U07](../operator/units/QAZ-U07.md) | Web, API & Application Security | scaffold | QAZ-U03, QAZ-U06 |
| [QAZ-U08](../operator/units/QAZ-U08.md) | Reverse Engineering & Binary Analysis | scaffold | QAZ-U04 |
| [QAZ-U09](../operator/units/QAZ-U09.md) | Cryptography & Trust Systems | scaffold | QAZ-U03 |
| [QAZ-U10](../operator/units/QAZ-U10.md) | Windows Internals & PowerShell | scaffold | QAZ-U01, QAZ-U05 |
| [QAZ-U11](../operator/units/QAZ-U11.md) | Android, Termux & AOSP Foundations | scaffold | QAZ-U03, QAZ-U06 |
| [QAZ-U12](../operator/units/QAZ-U12.md) | Linux Kernel & OS Internals | scaffold | QAZ-U04, QAZ-U05 |
| [QAZ-U13](../operator/units/QAZ-U13.md) | Embedded, IoT, RF & Hardware Security | scaffold | QAZ-U04, QAZ-U06 |
| [QAZ-U14](../operator/units/QAZ-U14.md) | Cloud, Containers & DevSecOps | scaffold | QAZ-U03, QAZ-U06 |
| [QAZ-U15](../operator/units/QAZ-U15.md) | Digital Forensics & Incident Response | scaffold | QAZ-U01, QAZ-U06 |
| [QAZ-U16](../operator/units/QAZ-U16.md) | Detection Engineering & SIEM | scaffold | QAZ-U06, QAZ-U15 |
| [QAZ-U17](../operator/units/QAZ-U17.md) | Threat Modeling & Secure Architecture | scaffold | QAZ-U07, QAZ-U12 |
| [QAZ-U18](../operator/units/QAZ-U18.md) | Malware Analysis & Safe Sandboxing | scaffold | QAZ-U04, QAZ-U08, QAZ-U15 |
| [QAZ-U19](../operator/units/QAZ-U19.md) | AI, Machine Learning & AI Security | scaffold | QAZ-U03, QAZ-U09 |
| [QAZ-U20](../operator/units/QAZ-U20.md) | Game Engines & Real-Time Systems | scaffold | QAZ-U03, QAZ-U04 |
| [QAZ-U21](../operator/units/QAZ-U21.md) | RPG Systems, Simulation & Game AI | scaffold | QAZ-U03, QAZ-U20 |
| [QAZ-U22](../operator/units/QAZ-U22.md) | Compilers, Programming Languages & DSL Design | scaffold | QAZ-U03, QAZ-U04 |
| [QAZ-U23](../operator/units/QAZ-U23.md) | Mathematics & Formal Reasoning | scaffold | QAZ-U01 |
| [QAZ-U24](../operator/units/QAZ-U24.md) | Physics, Chemistry, Biology & Botany for Engineers | scaffold | QAZ-U04, QAZ-U06, QAZ-U23 |
| [QAZ-U25](../operator/units/QAZ-U25.md) | Legacy Capstone & Research Apprenticeship | scaffold | QAZ-U07, QAZ-U22, QAZ-U23, QAZ-U24 |

## 2. What is actually complete

- **26 unit pages** exist with scope, topics, prerequisite edges and a safety boundary.
- **Units 00–02** are full 13-part packs with worked examples, laboratories,
  assignments, acceptance tests (including failure paths), troubleshooting,
  mentor logs, bibliography and archive instructions.
- **47 typed edges** exist: hard prerequisites that block and soft prerequisites
  that only advise.
- **Validation** rejects a missing unit, a broken prerequisite, a cycle, an
  unlabeled full unit, a full unit with a missing section heading, and a scaffold
  that claims a full 13-part pack.

## 3. What is not complete

Units 03–25 are **scaffolds**. They are not taught content. Each page carries an
authoring checklist and stays a scaffold until it has a full pack, a laboratory,
an acceptance test with a failure path, sources and subject review. Do not
describe the operator curriculum as fully authored.

## 4. Commands

```bash
python -m qaz_academy operator --check
python -m qaz_academy operator
python -m qaz_academy operator --unit QAZ-U00 --full
python -m qaz_academy operator --json
```

## 5. Source basis

- QAZ 3.0 Master Plan 26-unit computing map, preserved in the QAZ charter archive.
- QAZ Academy v2.3 source-derived programming units 00–16 pack for the substance
  of Units 00–02; rewritten to the academy 13-part standard with the authorization
  gate, lab constraints and evidence rules made explicit.

## 6. Related roadmap items

Implements the authored shape of QA-030, QA-031, QA-032, QA-033 and QA-035 for
the operator overlay. QA-034 (duplicate-topic detector) and QA-036 ("what is not
taught" page) remain open.
