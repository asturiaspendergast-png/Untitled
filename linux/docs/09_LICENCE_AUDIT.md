# Licence declaration audit

Every package the shared base installs carries a licence. This gate does not
prove which licence is legally correct; it proves the recipe has **declared** one
for every shipped package, that each declaration has a category and a text
source, and that the record has not drifted from the package lists.

`config/licence-audit.json` is the declaration. `scripts/licence_audit.py`
compares it with `config/common/package-lists` and the repository evidence paths.
`make licence-audit` runs it; `make stage` and `make stage-gnome` run it after the
font-coverage check.

## What the tree can and cannot establish

`OWNERSHIP_AND_LICENSES.md` §7 is explicit: Debian packages keep their own
licences, and the per-package text is at `/usr/share/doc/<pkg>/copyright` **on
the built image**. The tree does not contain those copyright files. The record
therefore separates:

- **resolved** entries, with a licence expression and evidence that exists in
  the repository or in the built-image metadata;
- **gap** entries, which carry the explicit value `UNRESOLVED`, a category, the
  image path where the text will be, and a reason. `UNRESOLVED` is not a licence
  and is not treated as one; it is a counted gap.

No licence is guessed to fill a gap. The gate's job is to make the gap visible
and to stop a package entering or leaving the image without a declaration.

## Resolved entries

| Entry | Licence | Category | Evidence |
|---|---|---|---|
| `calamares` | `GPL-3.0-or-later` | `strong-copyleft` | `OWNERSHIP_AND_LICENSES.md` §7 names Calamares GPL-3.0-or-later |
| `python3` | `PSF-2.0` | `permissive` | `OWNERSHIP_AND_LICENSES.md` §7 names the Python standard library PSF-2.0 |
| Payload (stitchreaperos, vera_bishop, qaz_academy, desktop, math_engine) | `LicenseRef-Proprietary` | `own-proprietary` | root `LICENSE` and `OWNERSHIP_AND_LICENSES.md` |
| Distribution metadata | `LicenseRef-Proprietary` | `own-proprietary` | `pyproject.toml` + root `LICENSE` |
| `veracodex` | `MIT` | `own-vendored` | `vera_bishop/vendor/veracodex/LICENSE` |

The two proprietary rows are redistribution-sensitive: the root `LICENSE` grants
no redistribution permission. They are identified, not approved.

## Package categories (measured)

| Category | Packages | Meaning |
|---|---:|---|
| `unresolved` | 44 | Debian package; licence family not recorded in the tree |
| `font` | 4 | Font face; licence text on the built image |
| `metapackage` | 1 | `linux-image-amd64`; no licence-bearing content of its own |
| `firmware` | 1 | `firmware-linux-free`; per-blob text on the built image |
| `redistribution-sensitive` | 1 | `firmware-misc-nonfree`; non-free firmware needs review |
| `permissive` | 1 | `python3` (PSF-2.0) |
| `strong-copyleft` | 1 | `calamares` (GPL-3.0-or-later) |

Totals: **53 shipped packages, 53 declarations, 2 resolved, 51 explicit gaps,
3 own components, 4 review rows** (Calamares, the non-free firmware and the two
proprietary own rows). The `font`, `metapackage` and `firmware` classes are
explicit so those packages are not silently folded into “unresolved code”.

## What the gate refuses

- A shipped package with no row: `hello: shipped in
  config/common/package-lists but has no licence row; add one to
  config/licence-audit.json`.
- A row whose package is no longer shipped: `ghost-package: declared but not
  shipped ...; remove the row or restore the package`.
- A missing or blank licence: `git: licence is missing or blank; write the
  licence expression or the explicit UNRESOLVED gap`.
- A category outside the record's allowed set, naming the allowed values.
- A duplicate declaration, a `gap` row without a reason, a `repo` row with an
  `UNRESOLVED` licence, an `image` row without an `image:` source, and a `repo:`
  evidence path that does not exist.
- An own component with the wrong category, a blank licence, a missing path or a
  missing text source.

A malformed record (bad schema, missing lists, invalid package name, own row
without a field) exits 2: the gate cannot run. A coverage or declaration failure
exits 1.

## Closing a gap

1. On a Debian 13.8 build host, read the package's
   `/usr/share/doc/<pkg>/copyright` from the built image, or unpack the `.deb`
   and read its copyright file.
2. Record the exact licence expression Debian states, not a guess.
3. If the notice is copied into this repository, cite it with a `repo:` source
   and `basis: "repo"`; if it is only on the built image, cite it with an
   `image:` source and `basis: "image"`. The gate can verify a `repo:` path; it
   cannot verify an `image:` path and reports that count separately.
4. Set the category from the allowed set and re-run `make licence-audit` and
   `make stage-gnome`.
5. Do not change a gap to a licence without the text in hand. “It is probably
   GPL” is not a declaration.

## What this proves

- Every package in the shared common lists has exactly one declaration.
- Every declaration has a licence value (or the explicit `UNRESOLVED` gap), an
  allowed category, a valid text-source prefix and, for `repo:`, a path that
  exists.
- Gap rows carry a reason; repo rows do not claim a gap; own components name
  their licence and evidence.
- The package lists and the record have not drifted apart.

## What this does not prove

- **No legal conclusion.** It does not decide whether the declared licences are
  compatible with each other, with the proprietary payload, or with
  redistribution. `firmware-misc-nonfree` and the proprietary payload are
  flagged, not cleared.
- **No licence text is read.** Debian copyright files are not in the tree; the
  gate does not read them from an installed package and does not fetch them.
- **No install, `apt`/`dpkg`, ISO rebuild or session.** Nothing was installed,
  built or launched.
- **The 51 gaps are real.** They mean the recipe has not yet transcribed the
  Debian copyright evidence for those packages. Until that is done, the record
  proves coverage and discipline, not a complete licence inventory.
