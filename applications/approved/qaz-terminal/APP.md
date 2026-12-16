# QAZ Terminal — approved for later migration

**Status:** approved (launch profile) · **Canonical:** [`stitchreaperos/`](../../../stitchreaperos) · **Version:** 0.4.0 · **Audited:** 2026-12-09

## Approved surface

A QAZ launch profile over the real StitchRIP terminal. It sets a QAZ config home
at `~/.qaz/terminal` and replaces its process with
`python3 -m stitchreaperos.terminal`.

## Evidence

- `python3 -m apps.qaz_terminal --print` — prints the real StitchRIP command.
- `python3 -m unittest discover -s apps/tests -t .` — profile command tests pass.
- `python3 scripts/check_terminal_ownership.py` — `terminal/session.py` remains
  the only production PTY owner.

## Limits

- This is a profile, not a second terminal. It allocates no PTY and adds no
  commands.
- It carries every StitchRIP terminal limit: no sixel or kitty graphics, no
  hyperlinks, and no Windows PTY path.
- The QAZ config home is separate from the operator's StitchRIP home by design.

## Migration slot

This folder is a **slot, not a copy**. The terminal stays in `stitchreaperos/`.
When migration is authorized, stage the profile with the existing terminal
allow-list and keep the single PTY owner.
