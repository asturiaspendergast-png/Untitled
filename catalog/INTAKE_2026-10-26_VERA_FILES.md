# Intake — the 2026-10-26 Drive drop

**Read:** 2026-10-26. **Source:** `asturiaspendergast@gmail.com` (`googledrive_tarau-torous`).

Three folders appeared at Drive root:

| Folder | ID | State when read |
|---|---|---|
| `Vera files` | `1shRbmWQeLj_miYTUvBMnKJque-SLUP9z` | ~100 flat entries, mostly duplicated (`(2)` copies), six zips |
| `Random find` | `1dzebMHpVAHdhV4jTW_z6BkzFRy4yTkoF` | **empty** |
| `Random find` | `1kMqmbHxvZ22chqyjPjxco5Obnvxs1lY` | **empty** |

The two `Random find` folders list no children through the Drive API. They are either
empty or still uploading; nothing can be said about their contents yet.

---

## 1. What the big zip actually is

`incomplete sorting of Vera.zip` (8,207,662 B) expands to **8,951 files, 21.3 MB**:

| Directory | Files | | Extension | Files |
|---|---|---|---|---|
| `Database/` | 3,430 | | `.py` | 7,600 |
| `Uncategorized/` | 2,380 | | `.cpp` | 865 |
| `SensorProcessing/` | 1,985 | | `.rb` | 335 |
| `Logging/` | 825 | | `.html` | 142 |
| `MachineLearning/` | 222 | | `.txt` | 1 |
| `Networking/` | 95 | | | |
| `WebScraping/` | 5 | | | |
| `Text_Blocks/` | 0 | | | |

Names follow `<Category>_<5 digits>.<ext>`. Only **one** file in the whole archive has
`vera`, `qaz`, `brain` or `memory` in its name.

It is **generated filler, not the original source**. The evidence is direct:

- `Database/Database_71757.py` opens with the line `python` — a paste artefact, not a
  Python construct — before the imports.
- A file named `MachineLearning_10166.cpp` contains an HTML page (the "Bubblegum
  Cyberpunk RPG" start screen).
- Every sampled file is short, self-contained boilerplate about queues, logs or sensors,
  with no imports of anything in this workspace.

**Decision: not imported.** 21 MB of machine-generated filler would bury the real tree.
It stays in Drive; this note is the record that it was opened and judged.

## 2. What was worth keeping

Nine hand-written files were pulled out and kept at `intake/vera_files/` (Drive is still
the source of truth):

| File | Lines | What it is |
|---|---|---|
| `TOODO.txt` | 97 | **The owner's own roadmap** — see §3 |
| `vera long script.txt` | 1,414 | `Vera_Bishop_AI/Memory/*` modules: `MemoryIndexingSystem`, `MemoryCompressionManager`, genetic-memory migration, self-test harness |
| `TerminalEmulator.py` | 563 | Terminal with `DarwinGodel` and `CodeVariant` classes, hardware detection — **reference for StitchRIP** |
| `offline_ai_sandbox_evolved.py` | 921 | Storage-profile manager: detects free space, picks Minimal / Standard / Full, OTG detection |
| `offline_ai_sandbox.py` | 368 | The earlier version of the same |
| `vera_bash` | 886 | Early shell prototype; the same function is defined three times in it |
| `mood_gen` | 826 | Mood-driven response prototype, voice synthesis — also internally duplicated |
| `vera_bishop_ai` | 356 | Earliest prototype; begins with a stray `python` line |
| `TGGB.py` | 537 | *Terminal Girl Goes Bonkers* 2D game (pygame) — not core |

The duplicates matter: `vera_bash`, `mood_gen` and `vera_bishop_ai` each contain several
generations of the same function pasted end to end. They are a record of iterations, not
a library, and nothing in them should be lifted as-is.

## 3. The one document that changes anything

`TOODO.txt` is a design brief for the layered memory that the current tree implements.
In the owner's words, the plan was:

- **STM → WM → LTM**, with working memory as the layer that holds recent self-prompts and
  does the pattern comparison.
- **Genetic memory**: compress on a threshold (five similar observations), summarise with
  timestamps and frequency, then migrate the summaries to external storage and retrieve
  them later.
- **Self-prompting engine**: internal questions triggered by repeated or significant
  observations, with probabilistic triggers for "unique" or "emotionally significant" tags.
- A **Python ↔ C++ bridge** so short-term processing and long-term storage can update each
  other in place.
- Quantum circuits, explicitly marked experimental, for decision optimisation.
- A C++/Qt application with `nlp_processor`, `ml_model`, `gui`, and a `backdoor.cpp`
  that "invokes the Python backdoor server".

This is useful for one reason: it dates the layered-memory design to a document written
**before** the current `vera_bishop` package existed, and the current package carries the
same shape — bounded working memory, explicit eviction, consolidation into the codex on
eviction. That is lineage, and it is worth keeping on record.

Two cautions, stated plainly:

1. **`backdoor.cpp` should not be revived.** A server that executes commands for a model,
   in a design from 2024, is the single most dangerous idea in this folder.
2. The quantum item was marked experimental by its author and remains that. Nothing in
   the current tree needs it, and adding it would be a demonstration, not a capability.

## 4. What this does not change

Nothing here is a missing module of the current build. The gaps the workspace already
records — no inference runtime, no embeddings, vision not started, module 102's original
only ever recovered in repaired form — are not addressed by this drop. The dump is
generated, the prototypes are superseded, and the one real document is a design brief for
something already built.

Where this *does* help: `TOODO.txt` supports the originality claim in the record (the
layered memory predates the later systems it resembles), and `TerminalEmulator.py` is a
usable reference for StitchRIP's rewrite, since it is the same author solving the same
terminal problem a generation earlier.
