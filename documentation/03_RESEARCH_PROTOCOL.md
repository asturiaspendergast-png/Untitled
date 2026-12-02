# 03 — Research protocol (self-instructions)

This file is written for the next agent or person who touches a roadmap item. It is
not advice. It is the procedure. **Research is part of the work, not a preamble to it.**

The failure this prevents: a plan that confidently names a version, a licence or a
protocol from memory, and is wrong six weeks later.

---

## 1. When research is mandatory

Research **before** writing code, a package list, a version pin or a decision when the
item touches any of these:

| Trigger | Examples in this project |
|---|---|
| A distribution or OS release | Debian point release, Ubuntu LTS, Fedora, Android API |
| A package or library version | Calamares, live-build, GNOME, Plasma, Hyprland, UE5 |
| A licence or redistribution term | Unreal licence, asset pack, fonts, dictionary data |
| A protocol or file format | Wayland, ConPTY, ANSI/VT, GLB/glTF, session JSON lines |
| Hardware or firmware | UEFI, Secure Boot, GPU drivers, Wi-Fi chipsets |
| A security or signing mechanism | LUKS, signed repos, APK signing, code signing |
| A standard or curriculum claim | mastery models, assessment validity, citations |
| Anything a user will act on | install instructions, commands, recovery steps |

Research is **not** required to restate this repository’s own code, tests or
previous evidence. Read the file instead.

---

## 2. Source hierarchy

Use the highest available source. Never promote a lower one to settle a fact.

| Rank | Source | Use for |
|---|---|---|
| 1 | The project’s own code, tests, build logs, artifacts | what this repository does |
| 2 | Vendor release notes, official documentation, man pages, package trackers | versions, flags, behaviour |
| 3 | Standards bodies and specifications (IETF, W3C, freedesktop, Khronos) | protocols, formats |
| 4 | Distribution package pages and build logs | exact package versions |
| 5 | Reputable secondary press with dates and named versions | context only |
| 6 | Forums, Q&A, blog posts | leads, never final proof |

**Banned as sole proof:** undated blog posts, “latest version” pages without a
number, memory, generated summaries, and any page that does not name the version it
discusses.

---

## 3. The six-step loop

1. **State the question as a fact to be settled.**
   Bad: “look into Calamares.” Good: “Which Calamares version ships in Debian 13.8,
   and does 3.4.x change the config schema?”
2. **Scope it.** Name the project, version, host and date. One question per search.
3. **Go to primary sources.** Release notes, package pages, changelogs, specs.
4. **Corroborate.** Two independent primary sources for any number that will be
   written into a plan. One source is a lead, not a fact.
5. **Record** in the volume’s `*_RESEARCH.md` ledger with URL, access date, version
   and the sentence it supports.
6. **Decide or mark the gap.** If the sources disagree or stop short, write
   `OPEN` with what is missing. Never fill the gap with a guess.

**Budget:** 45 minutes or 5 sources per question, whichever comes first. Hitting
either is a signal to record the gap and move on, not to keep browsing.

---

## 4. Citation format

Every researched claim in this set uses one line:

```text
<claim>. Source: <URL> (accessed YYYY-MM-DD; states <version/date>).
```

Example:

```text
Debian 13.8 was released 2026-11-21. Source: https://www.debian.org/releases/trixie/
(accessed 2026-11-26; states “Debian 13.8 was released on November 21st, 2026”).
```

For a claim with two sources, list both. For a claim that is inference, write
`Inference:` before it and name the facts it rests on.

---

## 5. Freshness rules

| Topic | Recheck | Why |
|---|---|---|
| Distro point releases | 30 days | security and installer fixes |
| Browser/Chromium behaviour | 30 days | test harness depends on it |
| UE5 / Godot versions | 90 days | engine APIs move |
| Android API and signing | 90 days | store and device policy |
| Calamares / live-build | 90 days | installer schema |
| Licences | every new asset | terms can differ per pack |
| Curriculum sources | 180 days | citations decay |
| Hardware support | per release | kernel and firmware |

A plan item that depends on a stale fact is **blocked for recheck**, not silently
kept.

---

## 6. Fact, inference, opinion

Label every non-obvious statement:

- **Fact** — sourced, versioned, dated.
- **Inference** — derived from named facts; say which.
- **Opinion** — a design preference; say so and name the trade-off.
- **Open** — unknown; say what would settle it.

A roadmap may contain opinions. It may not present them as facts.

---

## 7. Stop conditions

Stop researching and write when any is true:

1. Two independent primary sources agree on the number or behaviour.
2. The official documentation states the answer for the exact version in use.
3. The budget is spent. Record `OPEN`, what was checked, and what remains.
4. The question turns out not to affect the item. Say so and drop it.

Do **not** stop because the first page looked plausible.

---

## 8. Writing rules (no bloat)

The user asked for concise, no bloated clarification. Apply these to every volume:

1. One claim per sentence. No warm-up paragraphs.
2. Tables for comparisons; prose only for reasoning that a table cannot carry.
3. No restating the request, the heading, or the previous paragraph.
4. No “it is important to note”. State the thing.
5. Every checklist row: **ID · action · exit test**. Nothing else.
6. Every decision: **date · decision · reason · reversal condition**.
7. Delete a sentence if removing it changes nothing.
8. Prefer a number, a path or a command over an adjective.

---

## 9. Research brief template

Copy this into the volume’s research file before starting:

```markdown
### R-<VOL>-<NN> — <question as a fact to settle>

- **Why it matters:** <item IDs it unblocks>
- **Scope:** <project, version, host, date>
- **Primary sources checked:**
  - <URL> — accessed YYYY-MM-DD — states <fact>
  - <URL> — accessed YYYY-MM-DD — states <fact>
- **Finding:** <one paragraph, version-pinned>
- **Confidence:** fact / inference / open
- **Effect on plan:** <item added, changed, blocked or dropped>
- **Recheck by:** YYYY-MM-DD
```

---

## 10. Per-volume research queues

The questions already known to matter are listed here. Work them in order; add new
ones with the next free ID.

| Volume | Research file | First question |
|---|---|---|
| V01 OS | [`V01.07`](volumes/V01_OPERATING_SYSTEMS/V01.07_RESEARCH.md) | Debian 13 Calamares vs upstream 3.4.x schema |
| V02 Shell/front end | [`V02.02`](volumes/V02_SHELL_SESSION_FRONTEND/V02.02_RESEARCH.md) | UE5 Slate text input and terminal rendering path |
| V03 Vera | [`V03.02`](volumes/V03_VERA_BISHOP/V03.02_RESEARCH.md) | local export/forget patterns with provenance |
| V04 QAZ | [`V04.02`](volumes/V04_QAZ_ACADEMY/V04.02_RESEARCH.md) | assessment validity and mastery evidence |
| V05 Persona/Math/Gem | [`V05.02`](volumes/V05_PERSONA_MATH_GEM/V05.02_RESEARCH.md) | CAS/library choice for the math bridge |
| V06 Art/assets | [`V06.02`](volumes/V06_ART_AND_ASSETS/V06.02_RESEARCH.md) | UE5 skeletal mesh import and retarget limits |
| V07 Corpus/data | [`V07.02`](volumes/V07_CORPUS_AND_DATA/V07.02_RESEARCH.md) | dictionary provenance and licence |
| V08 Infra/release | [`V08.02`](volumes/V08_INFRA_RELEASE_DOCS/V08.02_RESEARCH.md) | reproducible Debian derivative builds |

---

## 11. Applying a finding

1. Add or update the ledger row.
2. If it changes a decision, add an entry to [`05_DECISIONS.md`](05_DECISIONS.md).
3. If it changes work, edit the roadmap row and its exit test.
4. If it changes scope, update [`00_MASTER_PLAN.md`](00_MASTER_PLAN.md) §3 and the
   change log.
5. Run `python3 documentation/tools/check_plan.py`.

A finding that is not applied is a bookmark, not research.

---

## 12. Cross-cutting research board (2026-11-26)

These questions span volumes. Start the brief here, then move the finished finding
into the named volume ledger. None is settled by memory or by this document.

| ID | Question to settle | Lands in | Recheck |
|---|---|---|---|
| R-X-01 | What changed in Debian 13.8 that affects live-build, Calamares or the three sessions? | `V01.07` | 30 days |
| R-X-02 | Does Calamares 3.3.14 still install offline on BIOS and UEFI with current 13.8 packages? | `V01.07` | before each build |
| R-X-03 | Which exact Hyprland version resolves from `trixie-backports` today? | `V01.07` | 30 days |
| R-X-04 | What is the supported Secure Boot signing path for a Debian derivative? | `V01.07` | 90 days |
| R-X-05 | Does Debian’s Calamares sequence support LUKS and LVM without a custom module? | `V01.07` | 90 days |
| R-X-06 | How accessible is Calamares with Orca, and what is still missing? | `V01.07` | 90 days |
| R-X-07 | What is the smallest reliable reproducibility check for a live-build ISO? | `V01.07`, `V08.02` | 90 days |
| R-X-08 | Which UE5 version and licence apply to the host that will compile the Slate client? | `V02.02`, `V06.02` | 90 days |
| R-X-09 | What are the current Android targetSdk, APK-signing and storage rules? | `V01.07` | 90 days |
| R-X-10 | Which dictionary, QAZ and art sources have redistribution terms compatible with the payload? | `V04.02`, `V06.02`, `V07.02` | per asset |

**Rule:** one question per row, two primary sources or `OPEN`, URL and access date in
the ledger, then change the roadmap. A finding that only edits prose is not applied.

---

## 13. Workstream research self-instructions

For every row below: read the named repo files first; use
[`03_RESEARCH_PROTOCOL`](03_RESEARCH_PROTOCOL.md); require two primary sources or
record `OPEN`; write the URL, access date and version into the volume’s research
ledger; then change the roadmap, not just the prose.

| Topic | Read first | Self-instruction |
|---|---|---|
| Linux base and installer | `V01.01`, `V01.07`, `linux/config/auto/config`, package lists | Verify the Debian point release, Calamares and live-build against Debian package pages and release notes; recheck at 30/90 days; if a package name or schema changes, update the package list and D-003 before building. |
| Linux boot and hardware | `V01.02` L2/L3/L7, `linux/docs/06_SMOKE_TEST.md` | Verify kernel, firmware, UEFI/Secure Boot, QEMU and OVMF against Debian and upstream documentation; a hardware claim needs a named machine, serial log and screenshot, never a VM alone. |
| Linux packaging and release | `V01.02` L6/L8, `V08.03`, `linux/docs/04_BUILD_AND_TEST.md` | Verify Debian packaging policy, apt repository signing and reproducible-build guidance from Debian sources; run two builds and compare payload hashes before any release claim. |
| Windows | `V01.04`, `01_PROJECT_REGISTER` OS-WINDOWS | Verify the current ConPTY API, MSIX/Authenticode path and Windows 11 requirements on Microsoft primary docs; no WSL shortcut and no start before Linux release. |
| Android | `V01.09`, `android_host/README.md`, `protocol/CONTRACT.md` | Verify current targetSdk, APK signing and storage rules on Android/AOSP primary docs; keep the host read-only until A02/A07 is decided; a device claim needs a named handset. |
| Shell, session and terminal | `V02.00`, `06_CONTRACTS_AND_RISKS` §1, `ue5/tests/fixtures/terminal_frame_v1.json` | Verify PTY, Wayland and ConPTY behaviour against specs and the Python source; keep one wire contract; bump the fixture and both clients together. |
| Vera, QAZ and mathematics | `V03.00`, `V04.00`, `V05.00`, their research ledgers | Verify pedagogy, assessment validity, CAS/library licensing and local code behaviour from primary sources; no mastery claim without an artifact, no “integrated” claim for an unwired engine. |
| Art and UE5 | `V06.00`, `ue5/README.md`, `ue5/ASSET_PIPELINE.md` | Verify the UE5 version/licence, glTF/GLB import and Blender path on Epic and Khronos primary docs; an asset claim needs an import log, material counts and a render. |
| Corpus and data | `V07.00`, `catalog/00_MASTER_INDEX.md`, `dictionary_pack` | Verify licences and provenance at the source; treat Drive/Notion as internal evidence, not external truth; do not call a size match a hash match. |
| Infrastructure and docs | `V08.00`, this folder, `docs/build_all.py` | Verify CI and generator behaviour against the repo first; a green CI claim needs a run URL/log; run `check_plan.py` and the generator `--check` before claiming docs are current. |

