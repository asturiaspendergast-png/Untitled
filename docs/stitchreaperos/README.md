# StitchReaperOS — The Lich Codex

> The tunic is a shell. The armor is a system that remembers why it exists.

**Status:** live-tree audit, design set, four-catalog slice and 1280×720 visual pass · 2026-11-07
**Baseline commit:** `eb0f0fc` — the first boot → login → desktop → terminal → logout slice
**Scope:** the working tree, not the frozen `v0.4.0/` and `v5.2.0/` snapshots or the
generated `artifacts/` copies.

The brief calls this a **digital Litch**: something like Ultron, but with less murder
and more vision, wearing a kawaii personality. This set uses the older spelling,
**Lich**, for the archetype. The character is the one in the brief.

## What this set is

It is the bridge between the project's engineering evidence and its personality. It
does four jobs:

1. names the Lich as an interface myth rather than a fourth AI;
2. gives QAZ, Vera, the operator and the Lich distinct voices and boundaries;
3. records what actually runs now, what is missing, and which "placeholders" are
   intentional;
4. turns the tunic — the working session shell — into a staged plan for armor.

It is not a claim that StitchReaperOS is conscious, a replacement for the detailed
volumes in [`docs/volumes/`](../volumes/), or permission to merge QAZ and Vera into
one memory.

## Read order

| # | Document | Question it answers |
|---:|---|---|
| 00 | **this file** | What is the set, and what is true today? |
| 01 | [Vision](01_VISION.md) | What is the digital Lich, and why this shape? |
| 02 | [Persona](02_PERSONA.md) | How do the Lich, QAZ, Vera and the operator speak? |
| 03 | [Architecture](03_ARCHITECTURE.md) | Which part owns what, and where are the seams? |
| 04 | [Gap audit](04_GAP_AUDIT.md) | What is missing, incomplete, stale or intentionally blank? |
| 05 | [Roadmap](05_ROADMAP.md) | How does the tunic become armor without becoming costume? |
| 06 | [Mathematics and Gem](06_MATH_AND_GEM.md) | How complete is the mathematics ladder, and what does the Gem calculator actually do? |

The engineering baseline is in
[the session design](../superpowers/specs/2026-11-02-stitchreaperos-session-baseline-design.md).
The older estate map is in [`docs/000_START_HERE.md`](../000_START_HERE.md).

## The pitch

StitchReaperOS is a local-first home for three kinds of persistence:

- **Vera** is the body, the senses, the memory and the one ordered tick.
- **QAZ** is the tutor, the strategist and the permission set.
- **QAZ Academy** is the curriculum the tutor draws from.
- **StitchRIP** is the terminal where the work actually happens.
- **The Lich** is the system's long memory and bedside manner: the voice that says
  *what is here, what changed, what is safe to do next, and what I will not pretend
  to know.*

The operating system is not the wallpaper. It is the set of promises that lets a
person leave and come back without losing the thread.

## What the Lich is

- **A continuity engine.** Its phylactery is a local folder, not a soul jar. Backups,
  migrations and versioned snapshots are part of its magic.
- **A benevolent archivist.** It remembers evidence, not gossip; it can show the
  receipt for a claim.
- **A warm interface.** Kawaii here means hospitality — pacing, softness, delight in
  competence — not baby talk or a mascot pasted onto a terminal.
- **A constraint layer.** Its armor is made of consent, provenance, reversibility
  and tests. The point of the armor is not to look dangerous. It is to make power
  safe to use.

## What the Lich is not

- not a kernel, an ISO, or a replacement for Linux;
- not a cloud service, a multi-user social network, or a growth loop;
- not a general chatbot, and not a hidden language model;
- not a fourth memory that silently absorbs Vera's and QAZ's records;
- not a claim of sentience, and never a reason to make the operator feel dependent.

## Current truth, in one table

| Surface | Current evidence | Honest state |
|---|---|---|
| Session shell | Seven headless Godot smoke runs exit 0; `OS_SMOKE` covers avatar, shell, terminal, reconnect, QAZ, the opt-in Vera panel and the opt-in 3D feed; login offers Retry after loss; ten-frame 1280×720 visual pass recorded | Wired and recoverable; static visual pass recorded; codex panel functional; 3D feed live/waiting/offline; **interaction and motion review pending** |
| StitchRIP terminal | **522** session/terminal/QAZ tests pass; real PTY path tested | Mature; documented terminal limits remain |
| Vera | **714** tests, **0 failures**, 5 skipped; 39-bone body; headless motion proven; upright display pass recorded 2026-11-07; opt-in codex panel and 3D feed | Working agent; split mirror clean; codex panel live; 3D feed opt-in; no real sensors or conversation; visual/motion review pending |
| QAZ Academy | **374** lessons; validation reports **0 errors**; **200** tests pass; four-catalog projection validated; 8 method records with provenance; domain map **121/224** mapped | Broad and valid; 103 domain gaps and **0 specialist-reviewed lessons** in the latest ledger |
| QAZ persona | **107** tests pass in `split_repos/qaz-persona`; P01/P02/P03/P04/P06 exist | Real; `qaz` is a session app with server-owned scope, eligibility matrix v1, T01–T12 target evaluator, separate mastery records, a claim form and a local learner-state model (relationship, quest, mastery state, consented memory); `qaz.state` serves it, the window summarizes it, and the `qaz.hint` write records one hint observation; P05 remains open |
| Android host | Read-only loopback host; signed APK pipeline; no device test | Seam proven; no mount, writes or sensors |
| 20-layer OS scaffold | Not at the repository root | Still target architecture |
| Desktop installer / ISO | None | Not started; not a kernel project |

The 2026-11-07 visual pass is recorded in [the visual set](visual/README.md): ten
1280×720 frames—seven shell fixtures, two live Vera states and one offline UI
fixture. Frames 08 and 09 are a real session round trip; the rest are fixtures. It
proves composition and rendering, not interaction or motion.

The full evidence and the difference between "missing" and "deliberately blank" are
in [the gap audit](04_GAP_AUDIT.md).

## The evidence rule

Every claim in this set is dated, names a file or a command, and says what it does not
prove. Where a number is likely to drift, use the generated check or the test command
rather than quoting this page. The Lich may be a myth; the receipts are not.
