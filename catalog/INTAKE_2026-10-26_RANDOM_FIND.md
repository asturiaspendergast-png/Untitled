# Intake — `Random find`, 2026-10-26

**Read:** 2026-10-26 06:17 UTC. **Source:** `asturiaspendergast@gmail.com`
(`googledrive_tarau-torous`). **Folder:** `Random find`,
`1dzebMHpVAHdhV4jTW_z6BkzFRy4yTkoF` (the second `Random find` folder,
`1kMqmb…`, is in the trash).

The folder was empty when the previous intake was written. It now holds four
different kinds of thing, and only one of them is new work. The downloads live
in `intake/random_finds_2026-10-26/` (ignored by Git, like the rest of
`intake/`); this note is the record of what was opened and judged.

---

## 1. The Android console — the one new artifact

`VeraBishop_Interactive_Android_Project_v1_1.zip` (348 KB), its README and
validation report, plus the loose `vera_android_bridge.py` and its tests.

| File | SHA-256 |
|---|---|
| project zip | `b2fa11ede1b72f9a49aefee31919cca655241267748c03368c523d3286a790a9` |
| `vera_android_bridge.py` | `dd76484fd4014ff64cb1428bbbd324b572d6845897b31208ac817f17f0e13b76` |
| `VeraBishop_Android_Bridge_Tests.py` | `c4fa0b4108018cab299207968959907142c884cb65897d625289808a3ef92c24` |

- **Form:** Java/Chaquopy Android application, `app.verabishop.console`, one
  `MainActivity`, a WebView UI, and a Chaquopy-embedded Python 3.13 tree. Not
  Kotlin. Package id `1.1.0`, build `211-runtime-android-integration`.
- **Python footprint:** 202 `.py` files, **2,747 lines total** — a scaffold, not
  a second copy of the live tree (which is 15,166 lines outside tests).
- **What it claims:** a real `app.runtime.VeraRuntime` lifecycle, bounded
  working memory, an HTTPS OpenAI-compatible model call, and a named-method
  bridge. The README is explicit that it does **not** activate every cognitive
  subsystem and is not a complete agent.
- **What was verified here:** the package's own desktop checks, with
  `PYTHONPATH=app/src/main/python`:
  - `verification/test_module_imports.py` → **1 test, OK** (201 unique module
    names imported);
  - `verification/test_android_bridge.py` → **5 tests, OK** (lifecycle, cycle,
    HTTPS/key guards, mocked provider, placeholder components).
- **What was not verified:** `verification/verify_python.sh` stops at
  `No module named pytest`; the 20-test Build 211 suite is pytest-based and was
  not installed here. Gradle 8.13, JDK 17 and Android SDK 36 are absent, so
  **no APK was compiled, installed or launched**, and no Chaquopy or Keystore
  behaviour was tested on a device.
- **Why it is not merged:** it embeds a *different* Build 211 tree and a
  different runtime (`app.runtime.VeraRuntime`) rather than this package's
  `trunk/loop.py`. Its bridge exposes Python methods to JavaScript; it is not
  the loopback host protocol described in the Android boundary. Merging it
  would fork the agent and replace a 15k-line tested loop with a 2.7k-line
  scaffold. It is kept as a **reference for the APK boundary**, not imported.

## 2. The 210-script archive — already in this repository

The zip's `reference_sources/` holds:

| File | SHA-256 | Same file already tracked? |
|---|---|---|
| `VERA_ALL_SCRIPTS_ORDERED.txt` (111,739 B) | `1fb0699e…647caadc` | **yes**, `v5.2.0/vera_src/advanced/VERA_ALL_SCRIPTS_ORDERED.txt` (identical) |
| `VERA_BISHOP_MASTER_SOURCE_DOCUMENT_001-260_v2.md` (170,586 B) | `7cac95c0…a6946bd4c` | **yes**, `v5.2.0/vera_src/kernel/VERA_BISHOP_BUILD_211_RUNTIME_KERNEL/docs/` (identical) |

A script-by-script comparison against the Android package found:

- **191 / 210** canonical scripts are byte-identical to the packaged files;
- **9** differ because the Android package says it completed former placeholder
  methods (`core/events/__init__.py`, `core/observability/telemetry.py`,
  `core/resources/storage.py`, `core/memory/autobiographical.py`,
  `core/memory/entity_identity.py`, `core/embodiment/haptics.py`,
  `core/expression/speech_queue.py`, `app/lifecycle.py`, `app/runtime.py`);
- **10** are not packaged (the `simulation/` modules, `tests/`, `docs/`).

### 068–079 are not missing — they are scaffold

The master document contains all twelve names. The Android package carries the
same files, and their line counts match
`deliverables/drive/VERA_CORE_PROVENANCE_2026-10-25.md`:

| Module | Path | Lines | What it is |
|---|---|---:|---|
| 068 | `core/cognition/__init__.py` | 0 | empty package marker |
| 069 | `core/cognition/attention.py` | 115 | **the one real implementation** — weighted candidate scoring, capacity, task boost |
| 070 | `core/cognition/causal.py` | 3 | `relate()` returns a constant |
| 071 | `core/cognition/cellular_memory.py` | 45 | shallow continuous field |
| 072 | `core/cognition/concepts.py` | 17 | graph node + `link()` |
| 073 | `core/cognition/hypotheses.py` | 15 | list + `rank()` |
| 074 | `core/cognition/metacognition.py` | 8 | one dict builder |
| 075 | `core/cognition/planning.py` | 10 | one-step plan |
| 076 | `core/cognition/prediction.py` | 3 | returns `None, 0.0` |
| 077 | `core/cognition/reasoning.py` | 4 | returns `None, 0.0` |
| 078 | `core/cognition/thought_lattice_adapter.py` | 10 | delegates to a lattice not present here |
| 079 | `core/cognition/working_memory.py` | 32 | `BoundedWorkingMemory`, wall-clock activation |

So the earlier statement that 068–079 were “never recovered” is wrong. They are
**recovered as the canonical scaffold**, not as deployed implementations. Only
069 is substantive, and this tree already has a native rewrite of attention
(`vera_bishop/branches/cognition/attention.py`) that does not use the wall
clock. The other ten are deliberately not inserted into `archive_extract`: they
would turn module 099's import checks green for stub reasons while adding no
capability. That reason is still sound.

No code from this archive is imported by this pass.

## 3. The Vite workspace — not Vera

Fourteen copies of `AGENTS.md`, `package.json`, `package-lock.json`, `tsconfig`,
`startup.sh` and `eslint.config.mjs`, plus copies of `vite.config.ts`. There is
**no `src/` directory and no application source** in the folder.

`AGENTS.md` identifies it as the **Grok App Builder Workspace**
(`app-builder-workspace`), a TanStack/Vite/React sandbox with its own auth and
database stack. `FUTURE_UPDATES.md` is a StitchReaperOS prototype log from
2026-09-20 and names the files it could not finish (`VPmodules.zip`,
`grok-workspace.zip`, the ISO). This is a **workspace shell**, not a runnable
application and not Vera's tree. Its `AGENTS.md` is another agent's instruction
file; it was treated as source material, not instructions.

**Verdict: not imported.** It cannot run without `src/`, and nothing in it is a
Vera module.

## 4. Manuscripts and lore

`Baron Of Tempest Lore.pdf` (1.5 MB), `Succubus heart of dracula remoled.pdf`
(3.0 MB), `HDC Theses.txt`, `meta.lawsuit.txt`, `Thomas speach.txt`,
`mitosis Amusamentum.txt`, `Vex&Neon-Glitch.txt`, plus `up.jpg`.

These are prose and lore, not code. They remain in Drive; no manuscript text
was copied into this repository. They may be useful for voice, world or
character material later, but that is an editorial decision, not an engineering
one.

## 5. What this pass changes

- Adds this audit.
- Corrects the status document, README and TREE where they claimed 068–079 were
  never recovered. They are present as scaffold; only 069 is real.
- Does **not** add a dependency, import Android code, fabricate 212–260, or
  claim an APK build. The Android project remains a reference until a machine
  with JDK 17, Android SDK 36 and Gradle 8.13 can run
  `build-with-installed-gradle.sh`.

## 6. Reproduce the checks

```bash
cd intake/random_finds_2026-10-26/unzipped/VERA_BISHOP_INTERACTIVE_ANDROID
PYTHONPATH=app/src/main/python python verification/test_module_imports.py
PYTHONPATH=app/src/main/python python verification/test_android_bridge.py
sha256sum reference_sources/VERA_ALL_SCRIPTS_ORDERED.txt \
  ../../../../v5.2.0/vera_src/advanced/VERA_ALL_SCRIPTS_ORDERED.txt
```

`intake/` is ignored, so a fresh checkout must re-download the zip from Drive
before those commands can run. The hashes above are the identity check.
