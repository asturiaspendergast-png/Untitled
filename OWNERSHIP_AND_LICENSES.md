# Ownership and licence ledger

**Status:** active at the commit that adds this file. **Authority:** the root
[`LICENSE`](LICENSE) controls the repository's terms. This ledger is a map of
what is first-party, what is vendored, and what is installed from outside the
tree; it does not replace a licence file and it does not grant permission.

Read this before moving code between packages, importing an older snapshot, or
adding a third-party dependency.

## 1. Scope

An **active** path is a tracked path used by a build, test, installed package,
desktop host, Linux image recipe, or documentation/control process in the current
working tree. Counts below are `git ls-files` counts at the commit that adds this
ledger. Untracked working-tree files are not represented; a file becomes covered
when it is tracked and this ledger is updated.

These tracked or generated trees are **not active** and are outside this ledger
(and outside the module counts):

| Excluded path | Why |
|---|---|
| `v0.4.0/`, `v5.2.0/` | Frozen release snapshots. Never edit or copy forward without a provenance review. |
| `archive_extract/` | Historical recovery/reference source, not the live package. |
| `artifacts/` | Generated evidence, review output, and ad-hoc probes. |
| `vera_src/` | Archived source material, not the live package. |
| `intake/`, `split_repos/`, `drive_dl/` | Local input or mirror workspaces; not part of the distribution. |
| `build/`, `linux/build/` | Generated build output. |

An excluded copy does not establish ownership or a licence for the active copy.
In particular, the older `v0.4.0/vera_bishop/vendor/veracodex/` is not the
canonical vendor tree; `vera_bishop/vendor/veracodex/` is.

## 2. The short answer

Every active, first-party path named in this ledger is owned by StitchReaperOS
and offered under `LicenseRef-Proprietary` (see `LICENSE`). The **single vendored
code package** is `vera_bishop/vendor/veracodex/`, which is MIT-licensed by the
Vera Bishop Project contributors and is **not** first-party StitchReaperOS code.

Everything installed by Debian, Python extras, Node, Android, or Godot keeps its
own licence; none of it is re-licensed by the root terms.

## 3. Component register

| Component | Path | What it is | Owner | Licence | Provenance |
|---|---|---|---|---|---|
| `stitchreaper-estate` | `pyproject.toml` | Installable distribution containing the three Python packages | StitchReaperOS | `LicenseRef-Proprietary` | First-party metadata; package discovery is `vera_bishop*`, `qaz_academy*`, `stitchreaperos*`. |
| `vera_bishop` | `vera_bishop/` | Agent, memory, senses, avatar bridge, harness, and tools; version 5.2.54 | StitchReaperOS, except the vendor tree | Proprietary, except vendor MIT | First-party; contains 168 first-party Python modules and the 17-module vendor package. |
| `qaz_academy` | `qaz_academy/` | Academy catalog, lessons, assessments, labs, site generation; version 5.4.93 | StitchReaperOS | `LicenseRef-Proprietary` | First-party authored content; bibliography sources retain their own terms. |
| `stitchreaperos` | `stitchreaperos/` | Terminal, boot, session server, QAZ panel, and shell | StitchReaperOS | `LicenseRef-Proprietary` | First-party. |
| `desktop` | `desktop/` | Local shell host plus desktop and Gem HTML/CSS/JS | StitchReaperOS | `LicenseRef-Proprietary` | First-party; no bundled third-party JavaScript. |
| `linux` | `linux/` | Debian 13.8 live-build and Calamares image recipe; version 0.1.0 | StitchReaperOS for the recipe | Proprietary recipe; Debian packages keep their own licences | First-party recipe/config/branding; upstream packages are installed, not vendored. |
| `scripts` | `scripts/` | Repository operations: packaging, catalog generation, corpus/retrieval tooling, provenance checks | StitchReaperOS | `LicenseRef-Proprietary` | First-party. |
| `android_host` | `android_host/` | Kotlin/JVM host probe and Android activity | StitchReaperOS | `LicenseRef-Proprietary` | First-party; Android SDK and Kotlin compiler are build-time tools. |
| `dictionary_pack` | `dictionary_pack/` | English-first visual dictionary data, builder, and checker; v1.7/v1.8 | StitchReaperOS | `LicenseRef-Proprietary` | Promoted from the frozen snapshots; see its `PROVENANCE.json`. No upstream licence is recorded. |
| `math_engine` | `math_engine/` | Private Node package `qaz-mathematics-workbook` 3.0.0; workbook generators and audits | StitchReaperOS | `LicenseRef-Proprietary` | First-party; no npm dependencies; Node 26.13.0 is an external runtime. |
| `docs` | `docs/` | Generated volumes, appendices, start-here pages, and three generators | StitchReaperOS | `LicenseRef-Proprietary` | First-party authored/generated documentation. |
| Control records | `catalog/`, `deliverables/`, `drive_organization/` | Dated intake, provenance, delivery, and Drive-organization records with two checkers | StitchReaperOS | `LicenseRef-Proprietary` | First-party records; external locators and quotations retain their source terms. |
| CI checks | `.github/tests/` | Workflow and actionlint installation tests | StitchReaperOS | `LicenseRef-Proprietary` | First-party. |
| Art and concept assets | `art/stitchreaperos/` | Art direction, concept board, boot concepts | StitchReaperOS asserts the root terms; the author line is Claude (Anthropic) | `LicenseRef-Proprietary` as asserted by `LICENSE`; see asset note | First-party repository copy derived from a collaboration session and user-supplied reference art. Attribution must stay. |
| **`veracodex`** | **`vera_bishop/vendor/veracodex/`** | **Vendored Codex Möbius memory engine, version 0.3.0** | **Vera Bishop Project contributors** | **MIT** | **Vendored from the 0.3.0 archive; `ingestion.py` is a locally retained divergence. See §5.** |

## 4. Module inventory

The table covers every active Python module group. Each row's count is the
number of tracked `.py` files below that path, including `__init__.py` and tests;
those files carry the row's owner and licence. The default for every row is
**StitchReaperOS / `LicenseRef-Proprietary`**. The only exception is the
`veracodex` row, marked **MIT**.

### 4.1 `vera_bishop` — 185 tracked Python modules

| Package / group | Path | Modules |
|---|---|---:|
| `vera_bishop` root | `vera_bishop/*.py` | 1 |
| `vera_bishop.bark` | `vera_bishop/bark/` | 7 |
| `vera_bishop.branches` | `vera_bishop/branches/*.py` | 1 |
| `vera_bishop.branches.action` | `vera_bishop/branches/action/` | 5 |
| `vera_bishop.branches.affect` | `vera_bishop/branches/affect/` | 2 |
| `vera_bishop.branches.cognition` | `vera_bishop/branches/cognition/` | 18 |
| `vera_bishop.branches.expression` | `vera_bishop/branches/expression/` | 8 |
| `vera_bishop.branches.learning` | `vera_bishop/branches/learning/` | 3 |
| `vera_bishop.branches.memory` | `vera_bishop/branches/memory/` | 8 |
| `vera_bishop.branches.perception` | `vera_bishop/branches/perception/` | 8 |
| `vera_bishop.harness` | `vera_bishop/harness/` | 7 |
| `vera_bishop.leaves` | `vera_bishop/leaves/` | 5 |
| `vera_bishop.limbs` | `vera_bishop/limbs/` | 13 |
| `vera_bishop.root` | `vera_bishop/root/` | 5 |
| `vera_bishop.sandbox` | `vera_bishop/sandbox/` | 2 |
| `vera_bishop.tests` | `vera_bishop/tests/` | 45 |
| `vera_bishop.tools` | `vera_bishop/tools/` | 23 |
| `vera_bishop.trunk` | `vera_bishop/trunk/` | 6 |
| `vera_bishop.vendor` | `vera_bishop/vendor/__init__.py` | 1 |
| **`vera_bishop.vendor.veracodex`** | **`vera_bishop/vendor/veracodex/`** | **17 — MIT** |
| **Subtotal** | | **185** |

`vera_bishop/vendor/__init__.py` is a first-party namespace wrapper. It is not
part of the MIT package; only `vera_bishop/vendor/veracodex/` is vendored.

### 4.2 `qaz_academy` — 41 tracked Python modules

| Package / group | Path | Modules |
|---|---|---:|
| `qaz_academy` root | `qaz_academy/*.py` | 15 |
| `qaz_academy.labs` | `qaz_academy/labs/` | 10 |
| `qaz_academy.tests` | `qaz_academy/tests/` | 16 |
| **Subtotal** | | **41** |

### 4.3 `stitchreaperos` — 67 tracked Python modules

| Package / group | Path | Modules |
|---|---|---:|
| `stitchreaperos` root | `stitchreaperos/*.py` | 1 |
| `stitchreaperos.boot` | `stitchreaperos/boot/` | 4 |
| `stitchreaperos.dev` | `stitchreaperos/dev/` | 2 |
| `stitchreaperos.session` | `stitchreaperos/session/` | 15 |
| `stitchreaperos.terminal` | `stitchreaperos/terminal/` | 16 |
| `stitchreaperos.tests` | `stitchreaperos/tests/` | 29 |
| **Subtotal** | | **67** |

### 4.4 Other active Python — 39 tracked modules

| Component | Path | Modules |
|---|---|---:|
| Desktop host and test | `desktop/host.py`, `desktop/tests/test_desktop.py` | 2 |
| Repository scripts | `scripts/` | 20 |
| Linux recipe scripts and tests | `linux/scripts/`, `linux/tests/` | 8 |
| Documentation generators | `docs/build_all.py`, `docs/build_appendices.py`, `docs/build_volumes.py` | 3 |
| Dictionary builder/checker | `dictionary_pack/build_v1_8.py`, `dictionary_pack/check.py` | 2 |
| Delivery/Drive checkers | `deliverables/check.py`, `drive_organization/check.py` | 2 |
| CI tests | `.github/tests/` | 2 |
| **Subtotal** | | **39** |

**Total active Python modules:** 185 + 41 + 67 + 39 = **332**, of which **315
are first-party** and **17 are MIT vendor modules**.

### 4.5 Non-Python active payloads

These are not additional Python modules, but they are part of the active tree
and carry the same first-party terms unless noted:

- `desktop/`: 2 HTML pages, 2 CSS files, 2 JavaScript files, `desktop.json`, and
  a README. No external script or stylesheet URLs.
- `linux/`: live-build configuration, package lists, Calamares branding,
  Plymouth theme, overlay files, app contracts, tests, and documentation. The
  packaged Debian/Calamares/GNOME/Plasma/Hyprland software is external.
- `android_host/`: 4 Kotlin sources, `build.sh`, Android manifest/resources,
  protocol contract, and cases.
- `math_engine/`: 12 JavaScript files, 4 HTML files, JSON manifests, and Markdown
  reference material; `package.json` declares `private: true` and no
  dependencies.
- `qaz_academy/lessons/`, `qaz_academy/data/`, `qaz_academy/site/`: authored
  lesson content and generated catalog/site output. The source bibliography is
  recorded in `qaz_academy/docs/catalog/SOURCES.md`; a citation is not a licence
  to copy the cited work.
- `dictionary_pack/v1_7/`, `dictionary_pack/v1_8/`: JSON, CSV, Markdown, and
  validation output recorded in `dictionary_pack/PROVENANCE.json`.
- `vera_bishop/limbs/godot_project/`: GDScript, scenes, project settings, and the
  character GLBs. See the asset note in §6.

## 5. Vendored package: `veracodex` 0.3.0 (MIT)

### 5.1 Identity and licence

| Field | Value |
|---|---|
| Import path | `vera_bishop.vendor.veracodex` |
| Directory | `vera_bishop/vendor/veracodex/` |
| Version | 0.3.0 |
| Owner / copyright | Vera Bishop Project contributors |
| Licence | MIT |
| Full notice | `vera_bishop/vendor/veracodex/LICENSE` |
| Notice SHA-256 | `2dc9b3a3c0950e0fdeb37d2817a3ee62b7376e60b1cd616ab283577ecbd173eb` |
| Distribution | Included in the `stitchreaper-estate` wheel; `pyproject.toml` lists both the root `LICENSE` and this notice in `license-files` |

The MIT notice must remain verbatim in the vendor directory and in any
distribution that includes the package. Do not replace it with the root
proprietary notice, and do not describe the package as first-party work.

### 5.2 Upstream record

| Field | Value |
|---|---|
| Release | `Vera_Bishop_Codex_Mobius_0.3.0.zip` |
| Source | Google Drive folder `Random find`, received 2026-10-28 |
| Intake record | `catalog/INTAKE_2026-10-28_RANDOM_FIND.md` |
| Archive SHA-256 | `4ef326391abadb45111fa4a59733181c872dce49d933362acec1da11e4dfc26c` |
| Archive size | 121,124 bytes |
| Archive contents | 47 files |
| Public upstream URL | Not recorded in this repository. Do not invent one; identify a release by the archive hash and version above. |

The archive was accepted as the same MIT package previously vendored at this
path, upgraded from 0.1.0 to 0.3.0. The intake record is the provenance evidence;
the archive itself is not tracked.

### 5.3 Local divergence

`vera_bishop/vendor/veracodex/ingestion.py` is **not** a pristine 0.3.0 file. It
is the locally retained chunked, byte-capped reader; the 0.3.0 release dropped
it. Its current SHA-256 is:

```
eb7da99830280356ccd4a395279e4db6c75b87f22ac99f26135fb3ba5b236640
```

`vera_bishop/tests/test_codex_03.py` is intended to fail if a future vendor
refresh silently replaces this file. Do not label it upstream 0.3.0 code; when
reusing it, keep its local provenance and tests with it.

### 5.4 Tracked vendor files

All files below are under `vera_bishop/vendor/veracodex/`.

| File | Origin |
|---|---|
| `LICENSE` | MIT notice; preserve verbatim |
| `__init__.py` | 0.3.0 |
| `__main__.py` | 0.3.0 |
| `cli.py` | 0.3.0 |
| `database.py` | 0.3.0 |
| `domain.py` | 0.3.0 |
| `errors.py` | 0.3.0 |
| `evidence_graph.py` | 0.3.0 |
| `explorer.py` | 0.3.0 |
| `ingestion.py` | **Local retained divergence** (hash above) |
| `library.py` | 0.3.0 |
| `mana.py` | 0.3.0 |
| `mobius.py` | 0.3.0 |
| `retrieval.py` | 0.3.0 |
| `service.py` | 0.3.0 |
| `spellbook.py` | 0.3.0 |
| `text.py` | 0.3.0 |
| `wards.py` | 0.3.0 |

### 5.5 Vendor rules

- Copying and modifying the MIT package is permitted by its notice, but the
  copyright and permission notice must travel with every copy or substantial
  portion.
- Do not relicense the vendor tree under `LicenseRef-Proprietary`.
- Do not apply the root `LICENSE` to it in a way that removes or narrows the MIT
  permissions.
- Do not take the older copy from `v0.4.0/` or `v5.2.0/`; those are snapshots,
  not the canonical vendor source.
- If the vendor is upgraded, record the new version, archive hash, source, and
  any local divergence here in the same change; keep `LICENSE` and the package's
  tests.

## 6. Content and asset provenance

These are active content/asset paths whose provenance is not fully described by
the code licence alone.

| Path | Recorded provenance | Rule |
|---|---|---|
| `qaz_academy/lessons/` | Authored lesson packs; bibliography and source licences in `qaz_academy/docs/catalog/SOURCES.md`; 0 of 374 lessons were specialist-reviewed as of 2026-11-15 | Keep citations and status labels. Do not copy passages from a cited work unless its licence allows it; a link is not a permission. Do not call an authored lesson reviewed. |
| `dictionary_pack/` | Promoted from `v5.2.0/dictionary_pack`, byte-identical to `v0.4.0/dictionary_pack`; hashes in `dictionary_pack/PROVENANCE.json` | No upstream licence is recorded. Treat the pack as first-party data under the root terms, but do not claim an upstream dictionary licensed it or relicense it separately. |
| `art/stitchreaperos/ART_DIRECTION.md` | Author line: Claude (Anthropic), collaboration session; user-supplied reference art and a Claude artifact are named | Preserve the author line and reference links. Do not present the direction as wholly human-authored, and do not relicense the referenced art. |
| `art/stitchreaperos/concept_board.png` | Concept board derived from the direction above | Same as the direction; root terms apply only to the repository copy. |
| `vera_bishop/limbs/godot_project/assets/characters/` | `wardrobe_sorceress_source.glb` and the extended `vera_sorceress.glb`; the catalog describes the Arcane Wardrobe project as the source | No separate asset licence file is in the tree. Verify the source asset's terms before redistributing the GLBs outside this repository; do not treat this ledger as a licence grant for the artwork. |
| `vera_bishop/limbs/godot_project/` scripts and scenes | First-party GDScript, scenes, and project settings built around the character asset | First-party under the root terms; the character asset note above still applies. |
| `docs/stitchreaperos/visual/` | Captured screenshots of the first-party UI | First-party repository copies; preserve the capture context if reused. |

The root `LICENSE` says "the assets" are proprietary. That statement is the
project's assertion over its repository copies; this ledger records the known
authorship and source facts rather than pretending every asset has a clean,
separately documented chain of title.

## 7. External dependencies and build-time components

None of these are vendored source in the active tree. They keep their own
licences, and the root `LICENSE` does not relicense them.

| Component | Used by | Licence / notice | Vendored? |
|---|---|---|---|
| Python 3.11+ standard library | All Python packages | PSF-2.0 | No; runtime |
| `sympy>=1.12` | Optional `sympy` extra; algebra tool | BSD-3-Clause (upstream) | No |
| `pypdf>=4` | Optional `pypdf` extra | BSD-3-Clause (upstream) | No |
| `setuptools>=77` | Build backend | MIT (upstream) | No |
| Debian 13.8 packages | `linux/config/**/*.list.chroot` | Per package; see each package's `/usr/share/doc/<pkg>/copyright` on the built image | No |
| Calamares / `calamares-settings-debian` | Linux installer | GPL-3.0-or-later for Calamares itself; per-module notices apply | No |
| GNOME, KDE Plasma, Hyprland, Chromium, PipeWire, NetworkManager, and the rest of the package lists | Linux editions | Per upstream project/package | No |
| Node.js 26.13.0 | `math_engine` build/audit scripts | MIT (upstream) | No |
| Godot 4.3+ | `vera_bishop/limbs/godot_project` runtime | MIT (upstream) | No; engine binary |
| Android SDK and Kotlin compiler | `android_host/build.sh` | Apache-2.0 (upstream projects) | No; build tools |
| Playwright and browser binaries | Optional Linux browser tests | Apache-2.0 for Playwright; browser notices apply | No |
| actionlint | `.github` workflow checks / `scripts/install_actionlint.py` | MIT (upstream) | No; downloaded tool |

No model weights, API keys, or network services are required by the active
Python packages. The Linux image and optional browser tests are the only paths
that install or download third-party software.

## 8. Rewrite and attribution rules

1. **Start here.** Before copying code, read this ledger and the licence file for
   the source path. A path being present in the repository is not permission to
   copy it into another project.
2. **First-party code is proprietary.** Do not copy, adapt, or relicense
   StitchReaperOS code outside a separate written agreement. Internal rewrites
   stay in this repository and retain this ledger's ownership record.
3. **Vendor code is MIT, not first-party.** Keep
   `vera_bishop/vendor/veracodex/LICENSE` with the code, preserve the copyright
   line, and mark local changes. Never describe the vendor as StitchReaperOS
   work.
4. **Do not launder provenance through a rewrite.** A rewrite that keeps the
   structure, comments, names, or tests of an upstream file is still derived from
   it. Either keep the upstream notice or replace it with a genuinely independent
   implementation and record the decision.
5. **Never copy from a frozen snapshot or archive.** `v0.4.0/`, `v5.2.0/`,
   `archive_extract/`, `artifacts/`, `vera_src/`, and `split_repos/` are not
   sources of active ownership. Promote a file only with a provenance record and
   a ledger update.
6. **External source text needs its own licence check.** QAZ citations,
   dictionary data, art references, and Debian/upstream code are not made
   first-party by being cited or installed. Record the upstream, version,
   licence, and hash before vendoring anything.
7. **Assets keep their attribution.** Do not remove the Claude author line from
   the art direction, the Arcane Wardrobe source note from the avatar assets, or
   the bibliography from a lesson.
8. **A new package or vendor directory is not covered until this file changes.**
   Add its owner, licence, provenance, and module count in the same commit that
   adds the package.
9. **Keep the notices in distributions.** The root `LICENSE` and the vendor MIT
   notice must both ship. The wheel metadata is checked by
   `pyproject.toml`'s `license-files`; do not remove either entry.
10. **When unsure, stop and record the gap.** "Publicly available" is not a
    licence, and an absent notice is not permission. Add the open question to
    this ledger rather than guessing.

## 9. Maintenance checks

Run these after changing the package layout, the vendor, or the wheel metadata:

```bash
# Counts used by §4, excluding frozen/generated/archive trees
git ls-files '*.py' | grep -vE '^(v0\.4\.0|v5\.2\.0|archive_extract|artifacts|intake|split_repos|drive_dl|vera_src)/' | wc -l

# Vendor identity
sha256sum vera_bishop/vendor/veracodex/LICENSE vera_bishop/vendor/veracodex/ingestion.py

# The wheel must carry both notices
python -m pip wheel . --no-deps -w /tmp/stitchreaper-wheel
python - <<'PY'
import glob, zipfile
wheel = glob.glob('/tmp/stitchreaper-wheel/*.whl')[0]
with zipfile.ZipFile(wheel) as zf:
    for name in zf.namelist():
        if 'licenses' in name or name.endswith('LICENSE'):
            print(name)
PY
```

Update the counts and the vendor hashes when they change. The counts are
evidence of coverage, not a substitute for reading the path.

## 10. Related records

- [`LICENSE`](LICENSE) — root proprietary terms.
- [`CONTRIBUTING.md`](CONTRIBUTING.md) — working rules and the ownership check.
- [`pyproject.toml`](pyproject.toml) — distribution metadata and licence files.
- [`vera_bishop/vendor/veracodex/LICENSE`](vera_bishop/vendor/veracodex/LICENSE) — MIT notice.
- [`catalog/INTAKE_2026-10-28_RANDOM_FIND.md`](catalog/INTAKE_2026-10-28_RANDOM_FIND.md) — 0.3.0 archive provenance.
- [`vera_bishop/CHANGELOG.md`](vera_bishop/CHANGELOG.md) — 5.2.21 records the 0.3.0 upgrade and the retained `ingestion.py`.
- [`dictionary_pack/PROVENANCE.json`](dictionary_pack/PROVENANCE.json) — dictionary promotion hashes.
- [`qaz_academy/docs/catalog/SOURCES.md`](qaz_academy/docs/catalog/SOURCES.md) — lesson bibliography and source licences.
- [`art/stitchreaperos/ART_DIRECTION.md`](art/stitchreaperos/ART_DIRECTION.md) — art authorship and references.
