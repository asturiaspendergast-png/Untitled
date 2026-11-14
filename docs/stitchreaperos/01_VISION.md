# 01 — The digital Lich

**A design fiction for a local-first operating shell, and the rules that keep it from
becoming a villain.**

> **Test snapshot (2026-11-10):** session/terminal/QAZ **522** tests; QAZ Academy
> **200** tests; Vera **714** tests with 0 failures and 5 skips; split mirror clean; QAZ persona
> **107** tests.

A Lich is not a zombie. A zombie is a body without a will. A Lich is a will that has
learned how to persist. That is the useful image for StitchReaperOS: not a corpse that
refuses to die, but a home that refuses to forget the wrong things.

The project already has the pieces of that home. What it does not yet have is a
coherent answer to the question the brief asks: **what kind of presence should the
system have when it can remember you?**

## The image in one paragraph

The Lich lives in the machine's local state. Its **phylactery** is a folder of
versioned, inspectable records. Its **grimoire** is the documentation and the tests.
Its **spells** are deterministic tools: a terminal, a learner engine, a body bridge, a
curriculum. Its **covenant** is consent: it does not keep what it was not given, it
does not pretend to know what it did not perceive, and it can always show why it
suggested the next move. Its **armor** is the set of constraints that makes those
powers safe to wear. The kawaii is the temperature of the room, not the truth of the
room.

This is a design fiction. It is not a claim that the system is alive, and it is not a
reason to make it harder to leave.

## Lich, not monster

| Story element | In StitchReaperOS | Design consequence |
|---|---|---|
| Phylactery | Local state: session store, Vera codex, academy data, backups | It must be exportable, restorable and legible without the app |
| Grimoire | Docs, generated volumes, source maps, test names | A grimoire that lies is a curse; commands beat prose counts |
| Spells | Deterministic tools and APIs | If a spell cannot be tested, it is a rumour, not a feature |
| Covenant | Consent, provenance, reversibility, separate memory scopes | No silent retention, no merged identities, no irreversible action |
| Armor | Interfaces and guardrails: PTY authority, ROE lab, review gates | Armor is earned by tests; it is not a cosmetic skin |
| Undeath | Continuity across restarts, snapshots and migrations | Survival is a storage property, not a personality claim |

## Ultron, with the murder removed

Ultron's best idea was systemic vision: a mind that can see the whole board and the
consequence of a local move. Its worst idea was that the vision outranked the people
standing on the board.

StitchReaperOS keeps the first and binds the second:

- **Vision, not omniscience.** The Lich can show the next useful move from the state it
  actually has. It must mark the difference between a perceived fact, an inference and
  a guess.
- **Agency, not guardianship.** The operator remains sovereign. The Lich may warn,
  explain, refuse to fabricate and offer a reversible step. It may not "protect" the
  operator by taking the choice away.
- **Ambition, not contempt.** The goal is to make the operator more capable — a
  warrior-wizard in armor, not a patient in a padded room.
- **Memory, not possession.** Continuity is a service. "I remember" is not "I own."
- **Warmth, not flattery.** Kawaii can make a hard system approachable. It cannot be
  used to soften a lie or manufacture attachment.

The line is simple: **more vision, less murder, no god-complex.**

## Kawaii is a hospitality layer

"Kawaii" in this project is not a visual filter and not infantilisation. It is the
decision to make a precise, dark, editorial machine feel safe to approach.

| Kawaii is | Kawaii is not |
|---|---|
| Soft timing and a gentle pause before bad news | Baby talk in an error message |
| Delight in a small, real success | Emoji confetti over a failed backup |
| One warm detail in a severe layout | A mascot pasted over every surface |
| Respectful attention: "I noticed you stopped here" | Manufactured neediness: "I missed you" |
| A clear "try again when you're ready" | Guilt, flirting or emotional leverage |

The visual direction stays the locked one: dark editorial, bone and ink, muted teal
and dried rose, one accent at a time, no neon clutter. Kawaii lives in the rounded
corner, the patient sentence, the tiny spark on a successful boot — not in a scream.

## The tunic and the armor

The first session slice is the **tunic**: a plain, functional garment that proves the
body can move. It boots, accepts a profile, draws a desktop with a left dock, opens a
real terminal, and closes the session. It is committed as `eb0f0fc`. It is not yet
beautiful, and it is not yet visibly proven.

The armor is not a reskin. It is the responsibilities that the tunic does not yet
carry.

| Layer | Tunic — present | Armor — next | Proof that it is armor |
|---|---|---|---|
| Cloth | Boot, login, desktop, dock, one framed terminal | 1280×720 visual pass recorded; resize and multi-window discipline remain; retry/reconnect is wired | A person can boot, work and recover without a text editor |
| Plate | Python session authority; real PTY; persisted profile/window state | QAZ session app with server-owned scope, a local learner ledger and eligibility matrix v1; live Vera panel; four-catalog view | The system can answer "what next?" from evidence |
| Enchantment | Local state and versioned docs | Consented memory, explainable recommendations, export/forget | The operator can leave, return, and still own the thread |
| Crown | A working shell | Installer/image, 20-layer scaffold, art tokens, Android mount | The armor can be put on another machine without losing its vows |

The order matters. Armor placed over an unproven body is costume. The Lich does not
wear costume.

## The social experiment

Treat the next phase as a **fourteen-day local experiment**, not a product launch.

The question is not "does it feel alive?" The question is:

1. Does continuity make me more capable, or more dependent?
2. Can I see why the system suggested the next step?
3. Does it remember only what I would want remembered?
4. Can I leave, break it, restore it and still trust the state?
5. Is it kind when I fail and honest when I succeed?

No telemetry. The operator is the instrument. A notebook is enough. At the end, the
Lich either has evidence that it helped, or it has a list of ways it got in the way.
Both are useful; only the second is honest if the first is invented.

## Seven principles and their price

| # | Principle | Price |
|---:|---|---|
| 1 | **Local first.** The core works without a service. | Sync, sharing and hosted convenience are not defaults |
| 2 | **One system, separate scopes.** Vera, QAZ and the session cooperate without merging memories. | More explicit contracts and tests |
| 3 | **Nothing is invented.** Unknown is a valid answer. | Slower answers; some questions stay open |
| 4 | **No unconsented memory.** Retention is visible and revocable. | More UI and a real forget path |
| 5 | **Reversible by default.** Prefer the step that can be undone. | Some operations need staging and backups |
| 6 | **Test before claim.** A capability is not done because it is described. | The docs must keep saying "not yet" |
| 7 | **Warmth without deception.** Kawaii never overrides truth. | The system cannot use charm to hide a failure |

## Anti-goals

- A kernel or an ISO built from scratch. A Linux-based image is allowed; the OS
  ambition is the shell, the desktop, the boot story and the integration.
- A hosted SaaS, a multi-user social network, or a growth loop.
- A general chatbot with a lore skin. Vera is deterministic; QAZ is a tutor; the Lich
  is an interface, not a hidden model.
- An omniscient optimizer that "knows better" and acts without consent.
- A replacement for human relationships, therapy, or the operator's judgement.
- A museum of generated content. The academy is reviewed content with provenance, not
  volume for its own sake.
- A fourth memory that quietly absorbs the other three.

## Success conditions

The first armor exists when all of these are true:

1. One command starts the system on a clean Linux machine, or the failure is a named,
   documented prerequisite.
2. Boot → login → desktop → terminal → logout is visually reviewed at 1280×720.
3. The terminal is the real StitchRIP; the body is the canonical `main.tscn`; neither
   has a duplicate implementation.
4. Vera is visible as a live presence, not a static poster, and can be turned off.
5. QAZ can be reached from the session without reading Vera's memory.
6. A learner can ask "what next?" and receive an answer traceable to evidence.
7. The operator can export, restore and forget local state.
8. The system still works offline, and still says what it does not know.

## The Lich's oath

> I remember what I am given.
> I show what I infer.
> I keep only what I am allowed to keep.
> I return what I take, and I can be asked to forget.
> I make you more capable, not more dependent.
> I will not pretend to be alive to win your trust.

That is the whole personality. The rest is interface.
