# Reference desktop

A small, runnable StitchReaperOS shell: boot plate, dock, draggable windows and
four panels. It exists so the OS chrome can be looked at and scripted against
before the Godot session shell is exported to Linux, Windows or Android.

It is **not** the Godot shell. `vera_bishop/limbs/godot_project/os/` remains the
real session desktop; this one is dependency-free HTML/CSS/JS with a stdlib
Python host, so it runs anywhere Python and a browser do.

## Run

```bash
python3 desktop/host.py            # http://127.0.0.1:8788/
python3 desktop/host.py --port 9000 --host 0.0.0.0
python3 desktop/host.py --check    # print the state payload, no server
python3 -m unittest discover -s desktop/tests        # 7 tests
```

The host exposes `desktop/`, `art/stitchreaperos/` and the static `math_engine/`
workbook page, plus the QAZ page at `/qaz-academy`, `/api/state` and `/api/gem`.
It cannot run commands, write files or list directories.

## What the panels show

| Panel | Source |
| --- | --- |
| StitchRIP | scripted reference shell: `help`, `ver`, `status`, `qaz`, `vera`, `art`, `clear`. Real repository facts, no host execution |
| QAZ Academy | `qaz_academy/data/academy.json`: track, module and lesson counts |
| Vera Bishop | the 39-bone runtime / 49-bone detail contract and whether the detail GLB exists. Says plainly that no engine import or visual review has happened |
| Reference | `art/stitchreaperos/concept_board.png`, the locked palette and the art-direction doc |
| Gem | scientific calculator with a safe expression parser (desk-calculator percent, implicit multiplication, factorials), a memory register (`MC`/`MR`/`M+`/`M−`), `Ans`, copy-result, a persisted history, a calculator/topology mode switch, pointer/touch/nib/gamepad gem rotation, settings, and the real 33-subject math workbook bridge with a `StitchGems` PDF/print action |

Boot stages and the dock are configured in `desktop.json`; the chrome follows
`art/stitchreaperos/ART_DIRECTION.md`. Gem is also reachable directly at
`/desktop/gem.html` for a full-window or cast display.

## What it is not

- No PTY. The real terminal is `python -m stitchreaperos.terminal`; this panel
  does not pretend to be it.
- No Godot scene, no avatar, no 3D. Those stay in the Godot project.
- No persistence, no file manager, no login. The boot plate is a front end, not
  an init.

## Next

The packaging driver (`scripts/package.py`) ships this shell as a Linux tarball,
a `.deb` and a portable zip. The only OS installer path is the Debian 13
live-build/Calamares track in [`linux/`](../linux/README.md); the former root
kiosk/bookworm ISO has been retired. The Godot export is still blocked.
