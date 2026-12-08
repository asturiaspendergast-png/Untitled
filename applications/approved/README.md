# Approved for later migration

These applications passed the audit gate recorded in [`../registry.json`](../registry.json). The folders here are **migration slots**, not copies. No source files belong in this tree.

| Slot | Application | Canonical source | Evidence summary |
|---|---|---|---|
| [`stitchrip/`](stitchrip/APP.md) | StitchRIP terminal | [`stitchreaperos/`](../../stitchreaperos) | 607 tests; real PTY; default shell renders `ver` |
| [`qaz-academy/`](qaz-academy/APP.md) | QAZ Academy | [`qaz_academy/`](../../qaz_academy) | 200 tests; 0 validation/integrity errors; real Chromium search/progress/art |
| [`vera-bishop/`](vera-bishop/APP.md) | Vera Bishop core | [`vera_bishop/`](../../vera_bishop) | 718 tests, 5 sympy-only skips; rig and mirror checks pass |
| [`reference-desktop/`](reference-desktop/APP.md) | Reference desktop | [`desktop/`](../../desktop) | 7 host tests; real Chromium drag/focus/touch + Gem |
| [`math-engine/`](math-engine/APP.md) | QAZ mathematics engine | [`math_engine/`](../../math_engine) | `npm test`: audits + 11 bridge tests pass |
| [`qaz-persona/`](qaz-persona/APP.md) | QAZ Persona | [`split_repos/qaz-persona/`](../../split_repos/qaz-persona) | 107 tests pass |
| [`godot-session/`](godot-session/APP.md) | Godot session shell | [`vera_bishop/limbs/godot_project/`](../../vera_bishop/limbs/godot_project) | 7/7 headless smokes; live 1280×720 boot-to-logout; PTY/QAZ/Vera interaction and 3D kill switch |

## What “approved” means

It means the implementation is complete for the listed surface and its checks pass today. It does not mean:

- the source has been copied here;
- the Linux image has installed it;
- a specialist has reviewed QAZ’s lessons;
- the Godot shell's cloth dynamics or GPU-rendered quality has passed a visual review;
- packaging or a device run has happened.

Those gates are tracked in the individual `APP.md` files and in [`../incomplete/`](../incomplete/README.md).

## Migration rule

When a migration is authorized, copy by allow-list from the canonical source, preserve executable modes, and update [`linux/migration/manifest.json`](../../linux/migration/manifest.json) only for what is actually staged. Do not fork behavior into this folder. The Linux track already owns installation and launch contracts; this registry only owns the decision to proceed.
