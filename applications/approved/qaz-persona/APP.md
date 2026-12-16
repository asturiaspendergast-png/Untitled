# QAZ Persona — approved for later migration

**Status:** approved (text app and library/session surface) · **Canonical:** [`split_repos/qaz-persona/`](../../../split_repos/qaz-persona) · **Entry point:** `python3 -m apps.qaz_persona` · **Audited:** 2026-11-17; app entry point 2026-12-16

## Approved surface

P01 identity/voice boundaries, P03 tutor, P06 ROE-first simulated lab, P04 QAZ/Vera scope contract, P02 session core, P05 academy adapter and P07 teaching session. The two boundaries are executable: QAZ confirms she is an AI when sincerely asked, and there is no romantic or flirtatious framing.

`apps/qaz_persona.py` is a small standalone terminal text session over the
existing `QazSession`. It supports one message, standard input, a short
interactive loop and `--status`. It loads the persona checkout in place and does
not copy or re-implement persona behaviour.

## Evidence

- `cd split_repos/qaz-persona && python3 -m unittest discover -s tests -t .` — **107 tests pass**.
- The lab is a simulator with no subprocess, socket, host or network access; tests parse the module imports to keep it that way.
- The persona and Vera share a terminal but never a memory scope; `ScopedMemory`/`VeraMemory` refuse the crossing read.
- `python3 -m unittest discover -s apps/tests -t .` — app catalog, entry point, boundary, status, interactive-loop and error-path tests pass.
- `python3 -m apps.qaz_persona --status` — prints scope `qaz-persona`, 0 turns and the lab disabled by default.

## Limits

- This is a separate checkout, not a top-level package.
- The StitchRIP binding lives in [`vera_bishop/limbs/qaz.py`](../../../vera_bishop/limbs/qaz.py), not in this checkout.
- The persona package remains a library/session surface. The standalone app is a terminal text session, not a graphical window.
- The standalone app runs the session core only; it does not attach the Vera codex or an academy track. Those stay in the session host and StitchRIP binding.
- The 107 tests are the persona’s own; the session binding is covered by the Vera/StitchRIP suites and the app entry point by `apps/tests`.

## Migration slot

This folder is a **slot, not a copy**. The canonical implementation stays at `split_repos/qaz-persona/`.

When migration is authorized:

1. Copy the persona package, its authored policy documents and `apps/qaz_persona.py` by allow-list.
2. Do not merge QAZ memory with Vera’s codex or the session store.
3. Keep the StitchRIP binding in the main shell package; the split checkout owns persona policy, not the prompt.
4. Record the actual staging in [`linux/migration/manifest.json`](../../../linux/migration/manifest.json).

No source was moved during this update.
