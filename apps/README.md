# Individual apps

One project is one app. An app is not a tool hidden inside another app. The OS
hosts the apps; it is not split into them.

The machine-readable map is [`../applications/suites.json`](../applications/suites.json).
Status and evidence stay in [`../applications/registry.json`](../applications/registry.json).
This package holds launch and read surfaces only. The canonical implementation
stays in its own package.

## The three suites

| Suite | Apps | Libraries | Rule |
|---|---|---|---|
| StitchReaper OS | StitchRIP terminal, Reference desktop, Godot session shell, Linux image, Android host | — | **Left in place.** The OS is the platform. |
| QAZ | QAZ Book, QAZ Academy, QAZ Persona, QAZ Terminal, QAZ Calculator | Mathematics engine, dictionary pack | Each project is its own app. The terminal and calculator are separate apps, not tools in another app. |
| Vera | Vera Bishop, Vera Panel, Vera Body | — | The core, the panel and the body are separate surfaces with separate evidence. |

## Commands

```bash
python3 -m apps                       # list the suites
python3 -m apps list qaz              # list one suite
python3 -m apps show qaz-book         # show one app and its launch
python3 -m apps check                 # validate coverage and launch records
python3 -m apps run qaz-calculator "2 + 2"
```

Direct entry points:

```bash
python3 -m apps.qaz_book list
python3 -m apps.qaz_book read v1-01
python3 -m apps.qaz_persona "I'm stuck."
python3 -m apps.qaz_persona --status
python3 -m apps.qaz_terminal --print
python3 -m apps.qaz_calculator "sqrt(144) + 2^3"
python3 -m apps.vera_panel --print
python3 -m apps.vera_body
```

## Boundaries

- **QAZ Book** reads `split_repos/qaz-persona/juniper_breeze` in place. It does
  not copy or edit the manuscript.
- **QAZ Terminal** replaces its process with `python3 -m stitchreaperos.terminal`
  and sets a QAZ config home. It does not own a PTY and does not add a second
  shell.
- **QAZ Calculator** is the quick calculator. Gem on the reference desktop is the
  full visual instrument; the two parsers are separate and are not guaranteed to
  agree.
- **QAZ Persona** is a small standalone terminal text session over the existing
  `QazSession`. It opens with, one-shot or stdin messages and `/status` in a
  loop. It is not a graphical window and does not attach the Vera codex or an
  academy track.
- **Vera Panel** starts the session with `--vera --no-godot`. The panel reads the
  real codex; the default session does not import Vera.
- **Vera Body** runs the existing rig verifier. It does not load a second body
  and does not claim a visual review.

## Test

```bash
python3 -m unittest discover -s apps/tests -t .
```
