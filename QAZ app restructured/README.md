# QAZ app restructured — v1.00

A restructured QAZ suite built around **QAZ Store**: one app catalog, one window shell and one terminal over the store, **Rootless Sword** (the QAZ RPG), **QAZ Academy**, the **Math Generator**, **QAZ AI**, **Vera Bishop AI** and a safe calculator.

The mobile (Android-style) layout and the desktop layout are **the same DOM, the same registry and the same window component**. CSS only moves the navigation rail: on mobile it is a bottom dock, on desktop it is a left rail. Both layouts list the same apps in the same order, so the views cannot drift apart.

This folder is self-contained Python 3 (stdlib only) plus vanilla HTML, CSS and JavaScript. It imports the real project packages in place: `qaz_academy`, `math_engine`, `split_repos/qaz-persona`, and `vera_bishop`.

## Run

```bash
# Web GUI (default host 127.0.0.1, port 8787)
python3 "QAZ app restructured/run.py"
python3 "QAZ app restructured/run.py" --host 0.0.0.0 --port 8787 --state-dir ~/.qaz_store

# Terminal commands without the GUI
python3 "QAZ app restructured/run.py" terminal help
python3 "QAZ app restructured/run.py" terminal "rpg new Aya"
python3 "QAZ app restructured/run.py" terminal "academy search place value"
python3 "QAZ app restructured/run.py" terminal "math gen Algebra easy 2"
python3 "QAZ app restructured/run.py" terminal          # interactive REPL
```

`run.py --help` lists the flags. State (RPG saves and separate persona memory logs) lives in `~/.qaz_store` or in `QAZ_STORE_HOME` when that variable is set.

## Apps in QAZ Store

| Section | App | ID | Terminal |
|---|---|---|---|
| Games | Rootless Sword — A QAZ RPG | `rpg` | `rpg` |
| Learn | QAZ Academy — the full real catalog, read in place | `academy` | `academy` |
| Learn | Math Generator — the real `math_engine` templates | `math` | `math` |
| Build | QAZ Terminal — full command sweep | `terminal` | — |
| Companion | QAZ AI — real `qaz_persona` session | `qaz-ai` | `qaz` |
| Companion | Vera Bishop AI — real `vera_bishop` front, identity and tick loop | `vera-ai` | `vera` |
| Tools | QAZ Calculator — allow-list expression parser | `calculator` | `calc` |

## Rootless Sword

No earlier "Rootless Sword" source was found in the workspace, the QA files, GitHub, Google Drive or Notion. It is therefore built here as an **original QAZ RPG** with that name, in `qaz_app/rpg.py`: five zones (Fallen Gate, Glass Orchard, Hollow Archive, Ember Stair, Rootless Spire), five bosses, three quests, six skills (Blade Strike, Sever, Root Bind, Glass Cut at level 3, Signal Break at level 5, Guard), potions, QAZ shards, levelling, seeded RNG, five save slots and an ending. The terminal (`rpg …`) and the GUI both call this one engine; saves are deterministic JSON files under `<state>/rpg/rootless-sword-slot-N.json`.

## Terminal commands

Type `help` in the terminal or open the QAZ Terminal app. The registry is `COMMAND_TABLE` in `qaz_app/terminal.py` and every entry has a sample that the test suite runs.

| Command | Purpose |
|---|---|
| `help [command]` (`?`) | List every command or show one in detail |
| `clear` (`cls`) | Clear the transcript |
| `version` (`ver`) | Store version 1.00 and wired package versions |
| `status` | Store, persona, RPG, Academy and Math status |
| `store [section]` (`apps`) | List sections and apps |
| `open <app-id>` | Open an app in the unified window |
| `calc <expression>` | Safe arithmetic (`^` works as a power) |
| `qaz <message>` | Talk to QAZ AI through the real session |
| `vera <message>` | Ask Vera Bishop through the real front router |
| `personas` (`ai`) | Both personas, versions and memory scopes |
| `vera-tick [1-20]` | Run the real Vera loop |
| `rpg [subcommand]` | Play Rootless Sword |
| `academy [stats\|tracks\|search\|lesson\|help]` | Use QAZ Academy |
| `math [summary\|list\|gen <subject> [easy\|medium\|hard\|mixed] [count]\|help]` | Use the Math Generator |
| `history` | Recent commands |
| `whoami` | Operator, store and scope names |
| `echo <text>` | Print text back |

The terminal never starts a host shell. The calculator parses with `ast` and an allow-list of operators, constants and functions; it is not `eval()`.

## Personas

- **QAZ AI** is wired to the real `qaz_persona.QazSession` and `ScopePolicy`. Each turn shows the move, reason, citation, allowed/refused state and scope.
- **Vera Bishop AI** is wired to the real `vera_bishop` front router (`Front().handle()`), `vera_bishop.root.identity.IDENTITY`, and the real `build()` + `tick()` loop. Unsupported routes report the real status instead of inventing an answer.
- **Separate memory scopes.** QAZ turns append only to `<state>/personas/qaz-persona_memory.jsonl`; Vera answers and ticks append only to `<state>/personas/vera-bishop_memory.jsonl`. The scope policy blocks cross-scope reads and writes. The personas share the terminal surface, not memory.

Neither persona is re-implemented here and neither is connected to an external LLM by this folder.

## QAZ Academy inside QAZ Store

`qaz_app/academy_app.py` wraps the real `qaz_academy.load_catalog()` in place and never hard-codes counts. The live workspace catalog reports 4 tracks, 121 modules, 374 lessons and 373.2 hours; the `updated-2026-12-16/` snapshot packaged in the QAZ-GEMSTONE repository reports 4 tracks, 120 modules, 360 lessons and 357.8 hours. The GUI and terminal expose search, track summaries and full lesson packs (`deep_markdown` comes from the real catalog that is discovered). No lesson text is copied into this folder.

## Math Generator inside QAZ Store

`qaz_app/math_app.py` reads the real `math_engine/src/workbook_catalog.json` (33 subjects, 33 with templates, 218 templates) and runs the real `math_engine/src/generator_v3.js` templates through a small Node harness passed with `node -e`. Subject names are matched against the catalog first; difficulty and count are validated, and user text is never interpolated into JavaScript. Node must be installed for problem generation; the app reports it honestly when Node is missing. Seeds reproduce the same problem set.

## Layout parity (Android-style vs desktop)

- `qaz_app/web/index.html` has one shell: `.qaz-rail`, `.qaz-main`, `#qaz-home`, `#qaz-window`, `#window-body`, `#qaz-status`.
- `qaz_app/web/app.css` switches placement only. `body[data-layout="mobile"]` (or `auto` under 800 px) turns the left rail into a scrollable bottom dock and stacks two-column panels; `body[data-layout="desktop"]` keeps the 232 px left rail. No CSS hides or adds apps.
- `qaz_app/web/app.js` renders the rail and shelves from `/api/state` (the same `Store.catalog()` the terminal uses). The layout picker (`Auto / Desktop / Mobile`) is saved in `localStorage` as a mode only. The terminal and every game use the same `renderWindow()` → `#window-body` path.
- `Store.apps_for_layout()` returns the same list for `mobile` and `desktop`; the tests assert this parity and check that the client has one registry and no HTML injection (`innerHTML` is not used).

## Local HTTP API

| Method | Path | Body / purpose |
|---|---|---|
| GET | `/` | The unified shell |
| GET | `/static/*` | `app.css`, `app.js` (traversal blocked) |
| GET | `/api/health` | Name and version |
| GET | `/api/state` | Store, academy, math, personas, RPG, terminal commands |
| GET | `/api/rpg/state` | Current RPG state |
| POST | `/api/terminal` | `{command}` → `{ok, output, open_app?, clear?}` |
| POST | `/api/calc` | `{expression}` |
| POST | `/api/personas/ask` | `{persona: "qaz"\|"vera", message}` |
| POST | `/api/vera/tick` | `{ticks}` (1–20) |
| POST | `/api/rpg/new`, `/api/rpg/explore`, `/api/rpg/boss`, `/api/rpg/travel`, `/api/rpg/action`, `/api/rpg/save`, `/api/rpg/load` | `{name, seed}` / `{}` / `{}` / `{zone}` / `{action}` / `{slot}` / `{slot}` |
| POST | `/api/academy/search`, `/api/academy/lesson` | `{query, top?}` / `{lesson_id}` |
| POST | `/api/math/generate` | `{subject, difficulty, count, seed?}` |

Request bodies are limited to 64 KB and must be JSON objects. The host has no shell endpoint, no upload and no arbitrary file read; the only writes are RPG save slots and persona memory logs under the state directory.

## Layout and workspace discovery

```
QAZ app restructured/
├── VERSION                      # 1.00
├── run.py                       # entry point
├── qaz_app/
│   ├── paths.py                 # workspace discovery + version
│   ├── store.py                 # app registry and sections
│   ├── terminal.py              # COMMAND_TABLE + dispatcher + safe calculator
│   ├── runtime.py               # QazRuntime (one per host)
│   ├── personas.py              # real QAZ + Vera wiring, scoped memory
│   ├── academy_app.py           # real qaz_academy adapter
│   ├── math_app.py              # real math_engine adapter + Node harness
│   ├── rpg.py                   # Rootless Sword engine
│   ├── server.py                # ThreadingHTTPServer + API
│   └── web/                     # index.html, app.css, app.js
└── tests/                       # unittest suite (store, layout, terminal sweep, personas, RPG, apps, server)
```

`qaz_app/paths.py` finds the workspace by walking up from the app folder or its parent. It accepts the live workspace layout (`qaz_academy/`, `math_engine/`, `split_repos/qaz-persona/`, `vera_bishop/`) and the snapshot layout (`updated-2026-12-16/QAZ-Academy/`, `Vera-Bishop/`, `QAZ-Persona/`, plus `math_engine`). When a package is not already importable, the adapter adds the discovered source folder to `sys.path`; it never copies the package.

## Tests

```bash
python3 -m unittest discover -s "QAZ app restructured/tests" -t "QAZ app restructured"
# or from inside the folder
python3 -m unittest discover -s tests -t .
```

The suite covers the store catalog, version 1.00, layout parity (CSS, HTML, JS), every terminal command's sample, the safe calculator, both real persona wirings and their separate memory files, the Rootless Sword rules plus a deterministic full playthrough, the real Academy catalog and Math Generator, and the HTTP API including traversal and input limits.

## Limits

- This is the unified web GUI and terminal host for the suite, not an Android APK. It does not build or replace the Kotlin Android project in the repository root; it is the restructured folder that the store shell runs on. The Android project in the QAZ-GEMSTONE repository is hardened separately (version 1.00, Room/KSP, lint, docs, preflight).
- No JDK or Android SDK is available in this environment, so Android compilation, unit tests and lint were not run here.
- The math generator needs `node` on the host. Without it, the Math app explains that Node is missing.
- Persona replies are exactly what the real packages return; nothing here fabricates answers when a route is unavailable.
