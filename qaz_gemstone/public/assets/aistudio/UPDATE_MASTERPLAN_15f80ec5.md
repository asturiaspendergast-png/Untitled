# Update Masterplan - 2026-12-16

**QAZ - Vera Bishop - StitchReaperOS - QAZ Store - QAZ Pro Keyboard**

| Field | Value |
| --- | --- |
| Files | `UPDATE_MASTERPLAN.md` and `UPDATE_MASTERPLAN.pdf` |
| Plan version | 1.0 |
| Date | 2026-12-16 |
| Repository | `asturiaspendergast-png/Untitled`, branch `catalog-pass`, HEAD `207bc5a` |
| Scope | Error register, fix ideas and recommendations; 3,000 new features, enhancements and upgrades; script hardening; wiring; version unification; hierarchical folder restructure; flagship terminal and QAZ Pro hacker keyboard; roadmap phase checklist; storage conversion plan; research basis |
| Status | Plan only. No code, version, snapshot or archive is changed by writing this document. |

---

## 1. Error register, fix ideas and fix recommendations

Every error below was found on 2026-12-16 in this workspace, on branch `catalog-pass` at commit `207bc5a`. Each entry gives the evidence, the error, the fix ideas (chosen and not chosen), the fix recommendation, and the roadmap phase. Severity is High, Medium or Low.

**Rule for ideas that are not chosen:** the unchosen idea stays in this register with the reason it was rejected and a trigger for revisiting it. Rejecting an idea never reduces the 3,000-item update scope in Section 10.

### ERR-01 - Generated documentation is stale (High)
- **Evidence:** `python3 docs/build_all.py --check` exits 1. It reports that 2 of 14 parts and 2 of 32 parts are not what the generator would write: `docs/volumes/V03_trees/V03.01_working_tree.md`, `docs/volumes/V04_files/V04.01_summary_by_area.md`, `docs/volumes/V100_indexes/V100.03_hash_ledger.md`, `docs/volumes/V100_indexes/V100.08_size_census.md`.
- **Error:** Commits `ebdf10b` (adds `QAZ app restructured/`) and `207bc5a` (adds `apps/`, updates `applications/` and docs) changed the tree without regenerating the generated volumes. The generated evidence no longer matches the tree.
- **Fix ideas:** (a) Regenerate with `python3 docs/build_all.py --working-tree` (the `make docs` target), commit the regenerated files, and keep the check in CI (chosen). (b) Hand-edit the four files (not chosen: the generator overwrites hand edits and drift returns). (c) Disable the check (not chosen: removes the evidence guard).
- **Fix recommendation:** Regenerate all parts from the tree; commit only regenerated docs and source changes; add a CI step that runs `python3 docs/build_all.py --check`. Exit test: `python3 docs/build_all.py --check` exits 0.
- **Roadmap:** P0.

### ERR-02 - Documentation test fails (High)
- **Evidence:** `python3 -m unittest discover -s docs/tests -t .` ran 13 tests and failed 1: `test_build_all.WorkingTreeModeTests.test_working_tree_mode_renders_the_current_generated_set` (line 99, `AssertionError: 1 != 0`).
- **Error:** This failure is the test form of ERR-01. `make test` and `make release-gate` call `docs-test`, so the release gate cannot pass on the current tree.
- **Fix ideas:** (a) Regenerate the docs, then rerun the suite (chosen). (b) Weaken the assertion to accept drift (not chosen: hides a real mismatch). (c) Mark the test skipped (not chosen: hides a release blocker).
- **Fix recommendation:** Fix ERR-01 first, then run this suite as the confirmation. Do not change the test.
- **Roadmap:** P0.

### ERR-03 - Estate check fails with four problems (High)
- **Evidence:** `python3 documentation/tools/check_estate.py` exits 1 with:
  - `tests: computed 1614, expected 1451`
  - `02_INDEX.md:289: claims 1,479 tests, expected 1451`
  - `volumes/V08_INFRA_RELEASE_DOCS/V08.04_DOCS_ROADMAP.md:40: claims 1,479 tests, expected 1451`
  - `00_MASTER_PLAN.md: change-log rows are not in version order`
- **Error:** `documentation/tools/check_estate.py:52` and `documentation/tools/recount_estate.py:37` still hard-code `1451` as the expected test count. `documentation/02_INDEX.md` also claims 1,479 at lines 275 and 294; `documentation/volumes/V08_INFRA_RELEASE_DOCS/V08.04_DOCS_ROADMAP.md:40` claims 1,479. In `documentation/00_MASTER_PLAN.md`, the v4.24 row dated 2026-12-07 sits above the v4.23 row dated 2026-12-02.
- **Fix ideas:** (a) Make the expected test count derive from the generated `V100.05_test_matrix.md` count (or one shared constant read by both checkers), set prose to the current number, reorder the change-log rows (chosen). (b) Change three literals to 1,614 but keep two independent constants (not chosen: drifts again on the next test added). (c) Drop the test-count check (not chosen: loses the only cross-document count guard).
- **Fix recommendation:** One derived count, fix all prose sites in the same change, reorder change-log rows, and add a negative fixture that puts rows out of order to prove the check works. Exit test: `python3 documentation/tools/check_estate.py` exits 0.
- **Roadmap:** P0.

### ERR-04 - Test count disagrees across five places (High)
- **Evidence:** Current values found in one checkout:
  - `documentation/tools/check_estate.py:52` and `documentation/tools/recount_estate.py:37`: 1,451.
  - `README.md:10`: 1,464 (measured 2026-12-04; Vera 718, StitchRIP 533, QAZ 200, docs 13; it does not list `apps` or QAZ Store).
  - `documentation/02_INDEX.md:275,289,294` and `V08.04_DOCS_ROADMAP.md:40`: 1,479.
  - `MASTER_ROADMAP.md:113,216,328` (updated in commit `207bc5a`): 1,614.
  - `python3 docs/check_counts.py`: `counts match: 121 modules, 374 lessons, 373.2 learner hours, 1,614 tracked test functions`, read from the generated `V100.05` matrix; `docs/build_all.py --check` does not list `V100.05` as stale.
- **Error:** No single source of truth exists for the headline test count. `README.md:27` also says `make docs-check` verifies lesson packs and test functions against the tree, but `docs/build_all.py --check` currently exits 1 (ERR-01).
- **Fix ideas:** (a) Treat the generated `V100.05_test_matrix.md` as the only count source; generate README/plan mentions from it or refer to the file instead of repeating numbers; add a check that compares every prose count with it (chosen). (b) Freeze one manual number everywhere (not chosen: stale after the next test). (c) Remove test totals from all docs (not chosen: readers lose a useful progress measure).
- **Fix recommendation:** Implement (a) in P0. Until then, do not publish a new count in this plan as a pass claim; 1,614 is the current generated figure and the estate check must be repaired to agree with it.
- **Roadmap:** P0.

### ERR-05 - README baseline and backlog text are stale (Medium)
- **Evidence:** `README.md:10` calls 1,464 a `make test` baseline and omits the `apps` suite (17 tests, now part of `make test`) and QAZ Store tests (64 tests, not part of `make test`). `README.md:22` says "580-item embellishment backlog"; `documentation/00_MASTER_PLAN.md` v4.23 records 1,909 items = 729 committed + 1,180 backlog.
- **Error:** The front-page README describes an older tree and contradicts the planning set.
- **Fix ideas:** (a) Replace frozen counts with a command reference and update the backlog number from the plan index; add a check for stale headline strings (chosen). (b) Add a date stamp only and leave numbers (not chosen: still wrong). (c) Delete the counts from README (not chosen: hides current state, though a command link is still needed).
- **Fix recommendation:** Update README after P0 regenerates evidence; link to `V100.05_test_matrix.md` and `documentation/02_INDEX.md` for numbers. Add `store-test` and include it in the test baseline before quoting a new total.
- **Roadmap:** P0.

### ERR-06 - Makefile wiring has redundant prerequisites and missing targets (Medium)
- **Evidence:** `Makefile:47`: `test: test-vera test-stitch test-qaz apps-test docs-test`. `Makefile:67`: `release-gate: terminal-ownership test apps-test validate desktop-test linux-test docs-check-strict workflows-check`. A `make -n release-gate` dry run lists the `apps` test command once, so this is a redundant declaration, not a double run. `Makefile:16` help text says `make test` runs "every Python suite (Vera, Stitch, QAZ, docs)" and omits `apps`. No Makefile target runs the 64 QAZ Store tests in `QAZ app restructured/tests/`.
- **Error:** The gate declaration is unclear; help text is wrong; the newest suite is untested by the gate.
- **Fix ideas:** (a) Keep `apps-test` only in `test`'s prerequisites, add `store-test` (uses `-s "QAZ app restructured/tests" -t "QAZ app restructured"`), put both in `test`, update help text, and add a help coverage check (chosen). (b) Keep adding direct prerequisites without changing `test` (not chosen: duplicates grow). (c) Run QAZ Store tests only by hand (not chosen: CI never sees them).
- **Fix recommendation:** Implement (a) in P0/P11. Exit test: `make -n test` shows Vera, Stitch, QAZ, apps, Store and docs suites; every target appears in `make help`.
- **Roadmap:** P0.

### ERR-07 - CI does not run QAZ Store tests and its comment is stale (Medium)
- **Evidence:** `.github/workflows/check.yml` has a `release-gate` job (Python 3.11 and 3.12) that runs `make release-gate`, and a `browser` job that runs one Linux Playwright test. The header comment lists "Vera, Stitch, QAZ, desktop, Linux, docs and workflow checks" and omits `apps` and QAZ Store. No job references `QAZ app restructured/tests`.
- **Error:** The 64 Store tests are not in CI. The release gate depends on `docs-test` and `docs-check-strict`, which fail on the current tree (ERR-01/ERR-02), so CI on this commit would be red.
- **Fix ideas:** (a) Add `store-test` to `test` (ERR-06), keep one `release-gate` job across the Python matrix, update the comment, and add a docs-current check (chosen). (b) Add a separate workflow per suite (not chosen: more files to keep in sync). (c) Let CI keep failing until a later release (not chosen: hides regressions).
- **Fix recommendation:** Fix ERR-01 first, then include Store tests and update the comment in the same PR. Exit test: clean clone passes `make release-gate`.
- **Roadmap:** P0 and P11.

### ERR-08 - Version 1.00 is used by two different products and hard-coded in four places (High)
- **Evidence:** `QAZ app restructured/VERSION` is `1.00`; the QAZ-GEMSTONE Android app in the separate repository was set to `versionCode = 1`, `versionName = "1.00"` in commit `70ec7bf`. Inside the Store folder, `qaz_app/paths.py` has `APP_VERSION_FALLBACK = "1.00"`, `qaz_app/server.py` has `server_version = "QazStore/1.00"`, `qaz_app/rpg.py` has `GAME_VERSION = "1.00"`, and tests assert `"1.00"` in `tests/test_terminal_sweep.py` (checks QAZ Store 1.00 and Rootless Sword 1.00) and `tests/test_server.py`.
- **Error:** Two products (QAZ Store and QAZ-GEMSTONE) share the same visible version 1.00. There is no registry that says which product owns which version. A version bump needs edits in code, tests and server banner together.
- **Fix ideas:** (a) Add a root `VERSION.json` registry with one entry per product and a check script; generate or validate package VERSION files and test expectations from it; bump QAZ Store to 1.01 in the next release and start QAZ Pro Keyboard at 0.1.0 pre-release, then 1.00 (chosen). (b) Give every product one shared version (not chosen: QAZ-GEMSTONE releases separately and a false sync breaks its versionCode rules). (c) Keep hard-coded strings and a checklist (not chosen: already drifted).
- **Fix recommendation:** Implement Section 4. Exit test: `python3 scripts/version_check.py` passes; changing one registry entry updates `version`, `/api/health`, server banner and tests without editing literals.
- **Roadmap:** P1.

### ERR-09 - Python packaging excludes the new apps and QAZ Store (High)
- **Evidence:** `pyproject.toml` sets the distribution version dynamically from `vera_bishop/VERSION` (currently 5.2.54) while the same `stitchreaper-estate` distribution also ships `qaz_academy` (5.4.93). The package finder includes only `vera_bishop*`, `qaz_academy*`, `stitchreaperos*`. It excludes `apps`, `qaz_app` (the Store package under `QAZ app restructured/`) and `applications` JSON data. There are no console scripts. `qaz_app/web/*` and `applications/*.json` are not listed in package data.
- **Error:** `pip install .` would not install the apps suite, QAZ Store code, web assets or the registry JSON that `apps/catalog.py` reads. The distribution version names Vera, not the estate.
- **Fix ideas:** (a) Add a root estate version, include `apps` and `qaz_app` packages with their data, add console scripts (`qaz-store`, `qaz-apps`), or split `qaz-store` into its own distribution; add a wheel-content test (chosen). (b) Keep one wheel but rely on running from the repo root (not chosen: breaks installed use). (c) Copy Store files into `stitchreaperos` (not chosen: duplicates canonical code).
- **Fix recommendation:** Start with a root `VERSION.json` version for `stitchreaper-estate`, add package/data entries, add a console script for the Store and a wheel test that checks `qaz_app/web/index.html` and `applications/suites.json` are present. If packages need independent release, split `qaz-store` as its own project.
- **Roadmap:** P1.

### ERR-10 - Version sources disagree or are missing (High)
- **Evidence (collected 2026-12-16):**

| Component | Version | Source | Problem |
| --- | --- | --- | --- |
| `stitchreaper-estate` distribution | 5.2.54 (dynamic) | `pyproject.toml` reads `vera_bishop/VERSION` | Names Vera's version for the whole estate |
| Vera Bishop | 5.2.54 | `vera_bishop/VERSION` | Matches `split_repos/vera-bishop` |
| QAZ Academy | 5.4.93 | `qaz_academy/VERSION` | Live tree |
| QAZ Academy mirror | 5.2.0 | `split_repos/qaz-academy/qaz_academy/VERSION` | Not tracked in the main repo (`git ls-files split_repos` is empty); stale local clone |
| QAZ Academy frozen snapshot | 5.2.0 | `v5.2.0/qaz_academy/VERSION` | Frozen history; must not change |
| QAZ Store | 1.00 | `QAZ app restructured/VERSION` | Same visible version as QAZ-GEMSTONE; hard-coded copies (ERR-08) |
| QAZ-GEMSTONE Android app | versionName 1.00, versionCode 1 | separate repo, commit `70ec7bf` | Separate product, same visible number as QAZ Store |
| Rootless Sword | 1.00 | `qaz_app/rpg.py` `GAME_VERSION` | Separate game version with no registry |
| android_host (`vera.host`) | none | `android_host/android/AndroidManifest.xml`, `android_host/build.sh` | Manifest has no `versionCode` or `versionName`; `aapt2 link` has no version flags, so the APK defaults to versionCode 0; no APK is tracked |
| Linux image | 0.1.0 | `linux/VERSION` | Separate product version; fine once registered |

- **Error:** There is no single place that lists all product versions, which version is frozen, which mirror is stale, or which Android build number is valid. The untracked `split_repos/qaz-academy` copy is two minor versions behind the live catalog and is not reported anywhere.
- **Fix ideas:** (a) Root `VERSION.json` with product keys, status (`live`, `frozen`, `mirror`), and a `scripts/version_check.py` that validates VERSION files, pyproject, manifest/build args and docs; report mirrors as warnings; leave snapshots untouched (chosen). (b) Sync every mirror silently during build (not chosen: hides provenance). (c) Copy the live QAZ Academy into `split_repos` and commit it (not chosen: `split_repos` is separate-repo state outside this repo's index).
- **Fix recommendation:** Adopt Section 4. Add `versionName`/`versionCode` inputs to `android_host/android/AndroidManifest.xml` and `android_host/build.sh` (`aapt2 link --version-code N --version-name X`), and record them in `VERSION.json`. Exit test: version check passes; `git ls-files '*.apk'` is still empty unless an evidence APK is intentionally added.
- **Roadmap:** P1.

### ERR-11 - Two app registries disagree and the new apps are unregistered (High)
- **Evidence:** `QAZ app restructured/qaz_app/store.py` hard-codes 7 Store IDs: `rpg`, `academy`, `math`, `terminal`, `qaz-ai`, `vera-ai`, `calculator`. `applications/suites.json` lists 15 IDs: `stitchrip`, `reference-desktop`, `godot-session`, `linux-os`, `android-host`, `qaz-book`, `qaz-academy`, `qaz-persona`, `qaz-terminal`, `qaz-calculator`, `math-engine`, `dictionary-pack`, `vera-bishop`, `vera-panel`, `vera-body`. A search of `applications/registry.json` and `applications/suites.json` for `QAZ app restructured`, `qaz-store`, and `rootless` returns 0 matches. The `apps/` package has modules for QAZ Book, QAZ Calculator, QAZ Persona, QAZ Terminal, Vera Panel and Vera Body only; there is no Store, RPG, Math Generator or keyboard module.
- **Error:** The Store and the repository registry are separate catalogs with different IDs and different sets. Rootless Sword, the Store, the Math Generator and the planned QAZ Pro Keyboard have no registry row, no suite entry and no APP.md record.
- **Fix ideas:** (a) Make `applications/registry.json` plus `applications/suites.json` the single catalog; `apps/catalog.py` and `qaz_app/store.py` read it through a small adapter that maps Store IDs to registry IDs; add `qaz-store`, `rootless-sword`, `math-generator`, `qaz-pro-keyboard` records and a test that both catalogs expose the same apps (chosen). (b) Keep two lists and add a manual sync checklist (not chosen: already drifted). (c) Delete the `apps/` launch surfaces and use only the Store catalog (not chosen: `apps/` is the CLI/launch surface added in commit `207bc5a`).
- **Fix recommendation:** Choose a neutral ID set (`qaz-terminal`, `qaz-persona`, `qaz-ai`, `qaz-calculator`, `rootless-sword`, `qaz-academy`, `math-generator`, `qaz-pro-keyboard`, `qaz-store`) and keep Store display names separate from IDs. Exit test: both `python3 -m apps check` and the Store catalog test read one registry and list the same apps.
- **Roadmap:** P1 and P7.

### ERR-12 - New apps lack approved app records and evidence (Medium)
- **Evidence:** `python3 -m applications.check` prints `OK applications=15 approved=12 incomplete=3 suites=valid registry=applications/registry.json`. The three incomplete entries are `android-host`, `dictionary-pack` and `linux-os` in `applications/incomplete/`. There is no `applications/approved/qaz-store/APP.md`, `rootless-sword`, `math-generator` or `qaz-pro-keyboard` record.
- **Error:** New products cannot be audited through the existing registry process.
- **Fix ideas:** (a) Add registry rows and APP.md records with launch commands, evidence paths and exit criteria; mark QAZ Pro Keyboard incomplete until an IME build and device test exist (chosen). (b) Mark them approved with no evidence (not chosen: violates the registry rule in `applications/incomplete/README.md`). (c) Skip the registry for Store apps (not chosen: the audit trail breaks).
- **Fix recommendation:** Add records as part of P1/P4; keep `QAZ Pro Keyboard` and `android_host` incomplete until build/device evidence exists. Do not raise the approved count without evidence.
- **Roadmap:** P1.

### ERR-13 - No keyboard or IME code exists in the repository (High for the flagship)
- **Evidence:** A repository-wide search over `android_host`, `apps`, `applications`, `QAZ app restructured`, `stitchreaperos`, `qaz_academy` and `linux/config` finds no `InputMethodService`, method XML, keyboard layout or Gboard switch code. `android_host/README.md` says the Android piece is a read-only storage host (`CAPS` reports `read=true;write=false;sensors=none`) and has no device test. `android_host/src` has 4 Kotlin files (host service, JVM tool, test, MainActivity). Linux has a keyboard-surface accelerator map (`linux/config/keyboard-surface.json`) but no on-screen keyboard.
- **Error:** The requested QAZ Pro hacker keyboard with a native Android switch option from Google Keyboard to the QAZ overlay does not exist yet at any layer: no contract, no layout JSON, no IME service, no settings screen, no switching flow.
- **Fix ideas:** (a) Build a separate flagship feature tree (`qaz-pro-keyboard/`) with layout JSON, a stdlib contract package, an Android IME module, a web preview and tests, plus a terminal keybridge; keep `android_host` as the storage host and integrate the IME through a clear contract (chosen). (b) Put the IME into `android_host` as another activity/service (not chosen: mixes storage host and input method, and both use port 8787 ideas and different lifecycles). (c) Fork an existing GPL keyboard (not chosen: this repo is proprietary; GPL code cannot be copied in without a licence change - use ideas only).
- **Fix recommendation:** Follow Section 3 and phases P4-P7. QAZ Pro starts as an incomplete registry entry until an APK is built and tested on a device or emulator.
- **Roadmap:** P4, P5, P6 and P7.

### ERR-14 - QAZ Store HTTP server has unhardened edges (Medium to High)
- **Evidence:** `QAZ app restructured/qaz_app/server.py` sends `Content-Type`, `Content-Length`, `Cache-Control: no-store`, `X-Content-Type-Options: nosniff` and `Referrer-Policy: no-referrer`, but sets no Content-Security-Policy. `do_POST` accepts any mapped route without checking `Origin`, `Host`, `Sec-Fetch-Site` or `Content-Type`. The CLI exposes `--host 0.0.0.0` and the README shows `--host 0.0.0.0 --port 8787`; there is no token or authentication. `do_POST` catches every `Exception` and returns `{"ok": false, "error": str(error)}` with HTTP 400, so an internal bug looks like a user error and its text is returned. `log_message` is silenced, so no local error record exists. Loopback DNS-rebinding protection is absent.
- **Error:** If a user binds the server to a LAN address, any peer can call terminal commands, persona queries, RPG writes and memory writes. Even on loopback, a malicious web page can send simple cross-site POST requests that the server does not reject. Broad exception handling can leak internals and hides faults.
- **Fix ideas:** (a) Add CSP (`default-src 'self'; script-src 'self'; style-src 'self'; object-src 'none'; base-uri 'none'; frame-ancestors 'none'`), reject cross-site `Origin`/`Host`/`Sec-Fetch-Site`, require `Content-Type: application/json`, split validation errors (400) from unexpected errors (500) with a local structured log and request ID, and block `--host 0.0.0.0` unless an explicit `--allow-remote` flag plus a random local token is set (chosen). (b) Keep `0.0.0.0` open with no auth because it is convenient (not chosen: exposes local personas and writes). (c) Add a full account login system (not chosen: too heavy for a local tool; an optional token is enough). (d) Leave `str(error)` in 400 responses (not chosen: leaks internals).
- **Fix recommendation:** Implement (a) in P8 with negative tests in `tests/test_server.py`: cross-origin POST is rejected (403), missing JSON content type is rejected (415), oversized or non-object body is rejected (400/413), an induced internal error returns 500 with no traceback text, and non-loopback bind requires the opt-in flag and token. Exit test: suite passes.
- **Roadmap:** P8.

### ERR-15 - 1.5 GB of archive clutter stays untracked and unignored (Medium)
- **Evidence:** `git status --short` lists 5 untracked root files: `StitchRIP-ARCHIVES-MANIFEST-2026-12-08.txt` (5,805 bytes), `StitchRIP-caches-2026-12-08.zip` (475,310,072 bytes), `StitchRIP-corpora-2026-12-08.zip` (329,504,331 bytes), `StitchRIP-full-2026-12-08.zip` (466,772,614 bytes), `StitchRIP-source-2026-12-08.zip` (246,215,496 bytes). Together the zips are 1,517,802,513 bytes. `.gitignore` has no rule for them.
- **Error:** The worktree is never clean, so real new files are hard to spot. A broad `git add -A` would commit 1.5 GB of archives and the manifest, which the owner explicitly wants kept out of commits.
- **Fix ideas:** (a) Add ignore patterns (`/StitchRIP-*.zip`, `/StitchRIP-ARCHIVES-MANIFEST-*.txt`) and a pre-commit guard that rejects files over a size budget and any StitchRIP archive; optionally move them outside the repo; keep them uncommitted (chosen). (b) Commit them with Git LFS (not chosen: large, against the owner's rule, and not needed for runtime). (c) Delete them (not chosen: they are the owner's archives).
- **Fix recommendation:** Add the `.gitignore` entries and a `scripts/check_no_archives.py` check in P0/P8. Do not add, move or delete the existing archives in this change. Exit test: `git status --short` shows no untracked StitchRIP files and the guard fails if one is staged.
- **Roadmap:** P0 and P8.

### ERR-16 - Master plan contradicts itself on Linux editions and its own version (Medium)
- **Evidence:** `documentation/00_MASTER_PLAN.md` header says `Version 4.23 - 2026-12-02` while the change log contains a v4.24 row dated 2026-12-07. Line 325 still recommends "GNOME 48, Plasma 6.3 and Hyprland (backports) as three separate editions". Line 247 says "Plasma and Hyprland were retired on 2026-12-07" and the v4.24 row records one GNOME edition. Earlier change-log rows describe the retired editions as history, but the line 325 recommendation is written as current guidance.
- **Error:** A reader of the live plan gets two opposite Linux targets. The header version is behind the change log.
- **Fix ideas:** (a) Update the header to 4.24 (or 4.25 after these fixes), mark line 325 as historical and state the GNOME-only recommendation in present tense; add a check that the header version matches the last change-log row (chosen). (b) Delete the old change-log rows (not chosen: history is evidence). (c) Leave it to the reader (not chosen: contradiction stays).
- **Fix recommendation:** Fix in P0 with ERR-03 reordering; add a header/version check to `check_estate.py`.
- **Roadmap:** P0.

### ERR-17 - A historical document was updated with current counts (Low to Medium)
- **Evidence:** `README.md:23` calls `MASTER_ROADMAP.md` historical (v1.0, kept as evidence). Commit `207bc5a` changed three count statements in `MASTER_ROADMAP.md` from 1,597 to 1,614 (lines 113, 216, 328). `documentation/00_MASTER_PLAN.md` work law 3 says snapshots and old plans stay and supersession is recorded, not rewritten.
- **Error:** Updating a historical doc mixes old evidence with new counts and creates one more place for count drift (ERR-04).
- **Fix ideas:** (a) Stop updating historical docs; add a note at the top pointing to the current generated matrix; if a count must change, treat it as a new dated entry, not a silent edit (chosen). (b) Revert the three edits on `MASTER_ROADMAP.md` and keep its 1,597 historical value (also acceptable if treated as evidence; not chosen here because the commit is already pushed and the note is clearer). (c) Keep editing historical docs whenever counts change (not chosen: creates drift and rewrites evidence).
- **Fix recommendation:** Add a status banner to `MASTER_ROADMAP.md` that names it historical and points to `V100.05_test_matrix.md`; leave the current numbers with the banner. Enforce a policy note in CONTRIBUTING.
- **Roadmap:** P0.

### ERR-18 - android_host proof claims are not reproducible from tracked files (Low)
- **Evidence:** `android_host/README.md` has a proof table saying the Android app was "built and signed APK", `apksigner verify` exit 0, and the dex header parsed 1,322 types, 303 external, 0 unresolved. `git ls-files '*.apk'` returns none. The build needs JDK 17, Android SDK platform 34/build-tools 34.0.0 and kotlinc (`android_host/build.sh`), which are not present in this environment. The README also states there is no device test.
- **Error:** These are dated historical claims, not proofs a reader can rerun from this checkout. The manifest has no version fields (ERR-10) and no evidence bundle is tracked.
- **Fix ideas:** (a) Label the proof table as historical, add an evidence manifest format (tool versions, APK hash, command output, date) and rebuild it in CI or on a host with the toolchain; keep the entry incomplete until then (chosen). (b) Remove the claims (not chosen: loses history). (c) Claim the build works without rerunning it (not chosen: false evidence).
- **Fix recommendation:** Add the label and evidence bundle fields in P9; add `android_host` version fields in P1. State clearly in any report that no Android build ran here.
- **Roadmap:** P1 and P9.

### 1.1 Not-chosen ideas register

| ID | Error | Idea not chosen | Reason | Revisit when |
| --- | --- | --- | --- | --- |
| NC-01 | ERR-01/02 | Hand-edit generated volumes or weaken the docs test | The generator overwrites edits; weakening the test hides drift | Never for generated files |
| NC-02 | ERR-03/04 | Keep literal counts in each document | Five copies already disagree | Only if a generator replaces it |
| NC-03 | ERR-08 | One global version for every product | QAZ-GEMSTONE releases in its own repo with versionCode rules | Only if release trains merge |
| NC-04 | ERR-09 | Keep repo-root-only imports | Breaks installed wheels and console use | Never |
| NC-05 | ERR-11 | Keep two app lists with a manual sync checklist | Already drifted | Never |
| NC-06 | ERR-13 | Fork a GPL keyboard into this proprietary repo | Licence conflict; ideas can be studied without copying code | Only with owner licence change |
| NC-07 | ERR-14 | Full account login for a local server | Too heavy; optional token and loopback default are enough | If a hosted deployment is approved |
| NC-08 | ERR-15 | Commit the 1.5 GB archives with Git LFS | Owner rule keeps them out of Git | If the owner asks for an archive repo |
| NC-09 | ERR-16 | Delete old change-log rows | History is evidence | Never |

---

## 2. Scope rule: 3,000 items, chosen and not-chosen ideas

- **Fixed scope:** this update adds **3,000 new features, enhancements and upgrades**, numbered F0001-F3000 in Section 10. Every item has a domain and a roadmap phase tag.
- **Chosen ideas** go into the phase checklists in Section 7. **Not-chosen ideas** stay in the register above with a reason and a revisit trigger. Neither outcome lowers the 3,000-item count.
- **Evidence rule:** a phase is done only when its exit check runs and its evidence is committed. Plans, proposals and source-only code are not runtime proof.
- **Honest limits:** this plan was written in a Linux cloud workspace with Python 3.12 and Node; there is no JDK, Android SDK, kotlinc, device or emulator. Android compilation, IME tests, Gradle lint, device switching and ISO builds are **not** claimed anywhere in this document.
- **Document hygiene:** this plan lives at the repository root, not in `documentation/`, because that planning set has a 64,000-byte file guard and file/item counts checked by `check_estate.py`.

---

## 3. Flagship feature: Terminal and QAZ Pro hacker keyboard

One feature gets the deepest design in this update: **the terminal plus the QAZ Pro hacker keyboard, a QWERTY layout with a native Android switch option from Google Keyboard (Gboard) to the QAZ overlay and back**.

### 3.1 What the feature is

1. **QAZ Pro Keyboard** is a third-party Android input method (`InputMethodService`) with a dark "hacker" QWERTY layout. It adds a terminal row (Esc, Ctrl, Alt, Tab), sticky Ctrl/Alt/Shift/Meta/Fn modifiers, a four-key arrow cluster, an Fn layer for F1-F12/Home/End/PgUp/PgDn/Ins/Del, long-press symbols, macros and a clipboard strip. It runs offline and ships with no `INTERNET` permission.
2. **Native switching:** Android's own input-method framework lists QAZ Pro beside Gboard. While QAZ Pro is the active keyboard, its switch key can move directly to Gboard with `switchInputMethod(gboardId)` or cycle with `switchToNextInputMethod(false)`. From Gboard, the user switches back through Android's system keyboard switcher, the Gboard globe key, or the QAZ companion shortcut/Quick Settings tile that opens the system picker. There is no supported silent switch from Gboard to QAZ Pro and no root requirement.
3. **Terminal bridge:** QAZ Pro sends logical key events with modifier state. In the QAZ Store terminal and an Android terminal app, the Emulator protocol decides the bytes: Ctrl+A is 0x01, Ctrl+[ is ESC, arrows are `ESC [ A` to `ESC [ D`, and modern encodings (kitty keyboard protocol, xterm modifyOtherKeys) are used only when the terminal application asks for them. The keyboard never commits escape sequences as visible text to ordinary text fields.
4. **Desktop parity:** the same layout JSON renders in the QAZ Store web terminal preview (`qaz-pro-keyboard/preview/`) on desktop and mobile, using the same key IDs and chord rules as the Android module.

### 3.2 Switching matrix (what is possible without root)

| Direction | Who acts | API or path | Limit |
| --- | --- | --- | --- |
| QAZ Pro to Gboard, one tap | The active QAZ IME | Find Gboard via `InputMethodManager.enabledInputMethodList` (package `com.google.android.inputmethod.latin`), then `InputMethodService.switchInputMethod(id)` | Works only when Gboard is enabled; otherwise open the picker or settings |
| QAZ Pro to next keyboard | The active QAZ IME | `switchToNextInputMethod(false)` after `shouldOfferSwitchingToNextInputMethod()`; declare `android:supportsSwitchingToNextInputMethod="true"` in the input-method XML | Cycles all enabled IMEs/subtypes |
| QAZ Pro to its own subtypes | The active QAZ IME | `switchToNextInputMethod(true)` or `switchInputMethod(id, subtype)` | Subtypes must be declared in method XML |
| Gboard to QAZ Pro | The user | Android system keyboard switcher button, Gboard globe long-press and pick, or system picker opened by a QAZ shortcut or Quick Settings tile (`InputMethodManager.showInputMethodPicker()`) | An app cannot select an IME; Gboard has no public "activate QAZ" API |
| Any app to enable QAZ Pro | The user | `Settings.ACTION_INPUT_METHOD_SETTINGS`; Android shows the system warning for every non-system IME | App cannot enable itself or disable the warning |
| Switch key visibility | QAZ IME and system | Android 16 adds `onCustomImeSwitcherButtonRequestedVisible(boolean)`: show the in-keyboard switch key when the system hides its own switcher | Guard with `Build.VERSION.SDK_INT` |
| Development and test only | Developer with ADB | `adb shell ime enable`, `adb shell ime set` in a test harness | Never shipped as normal app behavior |

Sources for these limits are in Section 9: Android's "Create an input method" guide, `InputMethodService`, `InputMethodManager`, `KeyboardView` (deprecated since API 29), Gboard Help and the Android 16 behavior pages.

### 3.3 QWERTY hacker layout specification

**Base layer (portrait, 5 rows plus terminal row):**

| Row | Keys |
| --- | --- |
| Terminal row | Esc, Ctrl, Alt, Tab, Left, Down, Up, Right, more/menu |
| Number row | 1 2 3 4 5 6 7 8 9 0 with `! @ # $ % ^ & * ( )` long-press |
| Top letters | Q W E R T Y U I O P with `~ [ ] { }` long-press on chosen keys |
| Home letters | A S D F G H J K L with `- _ = + : ;` long-press |
| Bottom letters | Shift, Z X C V B N M, Backspace, Enter |
| Modifier row | Fn, Symbols, Ctrl, Space (long-press comma/period), Alt, `/`, arrows toggle |

**Layer and modifier rules:**
- **Sticky modifiers:** tap Ctrl/Alt/Shift/Meta/Fn for one-shot latch (highlighted until the next key), double-tap for locked state, tap again to clear. State is visible with an outline and a status-bar label.
- **Fn layer:** F1-F12 on number row; Home/End/PgUp/PgDn/Ins/Del on the right side; numeric keypad on the left; macros M1-M4 on the bottom row.
- **Symbols layer:** code brackets, quotes, pipes, backslash, tilde, `$`, `#`, `>`, `<`, `&&`, `||`, pipes and common shell operators; shell-syntax quick panel.
- **Ctrl+letter:** sends Android `KeyEvent` with `META_CTRL_ON` through `InputConnection.sendKeyEvent` (events tagged `KeyEvent.FLAG_SOFT_KEYBOARD`) or `sendDownUpKeyEvents`; in the terminal bridge this maps to 0x01-0x1A and Ctrl+[ to 0x1B.
- **Alt+letter:** sends `META_ALT_ON`; classic terminal mode maps it to ESC followed by the letter when the terminal app enables that mode.
- **Arrows and F-keys:** sent as hardware-style key events (`KEYCODE_DPAD_*`, `KEYCODE_ESCAPE`, `KEYCODE_TAB`, `KEYCODE_F1`..`KEYCODE_F12`). Ordinary text fields may ignore them; terminals, editors and remote-desktop apps honor them.
- **No text commit for control keys:** the IME uses `commitText` only for printable characters. It does not inject raw escape strings into arbitrary apps.
- **Layout data:** every layout is JSON validated against `contract/layout_schema.json` (key ID, label, long-press array, width weight, action type, modifier flag). Android, the Python contract and the web preview read the same file, so there is one keymap, not three.

### 3.4 Terminal bridge and protocol behavior

- **Keybridge contract (`terminal/contract/keybridge_schema.json`):** a normalized key event `{key, code, modifiers: {ctrl, alt, shift, meta, fn}, repeat, source: "ime"|"web"|"hw"}` and a resolved action `{type: "text"|"key"|"paste"|"macro", bytes, keycode, metaState}`.
- **PTY owner stays `stitchreaperos/terminal/session.py`.** `scripts/check_terminal_ownership.py` allows PTY allocation only there (owner files: `stitchreaperos/terminal/session.py`, `stitchreaperos/tests/test_pointer_render.py`). The new `terminal/session/` facade re-exports it; it must not allocate a PTY. Update the guard if a path changes, never bypass it.
- **Negotiated modern encodings:** the terminal core parses `CSI > flags u` (kitty keyboard protocol push/pop/query) and `modifyOtherKeys` mode 2; the keybridge uses them only when the running application requested them. Otherwise it falls back to legacy xterm bytes (arrows `ESC [ A..D`, Home `ESC [ H`, End `ESC [ F`, F1-F4 `ESC O P..S`, F5-F12 CSI forms).
- **Terminal core upgrades:** OSC 133 shell integration marks, OSC 7 working directory, OSC 8 hyperlinks, OSC 52 clipboard write with confirmation, bracketed paste `?2004`, mouse modes 1000/1002/1003/1006, focus `?1004`, truecolor, UAX #29 grapheme clusters and UAX #11 widths, scrollback ring and search, replay fixtures, screen-reader mode. Full proposal list: F0501-F0825.
- **Safe command table:** the QAZ Store terminal keeps its allow-list dispatcher and safe AST calculator (no host shell, no `eval()`), now with a keybridge for input capture.

### 3.5 Android IME implementation design

- **Module:** `qaz-pro-keyboard/android/` is a Gradle module `:qaz-pro-keyboard` (Kotlin). The canonical source lives in this repository; QAZ-GEMSTONE includes it as a module or receives it through a checked sync script (`scripts/sync_keyboard_module.py --check`). Do not keep two hand-edited copies.
- **Manifest and resources:** service declaration `android.permission.BIND_INPUT_METHOD`, intent filter `android.view.InputMethod`, meta-data `android.view.im` pointing to `@xml/method`; `<input-method android:supportsSwitchingToNextInputMethod="true">` with `<subtype>` entries for `en-US` QWERTY hacker and terminal modes. The settings activity is not exported. No `INTERNET` permission.
- **Input view:** do not use `KeyboardView` (deprecated since API 29). Use a custom `ViewGroup`/Canvas key renderer, or a `ComposeView` that owns its lifecycle because `InputMethodService` is a service, not an activity. Keep the IME service, input connection handling and modifier state machine independent of drawing.
- **Target levels:** keep a practical minimum (API 26-28 baseline is a product choice, not a Play rule) and plan for target API 36: Google Play requires new phone/tablet apps and updates to target Android 16 (API 36) from August 31, 2026. Guard API-36 callbacks with `Build.VERSION.SDK_INT`.
- **Android 14-16 behavior:** use `LocaleManager.getApplicationLocales()` (Android 14) to pick a keyboard language for the foreground app if needed; handle `onCustomImeSwitcherButtonRequestedVisible` and `onShouldVerifyKeyEvent` (Android 16); honor `EditorInfo.isWritingToolsEnabled()` so AI writing tools do not rewrite terminal text.
- **Hardware keyboards:** override `onKeyDown`/`onKeyUp` and forward keys QAZ does not consume; override `onEvaluateInputViewShown`/use `requestShowSelf` when the user wants the modifier row while a physical keyboard is attached.
- **IME test matrix:** plain text field, multi-line editor, web browser input, password field, terminal app, RTL field, CJK input, rotation, split-screen, hardware keyboard attached, Gboard enabled, Gboard disabled, OEM builds.

### 3.6 Native switch option from Google Keyboard to the QAZ overlay

- **Onboarding:** after install, QAZ Pro opens a setup screen with one button to `Settings.ACTION_INPUT_METHOD_SETTINGS`; the user enables QAZ Pro and accepts Android's standard IME warning. The screen explains the two-step switch: enable, then choose.
- **QAZ to Gboard:** `GboardDiscovery.find(enabledInputMethodList)` matches `com.google.android.inputmethod.latin` and returns the `InputMethodInfo.id`. The switch key calls `switchInputMethod(gboardId)` in one tap; if Gboard is not enabled it calls `showInputMethodPicker()` and shows a short hint. Never hard-code the service component.
- **Gboard to QAZ:** Gboard shows its own globe/input-method control when more than one IME is enabled; the user long-presses the globe and picks QAZ Pro, or uses Android's keyboard switcher button near the navigation bar. QAZ adds a companion shortcut and Quick Settings tile that opens the system picker directly (`InputMethodManager.showInputMethodPicker()`); it cannot choose QAZ for the user.
- **Globe key in QAZ:** declare `supportsSwitchingToNextInputMethod="true"`, call `switchToNextInputMethod(false)` when `shouldOfferSwitchingToNextInputMethod()` is true. This works on non-Pixel OEM builds.
- **Android 16:** when the system hides its own switcher, `onCustomImeSwitcherButtonRequestedVisible(true)` must make QAZ's in-keyboard switch button visible. Add a test that checks the callback sets the button state.
- **Honest edge:** an ordinary app or QAZ itself while inactive cannot toggle `enabled_input_methods` or select another IME. ADB or device-owner provisioning can do it for tests, not for shipped behavior.

### 3.7 Privacy, security and accessibility requirements

- **Offline by default:** no `INTERNET` permission; no analytics SDK; settings stored locally.
- **Keystroke handling:** never log keystrokes; no clipboard history unless the user turns it on; mask clipboard previews when `ClipDescription.EXTRA_IS_SENSITIVE` is set; detect password fields through `EditorInfo.inputType` and hide previews/suggestions; honor `IME_FLAG_NO_PERSONALIZED_LEARNING` as a request; respect the Android inline-autofill boundary.
- **System warning:** Android shows the non-system IME warning and QAZ cannot disable it. Document this in the setup screen.
- **Play policy:** follow the Google Play User Data policy and Data safety declaration; disclose nothing collected if the keyboard stays offline.
- **Accessibility:** content descriptions on every key, TalkBack-friendly key labels, 48 dp minimum touch targets, high-contrast theme, one-handed modes, sticky modifiers that do not need a chord, no key sound by default, haptics optional.
- **Terminal safety:** escape-sequence parsing must fail closed, ignore unknown sequences, cap OSC parameter length and never execute clipboard reads. The keybridge rejects unnegotiated raw sequences as text.

### 3.8 Acceptance criteria and non-goals

Acceptance criteria for the first complete move (end of P7):
1. `qaz-pro-keyboard/layouts/qwerty-hacker.json` validates against the schema; a test confirms every letter, digit, modifier, arrow and F-key appears at least once across layers.
2. Python chord tests pass: Ctrl+A to Ctrl+Z, Ctrl+[, Ctrl+\\, Ctrl+], Ctrl+^, Ctrl+_, Esc, Tab, Enter, Backspace, arrows, Home/End, F1-F12.
3. Android unit tests pass for `ModifierState`, `KeyAction`, `GboardDiscovery` and `SwitchController`; an instrumented smoke test exists (run requires a device/emulator with JDK and SDK, not present here).
4. `method.xml` and manifest are checked by a static test: BIND_INPUT_METHOD, InputMethod filter, meta-data, subtype, supportsSwitchingToNextInputMethod, no INTERNET permission.
5. QAZ-to-Gboard switch path is tested with a fake IME list; picker and settings fallbacks are tested for the missing-Gboard case.
6. QAZ Store terminal accepts keybridge events; desktop preview uses the same layout JSON and renders identically in the mobile dock and desktop rail layouts.
7. No keystroke logging, no network permission, password-field preview hidden.
8. Evidence report lists what ran and what did not; an unbuilt APK is labelled unverified.

Non-goals: silently switching keyboards, root-only features, cloning Gboard, gesture typing/prediction for terminals, cloud sync, changing Gboard, or claiming Play Store approval.

---

## 4. Version unification fix

### 4.1 Target model

Create one root registry, `VERSION.json`, as the only place that declares product versions and release channels. Each package then either reads it or is validated against it by `scripts/version_check.py`.

```json
{
  "schema": 1,
  "updated": "2026-12-16",
  "products": {
    "estate": {"version": "1.1.0", "source": "root", "status": "live"},
    "qaz-store": {"version": "1.01", "path": "packages/qaz_store", "status": "live"},
    "qaz-pro-keyboard": {"version": "0.1.0-dev", "path": "qaz-pro-keyboard", "status": "pre-release"},
    "terminal": {"version": "1.0.0", "path": "packages/stitchreaperos", "status": "live"},
    "qaz-academy": {"version": "5.4.93", "path": "packages/qaz_academy", "status": "live"},
    "vera-bishop": {"version": "5.2.54", "path": "packages/vera_bishop", "status": "live"},
    "math-engine": {"version": "3.0.0", "path": "packages/math_engine", "status": "live"},
    "qaz-persona": {"version": "0.3.0", "path": "packages/qaz_persona", "status": "live"},
    "android-host": {"version": "0.2.0", "android": {"versionName": "0.2.0", "versionCode": 2}, "status": "incomplete"},
    "linux": {"version": "0.1.0", "path": "platform/linux", "status": "live"},
    "qaz-gemstone-android": {"version": "1.00", "android": {"versionName": "1.00", "versionCode": 1}, "repo": "QAZ-GEMSTONE", "status": "external"}
  },
  "frozen": [
    {"name": "v0.4.0", "path": "archive/v0.4.0", "immutable": true},
    {"name": "v5.2.0", "path": "archive/v5.2.0", "immutable": true}
  ]
}
```

Exact starting numbers are proposals; the owner sets the next release numbers. The structural rules are the fix:
- **One product, one key, one namespace.** QAZ Store and QAZ-GEMSTONE Android no longer share a number silently; they have separate keys and separate release tags.
- **Python packages:** each package keeps `VERSION` for setuptools or generated `_version.py`, but `scripts/version_check.py --write` writes them from `VERSION.json`; `--check` fails on any drift. Tests read the version from the package instead of hard-coding `"1.00"`.
- **Distribution version:** `stitchreaper-estate` gets its own `estate` version, not Vera's version. QAZ Store, apps and web assets are included in the wheel or split to a `qaz-store` package (ERR-09).
- **Android:** every Android manifest/build call sets `versionName` and an integer `versionCode` that strictly increases and is never reused (Android versioning rule). `android_host/build.sh` passes `aapt2 link --version-code N --version-name X`; QAZ Pro uses its own namespace and starts at `0.1.0-dev` (versionCode 1). The external QAZ-GEMSTONE repo stays at 1.00/1 until its own release.
- **Frozen snapshots:** `v0.4.0/` and `v5.2.0/` are never rewritten. `split_repos/` mirrors are reported as drift warnings, not silently synced. `artifacts/ci_clean_clone/` copies are treated as evidence copies, not sources.
- **Command surface:** `qaz-store` terminal `version` and `/api/health` read the registry helper and print the Store version plus the wired package versions; server banner reads the same helper. No literal version strings remain in `server.py`, `paths.py` fallback, or tests.

### 4.2 Version-unification tasks

1. Add `VERSION.json` and `scripts/version_check.py` with `--check` and `--write` modes (stdlib only).
2. Replace hard-coded versions in `QAZ app restructured/qaz_app/paths.py`, `server.py`, `tests/test_terminal_sweep.py` and `tests/test_server.py`.
3. Replace the `stitchreaper-estate` dynamic version source and add package/data entries (ERR-09).
4. Add android_host version fields and record them.
5. Add a drift report for `split_repos/` mirrors and frozen snapshots in `scripts/version_check.py --report-mirrors`.
6. Add a negative fixture test for each failure: missing product key, VERSION drift, manifest drift, same version label for two live products, changed frozen snapshot hash.
7. Put the check in `make check` and the CI `release-gate` job.

Exit test: `python3 scripts/version_check.py` exits 0; changing one version in `VERSION.json` and running `--write` updates every derived file; tests pass without literal version edits.

---

## 5. Script hardening and wiring proposals

These proposals support the 3,000 items and the phases. Each gets an ID, a phase and an exit gate. None claims to be implemented yet.

| ID | Proposal | Phase | Exit gate |
| --- | --- | --- | --- |
| H-01 | One check runner (`scripts/run_checks.py`) that runs each gate and writes JSON results with exit codes | P11 | Runner returns non-zero on any failure; JSON schema tested |
| H-02 | Fix Makefile wiring: `store-test`, single `apps-test` declaration, complete `help`, every target documented | P0 | `make -n test` lists all six suites; help coverage test |
| H-03 | CI: run `make release-gate`, Store tests, docs-current check and estate check on Python 3.11/3.12 | P0/P11 | Clean-clone CI job passes; comment matches jobs |
| H-04 | Derive every test-count mention from generated `V100.05`; remove hard-coded expected counts | P0 | `check_estate.py` and `recount_estate.py` share one derived value |
| H-05 | Regenerate docs after tree changes; add a check that fails on stale parts | P0 | `docs/build_all.py --check` exits 0 |
| H-06 | `.gitignore` + pre-commit guard for StitchRIP archives, manifests and files over the size budget | P0/P8 | Staging an archive fails; `git status` clean of archives |
| H-07 | Store server: CSP, Origin/Host/Sec-Fetch-Site, JSON content type, 400 vs 500, request IDs, local logs | P8 | Negative tests for each case pass |
| H-08 | Store server: loopback bind default; non-loopback needs explicit flag and token; state dir 0700 | P8 | Bind-guard tests pass; CLI help states the risk |
| H-09 | Version registry and check script (Section 4) | P1 | `version_check.py` passes; drift fixtures fail |
| H-10 | Wheel-content test and console scripts for Store/apps | P1 | Installed wheel serves Store UI and apps registry |
| H-11 | Single app registry: registry.json/suites.json feed `apps/catalog.py` and Store | P1/P7 | Catalog parity test passes |
| H-12 | Terminal ownership guard updated for restructure, PTY still only in `stitchreaperos/terminal/session.py` | P2/P3 | Ownership check passes with new paths |
| H-13 | Keybridge contract test shared by Python, preview JS and Android unit tests | P4/P7 | Same chord fixture produces same bytes in all three |
| H-14 | Keyboard manifest/resource static check in CI | P5 | Missing BIND_INPUT_METHOD, subtype or no-INTERNET guard fails |
| H-15 | Android build/test task on a JDK 17 + SDK 36 host: unit tests, lint, assemble | P5/P11 | Recorded evidence bundle with tool versions and hashes |
| H-16 | Storage conversion pipeline: inventory, hash, licence/provenance, adapt, validate, stage | P9 | One pilot conversion (QAZ 3.0 unit map) passes provenance and tests |
| H-17 | Provenance manifest for every converted asset and APK evidence file | P9 | Hash manifest checked in CI; no untracked binary |
| H-18 | Offline-only checks: no `INTERNET` in keyboard manifest, no network calls in persona tests | P8 | Static and test checks pass |
| H-19 | Safe DOM rule: no `innerHTML` in web client; renderer tests for lesson/terminal/persona output | P8 | Static test finds none; XSS fixtures render as text |
| H-20 | Docs policy: historical docs get a status banner; live plan header matches last change-log row | P0 | Estate check covers header/order; banner present |
| H-21 | Clean-clone reproducibility smoke test for `python3 -m applications.check`, `apps-test`, `store-test` | P11 | Passes from fresh clone with no state directory |
| H-22 | Release evidence ledger row per phase gate (command, exit code, date, commit, limits) | P11/P12 | Every completed checklist row links evidence |

---

## 6. Hierarchical folder restructure

### 6.1 Current top level (36 directories, 15 files)

The root mixes live packages, frozen snapshots, intake downloads, caches, archives, a separate Store folder with a space in its name, Android host code and design assets:

```
Untitled/
├── QAZ app restructured/   # Store shell, terminal table, RPG, web, tests (25 files)
├── apps/                   # launch surfaces + tests
├── applications/           # registry, suites, APP.md, evidence
├── qaz_academy/            # catalog 5.4.93
├── vera_bishop/            # Vera 5.2.54 + Godot assets + tests
├── stitchreaperos/         # OS shell + PTY terminal core
├── math_engine/            # Node generator + templates
├── split_repos/            # untracked separate-repo mirrors
├── android_host/           # read-only Android storage host
├── desktop/, linux/, ue5/  # platform tracks
├── docs/                   # generated volumes + guides + tests
├── documentation/          # planning set (00_MASTER_PLAN, volumes, tools)
├── scripts/                # build and check scripts
├── dictionary_pack/, catalog/, art/, drive_dl/, drive_organization/,
├── intake/, deliverables/, .corpus/, .qaz_import/, .archive-staging/,
├── .upload/, artifacts/, tmp/
├── v0.4.0/, v5.2.0/        # frozen snapshots (never rewrite)
└── StitchRIP-*.zip (4) + manifest   # untracked archives, ~1.5 GB
```

Problems this layout causes: two names for apps (`apps/`, `applications/`), a folder name with spaces (`QAZ app restructured/`), platform code spread across root folders, data mixed with code, archives mixed with source, and no obvious home for the keyboard feature.

### 6.2 Target layout (proposed, phased)

Top level becomes role-based. **Terminal** and **QAZ Pro Keyboard** get top-level product folders because they are the flagship feature of this update.

```
Untitled/
├── VERSION.json                  # single version registry (Section 4)
├── README.md  LICENSE  Makefile  pyproject.toml  CONTRIBUTING.md
├── UPDATE_MASTERPLAN.md  UPDATE_MASTERPLAN.pdf
├── apps/                         # launch surfaces, one module per app + tests
├── applications/                 # registry.json, suites.json, APP.md, evidence
├── terminal/                     # FEATURE: terminal product root
│   ├── README.md
│   ├── contract/                 # keybridge schema, modifier matrix, escape tables
│   ├── session/                  # thin facade over stitchreaperos PTY owner
│   ├── store/                    # Store command table + safe calculator adapter
│   ├── web/                      # transcript renderer + input capture
│   └── tests/
├── qaz-pro-keyboard/             # FEATURE: flagship QAZ Pro keyboard
│   ├── README.md
│   ├── contract/                 # qaz_keyboard: schema, chord resolver, bridge types
│   ├── layouts/                  # qwerty-hacker.json, terminal-row, symbols, themes
│   ├── protocol/                 # KEY_EVENTS.md, SWITCHING.md, PRIVACY.md
│   ├── android/                  # Kotlin IME module (Gradle)
│   ├── preview/                  # browser overlay preview (desktop parity)
│   └── tests/
├── packages/                     # canonical Python packages
│   ├── stitchreaperos/           # OS shell + PTY terminal core (only PTY owner)
│   ├── qaz_store/                # was QAZ app restructured/qaz_app (+ web/)
│   ├── qaz_academy/
│   ├── vera_bishop/
│   ├── qaz_persona/              # checked-in persona package
│   ├── math_engine/
│   └── dictionary_pack/
├── platform/
│   ├── android_host/             # storage host (existing)
│   ├── gemstone/                 # adapter docs for the external QAZ-GEMSTONE repo
│   ├── linux/
│   ├── desktop/
│   └── ue5/
├── data/                         # converted and source data, each with provenance
│   ├── catalog/  corpus/  art/  intake/  drive_dl/  drive_organization/
│   └── deliverables/
├── archive/                      # read-only history and caches
│   ├── v0.4.0/  v5.2.0/  .archive-staging/  .qaz_import/  .juniper_source/
│   ├── artifacts/  archive_extract/  vera_src/
│   └── (StitchRIP archives stay outside Git or ignored here; build/, tmp/,
│        egg-info/ are generated and ignored)
├── docs/                         # generated volumes + guides + tests (contract)
├── planning/                     # was documentation/ (00_MASTER_PLAN, volumes, tools)
├── scripts/                      # build, version, check, conversion scripts
└── .github/workflows/
```

### 6.3 Detailed subtree for the emphasized feature

```
qaz-pro-keyboard/
├── README.md
├── contract/
│   ├── qaz_keyboard/
│   │   ├── __init__.py
│   │   ├── layout.py             # load + validate layout JSON
│   │   ├── chords.py             # modifier state -> key action / terminal bytes
│   │   └── bridge.py             # KeyEvent <-> keybridge schema
│   ├── layout_schema.json
│   └── keybridge_schema.json
├── layouts/
│   ├── qwerty-hacker.json        # base QWERTY + long-press + modifiers
│   ├── qwerty-hacker-terminal.json
│   ├── symbols.json
│   └── themes/
│       ├── hacker-dark.json
│       ├── high-contrast.json
│       └── oled-black.json
├── protocol/
│   ├── KEY_EVENTS.md             # Ctrl/Alt/Esc/Tab/arrows/F-keys encoding
│   ├── SWITCHING.md              # Gboard discovery, picker, globe key, Android 16
│   └── PRIVACY.md                # offline, password fields, clipboard, policy
├── android/
│   ├── build.gradle.kts
│   ├── src/main/AndroidManifest.xml
│   ├── src/main/res/xml/method.xml
│   ├── src/main/res/xml/subtypes.xml
│   ├── src/main/kotlin/qaz/keyboard/
│   │   ├── QazProImeService.kt
│   │   ├── QazKeyboardView.kt
│   │   ├── KeyAction.kt
│   │   ├── ModifierState.kt
│   │   ├── SwitchController.kt
│   │   ├── GboardDiscovery.kt
│   │   └── settings/KeyboardSettingsActivity.kt
│   ├── src/test/kotlin/qaz/keyboard/     # unit tests (JVM)
│   └── src/androidTest/kotlin/qaz/keyboard/  # device smoke tests
├── preview/
│   ├── index.html
│   ├── keyboard.js
│   └── keyboard.css
└── tests/
    ├── test_layout_schema.py
    ├── test_qwerty_coverage.py
    ├── test_chord_resolver.py
    └── test_bridge_contract.py

terminal/
├── README.md
├── contract/
│   ├── keybridge_schema.json
│   ├── modifier_matrix.json
│   └── escape_sequences.json
├── session/                      # facade only; PTY owner remains packages/stitchreaperos/terminal/session.py
├── store/                        # command table + safe calculator + term integrations
├── web/                          # transcript renderer, input capture, a11y
└── tests/
```

### 6.4 Migration rules (phase P2)

1. **No big-bang move.** Create `terminal/`, `qaz-pro-keyboard/`, `packages/`, `platform/`, `data/` and `archive/` incrementally. Each move lands with import shims so every old path still works for one release.
2. **Keep old entry points as wrappers.** `QAZ app restructured/run.py` becomes a thin wrapper that calls `packages/qaz_store/run.py`; `python3 "QAZ app restructured/run.py"` keeps working. Its tests move with a `-t packages/qaz_store` target; an alias test checks the wrapper starts the same runtime.
3. **Move only with guards updated in the same commit:** `pyproject.toml` package discovery, Makefile targets, `.github/workflows`, `scripts/check_terminal_ownership.py` allowed owner path, `docs/build_all.py` roots, `check_estate.py` planning paths, `applications/check.py` registry paths and `qaz_app/paths.py` workspace discovery.
4. **Do not move frozen snapshots' contents.** `archive/v0.4.0/` and `archive/v5.2.0/` keep their internal layout and byte content; only their top-level folder moves if the owner wants it, with hash evidence. `v5.2.0/qaz_academy/VERSION` stays 5.2.0.
5. **Data keeps provenance.** Every folder under `data/` gets a `PROVENANCE.json` entry with source path, hash, licence status, conversion script and date. Untrusted intake and Drive downloads are read-only until converted.
6. **Archives never enter Git.** StitchRIP zips and the manifest are ignored and moved outside the tracked tree by the owner's choice, or left untracked at root with ignore rules (ERR-15).
7. **Rollback:** each restructure commit is independently revertible; no commit mixes a move with a behavior change unless the wrapper requires it.

---

## 7. Roadmap phases and checklist

Each phase ends with an exit gate. A checkbox is ticked only when the exit gate's evidence is committed. The 3,000 catalogue items are the detailed backlog; the checklist is the order of work.

### Phase summary

| Phase | Name | Goal | Exit gate |
| --- | --- | --- | --- |
| P0 | Truth and baseline | Fix all verified errors, regenerate docs, make checks agree | `docs/build_all.py --check`, `docs-test`, `check_estate.py`, `make test` pass |
| P1 | Version unification and wiring | One VERSION.json registry, packaging, registry parity | `version_check.py` passes; wheel test passes; registry parity test passes |
| P2 | Restructure foundation | New role-based tree with shims and updated guards | Old entry points still run; new tests pass; ownership check passes |
| P3 | Terminal upgrade | Terminal core protocols, keybridge, accessibility, replay | Terminal suite and key encoding golden tests pass |
| P4 | QAZ Pro contract and layouts | Layout JSON schema, QWERTY hacker layout, Python contract, web preview | Schema/coverage/chord tests pass; preview renders in both Store layouts |
| P5 | QAZ Pro Android IME MVP | InputMethodService, custom view, method.xml, sticky modifiers, terminal row | Android unit tests pass on a JDK/SDK host; manifest static check passes |
| P6 | Gboard switch UX | QAZ to Gboard one-tap, globe key, picker fallback, onboarding, Android 16 button callback | SwitchController unit tests pass; device switch evidence or honest gap recorded |
| P7 | Terminal-keyboard-Store integration | Shared keybridge, Store terminal input, desktop preview parity | Cross-language chord fixture matches; Store tests pass |
| P8 | Hardening | Server CSP/origin/token, privacy, accessibility, script hardening, archive guard | All negative security tests pass |
| P9 | Storage conversion | Convert stored files and Drive files with provenance | Pilot conversions pass schema/provenance tests |
| P10 | Feature waves | Execute the 3,000 catalogue items in 12 domain waves | Each wave closes with tests and evidence ledger rows |
| P11 | CI, tests and evidence gates | All checks in CI, Python matrix, clean clone | CI green on supported matrix; evidence ledger complete |
| P12 | Release and docs | Release notes, version cut, migration guide, rollback note | Tag matches VERSION.json; release checklist signed |

### Phase P0 - Truth and baseline
- [ ] P0-01 Regenerate generated docs from the tree and commit the four stale parts (ERR-01, ERR-02).
- [ ] P0-02 Fix state check: derive test count from `V100.05`, fix `02_INDEX.md` (lines 275, 289, 294), `V08.04_DOCS_ROADMAP.md:40`, `check_estate.py:52`, `recount_estate.py:37` (ERR-03, ERR-04).
- [ ] P0-03 Reorder `00_MASTER_PLAN.md` change-log rows (v4.23 before v4.24), update the header to 4.24/4.25, replace the three-edition recommendation at line 325 with the GNOME-only ruling (ERR-16).
- [ ] P0-04 Add the historical-status banner to `MASTER_ROADMAP.md` (ERR-17).
- [ ] P0-05 Update `README.md`: test counts via commands, `apps` and Store tests, backlog number from plan index, docs-check statement (ERR-05).
- [ ] P0-06 Fix Makefile: single `apps-test` declaration, add `store-test`, update `help`; add help coverage check (ERR-06).
- [ ] P0-07 Add `.gitignore` entries for `StitchRIP-*.zip` and `StitchRIP-ARCHIVES-MANIFEST-*.txt` and a pre-commit archive guard; leave the archives untouched (ERR-15).
- [ ] P0-08 Run and record: `python3 docs/build_all.py --check`, `python3 -m unittest discover -s docs/tests -t .`, `python3 documentation/tools/check_estate.py`, `make -k test`.
- **Exit:** all P0 checks pass; no archive is staged; commit message lists the fixed errors.

### Phase P1 - Version unification and wiring
- [ ] P1-01 Add `VERSION.json` and `scripts/version_check.py` with `--check`, `--write`, `--report-mirrors` (Section 4).
- [ ] P1-02 Remove hard-coded version literals from Store paths, server banner, RPG test expectations and server tests.
- [ ] P1-03 Fix `pyproject.toml`: estate version, include `apps` and `qaz_app` with package data, console scripts, or split `qaz-store`; add wheel-content test (ERR-09).
- [ ] P1-04 Add android_host `versionName`/`versionCode` and pass them to `aapt2 link`; register in `VERSION.json` (ERR-10).
- [ ] P1-05 Make `applications/suites.json` and `registry.json` the single app catalog; add Store, Rootless Sword, Math Generator and QAZ Pro Keyboard records; add catalog parity test (ERR-11, ERR-12).
- [ ] P1-06 Add negative fixtures for version drift and missing products.
- **Exit:** `python3 scripts/version_check.py` passes; both catalog views list the same apps; wheel test passes.

### Phase P2 - Restructure foundation
- [ ] P2-01 Create `terminal/`, `qaz-pro-keyboard/`, `packages/`, `platform/`, `data/`, `archive/` with README and ownership notes (Section 6).
- [ ] P2-02 Move Store package to `packages/qaz_store/` with wrappers at `QAZ app restructured/run.py`; update tests path and Makefile.
- [ ] P2-03 Update path discovery, pyproject package find, check scripts and terminal ownership guard in the same commit.
- [ ] P2-04 Add provenance manifests and data READMEs; keep frozen snapshots unchanged.
- **Exit:** old commands and new paths both run; `python3 scripts/check_terminal_ownership.py` passes; docs regenerate cleanly.

### Phase P3 - Terminal upgrade
- [ ] P3-01 Land the keybridge contract and golden fixtures for Ctrl/Alt/Esc/Tab/arrows/F-keys (Section 3.4).
- [ ] P3-02 Add OSC 133/7/8/52, bracketed paste, mouse/focus modes, truecolor with capability negotiation.
- [ ] P3-03 Add grapheme/width handling, bounded scrollback + search, replay fixtures, title sanitizer, output caps.
- [ ] P3-04 Add screen-reader mode, keyboard-only navigation, theme/font profiles.
- [ ] P3-05 Keep PTY allocation only in `stitchreaperos/terminal/session.py`; facade has no PTY code.
- **Exit:** terminal suite and new conformance fixtures pass; no raw escape text is committed by the Store terminal.

### Phase P4 - QAZ Pro contract and layouts
- [ ] P4-01 Define `layout_schema.json`, `keybridge_schema.json`, layout versioning and validation errors.
- [ ] P4-02 Author `qwerty-hacker.json`, terminal row, symbols, Fn layer, themes, one-handed/split variants.
- [ ] P4-03 Implement Python `qaz_keyboard` contract (layout load, modifier state machine, chord resolver).
- [ ] P4-04 Build `preview/` with the same JSON and a desktop/mobile layout parity test.
- [ ] P4-05 Add coverage test: all letters, digits, modifiers, arrows, F1-F12 exist.
- **Exit:** schema, coverage, chord and preview tests pass.

### Phase P5 - QAZ Pro Android IME MVP
- [ ] P5-01 Add Gradle module and manifest: BIND_INPUT_METHOD, `android.view.InputMethod`, `@xml/method`, subtype, `supportsSwitchingToNextInputMethod`, no INTERNET.
- [ ] P5-02 Implement `QazProImeService` and custom key view (no deprecated `KeyboardView`); handle rotation, multi-touch, `onStartInputView`, input types.
- [ ] P5-03 Implement sticky modifiers, terminal row, Fn layer, long-press symbols, haptics/sound preferences.
- [ ] P5-04 Implement hardware-key forwarding and `onEvaluateInputViewShown` behavior.
- [ ] P5-05 Add JVM unit tests and instrumented smoke tests; build on a JDK 17 + SDK 36 host; record evidence (not claimed here).
- **Exit:** unit tests and static manifest checks pass; APK evidence bundle recorded or item stays open.

### Phase P6 - Gboard switch UX
- [ ] P6-01 Implement `GboardDiscovery` from `enabledInputMethodList` (package `com.google.android.inputmethod.latin`), no hard-coded component.
- [ ] P6-02 Implement QAZ to Gboard one-tap `switchInputMethod(id)`, globe key `switchToNextInputMethod(false)`, `shouldOfferSwitchingToNextInputMethod`.
- [ ] P6-03 Implement fallbacks: system picker, `ACTION_INPUT_METHOD_SETTINGS`, first-run onboarding, switch-back hint.
- [ ] P6-04 Add companion shortcut/Quick Settings tile opening the system picker; document that Gboard to QAZ stays user-mediated.
- [ ] P6-05 Add Android 16 `onCustomImeSwitcherButtonRequestedVisible` handling and `onShouldVerifyKeyEvent` policy.
- [ ] P6-06 Record device evidence for both directions or state exactly what was not tested.
- **Exit:** switch unit tests pass with fake IME lists; no root or hidden API used.

### Phase P7 - Terminal-keyboard-Store integration
- [ ] P7-01 Connect keybridge events to the Store terminal route and runtime; update `/api/terminal` schema if needed.
- [ ] P7-02 Ship the Store preview using `qaz-pro-keyboard/layouts/` and shared chords.
- [ ] P7-03 Add Store apps for QAZ Pro Keyboard preview/settings and register them.
- [ ] P7-04 Run the QAZ Store 64-test suite inside `make test`; add keyboard-bridge and CSP/origin tests in P8.
- **Exit:** cross-language fixture matches; Store and terminal tests pass.

### Phase P8 - Hardening, privacy, accessibility
- [ ] P8-01 Store server: CSP, Origin/Host/Sec-Fetch-Site, JSON content type, 400/500 split, request IDs, logs, loopback/token guard (ERR-14).
- [ ] P8-02 State-dir permission 0700, atomic RPG saves, crash-safe memory appends, export/import with validation.
- [ ] P8-03 Scripts: archive guard, secrets scanner, subprocess allowlists, timeouts, path containment, size budgets.
- [ ] P8-04 Keyboard privacy: no network, password fields, sensitive clipboard, no keystroke logs, learning flag.
- [ ] P8-05 Accessibility: WCAG 2.2 focus, target size, screen-reader terminal and keyboard labels.
- **Exit:** negative tests for every hardening claim pass; no `innerHTML` in web client.

### Phase P9 - Storage conversion
- [ ] P9-01 Build inventory + hash + licence/provenance gate for `intake/`, `drive_dl/`, `.corpus/`, `dictionary_pack/`, `archives` (Section 8).
- [ ] P9-02 Pilot 1: convert QAZ 3.0 unit map (`.qaz_import/`) into Academy draft modules with migration sheet.
- [ ] P9-03 Pilot 2: convert `qaz_education` Markdown/PDF packs and the math compendium into Academy/Math drafts.
- [ ] P9-04 Pilot 3: convert Vera dialogue state machine and RPG tutor into Rootless Sword NPC/Vera bridge drafts.
- [ ] P9-05 Pilot 4: build a read-only Codex search index for Store/Academy search.
- **Exit:** each pilot has provenance hashes, licence status, schema validation and tests.

### Phase P10 - Feature waves
- [ ] P10-01 Wave A: flagship + terminal items (F0001-F0825) executed by phase owners across P4-P7.
- [ ] P10-02 Wave B: Store, hardening and version/docs items (F0826-F1100, F2401-F3000).
- [ ] P10-03 Wave C: learning apps and RPG (F1101-F1750).
- [ ] P10-04 Wave D: personas, Android and Linux platforms (F1751-F2400).
- [ ] P10-05 Each wave closes with tests, evidence ledger rows and a changelog entry; no item closes on a prose claim.
- **Exit:** all 3,000 items are either done with evidence, explicitly deferred with reason, or rejected with a recorded decision.

### Phase P11 - CI, tests and evidence gates
- [ ] P11-01 CI runs `make release-gate`, Store tests, estate check and docs-current check on Python 3.11 and 3.12.
- [ ] P11-02 Clean-clone smoke test runs `applications.check`, `apps-test`, `store-test`.
- [ ] P11-03 Evidence ledger (`docs` or `planning` evidence row per gate) is filled and linked.
- [ ] P11-04 Workflow YAML lint passes (`actionlint`), workflow comment matches jobs.
- **Exit:** CI green on both Python versions and clean clone.

### Phase P12 - Release
- [ ] P12-01 Cut QAZ Store 1.01 (or owner choice), QAZ Pro Keyboard 0.1.0 release candidate, keep QAZ Academy 5.4.93 and Vera 5.2.54 unless separately bumped.
- [ ] P12-02 Update release notes, migration guide, rollback note, version compatibility matrix.
- [ ] P12-03 Tag matches VERSION.json; build artifacts and evidence are attached; Play/F-Droid steps are listed only if actually run.
- **Exit:** release checklist complete; open items listed with owners.

---

## 8. Reuse and conversion plan for files already in storage

The repository and connected Drive already hold usable material. Nothing was downloaded or converted while writing this plan; Drive was searched read-only on 2026-12-16. Every conversion must pass a provenance and licence gate first. No GPL code is copied into this proprietary repo; ideas and specs can be re-authored.

| Source (storage location) | What is there | Conversion or use | Target | Gate |
| --- | --- | --- | --- | --- |
| `.qaz_import/QAZ_3.0_MASTER_PLAN.md`, `QAZ_3.0_MASTER_ROADMAP.md` (64 KB) | 26-unit QAZ curriculum, Units 0-1 full content, Units 2-25 topic intents, folder architecture | Convert to draft modules/lessons with a label migration sheet; add as a new track or appended modules | `packages/qaz_academy` drafts; QAZ Store Academy reads catalog automatically | Provenance note; 13-part lesson validator; no overwrite of live catalog |
| `intake/random_finds_2026-10-28/` (212 MB; 298 md, 10 pdf, 22 zip) | QAZ science/computing curriculum packs v1-v7, math and logic compendiums, Vera script workbook and roadmap, dialogue state machine, Vera Codex Mobius 0.3.0 | Parse Markdown/PDF text into lesson drafts, quizzes and glossary entries; keep source hashes | `data/intake/` then Academy/Math drafts | Licence check; text extraction hash; duplicate detector |
| `intake/.../VERA_BISHOP_RPG_TUTOR_NPC_v1.2.0_DIALOGUE_STATE_MACHINE.zip` and `VERA_DIALOGUE_STATE_MACHINE.md` | Dialogue states for a Vera tutor NPC | Re-author as Rootless Sword NPC dialogue hooks and Vera tool route spec (do not copy code blindly) | `qaz-pro-keyboard` unrelated; `qaz_app/rpg.py` hooks, Vera docs | Licence and ownership check; dialogue schema test |
| `Math compendium` (`Project_QAZ_Mathematics_Master_Compendium_All_Files_v1.md` in Drive; 249,857 bytes) + math packs in intake | Mathematics curriculum text | Convert to example sets, topic tags and template coverage notes | `math_engine` docs/tests and Academy math drafts | Provenance hash; template coverage test |
| `dictionary_pack/v1_8/` (2.2 MB CSV/pack) | Offline visual dictionary pilot and coverage CSV | Build Academy glossary, keyboard word-card previews (opt-in, off in terminals) and English-first lesson vocabulary | `packages/dictionary_pack`, keyboard suggestion data | Hash check (`dictionary_pack/check.py`), licence review |
| `.corpus/qaz_codex/codex.sqlite3` (51 MB) | Searchable QAZ Codex corpus database | Build a read-only search adapter for Academy and Store terminal search; no writes to source DB | `data/corpus/` + search API | Read-only connection test; index schema and snippet sanitization |
| `catalog/` (756 KB) | Notion exports, unit crosswalk, GitHub sync, migration reports | Convert selected planned modules and checklists into backlog items, not claims | `data/catalog/`, planning backlog | Migration manifest; dedupe against live catalog |
| `drive_dl/` (244 MB; 89 files) | Restored Vera core files (brain, thought lattice, GUI), forge docs, APK manifest, Vera migration logs | Audit against current `vera_bishop` 5.2.54; use as reference, tests or migration fixtures only | `data/drive_dl/`; Vera reference tests | Provenance and licence check; do not overwrite canonical code |
| `art/stitchreaperos/` (2.1 MB; concept board PNG, boot concepts HTML, art direction) | Visual identity concepts | Convert to boot frames or QAZ Pro keyboard theme reference; keep original | `data/art/`, keyboard themes, boot assets | Asset provenance; no trademark misuse |
| `vera_bishop/limbs/godot_project` (121 files) | Godot shell assets and scripts | Reuse non-character UI assets for RPG battle art or preview; keep Godot project intact | Rootless Sword UI / `qaz-pro-keyboard/preview` | Licence/ownership; asset manifest |
| `ue5/` (38 MB; 48 files) and Drive `StitchReaper_3D_Production_Pack_v1.1.zip` (46.6 MB), `.glb`/`.obj` pairs, `TIIPS_DEV30_GATE_C19_*` overlay | UE5 scaffold, character meshes, retopo scripts, overlay docs | Keep PC-first UE5 source-only; extract character portraits for RPG cards only if licence allows; archive overlay docs as reference | `platform/ue5/`, `data/art/` | Provenance; do not claim UE5 builds |
| `StitchRIP-*.zip` (4 zips, ~1.52 GB) and `StitchRIP-ARCHIVES-MANIFEST-2026-12-08.txt` | Full/caches/corpora/source archives | Allow-list extraction only (docs, small datasets); verify SHA-256 against manifest; never commit zips | `data/` candidates; manifest in `data/` metadata | Manifest hash check; size budget; owner approval |
| `v0.4.0/` (32 MB) and `v5.2.0/` (43 MB) snapshots | Frozen releases with tests and docs | Use as regression fixtures and lesson-diff references; never edit contents | `archive/`; test fixtures | Frozen hashes; no writes |
| `.upload/` (8.6 MB; two Vera zips 5.2.15, 5.2.16), `.archive-staging/` (22 MB StitchReaperOS_2026-10-24) | Older snapshots and migration sources | Extract version diffs for migration tests and provenance notes | `archive/`, `tests/data/` | Hash and licence check |
| Drive `StitchReaperOS snapshot 2026-12-05` folder and `StitchRIP-Idea Upgrade.zip` (13 KB) | Snapshot pointer and idea upgrade archive | Compare snapshot to local tree; convert idea list into backlog candidate rows | planning backlog | Download not done; hash and provenance on fetch |
| Drive `VERA_BISHOP_RPG_TUTOR_NPC...zip`, `01_Vera_Bishop_Profile.png`, `Vera_Bishop_Clean_Artbook_Pages.zip` (3.4 MB), `Vera_Bishop_Clean_Pages_Contact_Sheet.jpg`, `06-08_*.png` | Vera artbook pages and extra character art | Use as reference/portraits for RPG cards or keyboard themes with provenance | `data/art/` | Ownership check; style guide |
| Drive docs `Project_QAZ_Science_*`, `Project_QAZ_Syllabus_*`, `QAZ_Computing_IT_*`, `README_QAZ_v1_5.md`, `qaz_storage_quickstart_v1_4.py`, `qaz_test_results_combined_v1_6.txt`, `SHA256SUMS_QAZ_v1_4.txt`, `StitchReaper_Technical_Education_Manual.docx` | Curriculum packs, old quickstart and test logs | Extract curriculum gaps, storage test cases and historical test counts (as history only) | Academy drafts; test fixtures | Provenance; historical-only label for test logs |
| `drive_organization/` and `deliverables/` | Drive inventory, provenance records and prompt docs | Link converted assets to their source records; extend the provenance ledger | `data/drive_organization/`, `data/deliverables/` | Existing `check.py` scripts remain green |

**Conversion pipeline (P9):**
1. Inventory: list path, size, SHA-256, type, date, owner.
2. Licence and provenance gate: unknown licence means "reference only", never shipped text/code.
3. Classify: accept, adapt, reference, reject. Record one outcome per source.
4. Convert: Markdown/PDF text extraction, CSV to JSON, image resizing/theming, ZIP allow-list extraction; store the conversion script beside the output.
5. Validate: schema, 13-part lesson validator, duplicate check, link check, no PII/secrets, size budget.
6. Stage: write into `data/` or the target package with a `PROVENANCE.json` entry; never overwrite frozen snapshots or live canonical sources.
7. Report: converted rows, rejected rows with reasons, hashes, tests run.

---

## 9. Research basis and sources

Research was done on 2026-12-16. The main findings shape Section 3, Section 4 and the hardening proposals.

### 9.1 Android input methods and keyboard switching

- An Android keyboard is an `InputMethodService` with `BIND_INPUT_METHOD`, an `android.view.InputMethod` intent filter, `@xml/method` meta-data and subtype declarations. `KeyboardView` is deprecated since API 29; a custom view or a `ComposeView` (with owner wiring because the IME is a service) is the modern path. Source: Android Developers, "Create an input method" (updated December 2025), `KeyboardView` reference.
- Only the active IME may call `switchInputMethod(id)`. Ordinary apps may open `InputMethodManager.showInputMethodPicker()` or `Settings.ACTION_INPUT_METHOD_SETTINGS` but cannot select an IME. Source: `InputMethodManager`, `InputMethodService`.
- QAZ can offer one-tap QAZ to Gboard by finding `com.google.android.inputmethod.latin` in `enabledInputMethodList` and calling `switchInputMethod(id)`. Gboard to QAZ stays user-mediated (system switcher, Gboard globe pick, or picker opened by a shortcut). No public Gboard activation API exists. Sources: Gboard Help "Set up Gboard", "Fix problems with Gboard"; Android `InputMethodManager` security notes.
- Android 16 (API 36) adds `onCustomImeSwitcherButtonRequestedVisible(boolean)`, `onShouldVerifyKeyEvent(KeyEvent)` and `EditorInfo.isWritingToolsEnabled()`; Google Play requires target API 36 for new phone/tablet apps and updates from August 31, 2026. Sources: `InputMethodService`, `EditorInfo`, Play target API requirement page.
- Privacy: non-system IMEs trigger an unavoidable Android warning; Play User Data policy and Data safety apply; use `IME_FLAG_NO_PERSONALIZED_LEARNING`, hide password-field previews, mask sensitive clipboard previews (`EXTRA_IS_SENSITIVE`), and avoid network permission. Sources: Google Play User Data policy (updated October 2026), Android "Secure Clipboard Handling" (September 2024).
- Open-source references studied for behavior and layout ideas only (licences differ; do not copy GPL code): Hacker's Keyboard (Apache-2.0, old AOSP-derived, sticky Ctrl/Alt/Shift, Fn layer), Unexpected Keyboard (GPL-3.0-only, compact terminal-friendly layout), Termux extra keys (GPL-3.0-only app code, terminal-emulator/view Apache-2.0), HeliBoard (GPL-3.0 overall, layout/themes privacy reference).

### 9.2 Terminal protocols and reference behavior

- xterm control sequences define CSI/OSC behavior, mouse modes 1000/1002/1003/1006, bracketed paste `?2004`, focus `?1004`, truecolor, OSC 52, OSC 8; xterm `ctlseqs` and "Other Modified Keys" cover key encodings.
- Kitty keyboard protocol (`CSI > flags u` push, `CSI < n u` pop, `CSI ? u` query) and xterm `modifyOtherKeys` are application-requested encodings; a terminal must fall back to legacy bytes when they are not negotiated.
- OSC 133 shell integration (prompt/command marks), OSC 7 CWD, OSC 52 read being a security risk, and screen-reader/DOM accessibility patterns (xterm.js screenReaderMode) are strong terminal upgrade candidates.
- Unicode UAX #29 grapheme clusters and UAX #11 width handling are needed for correct cursor movement and backspace.
- Python `pty`/`termios`/`os.openpty` are Unix-only and remain the single PTY authority in `stitchreaperos/terminal/session.py`.

### 9.3 Web, Python and release engineering

- Web hardening: strict CSP, Trusted Types, CSRF defenses, `Sec-Fetch-Site`, body limits before parsing (413), loopback bind and DNS-rebinding care, SSE for one-way streams, service workers for offline app shell, WCAG 2.2 (focus appearance, target size, etc.), performance budgets (LCP <= 2.5 s, INP <= 200 ms, CLS <= 0.1).
- Python packaging: `pyproject.toml` specification, package/namespace separation per distribution, typing, logging, SBOM and attestations; a wheel must contain its data files.
- Android release: `versionCode` must strictly increase and never be reused; `versionName` is user-visible; lint, signing, Baseline Profiles and macrobenchmarks belong in gates; Room 3.x requires KSP; F-Droid requires FLOSS licensing (relevant if a GPL-based keyboard is ever considered).

### 9.4 Sources (accessed 2026-12-16)

- Android Developers, "Create an input method": https://developer.android.com/develop/ui/views/touch-and-input/creating-input-method
- Android Developers, `InputMethodService`: https://developer.android.com/reference/android/inputmethodservice/InputMethodService
- Android Developers, `InputMethodManager`: https://developer.android.com/reference/android/view/inputmethod/InputMethodManager
- Android Developers, `KeyboardView` (deprecated since API 29): https://developer.android.com/reference/android/inputmethodservice/KeyboardView
- Android Developers, `ComposeView`: https://developer.android.com/reference/kotlin/androidx/compose/ui/platform/ComposeView
- Android Developers, `EditorInfo`: https://developer.android.com/reference/android/view/inputmethod/EditorInfo
- Android Developers, target API level requirement: https://developer.android.com/google/play/requirements/target-sdk
- Android Developers, Android 15 behavior changes: https://developer.android.com/about/versions/15/behavior-changes-all
- Android Developers, Android 16 behavior changes: https://developer.android.com/about/versions/16/behavior-changes-all
- Android Developers, secure clipboard handling: https://developer.android.com/privacy-and-security/risks/secure-clipboard-handling
- Android Developers, autofill with IMEs: https://developer.android.com/identity/autofill/ime-autofill
- Google Play User Data policy: https://support.google.com/googleplay/android-developer/answer/18265346
- Gboard Help, "Set up Gboard": https://support.google.com/gboard/answer/6380730
- Gboard Help, "Fix problems with Gboard": https://support.google.com/gboard/answer/9058584
- Hacker's Keyboard: https://github.com/klausw/hackerskeyboard and FAQ https://github.com/klausw/hackerskeyboard/wiki/FrequentlyAskedQuestions
- Unexpected Keyboard: https://github.com/Julow/Unexpected-Keyboard and key values https://github.com/Julow/Unexpected-Keyboard/blob/master/doc/Possible-key-values.md
- Termux touch keyboard wiki: https://wiki.termux.dev/wiki/Touch_Keyboard and licence https://github.com/termux/termux-app/blob/master/LICENSE.md
- HeliBoard: https://github.com/HeliBorg/HeliBoard
- xterm control sequences: https://invisible-island.net/xterm/ctlseqs/ctlseqs.html and modified keys https://invisible-island.net/xterm/modified-keys.html
- Kitty keyboard protocol: https://sw.kovidgoyal.net/kitty/keyboard-protocol/
- Unicode UAX #29: https://www.unicode.org/reports/tr29/ and UAX #11: https://www.unicode.org/reports/tr11/
- Python `pty`: https://docs.python.org/3/library/pty.html and `termios`: https://docs.python.org/3/library/termios.html
- tmux manual: https://man.openbsd.org/tmux.1
- xterm.js screen reader mode: https://xtermjs.org/docs/api/terminal/interfaces/iterminaloptions
- MDN CSP guide: https://developer.mozilla.org/en-US/docs/Web/Security/Practical_implementation_guides/CSP
- MDN CSRF guide: https://developer.mozilla.org/en-US/docs/Web/Security/Attacks/CSRF
- OWASP REST Security Cheat Sheet: https://cheatsheetseries.owasp.org/cheatsheets/REST_Security_Cheat_Sheet.html
- OWASP API4:2023 Unrestricted Resource Consumption: https://owasp.org/API-Security/editions/2023/en/0xa4-unrestricted-resource-consumption/
- RFC 8252 (OAuth for native apps, loopback section): https://www.ietf.org/rfc/rfc8252.html
- MDN Server-sent events: https://developer.mozilla.org/en-US/docs/Web/API/Server-sent_events/Using_server-sent_events
- MDN Progressive web apps caching: https://developer.mozilla.org/en-US/docs/Web/Progressive_web_apps/Guides/Caching
- WCAG 2.2: https://www.w3.org/TR/wcag22
- web.dev Web Vitals: https://web.dev/articles/vitals
- Python packaging specification: https://packaging.python.org/en/latest/specifications/pyproject-toml
- Python packaging namespace packages: https://packaging.python.org/guides/packaging-namespace-packages
- CPython SBOM example: https://devguide.python.org/security/sbom
- Android app versioning: https://developer.android.com/studio/publish/versioning
- Android app signing: https://developer.android.com/tools/publishing/app-signing
- Android lint: https://developer.android.com/studio/write/lint
- Baseline Profiles: https://developer.android.com/topic/performance/baselineprofiles/overview
- Macrobenchmark: https://developer.android.com/topic/performance/benchmarking/macrobenchmark-overview
- Room releases: https://developer.android.com/jetpack/androidx/releases/room
- F-Droid inclusion policy: https://f-droid.org/en/docs/Inclusion_Policy

---

## 10. The 3,000 new features, enhancements and upgrades

This catalogue is the committed scope of the update: **3,000 numbered items** (F0001-F3000). Each item is a proposal, not a delivered feature. The phase tag names the roadmap phase in Section 7. Items were generated from domain-specific feature lists and templates, deduplicated, and counted before this file was written. File paths in item text use the current tree names (before the P2 restructure). Nothing in this list changes version 1.00 behavior until its phase gate passes.

| Domain | Count | Phase | First ID | Last ID | Focus |
| --- | ---: | --- | --- | --- | --- |
| Keyboard Core | 250 | P4 | F0001 | F0250 | QAZ Pro keyboard layouts, keys, themes and core contract |
| Keyboard Android IME | 250 | P5-P6 | F0251 | F0500 | Android InputMethodService, Gboard discovery and switching UX |
| Terminal | 325 | P3 | F0501 | F0825 | Terminal core, protocols, session, accessibility and keybridge |
| Store and Web | 275 | P7 | F0826 | F1100 | QAZ Store shell, web GUI, server and accessibility |
| Academy | 250 | P10 | F1101 | F1350 | QAZ Academy catalog, lessons, search and imports |
| Math | 200 | P10 | F1351 | F1550 | Math Generator and safe calculator |
| Rootless Sword | 200 | P10 | F1551 | F1750 | Rootless Sword RPG engine, saves, UI and content hooks |
| Personas | 250 | P10 | F1751 | F2000 | QAZ AI, Vera Bishop and separate memory scopes |
| Android Platform | 200 | P9 | F2001 | F2200 | android_host, QAZ-GEMSTONE integration and device platform |
| Linux Platform | 200 | P10 | F2201 | F2400 | Linux payload, packaging and keyboard surface |
| Hardening and Wiring | 300 | P8 | F2401 | F2700 | Script hardening, security checks and project wiring |
| Version Docs CI Release | 300 | P1-P2 | F2701 | F3000 | Version unification, docs, CI and release tooling |
| **Total** | **3000** | **P1-P12** | **F0001** | **F3000** | **3,000 proposals** |

### 10.1 Keyboard Core - 250 items (P4)

- **F0001** [P4] Add sticky Ctrl latch with one-shot and locked states to the QAZ Pro keyboard core and layout schema
- **F0002** [P4] Add a per-app profile option for sticky Ctrl latch with one-shot and locked states
- **F0003** [P4] Add an editable settings entry with a plain-language note for sticky Ctrl latch with one-shot and locked states
- **F0004** [P4] Add a deterministic keymap test that covers sticky Ctrl latch with one-shot and locked states in terminal and text fields
- **F0005** [P4] Add accessible labels, focus order and high-contrast states for sticky Ctrl latch with one-shot and locked states
- **F0006** [P4] Wire sticky Ctrl latch with one-shot and locked states into the desktop web preview with live layout reload
- **F0007** [P4] Add a conflict check and a local diagnostic for sticky Ctrl latch with one-shot and locked states
- **F0008** [P4] Add sticky Alt latch with one-shot and locked states to the QAZ Pro keyboard core and layout schema
- **F0009** [P4] Add a per-app profile option for sticky Alt latch with one-shot and locked states
- **F0010** [P4] Add an editable settings entry with a plain-language note for sticky Alt latch with one-shot and locked states
- **F0011** [P4] Add a deterministic keymap test that covers sticky Alt latch with one-shot and locked states in terminal and text fields
- **F0012** [P4] Add accessible labels, focus order and high-contrast states for sticky Alt latch with one-shot and locked states
- **F0013** [P4] Wire sticky Alt latch with one-shot and locked states into the desktop web preview with live layout reload
- **F0014** [P4] Add a conflict check and a local diagnostic for sticky Alt latch with one-shot and locked states
- **F0015** [P4] Add sticky Shift latch with one-shot and locked states to the QAZ Pro keyboard core and layout schema
- **F0016** [P4] Add a per-app profile option for sticky Shift latch with one-shot and locked states
- **F0017** [P4] Add an editable settings entry with a plain-language note for sticky Shift latch with one-shot and locked states
- **F0018** [P4] Add a deterministic keymap test that covers sticky Shift latch with one-shot and locked states in terminal and text fields
- **F0019** [P4] Add accessible labels, focus order and high-contrast states for sticky Shift latch with one-shot and locked states
- **F0020** [P4] Wire sticky Shift latch with one-shot and locked states into the desktop web preview with live layout reload
- **F0021** [P4] Add a conflict check and a local diagnostic for sticky Shift latch with one-shot and locked states
- **F0022** [P4] Add sticky Meta/Super latch to the QAZ Pro keyboard core and layout schema
- **F0023** [P4] Add a per-app profile option for sticky Meta/Super latch
- **F0024** [P4] Add an editable settings entry with a plain-language note for sticky Meta/Super latch
- **F0025** [P4] Add a deterministic keymap test that covers sticky Meta/Super latch in terminal and text fields
- **F0026** [P4] Add accessible labels, focus order and high-contrast states for sticky Meta/Super latch
- **F0027** [P4] Wire sticky Meta/Super latch into the desktop web preview with live layout reload
- **F0028** [P4] Add a conflict check and a local diagnostic for sticky Meta/Super latch
- **F0029** [P4] Add sticky Fn layer latch to the QAZ Pro keyboard core and layout schema
- **F0030** [P4] Add a per-app profile option for sticky Fn layer latch
- **F0031** [P4] Add an editable settings entry with a plain-language note for sticky Fn layer latch
- **F0032** [P4] Add a deterministic keymap test that covers sticky Fn layer latch in terminal and text fields
- **F0033** [P4] Add accessible labels, focus order and high-contrast states for sticky Fn layer latch
- **F0034** [P4] Wire sticky Fn layer latch into the desktop web preview with live layout reload
- **F0035** [P4] Add a conflict check and a local diagnostic for sticky Fn layer latch
- **F0036** [P4] Add a terminal row with Esc, Ctrl, Alt and Tab to the QAZ Pro keyboard core and layout schema
- **F0037** [P4] Add a per-app profile option for a terminal row with Esc, Ctrl, Alt and Tab
- **F0038** [P4] Add an editable settings entry with a plain-language note for a terminal row with Esc, Ctrl, Alt and Tab
- **F0039** [P4] Add a deterministic keymap test that covers a terminal row with Esc, Ctrl, Alt and Tab in terminal and text fields
- **F0040** [P4] Add accessible labels, focus order and high-contrast states for a terminal row with Esc, Ctrl, Alt and Tab
- **F0041** [P4] Wire a terminal row with Esc, Ctrl, Alt and Tab into the desktop web preview with live layout reload
- **F0042** [P4] Add a conflict check and a local diagnostic for a terminal row with Esc, Ctrl, Alt and Tab
- **F0043** [P4] Add a dedicated Tab and Esc pair to the QAZ Pro keyboard core and layout schema
- **F0044** [P4] Add a per-app profile option for a dedicated Tab and Esc pair
- **F0045** [P4] Add an editable settings entry with a plain-language note for a dedicated Tab and Esc pair
- **F0046** [P4] Add a deterministic keymap test that covers a dedicated Tab and Esc pair in terminal and text fields
- **F0047** [P4] Add accessible labels, focus order and high-contrast states for a dedicated Tab and Esc pair
- **F0048** [P4] Wire a dedicated Tab and Esc pair into the desktop web preview with live layout reload
- **F0049** [P4] Add a conflict check and a local diagnostic for a dedicated Tab and Esc pair
- **F0050** [P4] Add a four-key arrow cluster to the QAZ Pro keyboard core and layout schema
- **F0051** [P4] Add a per-app profile option for a four-key arrow cluster
- **F0052** [P4] Add an editable settings entry with a plain-language note for a four-key arrow cluster
- **F0053** [P4] Add a deterministic keymap test that covers a four-key arrow cluster in terminal and text fields
- **F0054** [P4] Add accessible labels, focus order and high-contrast states for a four-key arrow cluster
- **F0055** [P4] Wire a four-key arrow cluster into the desktop web preview with live layout reload
- **F0056** [P4] Add a conflict check and a local diagnostic for a four-key arrow cluster
- **F0057** [P4] Add an F1-F12 function layer to the QAZ Pro keyboard core and layout schema
- **F0058** [P4] Add a per-app profile option for an F1-F12 function layer
- **F0059** [P4] Add an editable settings entry with a plain-language note for an F1-F12 function layer
- **F0060** [P4] Add a deterministic keymap test that covers an F1-F12 function layer in terminal and text fields
- **F0061** [P4] Add accessible labels, focus order and high-contrast states for an F1-F12 function layer
- **F0062** [P4] Wire an F1-F12 function layer into the desktop web preview with live layout reload
- **F0063** [P4] Add a conflict check and a local diagnostic for an F1-F12 function layer
- **F0064** [P4] Add Home, End, PgUp, PgDn, Ins and Del keys to the QAZ Pro keyboard core and layout schema
- **F0065** [P4] Add a per-app profile option for Home, End, PgUp, PgDn, Ins and Del keys
- **F0066** [P4] Add an editable settings entry with a plain-language note for Home, End, PgUp, PgDn, Ins and Del keys
- **F0067** [P4] Add a deterministic keymap test that covers Home, End, PgUp, PgDn, Ins and Del keys in terminal and text fields
- **F0068** [P4] Add accessible labels, focus order and high-contrast states for Home, End, PgUp, PgDn, Ins and Del keys
- **F0069** [P4] Wire Home, End, PgUp, PgDn, Ins and Del keys into the desktop web preview with live layout reload
- **F0070** [P4] Add a conflict check and a local diagnostic for Home, End, PgUp, PgDn, Ins and Del keys
- **F0071** [P4] Add long-press alternate symbols on every letter key to the QAZ Pro keyboard core and layout schema
- **F0072** [P4] Add a per-app profile option for long-press alternate symbols on every letter key
- **F0073** [P4] Add an editable settings entry with a plain-language note for long-press alternate symbols on every letter key
- **F0074** [P4] Add a deterministic keymap test that covers long-press alternate symbols on every letter key in terminal and text fields
- **F0075** [P4] Add accessible labels, focus order and high-contrast states for long-press alternate symbols on every letter key
- **F0076** [P4] Wire long-press alternate symbols on every letter key into the desktop web preview with live layout reload
- **F0077** [P4] Add a conflict check and a local diagnostic for long-press alternate symbols on every letter key
- **F0078** [P4] Add a QWERTY hacker base layer to the QAZ Pro keyboard core and layout schema
- **F0079** [P4] Add a per-app profile option for a QWERTY hacker base layer
- **F0080** [P4] Add an editable settings entry with a plain-language note for a QWERTY hacker base layer
- **F0081** [P4] Add a deterministic keymap test that covers a QWERTY hacker base layer in terminal and text fields
- **F0082** [P4] Add accessible labels, focus order and high-contrast states for a QWERTY hacker base layer
- **F0083** [P4] Wire a QWERTY hacker base layer into the desktop web preview with live layout reload
- **F0084** [P4] Add a conflict check and a local diagnostic for a QWERTY hacker base layer
- **F0085** [P4] Add a compact one-handed left layout to the QAZ Pro keyboard core and layout schema
- **F0086** [P4] Add a per-app profile option for a compact one-handed left layout
- **F0087** [P4] Add an editable settings entry with a plain-language note for a compact one-handed left layout
- **F0088** [P4] Add a deterministic keymap test that covers a compact one-handed left layout in terminal and text fields
- **F0089** [P4] Add accessible labels, focus order and high-contrast states for a compact one-handed left layout
- **F0090** [P4] Wire a compact one-handed left layout into the desktop web preview with live layout reload
- **F0091** [P4] Add a conflict check and a local diagnostic for a compact one-handed left layout
- **F0092** [P4] Add a compact one-handed right layout to the QAZ Pro keyboard core and layout schema
- **F0093** [P4] Add a per-app profile option for a compact one-handed right layout
- **F0094** [P4] Add an editable settings entry with a plain-language note for a compact one-handed right layout
- **F0095** [P4] Add a deterministic keymap test that covers a compact one-handed right layout in terminal and text fields
- **F0096** [P4] Add accessible labels, focus order and high-contrast states for a compact one-handed right layout
- **F0097** [P4] Wire a compact one-handed right layout into the desktop web preview with live layout reload
- **F0098** [P4] Add a conflict check and a local diagnostic for a compact one-handed right layout
- **F0099** [P4] Add a landscape split layout to the QAZ Pro keyboard core and layout schema
- **F0100** [P4] Add a per-app profile option for a landscape split layout
- **F0101** [P4] Add an editable settings entry with a plain-language note for a landscape split layout
- **F0102** [P4] Add a deterministic keymap test that covers a landscape split layout in terminal and text fields
- **F0103** [P4] Add accessible labels, focus order and high-contrast states for a landscape split layout
- **F0104** [P4] Wire a landscape split layout into the desktop web preview with live layout reload
- **F0105** [P4] Add a conflict check and a local diagnostic for a landscape split layout
- **F0106** [P4] Add a tablet two-pane key layout to the QAZ Pro keyboard core and layout schema
- **F0107** [P4] Add a per-app profile option for a tablet two-pane key layout
- **F0108** [P4] Add an editable settings entry with a plain-language note for a tablet two-pane key layout
- **F0109** [P4] Add a deterministic keymap test that covers a tablet two-pane key layout in terminal and text fields
- **F0110** [P4] Add accessible labels, focus order and high-contrast states for a tablet two-pane key layout
- **F0111** [P4] Wire a tablet two-pane key layout into the desktop web preview with live layout reload
- **F0112** [P4] Add a conflict check and a local diagnostic for a tablet two-pane key layout
- **F0113** [P4] Add a foldable cover-screen layout to the QAZ Pro keyboard core and layout schema
- **F0114** [P4] Add a per-app profile option for a foldable cover-screen layout
- **F0115** [P4] Add an editable settings entry with a plain-language note for a foldable cover-screen layout
- **F0116** [P4] Add a deterministic keymap test that covers a foldable cover-screen layout in terminal and text fields
- **F0117** [P4] Add accessible labels, focus order and high-contrast states for a foldable cover-screen layout
- **F0118** [P4] Wire a foldable cover-screen layout into the desktop web preview with live layout reload
- **F0119** [P4] Add a conflict check and a local diagnostic for a foldable cover-screen layout
- **F0120** [P4] Add a numeric keypad layer to the QAZ Pro keyboard core and layout schema
- **F0121** [P4] Add a per-app profile option for a numeric keypad layer
- **F0122** [P4] Add an editable settings entry with a plain-language note for a numeric keypad layer
- **F0123** [P4] Add a deterministic keymap test that covers a numeric keypad layer in terminal and text fields
- **F0124** [P4] Add accessible labels, focus order and high-contrast states for a numeric keypad layer
- **F0125** [P4] Wire a numeric keypad layer into the desktop web preview with live layout reload
- **F0126** [P4] Add a conflict check and a local diagnostic for a numeric keypad layer
- **F0127** [P4] Add a cursor-movement pad to the QAZ Pro keyboard core and layout schema
- **F0128** [P4] Add a per-app profile option for a cursor-movement pad
- **F0129** [P4] Add an editable settings entry with a plain-language note for a cursor-movement pad
- **F0130** [P4] Add a deterministic keymap test that covers a cursor-movement pad in terminal and text fields
- **F0131** [P4] Add accessible labels, focus order and high-contrast states for a cursor-movement pad
- **F0132** [P4] Wire a cursor-movement pad into the desktop web preview with live layout reload
- **F0133** [P4] Add a conflict check and a local diagnostic for a cursor-movement pad
- **F0134** [P4] Add a macro key row to the QAZ Pro keyboard core and layout schema
- **F0135** [P4] Add a per-app profile option for a macro key row
- **F0136** [P4] Add an editable settings entry with a plain-language note for a macro key row
- **F0137** [P4] Add a deterministic keymap test that covers a macro key row in terminal and text fields
- **F0138** [P4] Add accessible labels, focus order and high-contrast states for a macro key row
- **F0139** [P4] Wire a macro key row into the desktop web preview with live layout reload
- **F0140** [P4] Add a conflict check and a local diagnostic for a macro key row
- **F0141** [P4] Add a clipboard strip to the QAZ Pro keyboard core and layout schema
- **F0142** [P4] Add a per-app profile option for a clipboard strip
- **F0143** [P4] Add an editable settings entry with a plain-language note for a clipboard strip
- **F0144** [P4] Add a deterministic keymap test that covers a clipboard strip in terminal and text fields
- **F0145** [P4] Add accessible labels, focus order and high-contrast states for a clipboard strip
- **F0146** [P4] Wire a clipboard strip into the desktop web preview with live layout reload
- **F0147** [P4] Add a conflict check and a local diagnostic for a clipboard strip
- **F0148** [P4] Add a quick punctuation row to the QAZ Pro keyboard core and layout schema
- **F0149** [P4] Add a per-app profile option for a quick punctuation row
- **F0150** [P4] Add an editable settings entry with a plain-language note for a quick punctuation row
- **F0151** [P4] Add a deterministic keymap test that covers a quick punctuation row in terminal and text fields
- **F0152** [P4] Add accessible labels, focus order and high-contrast states for a quick punctuation row
- **F0153** [P4] Wire a quick punctuation row into the desktop web preview with live layout reload
- **F0154** [P4] Add a conflict check and a local diagnostic for a quick punctuation row
- **F0155** [P4] Add a Ctrl+letter chord resolver to the QAZ Pro keyboard core and layout schema
- **F0156** [P4] Add a per-app profile option for a Ctrl+letter chord resolver
- **F0157** [P4] Add an editable settings entry with a plain-language note for a Ctrl+letter chord resolver
- **F0158** [P4] Add a deterministic keymap test that covers a Ctrl+letter chord resolver in terminal and text fields
- **F0159** [P4] Add accessible labels, focus order and high-contrast states for a Ctrl+letter chord resolver
- **F0160** [P4] Wire a Ctrl+letter chord resolver into the desktop web preview with live layout reload
- **F0161** [P4] Add a conflict check and a local diagnostic for a Ctrl+letter chord resolver
- **F0162** [P4] Add an Alt+letter escape-prefix mode to the QAZ Pro keyboard core and layout schema
- **F0163** [P4] Add a per-app profile option for an Alt+letter escape-prefix mode
- **F0164** [P4] Add an editable settings entry with a plain-language note for an Alt+letter escape-prefix mode
- **F0165** [P4] Add a deterministic keymap test that covers an Alt+letter escape-prefix mode in terminal and text fields
- **F0166** [P4] Add accessible labels, focus order and high-contrast states for an Alt+letter escape-prefix mode
- **F0167** [P4] Wire an Alt+letter escape-prefix mode into the desktop web preview with live layout reload
- **F0168** [P4] Add a conflict check and a local diagnostic for an Alt+letter escape-prefix mode
- **F0169** [P4] Add a key-repeat accelerator to the QAZ Pro keyboard core and layout schema
- **F0170** [P4] Add a per-app profile option for a key-repeat accelerator
- **F0171** [P4] Add an editable settings entry with a plain-language note for a key-repeat accelerator
- **F0172** [P4] Add a deterministic keymap test that covers a key-repeat accelerator in terminal and text fields
- **F0173** [P4] Add accessible labels, focus order and high-contrast states for a key-repeat accelerator
- **F0174** [P4] Wire a key-repeat accelerator into the desktop web preview with live layout reload
- **F0175** [P4] Add a conflict check and a local diagnostic for a key-repeat accelerator
- **F0176** [P4] Add per-key haptic feedback to the QAZ Pro keyboard core and layout schema
- **F0177** [P4] Add a per-app profile option for per-key haptic feedback
- **F0178** [P4] Add an editable settings entry with a plain-language note for per-key haptic feedback
- **F0179** [P4] Add a deterministic keymap test that covers per-key haptic feedback in terminal and text fields
- **F0180** [P4] Add accessible labels, focus order and high-contrast states for per-key haptic feedback
- **F0181** [P4] Wire per-key haptic feedback into the desktop web preview with live layout reload
- **F0182** [P4] Add a conflict check and a local diagnostic for per-key haptic feedback
- **F0183** [P4] Add a key-press popup preview to the QAZ Pro keyboard core and layout schema
- **F0184** [P4] Add a per-app profile option for a key-press popup preview
- **F0185** [P4] Add an editable settings entry with a plain-language note for a key-press popup preview
- **F0186** [P4] Add a deterministic keymap test that covers a key-press popup preview in terminal and text fields
- **F0187** [P4] Add accessible labels, focus order and high-contrast states for a key-press popup preview
- **F0188** [P4] Wire a key-press popup preview into the desktop web preview with live layout reload
- **F0189** [P4] Add a conflict check and a local diagnostic for a key-press popup preview
- **F0190** [P4] Add a dark hacker theme pack to the QAZ Pro keyboard core and layout schema
- **F0191** [P4] Add a per-app profile option for a dark hacker theme pack
- **F0192** [P4] Add an editable settings entry with a plain-language note for a dark hacker theme pack
- **F0193** [P4] Add a deterministic keymap test that covers a dark hacker theme pack in terminal and text fields
- **F0194** [P4] Add accessible labels, focus order and high-contrast states for a dark hacker theme pack
- **F0195** [P4] Wire a dark hacker theme pack into the desktop web preview with live layout reload
- **F0196** [P4] Add a conflict check and a local diagnostic for a dark hacker theme pack
- **F0197** [P4] Add a high-contrast theme to the QAZ Pro keyboard core and layout schema
- **F0198** [P4] Add a per-app profile option for a high-contrast theme
- **F0199** [P4] Add an editable settings entry with a plain-language note for a high-contrast theme
- **F0200** [P4] Add a deterministic keymap test that covers a high-contrast theme in terminal and text fields
- **F0201** [P4] Add accessible labels, focus order and high-contrast states for a high-contrast theme
- **F0202** [P4] Wire a high-contrast theme into the desktop web preview with live layout reload
- **F0203** [P4] Add a conflict check and a local diagnostic for a high-contrast theme
- **F0204** [P4] Add a small-screen compact mode to the QAZ Pro keyboard core and layout schema
- **F0205** [P4] Add a per-app profile option for a small-screen compact mode
- **F0206** [P4] Add an editable settings entry with a plain-language note for a small-screen compact mode
- **F0207** [P4] Add a deterministic keymap test that covers a small-screen compact mode in terminal and text fields
- **F0208** [P4] Add accessible labels, focus order and high-contrast states for a small-screen compact mode
- **F0209** [P4] Wire a small-screen compact mode into the desktop web preview with live layout reload
- **F0210** [P4] Add a conflict check and a local diagnostic for a small-screen compact mode
- **F0211** [P4] Add a large-key accessibility mode to the QAZ Pro keyboard core and layout schema
- **F0212** [P4] Add a per-app profile option for a large-key accessibility mode
- **F0213** [P4] Add an editable settings entry with a plain-language note for a large-key accessibility mode
- **F0214** [P4] Add a deterministic keymap test that covers a large-key accessibility mode in terminal and text fields
- **F0215** [P4] Add accessible labels, focus order and high-contrast states for a large-key accessibility mode
- **F0216** [P4] Wire a large-key accessibility mode into the desktop web preview with live layout reload
- **F0217** [P4] Add a conflict check and a local diagnostic for a large-key accessibility mode
- **F0218** [P4] Add an RTL-aware modifier row to the QAZ Pro keyboard core and layout schema
- **F0219** [P4] Add a per-app profile option for an RTL-aware modifier row
- **F0220** [P4] Add an editable settings entry with a plain-language note for an RTL-aware modifier row
- **F0221** [P4] Add a deterministic keymap test that covers an RTL-aware modifier row in terminal and text fields
- **F0222** [P4] Add accessible labels, focus order and high-contrast states for an RTL-aware modifier row
- **F0223** [P4] Wire an RTL-aware modifier row into the desktop web preview with live layout reload
- **F0224** [P4] Add a conflict check and a local diagnostic for an RTL-aware modifier row
- **F0225** [P4] Add a QWERTZ fallback layout to the QAZ Pro keyboard core and layout schema
- **F0226** [P4] Add a per-app profile option for a QWERTZ fallback layout
- **F0227** [P4] Add an editable settings entry with a plain-language note for a QWERTZ fallback layout
- **F0228** [P4] Add a deterministic keymap test that covers a QWERTZ fallback layout in terminal and text fields
- **F0229** [P4] Add accessible labels, focus order and high-contrast states for a QWERTZ fallback layout
- **F0230** [P4] Wire a QWERTZ fallback layout into the desktop web preview with live layout reload
- **F0231** [P4] Add a conflict check and a local diagnostic for a QWERTZ fallback layout
- **F0232** [P4] Add an AZERTY fallback layout to the QAZ Pro keyboard core and layout schema
- **F0233** [P4] Add a per-app profile option for an AZERTY fallback layout
- **F0234** [P4] Add an editable settings entry with a plain-language note for an AZERTY fallback layout
- **F0235** [P4] Add a deterministic keymap test that covers an AZERTY fallback layout in terminal and text fields
- **F0236** [P4] Add accessible labels, focus order and high-contrast states for an AZERTY fallback layout
- **F0237** [P4] Wire an AZERTY fallback layout into the desktop web preview with live layout reload
- **F0238** [P4] Add a conflict check and a local diagnostic for an AZERTY fallback layout
- **F0239** [P4] Add a Dvorak overlay layout to the QAZ Pro keyboard core and layout schema
- **F0240** [P4] Add a per-app profile option for a Dvorak overlay layout
- **F0241** [P4] Add an editable settings entry with a plain-language note for a Dvorak overlay layout
- **F0242** [P4] Add a deterministic keymap test that covers a Dvorak overlay layout in terminal and text fields
- **F0243** [P4] Add accessible labels, focus order and high-contrast states for a Dvorak overlay layout
- **F0244** [P4] Wire a Dvorak overlay layout into the desktop web preview with live layout reload
- **F0245** [P4] Add a conflict check and a local diagnostic for a Dvorak overlay layout
- **F0246** [P4] Add a Colemak overlay layout to the QAZ Pro keyboard core and layout schema
- **F0247** [P4] Add a per-app profile option for a Colemak overlay layout
- **F0248** [P4] Add an editable settings entry with a plain-language note for a Colemak overlay layout
- **F0249** [P4] Add a deterministic keymap test that covers a Colemak overlay layout in terminal and text fields
- **F0250** [P4] Add accessible labels, focus order and high-contrast states for a Colemak overlay layout

### 10.2 Keyboard Android IME - 250 items (P5-P6)

- **F0251** [P5-P6] Implement the InputMethodService declaration with BIND_INPUT_METHOD in the QAZ Pro IME module with a unit test
- **F0252** [P5-P6] Add a manifest or resource entry for the InputMethodService declaration with BIND_INPUT_METHOD, verified by a build-time check
- **F0253** [P5-P6] Add an IME test for the InputMethodService declaration with BIND_INPUT_METHOD across a text field, a terminal and a password field
- **F0254** [P5-P6] Add a privacy review note and settings copy for the InputMethodService declaration with BIND_INPUT_METHOD
- **F0255** [P5-P6] Wire the InputMethodService declaration with BIND_INPUT_METHOD into the QAZ Store keyboard settings handoff
- **F0256** [P5-P6] Add a fallback path for the InputMethodService declaration with BIND_INPUT_METHOD on OEM and older Android builds
- **F0257** [P5-P6] Record an evidence fixture for the InputMethodService declaration with BIND_INPUT_METHOD in the keyboard verification report
- **F0258** [P5-P6] Harden the InputMethodService declaration with BIND_INPUT_METHOD against injection, stale input connections and rotation changes
- **F0259** [P5-P6] Implement the android.view.InputMethod intent filter in the QAZ Pro IME module with a unit test
- **F0260** [P5-P6] Add a manifest or resource entry for the android.view.InputMethod intent filter, verified by a build-time check
- **F0261** [P5-P6] Add an IME test for the android.view.InputMethod intent filter across a text field, a terminal and a password field
- **F0262** [P5-P6] Add a privacy review note and settings copy for the android.view.InputMethod intent filter
- **F0263** [P5-P6] Wire the android.view.InputMethod intent filter into the QAZ Store keyboard settings handoff
- **F0264** [P5-P6] Add a fallback path for the android.view.InputMethod intent filter on OEM and older Android builds
- **F0265** [P5-P6] Record an evidence fixture for the android.view.InputMethod intent filter in the keyboard verification report
- **F0266** [P5-P6] Harden the android.view.InputMethod intent filter against injection, stale input connections and rotation changes
- **F0267** [P5-P6] Implement the method.xml input-method resource with an en-US QWERTY subtype in the QAZ Pro IME module with a unit test
- **F0268** [P5-P6] Add a manifest or resource entry for the method.xml input-method resource with an en-US QWERTY subtype, verified by a build-time check
- **F0269** [P5-P6] Add an IME test for the method.xml input-method resource with an en-US QWERTY subtype across a text field, a terminal and a password field
- **F0270** [P5-P6] Add a privacy review note and settings copy for the method.xml input-method resource with an en-US QWERTY subtype
- **F0271** [P5-P6] Wire the method.xml input-method resource with an en-US QWERTY subtype into the QAZ Store keyboard settings handoff
- **F0272** [P5-P6] Add a fallback path for the method.xml input-method resource with an en-US QWERTY subtype on OEM and older Android builds
- **F0273** [P5-P6] Record an evidence fixture for the method.xml input-method resource with an en-US QWERTY subtype in the keyboard verification report
- **F0274** [P5-P6] Harden the method.xml input-method resource with an en-US QWERTY subtype against injection, stale input connections and rotation changes
- **F0275** [P5-P6] Implement a terminal subtype for shell apps in the QAZ Pro IME module with a unit test
- **F0276** [P5-P6] Add a manifest or resource entry for a terminal subtype for shell apps, verified by a build-time check
- **F0277** [P5-P6] Add an IME test for a terminal subtype for shell apps across a text field, a terminal and a password field
- **F0278** [P5-P6] Add a privacy review note and settings copy for a terminal subtype for shell apps
- **F0279** [P5-P6] Wire a terminal subtype for shell apps into the QAZ Store keyboard settings handoff
- **F0280** [P5-P6] Add a fallback path for a terminal subtype for shell apps on OEM and older Android builds
- **F0281** [P5-P6] Record an evidence fixture for a terminal subtype for shell apps in the keyboard verification report
- **F0282** [P5-P6] Harden a terminal subtype for shell apps against injection, stale input connections and rotation changes
- **F0283** [P5-P6] Implement a hacker QWERTY subtype with extra keys in the QAZ Pro IME module with a unit test
- **F0284** [P5-P6] Add a manifest or resource entry for a hacker QWERTY subtype with extra keys, verified by a build-time check
- **F0285** [P5-P6] Add an IME test for a hacker QWERTY subtype with extra keys across a text field, a terminal and a password field
- **F0286** [P5-P6] Add a privacy review note and settings copy for a hacker QWERTY subtype with extra keys
- **F0287** [P5-P6] Wire a hacker QWERTY subtype with extra keys into the QAZ Store keyboard settings handoff
- **F0288** [P5-P6] Add a fallback path for a hacker QWERTY subtype with extra keys on OEM and older Android builds
- **F0289** [P5-P6] Record an evidence fixture for a hacker QWERTY subtype with extra keys in the keyboard verification report
- **F0290** [P5-P6] Harden a hacker QWERTY subtype with extra keys against injection, stale input connections and rotation changes
- **F0291** [P5-P6] Implement an input view created without the deprecated KeyboardView in the QAZ Pro IME module with a unit test
- **F0292** [P5-P6] Add a manifest or resource entry for an input view created without the deprecated KeyboardView, verified by a build-time check
- **F0293** [P5-P6] Add an IME test for an input view created without the deprecated KeyboardView across a text field, a terminal and a password field
- **F0294** [P5-P6] Add a privacy review note and settings copy for an input view created without the deprecated KeyboardView
- **F0295** [P5-P6] Wire an input view created without the deprecated KeyboardView into the QAZ Store keyboard settings handoff
- **F0296** [P5-P6] Add a fallback path for an input view created without the deprecated KeyboardView on OEM and older Android builds
- **F0297** [P5-P6] Record an evidence fixture for an input view created without the deprecated KeyboardView in the keyboard verification report
- **F0298** [P5-P6] Harden an input view created without the deprecated KeyboardView against injection, stale input connections and rotation changes
- **F0299** [P5-P6] Implement a custom key renderer with multi-touch rollover in the QAZ Pro IME module with a unit test
- **F0300** [P5-P6] Add a manifest or resource entry for a custom key renderer with multi-touch rollover, verified by a build-time check
- **F0301** [P5-P6] Add an IME test for a custom key renderer with multi-touch rollover across a text field, a terminal and a password field
- **F0302** [P5-P6] Add a privacy review note and settings copy for a custom key renderer with multi-touch rollover
- **F0303** [P5-P6] Wire a custom key renderer with multi-touch rollover into the QAZ Store keyboard settings handoff
- **F0304** [P5-P6] Add a fallback path for a custom key renderer with multi-touch rollover on OEM and older Android builds
- **F0305** [P5-P6] Record an evidence fixture for a custom key renderer with multi-touch rollover in the keyboard verification report
- **F0306** [P5-P6] Harden a custom key renderer with multi-touch rollover against injection, stale input connections and rotation changes
- **F0307** [P5-P6] Implement sticky modifier state in the IME service in the QAZ Pro IME module with a unit test
- **F0308** [P5-P6] Add a manifest or resource entry for sticky modifier state in the IME service, verified by a build-time check
- **F0309** [P5-P6] Add an IME test for sticky modifier state in the IME service across a text field, a terminal and a password field
- **F0310** [P5-P6] Add a privacy review note and settings copy for sticky modifier state in the IME service
- **F0311** [P5-P6] Wire sticky modifier state in the IME service into the QAZ Store keyboard settings handoff
- **F0312** [P5-P6] Add a fallback path for sticky modifier state in the IME service on OEM and older Android builds
- **F0313** [P5-P6] Record an evidence fixture for sticky modifier state in the IME service in the keyboard verification report
- **F0314** [P5-P6] Harden sticky modifier state in the IME service against injection, stale input connections and rotation changes
- **F0315** [P5-P6] Implement a globe key that calls switchToNextInputMethod(false) in the QAZ Pro IME module with a unit test
- **F0316** [P5-P6] Add a manifest or resource entry for a globe key that calls switchToNextInputMethod(false), verified by a build-time check
- **F0317** [P5-P6] Add an IME test for a globe key that calls switchToNextInputMethod(false) across a text field, a terminal and a password field
- **F0318** [P5-P6] Add a privacy review note and settings copy for a globe key that calls switchToNextInputMethod(false)
- **F0319** [P5-P6] Wire a globe key that calls switchToNextInputMethod(false) into the QAZ Store keyboard settings handoff
- **F0320** [P5-P6] Add a fallback path for a globe key that calls switchToNextInputMethod(false) on OEM and older Android builds
- **F0321** [P5-P6] Record an evidence fixture for a globe key that calls switchToNextInputMethod(false) in the keyboard verification report
- **F0322** [P5-P6] Harden a globe key that calls switchToNextInputMethod(false) against injection, stale input connections and rotation changes
- **F0323** [P5-P6] Implement the shouldOfferSwitchingToNextInputMethod check in the QAZ Pro IME module with a unit test
- **F0324** [P5-P6] Add a manifest or resource entry for the shouldOfferSwitchingToNextInputMethod check, verified by a build-time check
- **F0325** [P5-P6] Add an IME test for the shouldOfferSwitchingToNextInputMethod check across a text field, a terminal and a password field
- **F0326** [P5-P6] Add a privacy review note and settings copy for the shouldOfferSwitchingToNextInputMethod check
- **F0327** [P5-P6] Wire the shouldOfferSwitchingToNextInputMethod check into the QAZ Store keyboard settings handoff
- **F0328** [P5-P6] Add a fallback path for the shouldOfferSwitchingToNextInputMethod check on OEM and older Android builds
- **F0329** [P5-P6] Record an evidence fixture for the shouldOfferSwitchingToNextInputMethod check in the keyboard verification report
- **F0330** [P5-P6] Harden the shouldOfferSwitchingToNextInputMethod check against injection, stale input connections and rotation changes
- **F0331** [P5-P6] Implement a one-tap QAZ-to-Gboard switch using InputMethodService.switchInputMethod in the QAZ Pro IME module with a unit test
- **F0332** [P5-P6] Add a manifest or resource entry for a one-tap QAZ-to-Gboard switch using InputMethodService.switchInputMethod, verified by a build-time check
- **F0333** [P5-P6] Add an IME test for a one-tap QAZ-to-Gboard switch using InputMethodService.switchInputMethod across a text field, a terminal and a password field
- **F0334** [P5-P6] Add a privacy review note and settings copy for a one-tap QAZ-to-Gboard switch using InputMethodService.switchInputMethod
- **F0335** [P5-P6] Wire a one-tap QAZ-to-Gboard switch using InputMethodService.switchInputMethod into the QAZ Store keyboard settings handoff
- **F0336** [P5-P6] Add a fallback path for a one-tap QAZ-to-Gboard switch using InputMethodService.switchInputMethod on OEM and older Android builds
- **F0337** [P5-P6] Record an evidence fixture for a one-tap QAZ-to-Gboard switch using InputMethodService.switchInputMethod in the keyboard verification report
- **F0338** [P5-P6] Harden a one-tap QAZ-to-Gboard switch using InputMethodService.switchInputMethod against injection, stale input connections and rotation changes
- **F0339** [P5-P6] Implement runtime Gboard discovery from enabledInputMethodList in the QAZ Pro IME module with a unit test
- **F0340** [P5-P6] Add a manifest or resource entry for runtime Gboard discovery from enabledInputMethodList, verified by a build-time check
- **F0341** [P5-P6] Add an IME test for runtime Gboard discovery from enabledInputMethodList across a text field, a terminal and a password field
- **F0342** [P5-P6] Add a privacy review note and settings copy for runtime Gboard discovery from enabledInputMethodList
- **F0343** [P5-P6] Wire runtime Gboard discovery from enabledInputMethodList into the QAZ Store keyboard settings handoff
- **F0344** [P5-P6] Add a fallback path for runtime Gboard discovery from enabledInputMethodList on OEM and older Android builds
- **F0345** [P5-P6] Record an evidence fixture for runtime Gboard discovery from enabledInputMethodList in the keyboard verification report
- **F0346** [P5-P6] Harden runtime Gboard discovery from enabledInputMethodList against injection, stale input connections and rotation changes
- **F0347** [P5-P6] Implement a system picker fallback through InputMethodManager.showInputMethodPicker in the QAZ Pro IME module with a unit test
- **F0348** [P5-P6] Add a manifest or resource entry for a system picker fallback through InputMethodManager.showInputMethodPicker, verified by a build-time check
- **F0349** [P5-P6] Add an IME test for a system picker fallback through InputMethodManager.showInputMethodPicker across a text field, a terminal and a password field
- **F0350** [P5-P6] Add a privacy review note and settings copy for a system picker fallback through InputMethodManager.showInputMethodPicker
- **F0351** [P5-P6] Wire a system picker fallback through InputMethodManager.showInputMethodPicker into the QAZ Store keyboard settings handoff
- **F0352** [P5-P6] Add a fallback path for a system picker fallback through InputMethodManager.showInputMethodPicker on OEM and older Android builds
- **F0353** [P5-P6] Record an evidence fixture for a system picker fallback through InputMethodManager.showInputMethodPicker in the keyboard verification report
- **F0354** [P5-P6] Harden a system picker fallback through InputMethodManager.showInputMethodPicker against injection, stale input connections and rotation changes
- **F0355** [P5-P6] Implement a deep link to Settings.ACTION_INPUT_METHOD_SETTINGS in the QAZ Pro IME module with a unit test
- **F0356** [P5-P6] Add a manifest or resource entry for a deep link to Settings.ACTION_INPUT_METHOD_SETTINGS, verified by a build-time check
- **F0357** [P5-P6] Add an IME test for a deep link to Settings.ACTION_INPUT_METHOD_SETTINGS across a text field, a terminal and a password field
- **F0358** [P5-P6] Add a privacy review note and settings copy for a deep link to Settings.ACTION_INPUT_METHOD_SETTINGS
- **F0359** [P5-P6] Wire a deep link to Settings.ACTION_INPUT_METHOD_SETTINGS into the QAZ Store keyboard settings handoff
- **F0360** [P5-P6] Add a fallback path for a deep link to Settings.ACTION_INPUT_METHOD_SETTINGS on OEM and older Android builds
- **F0361** [P5-P6] Record an evidence fixture for a deep link to Settings.ACTION_INPUT_METHOD_SETTINGS in the keyboard verification report
- **F0362** [P5-P6] Harden a deep link to Settings.ACTION_INPUT_METHOD_SETTINGS against injection, stale input connections and rotation changes
- **F0363** [P5-P6] Implement a Quick Settings tile or home shortcut that opens the keyboard picker in the QAZ Pro IME module with a unit test
- **F0364** [P5-P6] Add a manifest or resource entry for a Quick Settings tile or home shortcut that opens the keyboard picker, verified by a build-time check
- **F0365** [P5-P6] Add an IME test for a Quick Settings tile or home shortcut that opens the keyboard picker across a text field, a terminal and a password field
- **F0366** [P5-P6] Add a privacy review note and settings copy for a Quick Settings tile or home shortcut that opens the keyboard picker
- **F0367** [P5-P6] Wire a Quick Settings tile or home shortcut that opens the keyboard picker into the QAZ Store keyboard settings handoff
- **F0368** [P5-P6] Add a fallback path for a Quick Settings tile or home shortcut that opens the keyboard picker on OEM and older Android builds
- **F0369** [P5-P6] Record an evidence fixture for a Quick Settings tile or home shortcut that opens the keyboard picker in the keyboard verification report
- **F0370** [P5-P6] Harden a Quick Settings tile or home shortcut that opens the keyboard picker against injection, stale input connections and rotation changes
- **F0371** [P5-P6] Implement a first-run guide to enable QAZ Pro in system settings in the QAZ Pro IME module with a unit test
- **F0372** [P5-P6] Add a manifest or resource entry for a first-run guide to enable QAZ Pro in system settings, verified by a build-time check
- **F0373** [P5-P6] Add an IME test for a first-run guide to enable QAZ Pro in system settings across a text field, a terminal and a password field
- **F0374** [P5-P6] Add a privacy review note and settings copy for a first-run guide to enable QAZ Pro in system settings
- **F0375** [P5-P6] Wire a first-run guide to enable QAZ Pro in system settings into the QAZ Store keyboard settings handoff
- **F0376** [P5-P6] Add a fallback path for a first-run guide to enable QAZ Pro in system settings on OEM and older Android builds
- **F0377** [P5-P6] Record an evidence fixture for a first-run guide to enable QAZ Pro in system settings in the keyboard verification report
- **F0378** [P5-P6] Harden a first-run guide to enable QAZ Pro in system settings against injection, stale input connections and rotation changes
- **F0379** [P5-P6] Implement a switch-back hint shown after switching from Gboard in the QAZ Pro IME module with a unit test
- **F0380** [P5-P6] Add a manifest or resource entry for a switch-back hint shown after switching from Gboard, verified by a build-time check
- **F0381** [P5-P6] Add an IME test for a switch-back hint shown after switching from Gboard across a text field, a terminal and a password field
- **F0382** [P5-P6] Add a privacy review note and settings copy for a switch-back hint shown after switching from Gboard
- **F0383** [P5-P6] Wire a switch-back hint shown after switching from Gboard into the QAZ Store keyboard settings handoff
- **F0384** [P5-P6] Add a fallback path for a switch-back hint shown after switching from Gboard on OEM and older Android builds
- **F0385** [P5-P6] Record an evidence fixture for a switch-back hint shown after switching from Gboard in the keyboard verification report
- **F0386** [P5-P6] Harden a switch-back hint shown after switching from Gboard against injection, stale input connections and rotation changes
- **F0387** [P5-P6] Implement Android 16 handling of onCustomImeSwitcherButtonRequestedVisible in the QAZ Pro IME module with a unit test
- **F0388** [P5-P6] Add a manifest or resource entry for Android 16 handling of onCustomImeSwitcherButtonRequestedVisible, verified by a build-time check
- **F0389** [P5-P6] Add an IME test for Android 16 handling of onCustomImeSwitcherButtonRequestedVisible across a text field, a terminal and a password field
- **F0390** [P5-P6] Add a privacy review note and settings copy for Android 16 handling of onCustomImeSwitcherButtonRequestedVisible
- **F0391** [P5-P6] Wire Android 16 handling of onCustomImeSwitcherButtonRequestedVisible into the QAZ Store keyboard settings handoff
- **F0392** [P5-P6] Add a fallback path for Android 16 handling of onCustomImeSwitcherButtonRequestedVisible on OEM and older Android builds
- **F0393** [P5-P6] Record an evidence fixture for Android 16 handling of onCustomImeSwitcherButtonRequestedVisible in the keyboard verification report
- **F0394** [P5-P6] Harden Android 16 handling of onCustomImeSwitcherButtonRequestedVisible against injection, stale input connections and rotation changes
- **F0395** [P5-P6] Implement Android 16 onShouldVerifyKeyEvent handling for sensitive keys in the QAZ Pro IME module with a unit test
- **F0396** [P5-P6] Add a manifest or resource entry for Android 16 onShouldVerifyKeyEvent handling for sensitive keys, verified by a build-time check
- **F0397** [P5-P6] Add an IME test for Android 16 onShouldVerifyKeyEvent handling for sensitive keys across a text field, a terminal and a password field
- **F0398** [P5-P6] Add a privacy review note and settings copy for Android 16 onShouldVerifyKeyEvent handling for sensitive keys
- **F0399** [P5-P6] Wire Android 16 onShouldVerifyKeyEvent handling for sensitive keys into the QAZ Store keyboard settings handoff
- **F0400** [P5-P6] Add a fallback path for Android 16 onShouldVerifyKeyEvent handling for sensitive keys on OEM and older Android builds
- **F0401** [P5-P6] Record an evidence fixture for Android 16 onShouldVerifyKeyEvent handling for sensitive keys in the keyboard verification report
- **F0402** [P5-P6] Harden Android 16 onShouldVerifyKeyEvent handling for sensitive keys against injection, stale input connections and rotation changes
- **F0403** [P5-P6] Implement EditorInfo.isWritingToolsEnabled handling in the input view in the QAZ Pro IME module with a unit test
- **F0404** [P5-P6] Add a manifest or resource entry for EditorInfo.isWritingToolsEnabled handling in the input view, verified by a build-time check
- **F0405** [P5-P6] Add an IME test for EditorInfo.isWritingToolsEnabled handling in the input view across a text field, a terminal and a password field
- **F0406** [P5-P6] Add a privacy review note and settings copy for EditorInfo.isWritingToolsEnabled handling in the input view
- **F0407** [P5-P6] Wire EditorInfo.isWritingToolsEnabled handling in the input view into the QAZ Store keyboard settings handoff
- **F0408** [P5-P6] Add a fallback path for EditorInfo.isWritingToolsEnabled handling in the input view on OEM and older Android builds
- **F0409** [P5-P6] Record an evidence fixture for EditorInfo.isWritingToolsEnabled handling in the input view in the keyboard verification report
- **F0410** [P5-P6] Harden EditorInfo.isWritingToolsEnabled handling in the input view against injection, stale input connections and rotation changes
- **F0411** [P5-P6] Implement a password-field detector that hides previews and disables learning in the QAZ Pro IME module with a unit test
- **F0412** [P5-P6] Add a manifest or resource entry for a password-field detector that hides previews and disables learning, verified by a build-time check
- **F0413** [P5-P6] Add an IME test for a password-field detector that hides previews and disables learning across a text field, a terminal and a password field
- **F0414** [P5-P6] Add a privacy review note and settings copy for a password-field detector that hides previews and disables learning
- **F0415** [P5-P6] Wire a password-field detector that hides previews and disables learning into the QAZ Store keyboard settings handoff
- **F0416** [P5-P6] Add a fallback path for a password-field detector that hides previews and disables learning on OEM and older Android builds
- **F0417** [P5-P6] Record an evidence fixture for a password-field detector that hides previews and disables learning in the keyboard verification report
- **F0418** [P5-P6] Harden a password-field detector that hides previews and disables learning against injection, stale input connections and rotation changes
- **F0419** [P5-P6] Implement IME_FLAG_NO_PERSONALIZED_LEARNING handling in the QAZ Pro IME module with a unit test
- **F0420** [P5-P6] Add a manifest or resource entry for IME_FLAG_NO_PERSONALIZED_LEARNING handling, verified by a build-time check
- **F0421** [P5-P6] Add an IME test for IME_FLAG_NO_PERSONALIZED_LEARNING handling across a text field, a terminal and a password field
- **F0422** [P5-P6] Add a privacy review note and settings copy for IME_FLAG_NO_PERSONALIZED_LEARNING handling
- **F0423** [P5-P6] Wire IME_FLAG_NO_PERSONALIZED_LEARNING handling into the QAZ Store keyboard settings handoff
- **F0424** [P5-P6] Add a fallback path for IME_FLAG_NO_PERSONALIZED_LEARNING handling on OEM and older Android builds
- **F0425** [P5-P6] Record an evidence fixture for IME_FLAG_NO_PERSONALIZED_LEARNING handling in the keyboard verification report
- **F0426** [P5-P6] Harden IME_FLAG_NO_PERSONALIZED_LEARNING handling against injection, stale input connections and rotation changes
- **F0427** [P5-P6] Implement a no-INTERNET manifest guard in the QAZ Pro IME module with a unit test
- **F0428** [P5-P6] Add a manifest or resource entry for a no-INTERNET manifest guard, verified by a build-time check
- **F0429** [P5-P6] Add an IME test for a no-INTERNET manifest guard across a text field, a terminal and a password field
- **F0430** [P5-P6] Add a privacy review note and settings copy for a no-INTERNET manifest guard
- **F0431** [P5-P6] Wire a no-INTERNET manifest guard into the QAZ Store keyboard settings handoff
- **F0432** [P5-P6] Add a fallback path for a no-INTERNET manifest guard on OEM and older Android builds
- **F0433** [P5-P6] Record an evidence fixture for a no-INTERNET manifest guard in the keyboard verification report
- **F0434** [P5-P6] Harden a no-INTERNET manifest guard against injection, stale input connections and rotation changes
- **F0435** [P5-P6] Implement a no-op keystroke logger guard in the QAZ Pro IME module with a unit test
- **F0436** [P5-P6] Add a manifest or resource entry for a no-op keystroke logger guard, verified by a build-time check
- **F0437** [P5-P6] Add an IME test for a no-op keystroke logger guard across a text field, a terminal and a password field
- **F0438** [P5-P6] Add a privacy review note and settings copy for a no-op keystroke logger guard
- **F0439** [P5-P6] Wire a no-op keystroke logger guard into the QAZ Store keyboard settings handoff
- **F0440** [P5-P6] Add a fallback path for a no-op keystroke logger guard on OEM and older Android builds
- **F0441** [P5-P6] Record an evidence fixture for a no-op keystroke logger guard in the keyboard verification report
- **F0442** [P5-P6] Harden a no-op keystroke logger guard against injection, stale input connections and rotation changes
- **F0443** [P5-P6] Implement sensitive clipboard masking with EXTRA_IS_SENSITIVE in the QAZ Pro IME module with a unit test
- **F0444** [P5-P6] Add a manifest or resource entry for sensitive clipboard masking with EXTRA_IS_SENSITIVE, verified by a build-time check
- **F0445** [P5-P6] Add an IME test for sensitive clipboard masking with EXTRA_IS_SENSITIVE across a text field, a terminal and a password field
- **F0446** [P5-P6] Add a privacy review note and settings copy for sensitive clipboard masking with EXTRA_IS_SENSITIVE
- **F0447** [P5-P6] Wire sensitive clipboard masking with EXTRA_IS_SENSITIVE into the QAZ Store keyboard settings handoff
- **F0448** [P5-P6] Add a fallback path for sensitive clipboard masking with EXTRA_IS_SENSITIVE on OEM and older Android builds
- **F0449** [P5-P6] Record an evidence fixture for sensitive clipboard masking with EXTRA_IS_SENSITIVE in the keyboard verification report
- **F0450** [P5-P6] Harden sensitive clipboard masking with EXTRA_IS_SENSITIVE against injection, stale input connections and rotation changes
- **F0451** [P5-P6] Implement an offline-only settings screen in the QAZ Pro IME module with a unit test
- **F0452** [P5-P6] Add a manifest or resource entry for an offline-only settings screen, verified by a build-time check
- **F0453** [P5-P6] Add an IME test for an offline-only settings screen across a text field, a terminal and a password field
- **F0454** [P5-P6] Add a privacy review note and settings copy for an offline-only settings screen
- **F0455** [P5-P6] Wire an offline-only settings screen into the QAZ Store keyboard settings handoff
- **F0456** [P5-P6] Add a fallback path for an offline-only settings screen on OEM and older Android builds
- **F0457** [P5-P6] Record an evidence fixture for an offline-only settings screen in the keyboard verification report
- **F0458** [P5-P6] Harden an offline-only settings screen against injection, stale input connections and rotation changes
- **F0459** [P5-P6] Implement inline autofill opt-out handling in the QAZ Pro IME module with a unit test
- **F0460** [P5-P6] Add a manifest or resource entry for inline autofill opt-out handling, verified by a build-time check
- **F0461** [P5-P6] Add an IME test for inline autofill opt-out handling across a text field, a terminal and a password field
- **F0462** [P5-P6] Add a privacy review note and settings copy for inline autofill opt-out handling
- **F0463** [P5-P6] Wire inline autofill opt-out handling into the QAZ Store keyboard settings handoff
- **F0464** [P5-P6] Add a fallback path for inline autofill opt-out handling on OEM and older Android builds
- **F0465** [P5-P6] Record an evidence fixture for inline autofill opt-out handling in the keyboard verification report
- **F0466** [P5-P6] Harden inline autofill opt-out handling against injection, stale input connections and rotation changes
- **F0467** [P5-P6] Implement a hardware-keyboard event bridge in onKeyDown and onKeyUp in the QAZ Pro IME module with a unit test
- **F0468** [P5-P6] Add a manifest or resource entry for a hardware-keyboard event bridge in onKeyDown and onKeyUp, verified by a build-time check
- **F0469** [P5-P6] Add an IME test for a hardware-keyboard event bridge in onKeyDown and onKeyUp across a text field, a terminal and a password field
- **F0470** [P5-P6] Add a privacy review note and settings copy for a hardware-keyboard event bridge in onKeyDown and onKeyUp
- **F0471** [P5-P6] Wire a hardware-keyboard event bridge in onKeyDown and onKeyUp into the QAZ Store keyboard settings handoff
- **F0472** [P5-P6] Add a fallback path for a hardware-keyboard event bridge in onKeyDown and onKeyUp on OEM and older Android builds
- **F0473** [P5-P6] Record an evidence fixture for a hardware-keyboard event bridge in onKeyDown and onKeyUp in the keyboard verification report
- **F0474** [P5-P6] Harden a hardware-keyboard event bridge in onKeyDown and onKeyUp against injection, stale input connections and rotation changes
- **F0475** [P5-P6] Implement onEvaluateInputViewShown handling for attached hard keyboards in the QAZ Pro IME module with a unit test
- **F0476** [P5-P6] Add a manifest or resource entry for onEvaluateInputViewShown handling for attached hard keyboards, verified by a build-time check
- **F0477** [P5-P6] Add an IME test for onEvaluateInputViewShown handling for attached hard keyboards across a text field, a terminal and a password field
- **F0478** [P5-P6] Add a privacy review note and settings copy for onEvaluateInputViewShown handling for attached hard keyboards
- **F0479** [P5-P6] Wire onEvaluateInputViewShown handling for attached hard keyboards into the QAZ Store keyboard settings handoff
- **F0480** [P5-P6] Add a fallback path for onEvaluateInputViewShown handling for attached hard keyboards on OEM and older Android builds
- **F0481** [P5-P6] Record an evidence fixture for onEvaluateInputViewShown handling for attached hard keyboards in the keyboard verification report
- **F0482** [P5-P6] Harden onEvaluateInputViewShown handling for attached hard keyboards against injection, stale input connections and rotation changes
- **F0483** [P5-P6] Implement a haptics preference for key presses in the QAZ Pro IME module with a unit test
- **F0484** [P5-P6] Add a manifest or resource entry for a haptics preference for key presses, verified by a build-time check
- **F0485** [P5-P6] Add an IME test for a haptics preference for key presses across a text field, a terminal and a password field
- **F0486** [P5-P6] Add a privacy review note and settings copy for a haptics preference for key presses
- **F0487** [P5-P6] Wire a haptics preference for key presses into the QAZ Store keyboard settings handoff
- **F0488** [P5-P6] Add a fallback path for a haptics preference for key presses on OEM and older Android builds
- **F0489** [P5-P6] Record an evidence fixture for a haptics preference for key presses in the keyboard verification report
- **F0490** [P5-P6] Harden a haptics preference for key presses against injection, stale input connections and rotation changes
- **F0491** [P5-P6] Implement a key-sound preference that defaults to off in the QAZ Pro IME module with a unit test
- **F0492** [P5-P6] Add a manifest or resource entry for a key-sound preference that defaults to off, verified by a build-time check
- **F0493** [P5-P6] Add an IME test for a key-sound preference that defaults to off across a text field, a terminal and a password field
- **F0494** [P5-P6] Add a privacy review note and settings copy for a key-sound preference that defaults to off
- **F0495** [P5-P6] Wire a key-sound preference that defaults to off into the QAZ Store keyboard settings handoff
- **F0496** [P5-P6] Add a fallback path for a key-sound preference that defaults to off on OEM and older Android builds
- **F0497** [P5-P6] Record an evidence fixture for a key-sound preference that defaults to off in the keyboard verification report
- **F0498** [P5-P6] Harden a key-sound preference that defaults to off against injection, stale input connections and rotation changes
- **F0499** [P5-P6] Implement a key auto-repeat preference in the QAZ Pro IME module with a unit test
- **F0500** [P5-P6] Add a manifest or resource entry for a key auto-repeat preference, verified by a build-time check

### 10.3 Terminal - 325 items (P3)

- **F0501** [P3] Add OSC 133 shell-integration prompt marks to the StitchRIP terminal core with a conformance test
- **F0502** [P3] Add OSC 133 shell-integration prompt marks to the QAZ Store terminal adapter through the shared keybridge
- **F0503** [P3] Add a settings toggle, default value and offline help for OSC 133 shell-integration prompt marks
- **F0504** [P3] Add a parser and performance budget check for OSC 133 shell-integration prompt marks on large output streams
- **F0505** [P3] Add screen-reader and keyboard-only coverage for OSC 133 shell-integration prompt marks
- **F0506** [P3] Add a replay fixture and golden output for OSC 133 shell-integration prompt marks
- **F0507** [P3] Wire OSC 133 shell-integration prompt marks into the web terminal panel and desktop preview
- **F0508** [P3] Harden OSC 133 shell-integration prompt marks against hostile output, escape-sequence injection and oversized input
- **F0509** [P3] Document OSC 133 shell-integration prompt marks with protocol references and known limits
- **F0510** [P3] Add OSC 7 working-directory reporting to the StitchRIP terminal core with a conformance test
- **F0511** [P3] Add OSC 7 working-directory reporting to the QAZ Store terminal adapter through the shared keybridge
- **F0512** [P3] Add a settings toggle, default value and offline help for OSC 7 working-directory reporting
- **F0513** [P3] Add a parser and performance budget check for OSC 7 working-directory reporting on large output streams
- **F0514** [P3] Add screen-reader and keyboard-only coverage for OSC 7 working-directory reporting
- **F0515** [P3] Add a replay fixture and golden output for OSC 7 working-directory reporting
- **F0516** [P3] Wire OSC 7 working-directory reporting into the web terminal panel and desktop preview
- **F0517** [P3] Harden OSC 7 working-directory reporting against hostile output, escape-sequence injection and oversized input
- **F0518** [P3] Document OSC 7 working-directory reporting with protocol references and known limits
- **F0519** [P3] Add OSC 8 clickable hyperlinks to the StitchRIP terminal core with a conformance test
- **F0520** [P3] Add OSC 8 clickable hyperlinks to the QAZ Store terminal adapter through the shared keybridge
- **F0521** [P3] Add a settings toggle, default value and offline help for OSC 8 clickable hyperlinks
- **F0522** [P3] Add a parser and performance budget check for OSC 8 clickable hyperlinks on large output streams
- **F0523** [P3] Add screen-reader and keyboard-only coverage for OSC 8 clickable hyperlinks
- **F0524** [P3] Add a replay fixture and golden output for OSC 8 clickable hyperlinks
- **F0525** [P3] Wire OSC 8 clickable hyperlinks into the web terminal panel and desktop preview
- **F0526** [P3] Harden OSC 8 clickable hyperlinks against hostile output, escape-sequence injection and oversized input
- **F0527** [P3] Document OSC 8 clickable hyperlinks with protocol references and known limits
- **F0528** [P3] Add OSC 52 clipboard write with an explicit confirmation to the StitchRIP terminal core with a conformance test
- **F0529** [P3] Add OSC 52 clipboard write with an explicit confirmation to the QAZ Store terminal adapter through the shared keybridge
- **F0530** [P3] Add a settings toggle, default value and offline help for OSC 52 clipboard write with an explicit confirmation
- **F0531** [P3] Add a parser and performance budget check for OSC 52 clipboard write with an explicit confirmation on large output streams
- **F0532** [P3] Add screen-reader and keyboard-only coverage for OSC 52 clipboard write with an explicit confirmation
- **F0533** [P3] Add a replay fixture and golden output for OSC 52 clipboard write with an explicit confirmation
- **F0534** [P3] Wire OSC 52 clipboard write with an explicit confirmation into the web terminal panel and desktop preview
- **F0535** [P3] Harden OSC 52 clipboard write with an explicit confirmation against hostile output, escape-sequence injection and oversized input
- **F0536** [P3] Document OSC 52 clipboard write with an explicit confirmation with protocol references and known limits
- **F0537** [P3] Add bracketed paste mode (?2004) to the StitchRIP terminal core with a conformance test
- **F0538** [P3] Add bracketed paste mode (?2004) to the QAZ Store terminal adapter through the shared keybridge
- **F0539** [P3] Add a settings toggle, default value and offline help for bracketed paste mode (?2004)
- **F0540** [P3] Add a parser and performance budget check for bracketed paste mode (?2004) on large output streams
- **F0541** [P3] Add screen-reader and keyboard-only coverage for bracketed paste mode (?2004)
- **F0542** [P3] Add a replay fixture and golden output for bracketed paste mode (?2004)
- **F0543** [P3] Wire bracketed paste mode (?2004) into the web terminal panel and desktop preview
- **F0544** [P3] Harden bracketed paste mode (?2004) against hostile output, escape-sequence injection and oversized input
- **F0545** [P3] Document bracketed paste mode (?2004) with protocol references and known limits
- **F0546** [P3] Add mouse reporting modes 1000, 1002, 1003 and 1006 to the StitchRIP terminal core with a conformance test
- **F0547** [P3] Add mouse reporting modes 1000, 1002, 1003 and 1006 to the QAZ Store terminal adapter through the shared keybridge
- **F0548** [P3] Add a settings toggle, default value and offline help for mouse reporting modes 1000, 1002, 1003 and 1006
- **F0549** [P3] Add a parser and performance budget check for mouse reporting modes 1000, 1002, 1003 and 1006 on large output streams
- **F0550** [P3] Add screen-reader and keyboard-only coverage for mouse reporting modes 1000, 1002, 1003 and 1006
- **F0551** [P3] Add a replay fixture and golden output for mouse reporting modes 1000, 1002, 1003 and 1006
- **F0552** [P3] Wire mouse reporting modes 1000, 1002, 1003 and 1006 into the web terminal panel and desktop preview
- **F0553** [P3] Harden mouse reporting modes 1000, 1002, 1003 and 1006 against hostile output, escape-sequence injection and oversized input
- **F0554** [P3] Document mouse reporting modes 1000, 1002, 1003 and 1006 with protocol references and known limits
- **F0555** [P3] Add focus reporting (?1004) to the StitchRIP terminal core with a conformance test
- **F0556** [P3] Add focus reporting (?1004) to the QAZ Store terminal adapter through the shared keybridge
- **F0557** [P3] Add a settings toggle, default value and offline help for focus reporting (?1004)
- **F0558** [P3] Add a parser and performance budget check for focus reporting (?1004) on large output streams
- **F0559** [P3] Add screen-reader and keyboard-only coverage for focus reporting (?1004)
- **F0560** [P3] Add a replay fixture and golden output for focus reporting (?1004)
- **F0561** [P3] Wire focus reporting (?1004) into the web terminal panel and desktop preview
- **F0562** [P3] Harden focus reporting (?1004) against hostile output, escape-sequence injection and oversized input
- **F0563** [P3] Document focus reporting (?1004) with protocol references and known limits
- **F0564** [P3] Add truecolor SGR 38;2;r;g;b to the StitchRIP terminal core with a conformance test
- **F0565** [P3] Add truecolor SGR 38;2;r;g;b to the QAZ Store terminal adapter through the shared keybridge
- **F0566** [P3] Add a settings toggle, default value and offline help for truecolor SGR 38;2;r;g;b
- **F0567** [P3] Add a parser and performance budget check for truecolor SGR 38;2;r;g;b on large output streams
- **F0568** [P3] Add screen-reader and keyboard-only coverage for truecolor SGR 38;2;r;g;b
- **F0569** [P3] Add a replay fixture and golden output for truecolor SGR 38;2;r;g;b
- **F0570** [P3] Wire truecolor SGR 38;2;r;g;b into the web terminal panel and desktop preview
- **F0571** [P3] Harden truecolor SGR 38;2;r;g;b against hostile output, escape-sequence injection and oversized input
- **F0572** [P3] Document truecolor SGR 38;2;r;g;b with protocol references and known limits
- **F0573** [P3] Add 256-color palette rendering to the StitchRIP terminal core with a conformance test
- **F0574** [P3] Add 256-color palette rendering to the QAZ Store terminal adapter through the shared keybridge
- **F0575** [P3] Add a settings toggle, default value and offline help for 256-color palette rendering
- **F0576** [P3] Add a parser and performance budget check for 256-color palette rendering on large output streams
- **F0577** [P3] Add screen-reader and keyboard-only coverage for 256-color palette rendering
- **F0578** [P3] Add a replay fixture and golden output for 256-color palette rendering
- **F0579** [P3] Wire 256-color palette rendering into the web terminal panel and desktop preview
- **F0580** [P3] Harden 256-color palette rendering against hostile output, escape-sequence injection and oversized input
- **F0581** [P3] Document 256-color palette rendering with protocol references and known limits
- **F0582** [P3] Add kitty keyboard protocol negotiation to the StitchRIP terminal core with a conformance test
- **F0583** [P3] Add kitty keyboard protocol negotiation to the QAZ Store terminal adapter through the shared keybridge
- **F0584** [P3] Add a settings toggle, default value and offline help for kitty keyboard protocol negotiation
- **F0585** [P3] Add a parser and performance budget check for kitty keyboard protocol negotiation on large output streams
- **F0586** [P3] Add screen-reader and keyboard-only coverage for kitty keyboard protocol negotiation
- **F0587** [P3] Add a replay fixture and golden output for kitty keyboard protocol negotiation
- **F0588** [P3] Wire kitty keyboard protocol negotiation into the web terminal panel and desktop preview
- **F0589** [P3] Harden kitty keyboard protocol negotiation against hostile output, escape-sequence injection and oversized input
- **F0590** [P3] Document kitty keyboard protocol negotiation with protocol references and known limits
- **F0591** [P3] Add xterm modifyOtherKeys negotiation to the StitchRIP terminal core with a conformance test
- **F0592** [P3] Add xterm modifyOtherKeys negotiation to the QAZ Store terminal adapter through the shared keybridge
- **F0593** [P3] Add a settings toggle, default value and offline help for xterm modifyOtherKeys negotiation
- **F0594** [P3] Add a parser and performance budget check for xterm modifyOtherKeys negotiation on large output streams
- **F0595** [P3] Add screen-reader and keyboard-only coverage for xterm modifyOtherKeys negotiation
- **F0596** [P3] Add a replay fixture and golden output for xterm modifyOtherKeys negotiation
- **F0597** [P3] Wire xterm modifyOtherKeys negotiation into the web terminal panel and desktop preview
- **F0598** [P3] Harden xterm modifyOtherKeys negotiation against hostile output, escape-sequence injection and oversized input
- **F0599** [P3] Document xterm modifyOtherKeys negotiation with protocol references and known limits
- **F0600** [P3] Add Unicode grapheme-cluster cursor movement per UAX #29 to the StitchRIP terminal core with a conformance test
- **F0601** [P3] Add Unicode grapheme-cluster cursor movement per UAX #29 to the QAZ Store terminal adapter through the shared keybridge
- **F0602** [P3] Add a settings toggle, default value and offline help for Unicode grapheme-cluster cursor movement per UAX #29
- **F0603** [P3] Add a parser and performance budget check for Unicode grapheme-cluster cursor movement per UAX #29 on large output streams
- **F0604** [P3] Add screen-reader and keyboard-only coverage for Unicode grapheme-cluster cursor movement per UAX #29
- **F0605** [P3] Add a replay fixture and golden output for Unicode grapheme-cluster cursor movement per UAX #29
- **F0606** [P3] Wire Unicode grapheme-cluster cursor movement per UAX #29 into the web terminal panel and desktop preview
- **F0607** [P3] Harden Unicode grapheme-cluster cursor movement per UAX #29 against hostile output, escape-sequence injection and oversized input
- **F0608** [P3] Document Unicode grapheme-cluster cursor movement per UAX #29 with protocol references and known limits
- **F0609** [P3] Add East Asian width handling per UAX #11 to the StitchRIP terminal core with a conformance test
- **F0610** [P3] Add East Asian width handling per UAX #11 to the QAZ Store terminal adapter through the shared keybridge
- **F0611** [P3] Add a settings toggle, default value and offline help for East Asian width handling per UAX #11
- **F0612** [P3] Add a parser and performance budget check for East Asian width handling per UAX #11 on large output streams
- **F0613** [P3] Add screen-reader and keyboard-only coverage for East Asian width handling per UAX #11
- **F0614** [P3] Add a replay fixture and golden output for East Asian width handling per UAX #11
- **F0615** [P3] Wire East Asian width handling per UAX #11 into the web terminal panel and desktop preview
- **F0616** [P3] Harden East Asian width handling per UAX #11 against hostile output, escape-sequence injection and oversized input
- **F0617** [P3] Document East Asian width handling per UAX #11 with protocol references and known limits
- **F0618** [P3] Add combining-mark-safe backspace to the StitchRIP terminal core with a conformance test
- **F0619** [P3] Add combining-mark-safe backspace to the QAZ Store terminal adapter through the shared keybridge
- **F0620** [P3] Add a settings toggle, default value and offline help for combining-mark-safe backspace
- **F0621** [P3] Add a parser and performance budget check for combining-mark-safe backspace on large output streams
- **F0622** [P3] Add screen-reader and keyboard-only coverage for combining-mark-safe backspace
- **F0623** [P3] Add a replay fixture and golden output for combining-mark-safe backspace
- **F0624** [P3] Wire combining-mark-safe backspace into the web terminal panel and desktop preview
- **F0625** [P3] Harden combining-mark-safe backspace against hostile output, escape-sequence injection and oversized input
- **F0626** [P3] Document combining-mark-safe backspace with protocol references and known limits
- **F0627** [P3] Add a bounded scrollback ring with configurable size to the StitchRIP terminal core with a conformance test
- **F0628** [P3] Add a bounded scrollback ring with configurable size to the QAZ Store terminal adapter through the shared keybridge
- **F0629** [P3] Add a settings toggle, default value and offline help for a bounded scrollback ring with configurable size
- **F0630** [P3] Add a parser and performance budget check for a bounded scrollback ring with configurable size on large output streams
- **F0631** [P3] Add screen-reader and keyboard-only coverage for a bounded scrollback ring with configurable size
- **F0632** [P3] Add a replay fixture and golden output for a bounded scrollback ring with configurable size
- **F0633** [P3] Wire a bounded scrollback ring with configurable size into the web terminal panel and desktop preview
- **F0634** [P3] Harden a bounded scrollback ring with configurable size against hostile output, escape-sequence injection and oversized input
- **F0635** [P3] Document a bounded scrollback ring with configurable size with protocol references and known limits
- **F0636** [P3] Add incremental scrollback search with match highlighting to the StitchRIP terminal core with a conformance test
- **F0637** [P3] Add incremental scrollback search with match highlighting to the QAZ Store terminal adapter through the shared keybridge
- **F0638** [P3] Add a settings toggle, default value and offline help for incremental scrollback search with match highlighting
- **F0639** [P3] Add a parser and performance budget check for incremental scrollback search with match highlighting on large output streams
- **F0640** [P3] Add screen-reader and keyboard-only coverage for incremental scrollback search with match highlighting
- **F0641** [P3] Add a replay fixture and golden output for incremental scrollback search with match highlighting
- **F0642** [P3] Wire incremental scrollback search with match highlighting into the web terminal panel and desktop preview
- **F0643** [P3] Harden incremental scrollback search with match highlighting against hostile output, escape-sequence injection and oversized input
- **F0644** [P3] Document incremental scrollback search with match highlighting with protocol references and known limits
- **F0645** [P3] Add a command palette for terminal actions to the StitchRIP terminal core with a conformance test
- **F0646** [P3] Add a command palette for terminal actions to the QAZ Store terminal adapter through the shared keybridge
- **F0647** [P3] Add a settings toggle, default value and offline help for a command palette for terminal actions
- **F0648** [P3] Add a parser and performance budget check for a command palette for terminal actions on large output streams
- **F0649** [P3] Add screen-reader and keyboard-only coverage for a command palette for terminal actions
- **F0650** [P3] Add a replay fixture and golden output for a command palette for terminal actions
- **F0651** [P3] Wire a command palette for terminal actions into the web terminal panel and desktop preview
- **F0652** [P3] Harden a command palette for terminal actions against hostile output, escape-sequence injection and oversized input
- **F0653** [P3] Document a command palette for terminal actions with protocol references and known limits
- **F0654** [P3] Add a serialize and restore session snapshot format to the StitchRIP terminal core with a conformance test
- **F0655** [P3] Add a serialize and restore session snapshot format to the QAZ Store terminal adapter through the shared keybridge
- **F0656** [P3] Add a settings toggle, default value and offline help for a serialize and restore session snapshot format
- **F0657** [P3] Add a parser and performance budget check for a serialize and restore session snapshot format on large output streams
- **F0658** [P3] Add screen-reader and keyboard-only coverage for a serialize and restore session snapshot format
- **F0659** [P3] Add a replay fixture and golden output for a serialize and restore session snapshot format
- **F0660** [P3] Wire a serialize and restore session snapshot format into the web terminal panel and desktop preview
- **F0661** [P3] Harden a serialize and restore session snapshot format against hostile output, escape-sequence injection and oversized input
- **F0662** [P3] Document a serialize and restore session snapshot format with protocol references and known limits
- **F0663** [P3] Add reconnectable PTY sessions through a local socket to the StitchRIP terminal core with a conformance test
- **F0664** [P3] Add reconnectable PTY sessions through a local socket to the QAZ Store terminal adapter through the shared keybridge
- **F0665** [P3] Add a settings toggle, default value and offline help for reconnectable PTY sessions through a local socket
- **F0666** [P3] Add a parser and performance budget check for reconnectable PTY sessions through a local socket on large output streams
- **F0667** [P3] Add screen-reader and keyboard-only coverage for reconnectable PTY sessions through a local socket
- **F0668** [P3] Add a replay fixture and golden output for reconnectable PTY sessions through a local socket
- **F0669** [P3] Wire reconnectable PTY sessions through a local socket into the web terminal panel and desktop preview
- **F0670** [P3] Harden reconnectable PTY sessions through a local socket against hostile output, escape-sequence injection and oversized input
- **F0671** [P3] Document reconnectable PTY sessions through a local socket with protocol references and known limits
- **F0672** [P3] Add tmux-style session, window and pane labels to the StitchRIP terminal core with a conformance test
- **F0673** [P3] Add tmux-style session, window and pane labels to the QAZ Store terminal adapter through the shared keybridge
- **F0674** [P3] Add a settings toggle, default value and offline help for tmux-style session, window and pane labels
- **F0675** [P3] Add a parser and performance budget check for tmux-style session, window and pane labels on large output streams
- **F0676** [P3] Add screen-reader and keyboard-only coverage for tmux-style session, window and pane labels
- **F0677** [P3] Add a replay fixture and golden output for tmux-style session, window and pane labels
- **F0678** [P3] Wire tmux-style session, window and pane labels into the web terminal panel and desktop preview
- **F0679** [P3] Harden tmux-style session, window and pane labels against hostile output, escape-sequence injection and oversized input
- **F0680** [P3] Document tmux-style session, window and pane labels with protocol references and known limits
- **F0681** [P3] Add shell history with timestamps and exit codes to the StitchRIP terminal core with a conformance test
- **F0682** [P3] Add shell history with timestamps and exit codes to the QAZ Store terminal adapter through the shared keybridge
- **F0683** [P3] Add a settings toggle, default value and offline help for shell history with timestamps and exit codes
- **F0684** [P3] Add a parser and performance budget check for shell history with timestamps and exit codes on large output streams
- **F0685** [P3] Add screen-reader and keyboard-only coverage for shell history with timestamps and exit codes
- **F0686** [P3] Add a replay fixture and golden output for shell history with timestamps and exit codes
- **F0687** [P3] Wire shell history with timestamps and exit codes into the web terminal panel and desktop preview
- **F0688** [P3] Harden shell history with timestamps and exit codes against hostile output, escape-sequence injection and oversized input
- **F0689** [P3] Document shell history with timestamps and exit codes with protocol references and known limits
- **F0690** [P3] Add command output folding per OSC 133 block to the StitchRIP terminal core with a conformance test
- **F0691** [P3] Add command output folding per OSC 133 block to the QAZ Store terminal adapter through the shared keybridge
- **F0692** [P3] Add a settings toggle, default value and offline help for command output folding per OSC 133 block
- **F0693** [P3] Add a parser and performance budget check for command output folding per OSC 133 block on large output streams
- **F0694** [P3] Add screen-reader and keyboard-only coverage for command output folding per OSC 133 block
- **F0695** [P3] Add a replay fixture and golden output for command output folding per OSC 133 block
- **F0696** [P3] Wire command output folding per OSC 133 block into the web terminal panel and desktop preview
- **F0697** [P3] Harden command output folding per OSC 133 block against hostile output, escape-sequence injection and oversized input
- **F0698** [P3] Document command output folding per OSC 133 block with protocol references and known limits
- **F0699** [P3] Add copy-command-output and copy-last-prompt actions to the StitchRIP terminal core with a conformance test
- **F0700** [P3] Add copy-command-output and copy-last-prompt actions to the QAZ Store terminal adapter through the shared keybridge
- **F0701** [P3] Add a settings toggle, default value and offline help for copy-command-output and copy-last-prompt actions
- **F0702** [P3] Add a parser and performance budget check for copy-command-output and copy-last-prompt actions on large output streams
- **F0703** [P3] Add screen-reader and keyboard-only coverage for copy-command-output and copy-last-prompt actions
- **F0704** [P3] Add a replay fixture and golden output for copy-command-output and copy-last-prompt actions
- **F0705** [P3] Wire copy-command-output and copy-last-prompt actions into the web terminal panel and desktop preview
- **F0706** [P3] Harden copy-command-output and copy-last-prompt actions against hostile output, escape-sequence injection and oversized input
- **F0707** [P3] Document copy-command-output and copy-last-prompt actions with protocol references and known limits
- **F0708** [P3] Add jump-to-prompt and jump-to-command navigation to the StitchRIP terminal core with a conformance test
- **F0709** [P3] Add jump-to-prompt and jump-to-command navigation to the QAZ Store terminal adapter through the shared keybridge
- **F0710** [P3] Add a settings toggle, default value and offline help for jump-to-prompt and jump-to-command navigation
- **F0711** [P3] Add a parser and performance budget check for jump-to-prompt and jump-to-command navigation on large output streams
- **F0712** [P3] Add screen-reader and keyboard-only coverage for jump-to-prompt and jump-to-command navigation
- **F0713** [P3] Add a replay fixture and golden output for jump-to-prompt and jump-to-command navigation
- **F0714** [P3] Wire jump-to-prompt and jump-to-command navigation into the web terminal panel and desktop preview
- **F0715** [P3] Harden jump-to-prompt and jump-to-command navigation against hostile output, escape-sequence injection and oversized input
- **F0716** [P3] Document jump-to-prompt and jump-to-command navigation with protocol references and known limits
- **F0717** [P3] Add a screen-reader mode with a virtual accessibility list to the StitchRIP terminal core with a conformance test
- **F0718** [P3] Add a screen-reader mode with a virtual accessibility list to the QAZ Store terminal adapter through the shared keybridge
- **F0719** [P3] Add a settings toggle, default value and offline help for a screen-reader mode with a virtual accessibility list
- **F0720** [P3] Add a parser and performance budget check for a screen-reader mode with a virtual accessibility list on large output streams
- **F0721** [P3] Add screen-reader and keyboard-only coverage for a screen-reader mode with a virtual accessibility list
- **F0722** [P3] Add a replay fixture and golden output for a screen-reader mode with a virtual accessibility list
- **F0723** [P3] Wire a screen-reader mode with a virtual accessibility list into the web terminal panel and desktop preview
- **F0724** [P3] Harden a screen-reader mode with a virtual accessibility list against hostile output, escape-sequence injection and oversized input
- **F0725** [P3] Document a screen-reader mode with a virtual accessibility list with protocol references and known limits
- **F0726** [P3] Add configurable cursor shape and blink to the StitchRIP terminal core with a conformance test
- **F0727** [P3] Add configurable cursor shape and blink to the QAZ Store terminal adapter through the shared keybridge
- **F0728** [P3] Add a settings toggle, default value and offline help for configurable cursor shape and blink
- **F0729** [P3] Add a parser and performance budget check for configurable cursor shape and blink on large output streams
- **F0730** [P3] Add screen-reader and keyboard-only coverage for configurable cursor shape and blink
- **F0731** [P3] Add a replay fixture and golden output for configurable cursor shape and blink
- **F0732** [P3] Wire configurable cursor shape and blink into the web terminal panel and desktop preview
- **F0733** [P3] Harden configurable cursor shape and blink against hostile output, escape-sequence injection and oversized input
- **F0734** [P3] Document configurable cursor shape and blink with protocol references and known limits
- **F0735** [P3] Add a bell and visual flash setting to the StitchRIP terminal core with a conformance test
- **F0736** [P3] Add a bell and visual flash setting to the QAZ Store terminal adapter through the shared keybridge
- **F0737** [P3] Add a settings toggle, default value and offline help for a bell and visual flash setting
- **F0738** [P3] Add a parser and performance budget check for a bell and visual flash setting on large output streams
- **F0739** [P3] Add screen-reader and keyboard-only coverage for a bell and visual flash setting
- **F0740** [P3] Add a replay fixture and golden output for a bell and visual flash setting
- **F0741** [P3] Wire a bell and visual flash setting into the web terminal panel and desktop preview
- **F0742** [P3] Harden a bell and visual flash setting against hostile output, escape-sequence injection and oversized input
- **F0743** [P3] Document a bell and visual flash setting with protocol references and known limits
- **F0744** [P3] Add a sixel image preview guard to the StitchRIP terminal core with a conformance test
- **F0745** [P3] Add a sixel image preview guard to the QAZ Store terminal adapter through the shared keybridge
- **F0746** [P3] Add a settings toggle, default value and offline help for a sixel image preview guard
- **F0747** [P3] Add a parser and performance budget check for a sixel image preview guard on large output streams
- **F0748** [P3] Add screen-reader and keyboard-only coverage for a sixel image preview guard
- **F0749** [P3] Add a replay fixture and golden output for a sixel image preview guard
- **F0750** [P3] Wire a sixel image preview guard into the web terminal panel and desktop preview
- **F0751** [P3] Harden a sixel image preview guard against hostile output, escape-sequence injection and oversized input
- **F0752** [P3] Document a sixel image preview guard with protocol references and known limits
- **F0753** [P3] Add a link-safety confirmation dialog to the StitchRIP terminal core with a conformance test
- **F0754** [P3] Add a link-safety confirmation dialog to the QAZ Store terminal adapter through the shared keybridge
- **F0755** [P3] Add a settings toggle, default value and offline help for a link-safety confirmation dialog
- **F0756** [P3] Add a parser and performance budget check for a link-safety confirmation dialog on large output streams
- **F0757** [P3] Add screen-reader and keyboard-only coverage for a link-safety confirmation dialog
- **F0758** [P3] Add a replay fixture and golden output for a link-safety confirmation dialog
- **F0759** [P3] Wire a link-safety confirmation dialog into the web terminal panel and desktop preview
- **F0760** [P3] Harden a link-safety confirmation dialog against hostile output, escape-sequence injection and oversized input
- **F0761** [P3] Document a link-safety confirmation dialog with protocol references and known limits
- **F0762** [P3] Add a paste-size warning and multiline confirmation to the StitchRIP terminal core with a conformance test
- **F0763** [P3] Add a paste-size warning and multiline confirmation to the QAZ Store terminal adapter through the shared keybridge
- **F0764** [P3] Add a settings toggle, default value and offline help for a paste-size warning and multiline confirmation
- **F0765** [P3] Add a parser and performance budget check for a paste-size warning and multiline confirmation on large output streams
- **F0766** [P3] Add screen-reader and keyboard-only coverage for a paste-size warning and multiline confirmation
- **F0767** [P3] Add a replay fixture and golden output for a paste-size warning and multiline confirmation
- **F0768** [P3] Wire a paste-size warning and multiline confirmation into the web terminal panel and desktop preview
- **F0769** [P3] Harden a paste-size warning and multiline confirmation against hostile output, escape-sequence injection and oversized input
- **F0770** [P3] Document a paste-size warning and multiline confirmation with protocol references and known limits
- **F0771** [P3] Add a safe terminal title sanitizer to the StitchRIP terminal core with a conformance test
- **F0772** [P3] Add a safe terminal title sanitizer to the QAZ Store terminal adapter through the shared keybridge
- **F0773** [P3] Add a settings toggle, default value and offline help for a safe terminal title sanitizer
- **F0774** [P3] Add a parser and performance budget check for a safe terminal title sanitizer on large output streams
- **F0775** [P3] Add screen-reader and keyboard-only coverage for a safe terminal title sanitizer
- **F0776** [P3] Add a replay fixture and golden output for a safe terminal title sanitizer
- **F0777** [P3] Wire a safe terminal title sanitizer into the web terminal panel and desktop preview
- **F0778** [P3] Harden a safe terminal title sanitizer against hostile output, escape-sequence injection and oversized input
- **F0779** [P3] Document a safe terminal title sanitizer with protocol references and known limits
- **F0780** [P3] Add an ANSI parser state-machine fuzz target to the StitchRIP terminal core with a conformance test
- **F0781** [P3] Add an ANSI parser state-machine fuzz target to the QAZ Store terminal adapter through the shared keybridge
- **F0782** [P3] Add a settings toggle, default value and offline help for an ANSI parser state-machine fuzz target
- **F0783** [P3] Add a parser and performance budget check for an ANSI parser state-machine fuzz target on large output streams
- **F0784** [P3] Add screen-reader and keyboard-only coverage for an ANSI parser state-machine fuzz target
- **F0785** [P3] Add a replay fixture and golden output for an ANSI parser state-machine fuzz target
- **F0786** [P3] Wire an ANSI parser state-machine fuzz target into the web terminal panel and desktop preview
- **F0787** [P3] Harden an ANSI parser state-machine fuzz target against hostile output, escape-sequence injection and oversized input
- **F0788** [P3] Document an ANSI parser state-machine fuzz target with protocol references and known limits
- **F0789** [P3] Add a terminal capability probe (DA1, DA2, DECRQM) to the StitchRIP terminal core with a conformance test
- **F0790** [P3] Add a terminal capability probe (DA1, DA2, DECRQM) to the QAZ Store terminal adapter through the shared keybridge
- **F0791** [P3] Add a settings toggle, default value and offline help for a terminal capability probe (DA1, DA2, DECRQM)
- **F0792** [P3] Add a parser and performance budget check for a terminal capability probe (DA1, DA2, DECRQM) on large output streams
- **F0793** [P3] Add screen-reader and keyboard-only coverage for a terminal capability probe (DA1, DA2, DECRQM)
- **F0794** [P3] Add a replay fixture and golden output for a terminal capability probe (DA1, DA2, DECRQM)
- **F0795** [P3] Wire a terminal capability probe (DA1, DA2, DECRQM) into the web terminal panel and desktop preview
- **F0796** [P3] Harden a terminal capability probe (DA1, DA2, DECRQM) against hostile output, escape-sequence injection and oversized input
- **F0797** [P3] Document a terminal capability probe (DA1, DA2, DECRQM) with protocol references and known limits
- **F0798** [P3] Add a terminfo capability matrix per host to the StitchRIP terminal core with a conformance test
- **F0799** [P3] Add a terminfo capability matrix per host to the QAZ Store terminal adapter through the shared keybridge
- **F0800** [P3] Add a settings toggle, default value and offline help for a terminfo capability matrix per host
- **F0801** [P3] Add a parser and performance budget check for a terminfo capability matrix per host on large output streams
- **F0802** [P3] Add screen-reader and keyboard-only coverage for a terminfo capability matrix per host
- **F0803** [P3] Add a replay fixture and golden output for a terminfo capability matrix per host
- **F0804** [P3] Wire a terminfo capability matrix per host into the web terminal panel and desktop preview
- **F0805** [P3] Harden a terminfo capability matrix per host against hostile output, escape-sequence injection and oversized input
- **F0806** [P3] Document a terminfo capability matrix per host with protocol references and known limits
- **F0807** [P3] Add a key-encoding bridge for Ctrl, Alt, Esc, Tab and arrows to the StitchRIP terminal core with a conformance test
- **F0808** [P3] Add a key-encoding bridge for Ctrl, Alt, Esc, Tab and arrows to the QAZ Store terminal adapter through the shared keybridge
- **F0809** [P3] Add a settings toggle, default value and offline help for a key-encoding bridge for Ctrl, Alt, Esc, Tab and arrows
- **F0810** [P3] Add a parser and performance budget check for a key-encoding bridge for Ctrl, Alt, Esc, Tab and arrows on large output streams
- **F0811** [P3] Add screen-reader and keyboard-only coverage for a key-encoding bridge for Ctrl, Alt, Esc, Tab and arrows
- **F0812** [P3] Add a replay fixture and golden output for a key-encoding bridge for Ctrl, Alt, Esc, Tab and arrows
- **F0813** [P3] Wire a key-encoding bridge for Ctrl, Alt, Esc, Tab and arrows into the web terminal panel and desktop preview
- **F0814** [P3] Harden a key-encoding bridge for Ctrl, Alt, Esc, Tab and arrows against hostile output, escape-sequence injection and oversized input
- **F0815** [P3] Document a key-encoding bridge for Ctrl, Alt, Esc, Tab and arrows with protocol references and known limits
- **F0816** [P3] Add Ctrl+letter control-byte encoding (0x01-0x1A) to the StitchRIP terminal core with a conformance test
- **F0817** [P3] Add Ctrl+letter control-byte encoding (0x01-0x1A) to the QAZ Store terminal adapter through the shared keybridge
- **F0818** [P3] Add a settings toggle, default value and offline help for Ctrl+letter control-byte encoding (0x01-0x1A)
- **F0819** [P3] Add a parser and performance budget check for Ctrl+letter control-byte encoding (0x01-0x1A) on large output streams
- **F0820** [P3] Add screen-reader and keyboard-only coverage for Ctrl+letter control-byte encoding (0x01-0x1A)
- **F0821** [P3] Add a replay fixture and golden output for Ctrl+letter control-byte encoding (0x01-0x1A)
- **F0822** [P3] Wire Ctrl+letter control-byte encoding (0x01-0x1A) into the web terminal panel and desktop preview
- **F0823** [P3] Harden Ctrl+letter control-byte encoding (0x01-0x1A) against hostile output, escape-sequence injection and oversized input
- **F0824** [P3] Document Ctrl+letter control-byte encoding (0x01-0x1A) with protocol references and known limits
- **F0825** [P3] Add Alt+letter escape-prefix encoding to the StitchRIP terminal core with a conformance test

### 10.4 Store and Web - 275 items (P7)

- **F0826** [P7] Add a route registry with method and schema tables to the QAZ Store shell with a focused test
- **F0827** [P7] Add a route registry with method and schema tables to the local HTTP server and cover it with a negative test
- **F0828** [P7] Add a route registry with method and schema tables to the web client and verify mobile and desktop parity
- **F0829** [P7] Add an offline help entry and settings surface for a route registry with method and schema tables
- **F0830** [P7] Wire a route registry with method and schema tables into the Store runtime without breaking the 64 KB request limit
- **F0831** [P7] Add an accessibility and security review note for a route registry with method and schema tables
- **F0832** [P7] Add a performance budget check for a route registry with method and schema tables on a low-end phone profile
- **F0833** [P7] Add a per-request ID and structured local log to the QAZ Store shell with a focused test
- **F0834** [P7] Add a per-request ID and structured local log to the local HTTP server and cover it with a negative test
- **F0835** [P7] Add a per-request ID and structured local log to the web client and verify mobile and desktop parity
- **F0836** [P7] Add an offline help entry and settings surface for a per-request ID and structured local log
- **F0837** [P7] Wire a per-request ID and structured local log into the Store runtime without breaking the 64 KB request limit
- **F0838** [P7] Add an accessibility and security review note for a per-request ID and structured local log
- **F0839** [P7] Add a performance budget check for a per-request ID and structured local log on a low-end phone profile
- **F0840** [P7] Add a 400/500 error boundary that separates user faults from server faults to the QAZ Store shell with a focused test
- **F0841** [P7] Add a 400/500 error boundary that separates user faults from server faults to the local HTTP server and cover it with a negative test
- **F0842** [P7] Add a 400/500 error boundary that separates user faults from server faults to the web client and verify mobile and desktop parity
- **F0843** [P7] Add an offline help entry and settings surface for a 400/500 error boundary that separates user faults from server faults
- **F0844** [P7] Wire a 400/500 error boundary that separates user faults from server faults into the Store runtime without breaking the 64 KB request limit
- **F0845** [P7] Add an accessibility and security review note for a 400/500 error boundary that separates user faults from server faults
- **F0846** [P7] Add a performance budget check for a 400/500 error boundary that separates user faults from server faults on a low-end phone profile
- **F0847** [P7] Add strict Content-Security-Policy headers to the QAZ Store shell with a focused test
- **F0848** [P7] Add strict Content-Security-Policy headers to the local HTTP server and cover it with a negative test
- **F0849** [P7] Add strict Content-Security-Policy headers to the web client and verify mobile and desktop parity
- **F0850** [P7] Add an offline help entry and settings surface for strict Content-Security-Policy headers
- **F0851** [P7] Wire strict Content-Security-Policy headers into the Store runtime without breaking the 64 KB request limit
- **F0852** [P7] Add an accessibility and security review note for strict Content-Security-Policy headers
- **F0853** [P7] Add a performance budget check for strict Content-Security-Policy headers on a low-end phone profile
- **F0854** [P7] Add Origin, Host and Sec-Fetch-Site validation on POST to the QAZ Store shell with a focused test
- **F0855** [P7] Add Origin, Host and Sec-Fetch-Site validation on POST to the local HTTP server and cover it with a negative test
- **F0856** [P7] Add Origin, Host and Sec-Fetch-Site validation on POST to the web client and verify mobile and desktop parity
- **F0857** [P7] Add an offline help entry and settings surface for Origin, Host and Sec-Fetch-Site validation on POST
- **F0858** [P7] Wire Origin, Host and Sec-Fetch-Site validation on POST into the Store runtime without breaking the 64 KB request limit
- **F0859** [P7] Add an accessibility and security review note for Origin, Host and Sec-Fetch-Site validation on POST
- **F0860** [P7] Add a performance budget check for Origin, Host and Sec-Fetch-Site validation on POST on a low-end phone profile
- **F0861** [P7] Add a content-type allowlist for JSON endpoints to the QAZ Store shell with a focused test
- **F0862** [P7] Add a content-type allowlist for JSON endpoints to the local HTTP server and cover it with a negative test
- **F0863** [P7] Add a content-type allowlist for JSON endpoints to the web client and verify mobile and desktop parity
- **F0864** [P7] Add an offline help entry and settings surface for a content-type allowlist for JSON endpoints
- **F0865** [P7] Wire a content-type allowlist for JSON endpoints into the Store runtime without breaking the 64 KB request limit
- **F0866** [P7] Add an accessibility and security review note for a content-type allowlist for JSON endpoints
- **F0867** [P7] Add a performance budget check for a content-type allowlist for JSON endpoints on a low-end phone profile
- **F0868** [P7] Add a 64 KB body limit enforced before buffering to the QAZ Store shell with a focused test
- **F0869** [P7] Add a 64 KB body limit enforced before buffering to the local HTTP server and cover it with a negative test
- **F0870** [P7] Add a 64 KB body limit enforced before buffering to the web client and verify mobile and desktop parity
- **F0871** [P7] Add an offline help entry and settings surface for a 64 KB body limit enforced before buffering
- **F0872** [P7] Wire a 64 KB body limit enforced before buffering into the Store runtime without breaking the 64 KB request limit
- **F0873** [P7] Add an accessibility and security review note for a 64 KB body limit enforced before buffering
- **F0874** [P7] Add a performance budget check for a 64 KB body limit enforced before buffering on a low-end phone profile
- **F0875** [P7] Add a per-client rate limit for terminal and persona endpoints to the QAZ Store shell with a focused test
- **F0876** [P7] Add a per-client rate limit for terminal and persona endpoints to the local HTTP server and cover it with a negative test
- **F0877** [P7] Add a per-client rate limit for terminal and persona endpoints to the web client and verify mobile and desktop parity
- **F0878** [P7] Add an offline help entry and settings surface for a per-client rate limit for terminal and persona endpoints
- **F0879** [P7] Wire a per-client rate limit for terminal and persona endpoints into the Store runtime without breaking the 64 KB request limit
- **F0880** [P7] Add an accessibility and security review note for a per-client rate limit for terminal and persona endpoints
- **F0881** [P7] Add a performance budget check for a per-client rate limit for terminal and persona endpoints on a low-end phone profile
- **F0882** [P7] Add a loopback-only bind guard with explicit opt-in for 0.0.0.0 to the QAZ Store shell with a focused test
- **F0883** [P7] Add a loopback-only bind guard with explicit opt-in for 0.0.0.0 to the local HTTP server and cover it with a negative test
- **F0884** [P7] Add a loopback-only bind guard with explicit opt-in for 0.0.0.0 to the web client and verify mobile and desktop parity
- **F0885** [P7] Add an offline help entry and settings surface for a loopback-only bind guard with explicit opt-in for 0.0.0.0
- **F0886** [P7] Wire a loopback-only bind guard with explicit opt-in for 0.0.0.0 into the Store runtime without breaking the 64 KB request limit
- **F0887** [P7] Add an accessibility and security review note for a loopback-only bind guard with explicit opt-in for 0.0.0.0
- **F0888** [P7] Add a performance budget check for a loopback-only bind guard with explicit opt-in for 0.0.0.0 on a low-end phone profile
- **F0889** [P7] Add an optional local session token to the QAZ Store shell with a focused test
- **F0890** [P7] Add an optional local session token to the local HTTP server and cover it with a negative test
- **F0891** [P7] Add an optional local session token to the web client and verify mobile and desktop parity
- **F0892** [P7] Add an offline help entry and settings surface for an optional local session token
- **F0893** [P7] Wire an optional local session token into the Store runtime without breaking the 64 KB request limit
- **F0894** [P7] Add an accessibility and security review note for an optional local session token
- **F0895** [P7] Add a performance budget check for an optional local session token on a low-end phone profile
- **F0896** [P7] Add DNS-rebinding protection for loopback requests to the QAZ Store shell with a focused test
- **F0897** [P7] Add DNS-rebinding protection for loopback requests to the local HTTP server and cover it with a negative test
- **F0898** [P7] Add DNS-rebinding protection for loopback requests to the web client and verify mobile and desktop parity
- **F0899** [P7] Add an offline help entry and settings surface for DNS-rebinding protection for loopback requests
- **F0900** [P7] Wire DNS-rebinding protection for loopback requests into the Store runtime without breaking the 64 KB request limit
- **F0901** [P7] Add an accessibility and security review note for DNS-rebinding protection for loopback requests
- **F0902** [P7] Add a performance budget check for DNS-rebinding protection for loopback requests on a low-end phone profile
- **F0903** [P7] Add a service-worker offline shell to the QAZ Store shell with a focused test
- **F0904** [P7] Add a service-worker offline shell to the local HTTP server and cover it with a negative test
- **F0905** [P7] Add a service-worker offline shell to the web client and verify mobile and desktop parity
- **F0906** [P7] Add an offline help entry and settings surface for a service-worker offline shell
- **F0907** [P7] Wire a service-worker offline shell into the Store runtime without breaking the 64 KB request limit
- **F0908** [P7] Add an accessibility and security review note for a service-worker offline shell
- **F0909** [P7] Add a performance budget check for a service-worker offline shell on a low-end phone profile
- **F0910** [P7] Add an installable PWA manifest to the QAZ Store shell with a focused test
- **F0911** [P7] Add an installable PWA manifest to the local HTTP server and cover it with a negative test
- **F0912** [P7] Add an installable PWA manifest to the web client and verify mobile and desktop parity
- **F0913** [P7] Add an offline help entry and settings surface for an installable PWA manifest
- **F0914** [P7] Wire an installable PWA manifest into the Store runtime without breaking the 64 KB request limit
- **F0915** [P7] Add an accessibility and security review note for an installable PWA manifest
- **F0916** [P7] Add a performance budget check for an installable PWA manifest on a low-end phone profile
- **F0917** [P7] Add an accessible command palette to the QAZ Store shell with a focused test
- **F0918** [P7] Add an accessible command palette to the local HTTP server and cover it with a negative test
- **F0919** [P7] Add an accessible command palette to the web client and verify mobile and desktop parity
- **F0920** [P7] Add an offline help entry and settings surface for an accessible command palette
- **F0921** [P7] Wire an accessible command palette into the Store runtime without breaking the 64 KB request limit
- **F0922** [P7] Add an accessibility and security review note for an accessible command palette
- **F0923** [P7] Add a performance budget check for an accessible command palette on a low-end phone profile
- **F0924** [P7] Add a skip-link and landmark structure to the QAZ Store shell with a focused test
- **F0925** [P7] Add a skip-link and landmark structure to the local HTTP server and cover it with a negative test
- **F0926** [P7] Add a skip-link and landmark structure to the web client and verify mobile and desktop parity
- **F0927** [P7] Add an offline help entry and settings surface for a skip-link and landmark structure
- **F0928** [P7] Wire a skip-link and landmark structure into the Store runtime without breaking the 64 KB request limit
- **F0929** [P7] Add an accessibility and security review note for a skip-link and landmark structure
- **F0930** [P7] Add a performance budget check for a skip-link and landmark structure on a low-end phone profile
- **F0931** [P7] Add WCAG 2.2 target-size and focus-appearance checks to the QAZ Store shell with a focused test
- **F0932** [P7] Add WCAG 2.2 target-size and focus-appearance checks to the local HTTP server and cover it with a negative test
- **F0933** [P7] Add WCAG 2.2 target-size and focus-appearance checks to the web client and verify mobile and desktop parity
- **F0934** [P7] Add an offline help entry and settings surface for WCAG 2.2 target-size and focus-appearance checks
- **F0935** [P7] Wire WCAG 2.2 target-size and focus-appearance checks into the Store runtime without breaking the 64 KB request limit
- **F0936** [P7] Add an accessibility and security review note for WCAG 2.2 target-size and focus-appearance checks
- **F0937** [P7] Add a performance budget check for WCAG 2.2 target-size and focus-appearance checks on a low-end phone profile
- **F0938** [P7] Add a theme token set shared by desktop and mobile to the QAZ Store shell with a focused test
- **F0939** [P7] Add a theme token set shared by desktop and mobile to the local HTTP server and cover it with a negative test
- **F0940** [P7] Add a theme token set shared by desktop and mobile to the web client and verify mobile and desktop parity
- **F0941** [P7] Add an offline help entry and settings surface for a theme token set shared by desktop and mobile
- **F0942** [P7] Wire a theme token set shared by desktop and mobile into the Store runtime without breaking the 64 KB request limit
- **F0943** [P7] Add an accessibility and security review note for a theme token set shared by desktop and mobile
- **F0944** [P7] Add a performance budget check for a theme token set shared by desktop and mobile on a low-end phone profile
- **F0945** [P7] Add a layout parity test for mobile dock and desktop rail to the QAZ Store shell with a focused test
- **F0946** [P7] Add a layout parity test for mobile dock and desktop rail to the local HTTP server and cover it with a negative test
- **F0947** [P7] Add a layout parity test for mobile dock and desktop rail to the web client and verify mobile and desktop parity
- **F0948** [P7] Add an offline help entry and settings surface for a layout parity test for mobile dock and desktop rail
- **F0949** [P7] Wire a layout parity test for mobile dock and desktop rail into the Store runtime without breaking the 64 KB request limit
- **F0950** [P7] Add an accessibility and security review note for a layout parity test for mobile dock and desktop rail
- **F0951** [P7] Add a performance budget check for a layout parity test for mobile dock and desktop rail on a low-end phone profile
- **F0952** [P7] Add a responsive 320 px to 1440 px layout matrix to the QAZ Store shell with a focused test
- **F0953** [P7] Add a responsive 320 px to 1440 px layout matrix to the local HTTP server and cover it with a negative test
- **F0954** [P7] Add a responsive 320 px to 1440 px layout matrix to the web client and verify mobile and desktop parity
- **F0955** [P7] Add an offline help entry and settings surface for a responsive 320 px to 1440 px layout matrix
- **F0956** [P7] Wire a responsive 320 px to 1440 px layout matrix into the Store runtime without breaking the 64 KB request limit
- **F0957** [P7] Add an accessibility and security review note for a responsive 320 px to 1440 px layout matrix
- **F0958** [P7] Add a performance budget check for a responsive 320 px to 1440 px layout matrix on a low-end phone profile
- **F0959** [P7] Add an app registry shared with applications/suites.json to the QAZ Store shell with a focused test
- **F0960** [P7] Add an app registry shared with applications/suites.json to the local HTTP server and cover it with a negative test
- **F0961** [P7] Add an app registry shared with applications/suites.json to the web client and verify mobile and desktop parity
- **F0962** [P7] Add an offline help entry and settings surface for an app registry shared with applications/suites.json
- **F0963** [P7] Wire an app registry shared with applications/suites.json into the Store runtime without breaking the 64 KB request limit
- **F0964** [P7] Add an accessibility and security review note for an app registry shared with applications/suites.json
- **F0965** [P7] Add a performance budget check for an app registry shared with applications/suites.json on a low-end phone profile
- **F0966** [P7] Add a recent-apps and favourites rail to the QAZ Store shell with a focused test
- **F0967** [P7] Add a recent-apps and favourites rail to the local HTTP server and cover it with a negative test
- **F0968** [P7] Add a recent-apps and favourites rail to the web client and verify mobile and desktop parity
- **F0969** [P7] Add an offline help entry and settings surface for a recent-apps and favourites rail
- **F0970** [P7] Wire a recent-apps and favourites rail into the Store runtime without breaking the 64 KB request limit
- **F0971** [P7] Add an accessibility and security review note for a recent-apps and favourites rail
- **F0972** [P7] Add a performance budget check for a recent-apps and favourites rail on a low-end phone profile
- **F0973** [P7] Add a unified search across apps, lessons and commands to the QAZ Store shell with a focused test
- **F0974** [P7] Add a unified search across apps, lessons and commands to the local HTTP server and cover it with a negative test
- **F0975** [P7] Add a unified search across apps, lessons and commands to the web client and verify mobile and desktop parity
- **F0976** [P7] Add an offline help entry and settings surface for a unified search across apps, lessons and commands
- **F0977** [P7] Wire a unified search across apps, lessons and commands into the Store runtime without breaking the 64 KB request limit
- **F0978** [P7] Add an accessibility and security review note for a unified search across apps, lessons and commands
- **F0979** [P7] Add a performance budget check for a unified search across apps, lessons and commands on a low-end phone profile
- **F0980** [P7] Add a window history with back and restore to the QAZ Store shell with a focused test
- **F0981** [P7] Add a window history with back and restore to the local HTTP server and cover it with a negative test
- **F0982** [P7] Add a window history with back and restore to the web client and verify mobile and desktop parity
- **F0983** [P7] Add an offline help entry and settings surface for a window history with back and restore
- **F0984** [P7] Wire a window history with back and restore into the Store runtime without breaking the 64 KB request limit
- **F0985** [P7] Add an accessibility and security review note for a window history with back and restore
- **F0986** [P7] Add a performance budget check for a window history with back and restore on a low-end phone profile
- **F0987** [P7] Add a split-pane layout for two Store apps to the QAZ Store shell with a focused test
- **F0988** [P7] Add a split-pane layout for two Store apps to the local HTTP server and cover it with a negative test
- **F0989** [P7] Add a split-pane layout for two Store apps to the web client and verify mobile and desktop parity
- **F0990** [P7] Add an offline help entry and settings surface for a split-pane layout for two Store apps
- **F0991** [P7] Wire a split-pane layout for two Store apps into the Store runtime without breaking the 64 KB request limit
- **F0992** [P7] Add an accessibility and security review note for a split-pane layout for two Store apps
- **F0993** [P7] Add a performance budget check for a split-pane layout for two Store apps on a low-end phone profile
- **F0994** [P7] Add a notification toast region with aria-live to the QAZ Store shell with a focused test
- **F0995** [P7] Add a notification toast region with aria-live to the local HTTP server and cover it with a negative test
- **F0996** [P7] Add a notification toast region with aria-live to the web client and verify mobile and desktop parity
- **F0997** [P7] Add an offline help entry and settings surface for a notification toast region with aria-live
- **F0998** [P7] Wire a notification toast region with aria-live into the Store runtime without breaking the 64 KB request limit
- **F0999** [P7] Add an accessibility and security review note for a notification toast region with aria-live
- **F1000** [P7] Add a performance budget check for a notification toast region with aria-live on a low-end phone profile
- **F1001** [P7] Add a local-only settings panel to the QAZ Store shell with a focused test
- **F1002** [P7] Add a local-only settings panel to the local HTTP server and cover it with a negative test
- **F1003** [P7] Add a local-only settings panel to the web client and verify mobile and desktop parity
- **F1004** [P7] Add an offline help entry and settings surface for a local-only settings panel
- **F1005** [P7] Wire a local-only settings panel into the Store runtime without breaking the 64 KB request limit
- **F1006** [P7] Add an accessibility and security review note for a local-only settings panel
- **F1007** [P7] Add a performance budget check for a local-only settings panel on a low-end phone profile
- **F1008** [P7] Add a keyboard shortcuts help sheet to the QAZ Store shell with a focused test
- **F1009** [P7] Add a keyboard shortcuts help sheet to the local HTTP server and cover it with a negative test
- **F1010** [P7] Add a keyboard shortcuts help sheet to the web client and verify mobile and desktop parity
- **F1011** [P7] Add an offline help entry and settings surface for a keyboard shortcuts help sheet
- **F1012** [P7] Wire a keyboard shortcuts help sheet into the Store runtime without breaking the 64 KB request limit
- **F1013** [P7] Add an accessibility and security review note for a keyboard shortcuts help sheet
- **F1014** [P7] Add a performance budget check for a keyboard shortcuts help sheet on a low-end phone profile
- **F1015** [P7] Add drag-and-drop app reorder stored locally to the QAZ Store shell with a focused test
- **F1016** [P7] Add drag-and-drop app reorder stored locally to the local HTTP server and cover it with a negative test
- **F1017** [P7] Add drag-and-drop app reorder stored locally to the web client and verify mobile and desktop parity
- **F1018** [P7] Add an offline help entry and settings surface for drag-and-drop app reorder stored locally
- **F1019** [P7] Wire drag-and-drop app reorder stored locally into the Store runtime without breaking the 64 KB request limit
- **F1020** [P7] Add an accessibility and security review note for drag-and-drop app reorder stored locally
- **F1021** [P7] Add a performance budget check for drag-and-drop app reorder stored locally on a low-end phone profile
- **F1022** [P7] Add a first-run tour for the Store to the QAZ Store shell with a focused test
- **F1023** [P7] Add a first-run tour for the Store to the local HTTP server and cover it with a negative test
- **F1024** [P7] Add a first-run tour for the Store to the web client and verify mobile and desktop parity
- **F1025** [P7] Add an offline help entry and settings surface for a first-run tour for the Store
- **F1026** [P7] Wire a first-run tour for the Store into the Store runtime without breaking the 64 KB request limit
- **F1027** [P7] Add an accessibility and security review note for a first-run tour for the Store
- **F1028** [P7] Add a performance budget check for a first-run tour for the Store on a low-end phone profile
- **F1029** [P7] Add an empty-state and error-state component set to the QAZ Store shell with a focused test
- **F1030** [P7] Add an empty-state and error-state component set to the local HTTP server and cover it with a negative test
- **F1031** [P7] Add an empty-state and error-state component set to the web client and verify mobile and desktop parity
- **F1032** [P7] Add an offline help entry and settings surface for an empty-state and error-state component set
- **F1033** [P7] Wire an empty-state and error-state component set into the Store runtime without breaking the 64 KB request limit
- **F1034** [P7] Add an accessibility and security review note for an empty-state and error-state component set
- **F1035** [P7] Add a performance budget check for an empty-state and error-state component set on a low-end phone profile
- **F1036** [P7] Add a terminal transcript renderer with safe DOM APIs to the QAZ Store shell with a focused test
- **F1037** [P7] Add a terminal transcript renderer with safe DOM APIs to the local HTTP server and cover it with a negative test
- **F1038** [P7] Add a terminal transcript renderer with safe DOM APIs to the web client and verify mobile and desktop parity
- **F1039** [P7] Add an offline help entry and settings surface for a terminal transcript renderer with safe DOM APIs
- **F1040** [P7] Wire a terminal transcript renderer with safe DOM APIs into the Store runtime without breaking the 64 KB request limit
- **F1041** [P7] Add an accessibility and security review note for a terminal transcript renderer with safe DOM APIs
- **F1042** [P7] Add a performance budget check for a terminal transcript renderer with safe DOM APIs on a low-end phone profile
- **F1043** [P7] Add a persona transcript renderer with citations to the QAZ Store shell with a focused test
- **F1044** [P7] Add a persona transcript renderer with citations to the local HTTP server and cover it with a negative test
- **F1045** [P7] Add a persona transcript renderer with citations to the web client and verify mobile and desktop parity
- **F1046** [P7] Add an offline help entry and settings surface for a persona transcript renderer with citations
- **F1047** [P7] Wire a persona transcript renderer with citations into the Store runtime without breaking the 64 KB request limit
- **F1048** [P7] Add an accessibility and security review note for a persona transcript renderer with citations
- **F1049** [P7] Add a performance budget check for a persona transcript renderer with citations on a low-end phone profile
- **F1050** [P7] Add a Markdown lesson renderer without innerHTML to the QAZ Store shell with a focused test
- **F1051** [P7] Add a Markdown lesson renderer without innerHTML to the local HTTP server and cover it with a negative test
- **F1052** [P7] Add a Markdown lesson renderer without innerHTML to the web client and verify mobile and desktop parity
- **F1053** [P7] Add an offline help entry and settings surface for a Markdown lesson renderer without innerHTML
- **F1054** [P7] Wire a Markdown lesson renderer without innerHTML into the Store runtime without breaking the 64 KB request limit
- **F1055** [P7] Add an accessibility and security review note for a Markdown lesson renderer without innerHTML
- **F1056** [P7] Add a performance budget check for a Markdown lesson renderer without innerHTML on a low-end phone profile
- **F1057** [P7] Add a math workbook renderer to the QAZ Store shell with a focused test
- **F1058** [P7] Add a math workbook renderer to the local HTTP server and cover it with a negative test
- **F1059** [P7] Add a math workbook renderer to the web client and verify mobile and desktop parity
- **F1060** [P7] Add an offline help entry and settings surface for a math workbook renderer
- **F1061** [P7] Wire a math workbook renderer into the Store runtime without breaking the 64 KB request limit
- **F1062** [P7] Add an accessibility and security review note for a math workbook renderer
- **F1063** [P7] Add a performance budget check for a math workbook renderer on a low-end phone profile
- **F1064** [P7] Add an RPG battle renderer with reduced-motion mode to the QAZ Store shell with a focused test
- **F1065** [P7] Add an RPG battle renderer with reduced-motion mode to the local HTTP server and cover it with a negative test
- **F1066** [P7] Add an RPG battle renderer with reduced-motion mode to the web client and verify mobile and desktop parity
- **F1067** [P7] Add an offline help entry and settings surface for an RPG battle renderer with reduced-motion mode
- **F1068** [P7] Wire an RPG battle renderer with reduced-motion mode into the Store runtime without breaking the 64 KB request limit
- **F1069** [P7] Add an accessibility and security review note for an RPG battle renderer with reduced-motion mode
- **F1070** [P7] Add a performance budget check for an RPG battle renderer with reduced-motion mode on a low-end phone profile
- **F1071** [P7] Add a server-sent events channel for streaming ticks to the QAZ Store shell with a focused test
- **F1072** [P7] Add a server-sent events channel for streaming ticks to the local HTTP server and cover it with a negative test
- **F1073** [P7] Add a server-sent events channel for streaming ticks to the web client and verify mobile and desktop parity
- **F1074** [P7] Add an offline help entry and settings surface for a server-sent events channel for streaming ticks
- **F1075** [P7] Wire a server-sent events channel for streaming ticks into the Store runtime without breaking the 64 KB request limit
- **F1076** [P7] Add an accessibility and security review note for a server-sent events channel for streaming ticks
- **F1077** [P7] Add a performance budget check for a server-sent events channel for streaming ticks on a low-end phone profile
- **F1078** [P7] Add a streaming fallback for terminal updates to the QAZ Store shell with a focused test
- **F1079** [P7] Add a streaming fallback for terminal updates to the local HTTP server and cover it with a negative test
- **F1080** [P7] Add a streaming fallback for terminal updates to the web client and verify mobile and desktop parity
- **F1081** [P7] Add an offline help entry and settings surface for a streaming fallback for terminal updates
- **F1082** [P7] Wire a streaming fallback for terminal updates into the Store runtime without breaking the 64 KB request limit
- **F1083** [P7] Add an accessibility and security review note for a streaming fallback for terminal updates
- **F1084** [P7] Add a performance budget check for a streaming fallback for terminal updates on a low-end phone profile
- **F1085** [P7] Add a static asset cache-busting query to the QAZ Store shell with a focused test
- **F1086** [P7] Add a static asset cache-busting query to the local HTTP server and cover it with a negative test
- **F1087** [P7] Add a static asset cache-busting query to the web client and verify mobile and desktop parity
- **F1088** [P7] Add an offline help entry and settings surface for a static asset cache-busting query
- **F1089** [P7] Wire a static asset cache-busting query into the Store runtime without breaking the 64 KB request limit
- **F1090** [P7] Add an accessibility and security review note for a static asset cache-busting query
- **F1091** [P7] Add a performance budget check for a static asset cache-busting query on a low-end phone profile
- **F1092** [P7] Add a startup health panel with a version matrix to the QAZ Store shell with a focused test
- **F1093** [P7] Add a startup health panel with a version matrix to the local HTTP server and cover it with a negative test
- **F1094** [P7] Add a startup health panel with a version matrix to the web client and verify mobile and desktop parity
- **F1095** [P7] Add an offline help entry and settings surface for a startup health panel with a version matrix
- **F1096** [P7] Wire a startup health panel with a version matrix into the Store runtime without breaking the 64 KB request limit
- **F1097** [P7] Add an accessibility and security review note for a startup health panel with a version matrix
- **F1098** [P7] Add a performance budget check for a startup health panel with a version matrix on a low-end phone profile
- **F1099** [P7] Add a server shutdown and state-dir lock to the QAZ Store shell with a focused test
- **F1100** [P7] Add a server shutdown and state-dir lock to the local HTTP server and cover it with a negative test

### 10.5 Academy - 250 items (P10)

- **F1101** [P10] Add a conversion pipeline for the QAZ 3.0 unit 00-25 map to qaz_academy with catalog validation tests
- **F1102** [P10] Add a conversion pipeline for the QAZ 3.0 unit 00-25 map to the QAZ Store Academy adapter and lesson view
- **F1103** [P10] Add a conversion pipeline for the QAZ 3.0 unit 00-25 map as a documented command or API with example output
- **F1104** [P10] Add a conversion pipeline for the QAZ 3.0 unit 00-25 map with mobile and desktop accessibility checks
- **F1105** [P10] Add a conversion pipeline for the QAZ 3.0 unit 00-25 map with a provenance and licence check for imported content
- **F1106** [P10] Add a conversion pipeline for the QAZ 3.0 unit 00-25 map and an offline fallback when Node or the network is absent
- **F1107** [P10] Add a conversion pipeline for the QAZ 3.0 unit 00-25 map with a deterministic fixture and regression test
- **F1108** [P10] Add a lesson-pack validator for the 13-part standard to qaz_academy with catalog validation tests
- **F1109** [P10] Add a lesson-pack validator for the 13-part standard to the QAZ Store Academy adapter and lesson view
- **F1110** [P10] Add a lesson-pack validator for the 13-part standard as a documented command or API with example output
- **F1111** [P10] Add a lesson-pack validator for the 13-part standard with mobile and desktop accessibility checks
- **F1112** [P10] Add a lesson-pack validator for the 13-part standard with a provenance and licence check for imported content
- **F1113** [P10] Add a lesson-pack validator for the 13-part standard and an offline fallback when Node or the network is absent
- **F1114** [P10] Add a lesson-pack validator for the 13-part standard with a deterministic fixture and regression test
- **F1115** [P10] Add a prerequisite graph visualizer to qaz_academy with catalog validation tests
- **F1116** [P10] Add a prerequisite graph visualizer to the QAZ Store Academy adapter and lesson view
- **F1117** [P10] Add a prerequisite graph visualizer as a documented command or API with example output
- **F1118** [P10] Add a prerequisite graph visualizer with mobile and desktop accessibility checks
- **F1119** [P10] Add a prerequisite graph visualizer with a provenance and licence check for imported content
- **F1120** [P10] Add a prerequisite graph visualizer and an offline fallback when Node or the network is absent
- **F1121** [P10] Add a prerequisite graph visualizer with a deterministic fixture and regression test
- **F1122** [P10] Add a mastery tracker per domain D01-D21 to qaz_academy with catalog validation tests
- **F1123** [P10] Add a mastery tracker per domain D01-D21 to the QAZ Store Academy adapter and lesson view
- **F1124** [P10] Add a mastery tracker per domain D01-D21 as a documented command or API with example output
- **F1125** [P10] Add a mastery tracker per domain D01-D21 with mobile and desktop accessibility checks
- **F1126** [P10] Add a mastery tracker per domain D01-D21 with a provenance and licence check for imported content
- **F1127** [P10] Add a mastery tracker per domain D01-D21 and an offline fallback when Node or the network is absent
- **F1128** [P10] Add a mastery tracker per domain D01-D21 with a deterministic fixture and regression test
- **F1129** [P10] Add a spaced-repetition review queue to qaz_academy with catalog validation tests
- **F1130** [P10] Add a spaced-repetition review queue to the QAZ Store Academy adapter and lesson view
- **F1131** [P10] Add a spaced-repetition review queue as a documented command or API with example output
- **F1132** [P10] Add a spaced-repetition review queue with mobile and desktop accessibility checks
- **F1133** [P10] Add a spaced-repetition review queue with a provenance and licence check for imported content
- **F1134** [P10] Add a spaced-repetition review queue and an offline fallback when Node or the network is absent
- **F1135** [P10] Add a spaced-repetition review queue with a deterministic fixture and regression test
- **F1136** [P10] Add a quiz generator from lesson checkpoints to qaz_academy with catalog validation tests
- **F1137** [P10] Add a quiz generator from lesson checkpoints to the QAZ Store Academy adapter and lesson view
- **F1138** [P10] Add a quiz generator from lesson checkpoints as a documented command or API with example output
- **F1139** [P10] Add a quiz generator from lesson checkpoints with mobile and desktop accessibility checks
- **F1140** [P10] Add a quiz generator from lesson checkpoints with a provenance and licence check for imported content
- **F1141** [P10] Add a quiz generator from lesson checkpoints and an offline fallback when Node or the network is absent
- **F1142** [P10] Add a quiz generator from lesson checkpoints with a deterministic fixture and regression test
- **F1143** [P10] Add an assessment blueprint importer to qaz_academy with catalog validation tests
- **F1144** [P10] Add an assessment blueprint importer to the QAZ Store Academy adapter and lesson view
- **F1145** [P10] Add an assessment blueprint importer as a documented command or API with example output
- **F1146** [P10] Add an assessment blueprint importer with mobile and desktop accessibility checks
- **F1147** [P10] Add an assessment blueprint importer with a provenance and licence check for imported content
- **F1148** [P10] Add an assessment blueprint importer and an offline fallback when Node or the network is absent
- **F1149** [P10] Add an assessment blueprint importer with a deterministic fixture and regression test
- **F1150** [P10] Add a search index over the QAZ Codex SQLite corpus to qaz_academy with catalog validation tests
- **F1151** [P10] Add a search index over the QAZ Codex SQLite corpus to the QAZ Store Academy adapter and lesson view
- **F1152** [P10] Add a search index over the QAZ Codex SQLite corpus as a documented command or API with example output
- **F1153** [P10] Add a search index over the QAZ Codex SQLite corpus with mobile and desktop accessibility checks
- **F1154** [P10] Add a search index over the QAZ Codex SQLite corpus with a provenance and licence check for imported content
- **F1155** [P10] Add a search index over the QAZ Codex SQLite corpus and an offline fallback when Node or the network is absent
- **F1156** [P10] Add a search index over the QAZ Codex SQLite corpus with a deterministic fixture and regression test
- **F1157** [P10] Add a full-text search result snippet with cited lesson IDs to qaz_academy with catalog validation tests
- **F1158** [P10] Add a full-text search result snippet with cited lesson IDs to the QAZ Store Academy adapter and lesson view
- **F1159** [P10] Add a full-text search result snippet with cited lesson IDs as a documented command or API with example output
- **F1160** [P10] Add a full-text search result snippet with cited lesson IDs with mobile and desktop accessibility checks
- **F1161** [P10] Add a full-text search result snippet with cited lesson IDs with a provenance and licence check for imported content
- **F1162** [P10] Add a full-text search result snippet with cited lesson IDs and an offline fallback when Node or the network is absent
- **F1163** [P10] Add a full-text search result snippet with cited lesson IDs with a deterministic fixture and regression test
- **F1164** [P10] Add a glossary built from dictionary_pack v1.8 to qaz_academy with catalog validation tests
- **F1165** [P10] Add a glossary built from dictionary_pack v1.8 to the QAZ Store Academy adapter and lesson view
- **F1166** [P10] Add a glossary built from dictionary_pack v1.8 as a documented command or API with example output
- **F1167** [P10] Add a glossary built from dictionary_pack v1.8 with mobile and desktop accessibility checks
- **F1168** [P10] Add a glossary built from dictionary_pack v1.8 with a provenance and licence check for imported content
- **F1169** [P10] Add a glossary built from dictionary_pack v1.8 and an offline fallback when Node or the network is absent
- **F1170** [P10] Add a glossary built from dictionary_pack v1.8 with a deterministic fixture and regression test
- **F1171** [P10] Add a source citation panel for every lesson to qaz_academy with catalog validation tests
- **F1172** [P10] Add a source citation panel for every lesson to the QAZ Store Academy adapter and lesson view
- **F1173** [P10] Add a source citation panel for every lesson as a documented command or API with example output
- **F1174** [P10] Add a source citation panel for every lesson with mobile and desktop accessibility checks
- **F1175** [P10] Add a source citation panel for every lesson with a provenance and licence check for imported content
- **F1176** [P10] Add a source citation panel for every lesson and an offline fallback when Node or the network is absent
- **F1177** [P10] Add a source citation panel for every lesson with a deterministic fixture and regression test
- **F1178** [P10] Add a review-status badge for candidate lessons to qaz_academy with catalog validation tests
- **F1179** [P10] Add a review-status badge for candidate lessons to the QAZ Store Academy adapter and lesson view
- **F1180** [P10] Add a review-status badge for candidate lessons as a documented command or API with example output
- **F1181** [P10] Add a review-status badge for candidate lessons with mobile and desktop accessibility checks
- **F1182** [P10] Add a review-status badge for candidate lessons with a provenance and licence check for imported content
- **F1183** [P10] Add a review-status badge for candidate lessons and an offline fallback when Node or the network is absent
- **F1184** [P10] Add a review-status badge for candidate lessons with a deterministic fixture and regression test
- **F1185** [P10] Add a learning-path builder across the four tracks to qaz_academy with catalog validation tests
- **F1186** [P10] Add a learning-path builder across the four tracks to the QAZ Store Academy adapter and lesson view
- **F1187** [P10] Add a learning-path builder across the four tracks as a documented command or API with example output
- **F1188** [P10] Add a learning-path builder across the four tracks with mobile and desktop accessibility checks
- **F1189** [P10] Add a learning-path builder across the four tracks with a provenance and licence check for imported content
- **F1190** [P10] Add a learning-path builder across the four tracks and an offline fallback when Node or the network is absent
- **F1191** [P10] Add a learning-path builder across the four tracks with a deterministic fixture and regression test
- **F1192** [P10] Add a learner-hours estimator to qaz_academy with catalog validation tests
- **F1193** [P10] Add a learner-hours estimator to the QAZ Store Academy adapter and lesson view
- **F1194** [P10] Add a learner-hours estimator as a documented command or API with example output
- **F1195** [P10] Add a learner-hours estimator with mobile and desktop accessibility checks
- **F1196** [P10] Add a learner-hours estimator with a provenance and licence check for imported content
- **F1197** [P10] Add a learner-hours estimator and an offline fallback when Node or the network is absent
- **F1198** [P10] Add a learner-hours estimator with a deterministic fixture and regression test
- **F1199** [P10] Add a lesson progress export in JSON to qaz_academy with catalog validation tests
- **F1200** [P10] Add a lesson progress export in JSON to the QAZ Store Academy adapter and lesson view
- **F1201** [P10] Add a lesson progress export in JSON as a documented command or API with example output
- **F1202** [P10] Add a lesson progress export in JSON with mobile and desktop accessibility checks
- **F1203** [P10] Add a lesson progress export in JSON with a provenance and licence check for imported content
- **F1204** [P10] Add a lesson progress export in JSON and an offline fallback when Node or the network is absent
- **F1205** [P10] Add a lesson progress export in JSON with a deterministic fixture and regression test
- **F1206** [P10] Add an offline lesson bundle for the Store PWA to qaz_academy with catalog validation tests
- **F1207** [P10] Add an offline lesson bundle for the Store PWA to the QAZ Store Academy adapter and lesson view
- **F1208** [P10] Add an offline lesson bundle for the Store PWA as a documented command or API with example output
- **F1209** [P10] Add an offline lesson bundle for the Store PWA with mobile and desktop accessibility checks
- **F1210** [P10] Add an offline lesson bundle for the Store PWA with a provenance and licence check for imported content
- **F1211** [P10] Add an offline lesson bundle for the Store PWA and an offline fallback when Node or the network is absent
- **F1212** [P10] Add an offline lesson bundle for the Store PWA with a deterministic fixture and regression test
- **F1213** [P10] Add a cross-link between Academy lessons and terminal labs to qaz_academy with catalog validation tests
- **F1214** [P10] Add a cross-link between Academy lessons and terminal labs to the QAZ Store Academy adapter and lesson view
- **F1215** [P10] Add a cross-link between Academy lessons and terminal labs as a documented command or API with example output
- **F1216** [P10] Add a cross-link between Academy lessons and terminal labs with mobile and desktop accessibility checks
- **F1217** [P10] Add a cross-link between Academy lessons and terminal labs with a provenance and licence check for imported content
- **F1218** [P10] Add a cross-link between Academy lessons and terminal labs and an offline fallback when Node or the network is absent
- **F1219** [P10] Add a cross-link between Academy lessons and terminal labs with a deterministic fixture and regression test
- **F1220** [P10] Add a lab runner that opens commands in the Store terminal to qaz_academy with catalog validation tests
- **F1221** [P10] Add a lab runner that opens commands in the Store terminal to the QAZ Store Academy adapter and lesson view
- **F1222** [P10] Add a lab runner that opens commands in the Store terminal as a documented command or API with example output
- **F1223** [P10] Add a lab runner that opens commands in the Store terminal with mobile and desktop accessibility checks
- **F1224** [P10] Add a lab runner that opens commands in the Store terminal with a provenance and licence check for imported content
- **F1225** [P10] Add a lab runner that opens commands in the Store terminal and an offline fallback when Node or the network is absent
- **F1226** [P10] Add a lab runner that opens commands in the Store terminal with a deterministic fixture and regression test
- **F1227** [P10] Add an intake importer for qaz_education Markdown packs to qaz_academy with catalog validation tests
- **F1228** [P10] Add an intake importer for qaz_education Markdown packs to the QAZ Store Academy adapter and lesson view
- **F1229** [P10] Add an intake importer for qaz_education Markdown packs as a documented command or API with example output
- **F1230** [P10] Add an intake importer for qaz_education Markdown packs with mobile and desktop accessibility checks
- **F1231** [P10] Add an intake importer for qaz_education Markdown packs with a provenance and licence check for imported content
- **F1232** [P10] Add an intake importer for qaz_education Markdown packs and an offline fallback when Node or the network is absent
- **F1233** [P10] Add an intake importer for qaz_education Markdown packs with a deterministic fixture and regression test
- **F1234** [P10] Add a duplicate-lesson detector to qaz_academy with catalog validation tests
- **F1235** [P10] Add a duplicate-lesson detector to the QAZ Store Academy adapter and lesson view
- **F1236** [P10] Add a duplicate-lesson detector as a documented command or API with example output
- **F1237** [P10] Add a duplicate-lesson detector with mobile and desktop accessibility checks
- **F1238** [P10] Add a duplicate-lesson detector with a provenance and licence check for imported content
- **F1239** [P10] Add a duplicate-lesson detector and an offline fallback when Node or the network is absent
- **F1240** [P10] Add a duplicate-lesson detector with a deterministic fixture and regression test
- **F1241** [P10] Add a broken-link checker for lesson sources to qaz_academy with catalog validation tests
- **F1242** [P10] Add a broken-link checker for lesson sources to the QAZ Store Academy adapter and lesson view
- **F1243** [P10] Add a broken-link checker for lesson sources as a documented command or API with example output
- **F1244** [P10] Add a broken-link checker for lesson sources with mobile and desktop accessibility checks
- **F1245** [P10] Add a broken-link checker for lesson sources with a provenance and licence check for imported content
- **F1246** [P10] Add a broken-link checker for lesson sources and an offline fallback when Node or the network is absent
- **F1247** [P10] Add a broken-link checker for lesson sources with a deterministic fixture and regression test
- **F1248** [P10] Add a lesson diff view between live and v5.2.0 snapshots to qaz_academy with catalog validation tests
- **F1249** [P10] Add a lesson diff view between live and v5.2.0 snapshots to the QAZ Store Academy adapter and lesson view
- **F1250** [P10] Add a lesson diff view between live and v5.2.0 snapshots as a documented command or API with example output
- **F1251** [P10] Add a lesson diff view between live and v5.2.0 snapshots with mobile and desktop accessibility checks
- **F1252** [P10] Add a lesson diff view between live and v5.2.0 snapshots with a provenance and licence check for imported content
- **F1253** [P10] Add a lesson diff view between live and v5.2.0 snapshots and an offline fallback when Node or the network is absent
- **F1254** [P10] Add a lesson diff view between live and v5.2.0 snapshots with a deterministic fixture and regression test
- **F1255** [P10] Add a subject coverage report for the 33 math subjects to qaz_academy with catalog validation tests
- **F1256** [P10] Add a subject coverage report for the 33 math subjects to the QAZ Store Academy adapter and lesson view
- **F1257** [P10] Add a subject coverage report for the 33 math subjects as a documented command or API with example output
- **F1258** [P10] Add a subject coverage report for the 33 math subjects with mobile and desktop accessibility checks
- **F1259** [P10] Add a subject coverage report for the 33 math subjects with a provenance and licence check for imported content
- **F1260** [P10] Add a subject coverage report for the 33 math subjects and an offline fallback when Node or the network is absent
- **F1261** [P10] Add a subject coverage report for the 33 math subjects with a deterministic fixture and regression test
- **F1262** [P10] Add a science lab conversion queue from the PDF compendiums to qaz_academy with catalog validation tests
- **F1263** [P10] Add a science lab conversion queue from the PDF compendiums to the QAZ Store Academy adapter and lesson view
- **F1264** [P10] Add a science lab conversion queue from the PDF compendiums as a documented command or API with example output
- **F1265** [P10] Add a science lab conversion queue from the PDF compendiums with mobile and desktop accessibility checks
- **F1266** [P10] Add a science lab conversion queue from the PDF compendiums with a provenance and licence check for imported content
- **F1267** [P10] Add a science lab conversion queue from the PDF compendiums and an offline fallback when Node or the network is absent
- **F1268** [P10] Add a science lab conversion queue from the PDF compendiums with a deterministic fixture and regression test
- **F1269** [P10] Add a computing curriculum gap register dashboard to qaz_academy with catalog validation tests
- **F1270** [P10] Add a computing curriculum gap register dashboard to the QAZ Store Academy adapter and lesson view
- **F1271** [P10] Add a computing curriculum gap register dashboard as a documented command or API with example output
- **F1272** [P10] Add a computing curriculum gap register dashboard with mobile and desktop accessibility checks
- **F1273** [P10] Add a computing curriculum gap register dashboard with a provenance and licence check for imported content
- **F1274** [P10] Add a computing curriculum gap register dashboard and an offline fallback when Node or the network is absent
- **F1275** [P10] Add a computing curriculum gap register dashboard with a deterministic fixture and regression test
- **F1276** [P10] Add a knowledge-matrix view D00-D15 to qaz_academy with catalog validation tests
- **F1277** [P10] Add a knowledge-matrix view D00-D15 to the QAZ Store Academy adapter and lesson view
- **F1278** [P10] Add a knowledge-matrix view D00-D15 as a documented command or API with example output
- **F1279** [P10] Add a knowledge-matrix view D00-D15 with mobile and desktop accessibility checks
- **F1280** [P10] Add a knowledge-matrix view D00-D15 with a provenance and licence check for imported content
- **F1281** [P10] Add a knowledge-matrix view D00-D15 and an offline fallback when Node or the network is absent
- **F1282** [P10] Add a knowledge-matrix view D00-D15 with a deterministic fixture and regression test
- **F1283** [P10] Add a mentor-note and archive-section checker to qaz_academy with catalog validation tests
- **F1284** [P10] Add a mentor-note and archive-section checker to the QAZ Store Academy adapter and lesson view
- **F1285** [P10] Add a mentor-note and archive-section checker as a documented command or API with example output
- **F1286** [P10] Add a mentor-note and archive-section checker with mobile and desktop accessibility checks
- **F1287** [P10] Add a mentor-note and archive-section checker with a provenance and licence check for imported content
- **F1288** [P10] Add a mentor-note and archive-section checker and an offline fallback when Node or the network is absent
- **F1289** [P10] Add a mentor-note and archive-section checker with a deterministic fixture and regression test
- **F1290** [P10] Add a lesson front-matter schema to qaz_academy with catalog validation tests
- **F1291** [P10] Add a lesson front-matter schema to the QAZ Store Academy adapter and lesson view
- **F1292** [P10] Add a lesson front-matter schema as a documented command or API with example output
- **F1293** [P10] Add a lesson front-matter schema with mobile and desktop accessibility checks
- **F1294** [P10] Add a lesson front-matter schema with a provenance and licence check for imported content
- **F1295** [P10] Add a lesson front-matter schema and an offline fallback when Node or the network is absent
- **F1296** [P10] Add a lesson front-matter schema with a deterministic fixture and regression test
- **F1297** [P10] Add a module ID stability check to qaz_academy with catalog validation tests
- **F1298** [P10] Add a module ID stability check to the QAZ Store Academy adapter and lesson view
- **F1299** [P10] Add a module ID stability check as a documented command or API with example output
- **F1300** [P10] Add a module ID stability check with mobile and desktop accessibility checks
- **F1301** [P10] Add a module ID stability check with a provenance and licence check for imported content
- **F1302** [P10] Add a module ID stability check and an offline fallback when Node or the network is absent
- **F1303** [P10] Add a module ID stability check with a deterministic fixture and regression test
- **F1304** [P10] Add a mobile-friendly lesson reader to qaz_academy with catalog validation tests
- **F1305** [P10] Add a mobile-friendly lesson reader to the QAZ Store Academy adapter and lesson view
- **F1306** [P10] Add a mobile-friendly lesson reader as a documented command or API with example output
- **F1307** [P10] Add a mobile-friendly lesson reader with mobile and desktop accessibility checks
- **F1308** [P10] Add a mobile-friendly lesson reader with a provenance and licence check for imported content
- **F1309** [P10] Add a mobile-friendly lesson reader and an offline fallback when Node or the network is absent
- **F1310** [P10] Add a mobile-friendly lesson reader with a deterministic fixture and regression test
- **F1311** [P10] Add a keyboard-navigable lesson outline to qaz_academy with catalog validation tests
- **F1312** [P10] Add a keyboard-navigable lesson outline to the QAZ Store Academy adapter and lesson view
- **F1313** [P10] Add a keyboard-navigable lesson outline as a documented command or API with example output
- **F1314** [P10] Add a keyboard-navigable lesson outline with mobile and desktop accessibility checks
- **F1315** [P10] Add a keyboard-navigable lesson outline with a provenance and licence check for imported content
- **F1316** [P10] Add a keyboard-navigable lesson outline and an offline fallback when Node or the network is absent
- **F1317** [P10] Add a keyboard-navigable lesson outline with a deterministic fixture and regression test
- **F1318** [P10] Add a print and PDF export of one lesson to qaz_academy with catalog validation tests
- **F1319** [P10] Add a print and PDF export of one lesson to the QAZ Store Academy adapter and lesson view
- **F1320** [P10] Add a print and PDF export of one lesson as a documented command or API with example output
- **F1321** [P10] Add a print and PDF export of one lesson with mobile and desktop accessibility checks
- **F1322** [P10] Add a print and PDF export of one lesson with a provenance and licence check for imported content
- **F1323** [P10] Add a print and PDF export of one lesson and an offline fallback when Node or the network is absent
- **F1324** [P10] Add a print and PDF export of one lesson with a deterministic fixture and regression test
- **F1325** [P10] Add an Academy stats API for the Store to qaz_academy with catalog validation tests
- **F1326** [P10] Add an Academy stats API for the Store to the QAZ Store Academy adapter and lesson view
- **F1327** [P10] Add an Academy stats API for the Store as a documented command or API with example output
- **F1328** [P10] Add an Academy stats API for the Store with mobile and desktop accessibility checks
- **F1329** [P10] Add an Academy stats API for the Store with a provenance and licence check for imported content
- **F1330** [P10] Add an Academy stats API for the Store and an offline fallback when Node or the network is absent
- **F1331** [P10] Add an Academy stats API for the Store with a deterministic fixture and regression test
- **F1332** [P10] Add a track completion certificate record to qaz_academy with catalog validation tests
- **F1333** [P10] Add a track completion certificate record to the QAZ Store Academy adapter and lesson view
- **F1334** [P10] Add a track completion certificate record as a documented command or API with example output
- **F1335** [P10] Add a track completion certificate record with mobile and desktop accessibility checks
- **F1336** [P10] Add a track completion certificate record with a provenance and licence check for imported content
- **F1337** [P10] Add a track completion certificate record and an offline fallback when Node or the network is absent
- **F1338** [P10] Add a track completion certificate record with a deterministic fixture and regression test
- **F1339** [P10] Add a learner-state event ledger format to qaz_academy with catalog validation tests
- **F1340** [P10] Add a learner-state event ledger format to the QAZ Store Academy adapter and lesson view
- **F1341** [P10] Add a learner-state event ledger format as a documented command or API with example output
- **F1342** [P10] Add a learner-state event ledger format with mobile and desktop accessibility checks
- **F1343** [P10] Add a learner-state event ledger format with a provenance and licence check for imported content
- **F1344** [P10] Add a learner-state event ledger format and an offline fallback when Node or the network is absent
- **F1345** [P10] Add a learner-state event ledger format with a deterministic fixture and regression test
- **F1346** [P10] Add a local-only study timer to qaz_academy with catalog validation tests
- **F1347** [P10] Add a local-only study timer to the QAZ Store Academy adapter and lesson view
- **F1348** [P10] Add a local-only study timer as a documented command or API with example output
- **F1349** [P10] Add a local-only study timer with mobile and desktop accessibility checks
- **F1350** [P10] Add a local-only study timer with a provenance and licence check for imported content

### 10.6 Math - 200 items (P10)

- **F1351** [P10] Add a symbolic step-by-step explanation mode to math_engine with a template-level test
- **F1352** [P10] Add a symbolic step-by-step explanation mode to the QAZ Store Math app and terminal command
- **F1353** [P10] Add a symbolic step-by-step explanation mode with seeded reproducibility checks
- **F1354** [P10] Add a symbolic step-by-step explanation mode with offline and mobile layout coverage
- **F1355** [P10] Add a symbolic step-by-step explanation mode with a performance cap for large counts
- **F1356** [P10] Add a symbolic step-by-step explanation mode and document its limits and inputs
- **F1357** [P10] Add a unit and dimension checker for word problems to math_engine with a template-level test
- **F1358** [P10] Add a unit and dimension checker for word problems to the QAZ Store Math app and terminal command
- **F1359** [P10] Add a unit and dimension checker for word problems with seeded reproducibility checks
- **F1360** [P10] Add a unit and dimension checker for word problems with offline and mobile layout coverage
- **F1361** [P10] Add a unit and dimension checker for word problems with a performance cap for large counts
- **F1362** [P10] Add a unit and dimension checker for word problems and document its limits and inputs
- **F1363** [P10] Add a deterministic seed history in the generator to math_engine with a template-level test
- **F1364** [P10] Add a deterministic seed history in the generator to the QAZ Store Math app and terminal command
- **F1365** [P10] Add a deterministic seed history in the generator with seeded reproducibility checks
- **F1366** [P10] Add a deterministic seed history in the generator with offline and mobile layout coverage
- **F1367** [P10] Add a deterministic seed history in the generator with a performance cap for large counts
- **F1368** [P10] Add a deterministic seed history in the generator and document its limits and inputs
- **F1369** [P10] Add a worksheet export in Markdown and JSON to math_engine with a template-level test
- **F1370** [P10] Add a worksheet export in Markdown and JSON to the QAZ Store Math app and terminal command
- **F1371** [P10] Add a worksheet export in Markdown and JSON with seeded reproducibility checks
- **F1372** [P10] Add a worksheet export in Markdown and JSON with offline and mobile layout coverage
- **F1373** [P10] Add a worksheet export in Markdown and JSON with a performance cap for large counts
- **F1374** [P10] Add a worksheet export in Markdown and JSON and document its limits and inputs
- **F1375** [P10] Add a printable answer-key toggle to math_engine with a template-level test
- **F1376** [P10] Add a printable answer-key toggle to the QAZ Store Math app and terminal command
- **F1377** [P10] Add a printable answer-key toggle with seeded reproducibility checks
- **F1378** [P10] Add a printable answer-key toggle with offline and mobile layout coverage
- **F1379** [P10] Add a printable answer-key toggle with a performance cap for large counts
- **F1380** [P10] Add a printable answer-key toggle and document its limits and inputs
- **F1381** [P10] Add a difficulty calibration test across all 218 templates to math_engine with a template-level test
- **F1382** [P10] Add a difficulty calibration test across all 218 templates to the QAZ Store Math app and terminal command
- **F1383** [P10] Add a difficulty calibration test across all 218 templates with seeded reproducibility checks
- **F1384** [P10] Add a difficulty calibration test across all 218 templates with offline and mobile layout coverage
- **F1385** [P10] Add a difficulty calibration test across all 218 templates with a performance cap for large counts
- **F1386** [P10] Add a difficulty calibration test across all 218 templates and document its limits and inputs
- **F1387** [P10] Add a template coverage guard for the 33 subjects to math_engine with a template-level test
- **F1388** [P10] Add a template coverage guard for the 33 subjects to the QAZ Store Math app and terminal command
- **F1389** [P10] Add a template coverage guard for the 33 subjects with seeded reproducibility checks
- **F1390** [P10] Add a template coverage guard for the 33 subjects with offline and mobile layout coverage
- **F1391** [P10] Add a template coverage guard for the 33 subjects with a performance cap for large counts
- **F1392** [P10] Add a template coverage guard for the 33 subjects and document its limits and inputs
- **F1393** [P10] Add a safe AST allowlist for the Store calculator to math_engine with a template-level test
- **F1394** [P10] Add a safe AST allowlist for the Store calculator to the QAZ Store Math app and terminal command
- **F1395** [P10] Add a safe AST allowlist for the Store calculator with seeded reproducibility checks
- **F1396** [P10] Add a safe AST allowlist for the Store calculator with offline and mobile layout coverage
- **F1397** [P10] Add a safe AST allowlist for the Store calculator with a performance cap for large counts
- **F1398** [P10] Add a safe AST allowlist for the Store calculator and document its limits and inputs
- **F1399** [P10] Add a fractions and exact-rational mode to math_engine with a template-level test
- **F1400** [P10] Add a fractions and exact-rational mode to the QAZ Store Math app and terminal command
- **F1401** [P10] Add a fractions and exact-rational mode with seeded reproducibility checks
- **F1402** [P10] Add a fractions and exact-rational mode with offline and mobile layout coverage
- **F1403** [P10] Add a fractions and exact-rational mode with a performance cap for large counts
- **F1404** [P10] Add a fractions and exact-rational mode and document its limits and inputs
- **F1405** [P10] Add a matrix and vector helper set to math_engine with a template-level test
- **F1406** [P10] Add a matrix and vector helper set to the QAZ Store Math app and terminal command
- **F1407** [P10] Add a matrix and vector helper set with seeded reproducibility checks
- **F1408** [P10] Add a matrix and vector helper set with offline and mobile layout coverage
- **F1409** [P10] Add a matrix and vector helper set with a performance cap for large counts
- **F1410** [P10] Add a matrix and vector helper set and document its limits and inputs
- **F1411** [P10] Add a statistics distribution helper to math_engine with a template-level test
- **F1412** [P10] Add a statistics distribution helper to the QAZ Store Math app and terminal command
- **F1413** [P10] Add a statistics distribution helper with seeded reproducibility checks
- **F1414** [P10] Add a statistics distribution helper with offline and mobile layout coverage
- **F1415** [P10] Add a statistics distribution helper with a performance cap for large counts
- **F1416** [P10] Add a statistics distribution helper and document its limits and inputs
- **F1417** [P10] Add a geometry diagram renderer with SVG to math_engine with a template-level test
- **F1418** [P10] Add a geometry diagram renderer with SVG to the QAZ Store Math app and terminal command
- **F1419** [P10] Add a geometry diagram renderer with SVG with seeded reproducibility checks
- **F1420** [P10] Add a geometry diagram renderer with SVG with offline and mobile layout coverage
- **F1421** [P10] Add a geometry diagram renderer with SVG with a performance cap for large counts
- **F1422** [P10] Add a geometry diagram renderer with SVG and document its limits and inputs
- **F1423** [P10] Add a graphing calculator view for simple functions to math_engine with a template-level test
- **F1424** [P10] Add a graphing calculator view for simple functions to the QAZ Store Math app and terminal command
- **F1425** [P10] Add a graphing calculator view for simple functions with seeded reproducibility checks
- **F1426** [P10] Add a graphing calculator view for simple functions with offline and mobile layout coverage
- **F1427** [P10] Add a graphing calculator view for simple functions with a performance cap for large counts
- **F1428** [P10] Add a graphing calculator view for simple functions and document its limits and inputs
- **F1429** [P10] Add a step limit and timeout for expression evaluation to math_engine with a template-level test
- **F1430** [P10] Add a step limit and timeout for expression evaluation to the QAZ Store Math app and terminal command
- **F1431** [P10] Add a step limit and timeout for expression evaluation with seeded reproducibility checks
- **F1432** [P10] Add a step limit and timeout for expression evaluation with offline and mobile layout coverage
- **F1433** [P10] Add a step limit and timeout for expression evaluation with a performance cap for large counts
- **F1434** [P10] Add a step limit and timeout for expression evaluation and document its limits and inputs
- **F1435** [P10] Add a Unicode math input preview to math_engine with a template-level test
- **F1436** [P10] Add a Unicode math input preview to the QAZ Store Math app and terminal command
- **F1437** [P10] Add a Unicode math input preview with seeded reproducibility checks
- **F1438** [P10] Add a Unicode math input preview with offline and mobile layout coverage
- **F1439** [P10] Add a Unicode math input preview with a performance cap for large counts
- **F1440** [P10] Add a Unicode math input preview and document its limits and inputs
- **F1441** [P10] Add a LaTeX rendering mode without external fonts to math_engine with a template-level test
- **F1442** [P10] Add a LaTeX rendering mode without external fonts to the QAZ Store Math app and terminal command
- **F1443** [P10] Add a LaTeX rendering mode without external fonts with seeded reproducibility checks
- **F1444** [P10] Add a LaTeX rendering mode without external fonts with offline and mobile layout coverage
- **F1445** [P10] Add a LaTeX rendering mode without external fonts with a performance cap for large counts
- **F1446** [P10] Add a LaTeX rendering mode without external fonts and document its limits and inputs
- **F1447** [P10] Add a locale-aware number formatter to math_engine with a template-level test
- **F1448** [P10] Add a locale-aware number formatter to the QAZ Store Math app and terminal command
- **F1449** [P10] Add a locale-aware number formatter with seeded reproducibility checks
- **F1450** [P10] Add a locale-aware number formatter with offline and mobile layout coverage
- **F1451** [P10] Add a locale-aware number formatter with a performance cap for large counts
- **F1452** [P10] Add a locale-aware number formatter and document its limits and inputs
- **F1453** [P10] Add a spaced practice set builder to math_engine with a template-level test
- **F1454** [P10] Add a spaced practice set builder to the QAZ Store Math app and terminal command
- **F1455** [P10] Add a spaced practice set builder with seeded reproducibility checks
- **F1456** [P10] Add a spaced practice set builder with offline and mobile layout coverage
- **F1457** [P10] Add a spaced practice set builder with a performance cap for large counts
- **F1458** [P10] Add a spaced practice set builder and document its limits and inputs
- **F1459** [P10] Add a wrong-answer diagnostic hint to math_engine with a template-level test
- **F1460** [P10] Add a wrong-answer diagnostic hint to the QAZ Store Math app and terminal command
- **F1461** [P10] Add a wrong-answer diagnostic hint with seeded reproducibility checks
- **F1462** [P10] Add a wrong-answer diagnostic hint with offline and mobile layout coverage
- **F1463** [P10] Add a wrong-answer diagnostic hint with a performance cap for large counts
- **F1464** [P10] Add a wrong-answer diagnostic hint and document its limits and inputs
- **F1465** [P10] Add a Node-missing fallback message test to math_engine with a template-level test
- **F1466** [P10] Add a Node-missing fallback message test to the QAZ Store Math app and terminal command
- **F1467** [P10] Add a Node-missing fallback message test with seeded reproducibility checks
- **F1468** [P10] Add a Node-missing fallback message test with offline and mobile layout coverage
- **F1469** [P10] Add a Node-missing fallback message test with a performance cap for large counts
- **F1470** [P10] Add a Node-missing fallback message test and document its limits and inputs
- **F1471** [P10] Add a template sandbox test that rejects interpolation to math_engine with a template-level test
- **F1472** [P10] Add a template sandbox test that rejects interpolation to the QAZ Store Math app and terminal command
- **F1473** [P10] Add a template sandbox test that rejects interpolation with seeded reproducibility checks
- **F1474** [P10] Add a template sandbox test that rejects interpolation with offline and mobile layout coverage
- **F1475** [P10] Add a template sandbox test that rejects interpolation with a performance cap for large counts
- **F1476** [P10] Add a template sandbox test that rejects interpolation and document its limits and inputs
- **F1477** [P10] Add a CLI batch generator to math_engine with a template-level test
- **F1478** [P10] Add a CLI batch generator to the QAZ Store Math app and terminal command
- **F1479** [P10] Add a CLI batch generator with seeded reproducibility checks
- **F1480** [P10] Add a CLI batch generator with offline and mobile layout coverage
- **F1481** [P10] Add a CLI batch generator with a performance cap for large counts
- **F1482** [P10] Add a CLI batch generator and document its limits and inputs
- **F1483** [P10] Add an API schema for math generation to math_engine with a template-level test
- **F1484** [P10] Add an API schema for math generation to the QAZ Store Math app and terminal command
- **F1485** [P10] Add an API schema for math generation with seeded reproducibility checks
- **F1486** [P10] Add an API schema for math generation with offline and mobile layout coverage
- **F1487** [P10] Add an API schema for math generation with a performance cap for large counts
- **F1488** [P10] Add an API schema for math generation and document its limits and inputs
- **F1489** [P10] Add a question bank cache in the state directory to math_engine with a template-level test
- **F1490** [P10] Add a question bank cache in the state directory to the QAZ Store Math app and terminal command
- **F1491** [P10] Add a question bank cache in the state directory with seeded reproducibility checks
- **F1492** [P10] Add a question bank cache in the state directory with offline and mobile layout coverage
- **F1493** [P10] Add a question bank cache in the state directory with a performance cap for large counts
- **F1494** [P10] Add a question bank cache in the state directory and document its limits and inputs
- **F1495** [P10] Add a calculator history strip to math_engine with a template-level test
- **F1496** [P10] Add a calculator history strip to the QAZ Store Math app and terminal command
- **F1497** [P10] Add a calculator history strip with seeded reproducibility checks
- **F1498** [P10] Add a calculator history strip with offline and mobile layout coverage
- **F1499** [P10] Add a calculator history strip with a performance cap for large counts
- **F1500** [P10] Add a calculator history strip and document its limits and inputs
- **F1501** [P10] Add a keyboard-only calculator layout to math_engine with a template-level test
- **F1502** [P10] Add a keyboard-only calculator layout to the QAZ Store Math app and terminal command
- **F1503** [P10] Add a keyboard-only calculator layout with seeded reproducibility checks
- **F1504** [P10] Add a keyboard-only calculator layout with offline and mobile layout coverage
- **F1505** [P10] Add a keyboard-only calculator layout with a performance cap for large counts
- **F1506** [P10] Add a keyboard-only calculator layout and document its limits and inputs
- **F1507** [P10] Add a reduced-motion worksheet animation mode to math_engine with a template-level test
- **F1508** [P10] Add a reduced-motion worksheet animation mode to the QAZ Store Math app and terminal command
- **F1509** [P10] Add a reduced-motion worksheet animation mode with seeded reproducibility checks
- **F1510** [P10] Add a reduced-motion worksheet animation mode with offline and mobile layout coverage
- **F1511** [P10] Add a reduced-motion worksheet animation mode with a performance cap for large counts
- **F1512** [P10] Add a reduced-motion worksheet animation mode and document its limits and inputs
- **F1513** [P10] Add a provenance header for generated problem sets to math_engine with a template-level test
- **F1514** [P10] Add a provenance header for generated problem sets to the QAZ Store Math app and terminal command
- **F1515** [P10] Add a provenance header for generated problem sets with seeded reproducibility checks
- **F1516** [P10] Add a provenance header for generated problem sets with offline and mobile layout coverage
- **F1517** [P10] Add a provenance header for generated problem sets with a performance cap for large counts
- **F1518** [P10] Add a provenance header for generated problem sets and document its limits and inputs
- **F1519** [P10] Add a curriculum tag on each template to math_engine with a template-level test
- **F1520** [P10] Add a curriculum tag on each template to the QAZ Store Math app and terminal command
- **F1521** [P10] Add a curriculum tag on each template with seeded reproducibility checks
- **F1522** [P10] Add a curriculum tag on each template with offline and mobile layout coverage
- **F1523** [P10] Add a curriculum tag on each template with a performance cap for large counts
- **F1524** [P10] Add a curriculum tag on each template and document its limits and inputs
- **F1525** [P10] Add a difficulty ladder per subject to math_engine with a template-level test
- **F1526** [P10] Add a difficulty ladder per subject to the QAZ Store Math app and terminal command
- **F1527** [P10] Add a difficulty ladder per subject with seeded reproducibility checks
- **F1528** [P10] Add a difficulty ladder per subject with offline and mobile layout coverage
- **F1529** [P10] Add a difficulty ladder per subject with a performance cap for large counts
- **F1530** [P10] Add a difficulty ladder per subject and document its limits and inputs
- **F1531** [P10] Add a hint and solution separation in JSON to math_engine with a template-level test
- **F1532** [P10] Add a hint and solution separation in JSON to the QAZ Store Math app and terminal command
- **F1533** [P10] Add a hint and solution separation in JSON with seeded reproducibility checks
- **F1534** [P10] Add a hint and solution separation in JSON with offline and mobile layout coverage
- **F1535** [P10] Add a hint and solution separation in JSON with a performance cap for large counts
- **F1536** [P10] Add a hint and solution separation in JSON and document its limits and inputs
- **F1537** [P10] Add a mixed-difficulty exam builder to math_engine with a template-level test
- **F1538** [P10] Add a mixed-difficulty exam builder to the QAZ Store Math app and terminal command
- **F1539** [P10] Add a mixed-difficulty exam builder with seeded reproducibility checks
- **F1540** [P10] Add a mixed-difficulty exam builder with offline and mobile layout coverage
- **F1541** [P10] Add a mixed-difficulty exam builder with a performance cap for large counts
- **F1542** [P10] Add a mixed-difficulty exam builder and document its limits and inputs
- **F1543** [P10] Add a math-engine regression corpus to math_engine with a template-level test
- **F1544** [P10] Add a math-engine regression corpus to the QAZ Store Math app and terminal command
- **F1545** [P10] Add a math-engine regression corpus with seeded reproducibility checks
- **F1546** [P10] Add a math-engine regression corpus with offline and mobile layout coverage
- **F1547** [P10] Add a math-engine regression corpus with a performance cap for large counts
- **F1548** [P10] Add a math-engine regression corpus and document its limits and inputs
- **F1549** [P10] Add a generator harness consistency check to math_engine with a template-level test
- **F1550** [P10] Add a generator harness consistency check to the QAZ Store Math app and terminal command

### 10.7 Rootless Sword - 200 items (P10)

- **F1551** [P10] Add a quest log with active, done and failed states to qaz_app/rpg.py with a unit test
- **F1552** [P10] Add a quest log with active, done and failed states to the RPG terminal subcommands and web view
- **F1553** [P10] Add a quest log with active, done and failed states with mobile and desktop layout parity
- **F1554** [P10] Add a quest log with active, done and failed states with deterministic seeded tests
- **F1555** [P10] Add a quest log with active, done and failed states with save-file safety checks
- **F1556** [P10] Add a quest log with active, done and failed states and document the rules in the Store help
- **F1557** [P10] Add a deterministic combat log export to qaz_app/rpg.py with a unit test
- **F1558** [P10] Add a deterministic combat log export to the RPG terminal subcommands and web view
- **F1559** [P10] Add a deterministic combat log export with mobile and desktop layout parity
- **F1560** [P10] Add a deterministic combat log export with deterministic seeded tests
- **F1561** [P10] Add a deterministic combat log export with save-file safety checks
- **F1562** [P10] Add a deterministic combat log export and document the rules in the Store help
- **F1563** [P10] Add a save-slot integrity checksum to qaz_app/rpg.py with a unit test
- **F1564** [P10] Add a save-slot integrity checksum to the RPG terminal subcommands and web view
- **F1565** [P10] Add a save-slot integrity checksum with mobile and desktop layout parity
- **F1566** [P10] Add a save-slot integrity checksum with deterministic seeded tests
- **F1567** [P10] Add a save-slot integrity checksum with save-file safety checks
- **F1568** [P10] Add a save-slot integrity checksum and document the rules in the Store help
- **F1569** [P10] Add a save-format migration from version 1 to qaz_app/rpg.py with a unit test
- **F1570** [P10] Add a save-format migration from version 1 to the RPG terminal subcommands and web view
- **F1571** [P10] Add a save-format migration from version 1 with mobile and desktop layout parity
- **F1572** [P10] Add a save-format migration from version 1 with deterministic seeded tests
- **F1573** [P10] Add a save-format migration from version 1 with save-file safety checks
- **F1574** [P10] Add a save-format migration from version 1 and document the rules in the Store help
- **F1575** [P10] Add a status-effect system for burn, root and silence to qaz_app/rpg.py with a unit test
- **F1576** [P10] Add a status-effect system for burn, root and silence to the RPG terminal subcommands and web view
- **F1577** [P10] Add a status-effect system for burn, root and silence with mobile and desktop layout parity
- **F1578** [P10] Add a status-effect system for burn, root and silence with deterministic seeded tests
- **F1579** [P10] Add a status-effect system for burn, root and silence with save-file safety checks
- **F1580** [P10] Add a status-effect system for burn, root and silence and document the rules in the Store help
- **F1581** [P10] Add an equipment slot and inventory filter to qaz_app/rpg.py with a unit test
- **F1582** [P10] Add an equipment slot and inventory filter to the RPG terminal subcommands and web view
- **F1583** [P10] Add an equipment slot and inventory filter with mobile and desktop layout parity
- **F1584** [P10] Add an equipment slot and inventory filter with deterministic seeded tests
- **F1585** [P10] Add an equipment slot and inventory filter with save-file safety checks
- **F1586** [P10] Add an equipment slot and inventory filter and document the rules in the Store help
- **F1587** [P10] Add a map screen for the five zones to qaz_app/rpg.py with a unit test
- **F1588** [P10] Add a map screen for the five zones to the RPG terminal subcommands and web view
- **F1589** [P10] Add a map screen for the five zones with mobile and desktop layout parity
- **F1590** [P10] Add a map screen for the five zones with deterministic seeded tests
- **F1591** [P10] Add a map screen for the five zones with save-file safety checks
- **F1592** [P10] Add a map screen for the five zones and document the rules in the Store help
- **F1593** [P10] Add fast-travel between visited zones to qaz_app/rpg.py with a unit test
- **F1594** [P10] Add fast-travel between visited zones to the RPG terminal subcommands and web view
- **F1595** [P10] Add fast-travel between visited zones with mobile and desktop layout parity
- **F1596** [P10] Add fast-travel between visited zones with deterministic seeded tests
- **F1597** [P10] Add fast-travel between visited zones with save-file safety checks
- **F1598** [P10] Add fast-travel between visited zones and document the rules in the Store help
- **F1599** [P10] Add a boss-pattern telegraph in the battle view to qaz_app/rpg.py with a unit test
- **F1600** [P10] Add a boss-pattern telegraph in the battle view to the RPG terminal subcommands and web view
- **F1601** [P10] Add a boss-pattern telegraph in the battle view with mobile and desktop layout parity
- **F1602** [P10] Add a boss-pattern telegraph in the battle view with deterministic seeded tests
- **F1603** [P10] Add a boss-pattern telegraph in the battle view with save-file safety checks
- **F1604** [P10] Add a boss-pattern telegraph in the battle view and document the rules in the Store help
- **F1605** [P10] Add a difficulty selection with seeded scaling to qaz_app/rpg.py with a unit test
- **F1606** [P10] Add a difficulty selection with seeded scaling to the RPG terminal subcommands and web view
- **F1607** [P10] Add a difficulty selection with seeded scaling with mobile and desktop layout parity
- **F1608** [P10] Add a difficulty selection with seeded scaling with deterministic seeded tests
- **F1609** [P10] Add a difficulty selection with seeded scaling with save-file safety checks
- **F1610** [P10] Add a difficulty selection with seeded scaling and document the rules in the Store help
- **F1611** [P10] Add a New Game+ mode after the ending to qaz_app/rpg.py with a unit test
- **F1612** [P10] Add a New Game+ mode after the ending to the RPG terminal subcommands and web view
- **F1613** [P10] Add a New Game+ mode after the ending with mobile and desktop layout parity
- **F1614** [P10] Add a New Game+ mode after the ending with deterministic seeded tests
- **F1615** [P10] Add a New Game+ mode after the ending with save-file safety checks
- **F1616** [P10] Add a New Game+ mode after the ending and document the rules in the Store help
- **F1617** [P10] Add a skill-tree preview at levels 3 and 5 to qaz_app/rpg.py with a unit test
- **F1618** [P10] Add a skill-tree preview at levels 3 and 5 to the RPG terminal subcommands and web view
- **F1619** [P10] Add a skill-tree preview at levels 3 and 5 with mobile and desktop layout parity
- **F1620** [P10] Add a skill-tree preview at levels 3 and 5 with deterministic seeded tests
- **F1621** [P10] Add a skill-tree preview at levels 3 and 5 with save-file safety checks
- **F1622** [P10] Add a skill-tree preview at levels 3 and 5 and document the rules in the Store help
- **F1623** [P10] Add a potion auto-use safety setting to qaz_app/rpg.py with a unit test
- **F1624** [P10] Add a potion auto-use safety setting to the RPG terminal subcommands and web view
- **F1625** [P10] Add a potion auto-use safety setting with mobile and desktop layout parity
- **F1626** [P10] Add a potion auto-use safety setting with deterministic seeded tests
- **F1627** [P10] Add a potion auto-use safety setting with save-file safety checks
- **F1628** [P10] Add a potion auto-use safety setting and document the rules in the Store help
- **F1629** [P10] Add a keyboard-only battle command set to qaz_app/rpg.py with a unit test
- **F1630** [P10] Add a keyboard-only battle command set to the RPG terminal subcommands and web view
- **F1631** [P10] Add a keyboard-only battle command set with mobile and desktop layout parity
- **F1632** [P10] Add a keyboard-only battle command set with deterministic seeded tests
- **F1633** [P10] Add a keyboard-only battle command set with save-file safety checks
- **F1634** [P10] Add a keyboard-only battle command set and document the rules in the Store help
- **F1635** [P10] Add a screen-reader battle log with aria-live to qaz_app/rpg.py with a unit test
- **F1636** [P10] Add a screen-reader battle log with aria-live to the RPG terminal subcommands and web view
- **F1637** [P10] Add a screen-reader battle log with aria-live with mobile and desktop layout parity
- **F1638** [P10] Add a screen-reader battle log with aria-live with deterministic seeded tests
- **F1639** [P10] Add a screen-reader battle log with aria-live with save-file safety checks
- **F1640** [P10] Add a screen-reader battle log with aria-live and document the rules in the Store help
- **F1641** [P10] Add a reduced-motion battle renderer to qaz_app/rpg.py with a unit test
- **F1642** [P10] Add a reduced-motion battle renderer to the RPG terminal subcommands and web view
- **F1643** [P10] Add a reduced-motion battle renderer with mobile and desktop layout parity
- **F1644** [P10] Add a reduced-motion battle renderer with deterministic seeded tests
- **F1645** [P10] Add a reduced-motion battle renderer with save-file safety checks
- **F1646** [P10] Add a reduced-motion battle renderer and document the rules in the Store help
- **F1647** [P10] Add a mobile thumb-zone action bar to qaz_app/rpg.py with a unit test
- **F1648** [P10] Add a mobile thumb-zone action bar to the RPG terminal subcommands and web view
- **F1649** [P10] Add a mobile thumb-zone action bar with mobile and desktop layout parity
- **F1650** [P10] Add a mobile thumb-zone action bar with deterministic seeded tests
- **F1651** [P10] Add a mobile thumb-zone action bar with save-file safety checks
- **F1652** [P10] Add a mobile thumb-zone action bar and document the rules in the Store help
- **F1653** [P10] Add a transcript of the last ten turns to qaz_app/rpg.py with a unit test
- **F1654** [P10] Add a transcript of the last ten turns to the RPG terminal subcommands and web view
- **F1655** [P10] Add a transcript of the last ten turns with mobile and desktop layout parity
- **F1656** [P10] Add a transcript of the last ten turns with deterministic seeded tests
- **F1657** [P10] Add a transcript of the last ten turns with save-file safety checks
- **F1658** [P10] Add a transcript of the last ten turns and document the rules in the Store help
- **F1659** [P10] Add a speed-run timer and seed display to qaz_app/rpg.py with a unit test
- **F1660** [P10] Add a speed-run timer and seed display to the RPG terminal subcommands and web view
- **F1661** [P10] Add a speed-run timer and seed display with mobile and desktop layout parity
- **F1662** [P10] Add a speed-run timer and seed display with deterministic seeded tests
- **F1663** [P10] Add a speed-run timer and seed display with save-file safety checks
- **F1664** [P10] Add a speed-run timer and seed display and document the rules in the Store help
- **F1665** [P10] Add an export and import for save slots to qaz_app/rpg.py with a unit test
- **F1666** [P10] Add an export and import for save slots to the RPG terminal subcommands and web view
- **F1667** [P10] Add an export and import for save slots with mobile and desktop layout parity
- **F1668** [P10] Add an export and import for save slots with deterministic seeded tests
- **F1669** [P10] Add an export and import for save slots with save-file safety checks
- **F1670** [P10] Add an export and import for save slots and document the rules in the Store help
- **F1671** [P10] Add a validator for every zone and boss reference to qaz_app/rpg.py with a unit test
- **F1672** [P10] Add a validator for every zone and boss reference to the RPG terminal subcommands and web view
- **F1673** [P10] Add a validator for every zone and boss reference with mobile and desktop layout parity
- **F1674** [P10] Add a validator for every zone and boss reference with deterministic seeded tests
- **F1675** [P10] Add a validator for every zone and boss reference with save-file safety checks
- **F1676** [P10] Add a validator for every zone and boss reference and document the rules in the Store help
- **F1677** [P10] Add a seeded RNG golden test to qaz_app/rpg.py with a unit test
- **F1678** [P10] Add a seeded RNG golden test to the RPG terminal subcommands and web view
- **F1679** [P10] Add a seeded RNG golden test with mobile and desktop layout parity
- **F1680** [P10] Add a seeded RNG golden test with deterministic seeded tests
- **F1681** [P10] Add a seeded RNG golden test with save-file safety checks
- **F1682** [P10] Add a seeded RNG golden test and document the rules in the Store help
- **F1683** [P10] Add a full-playthrough regression fixture to qaz_app/rpg.py with a unit test
- **F1684** [P10] Add a full-playthrough regression fixture to the RPG terminal subcommands and web view
- **F1685** [P10] Add a full-playthrough regression fixture with mobile and desktop layout parity
- **F1686** [P10] Add a full-playthrough regression fixture with deterministic seeded tests
- **F1687** [P10] Add a full-playthrough regression fixture with save-file safety checks
- **F1688** [P10] Add a full-playthrough regression fixture and document the rules in the Store help
- **F1689** [P10] Add a dialogue hook for the Vera tutor NPC state machine to qaz_app/rpg.py with a unit test
- **F1690** [P10] Add a dialogue hook for the Vera tutor NPC state machine to the RPG terminal subcommands and web view
- **F1691** [P10] Add a dialogue hook for the Vera tutor NPC state machine with mobile and desktop layout parity
- **F1692** [P10] Add a dialogue hook for the Vera tutor NPC state machine with deterministic seeded tests
- **F1693** [P10] Add a dialogue hook for the Vera tutor NPC state machine with save-file safety checks
- **F1694** [P10] Add a dialogue hook for the Vera tutor NPC state machine and document the rules in the Store help
- **F1695** [P10] Add an NPC conversation log in the state directory to qaz_app/rpg.py with a unit test
- **F1696** [P10] Add an NPC conversation log in the state directory to the RPG terminal subcommands and web view
- **F1697** [P10] Add an NPC conversation log in the state directory with mobile and desktop layout parity
- **F1698** [P10] Add an NPC conversation log in the state directory with deterministic seeded tests
- **F1699** [P10] Add an NPC conversation log in the state directory with save-file safety checks
- **F1700** [P10] Add an NPC conversation log in the state directory and document the rules in the Store help
- **F1701** [P10] Add a QAZ shard economy summary to qaz_app/rpg.py with a unit test
- **F1702** [P10] Add a QAZ shard economy summary to the RPG terminal subcommands and web view
- **F1703** [P10] Add a QAZ shard economy summary with mobile and desktop layout parity
- **F1704** [P10] Add a QAZ shard economy summary with deterministic seeded tests
- **F1705** [P10] Add a QAZ shard economy summary with save-file safety checks
- **F1706** [P10] Add a QAZ shard economy summary and document the rules in the Store help
- **F1707** [P10] Add a quest reward preview to qaz_app/rpg.py with a unit test
- **F1708** [P10] Add a quest reward preview to the RPG terminal subcommands and web view
- **F1709** [P10] Add a quest reward preview with mobile and desktop layout parity
- **F1710** [P10] Add a quest reward preview with deterministic seeded tests
- **F1711** [P10] Add a quest reward preview with save-file safety checks
- **F1712** [P10] Add a quest reward preview and document the rules in the Store help
- **F1713** [P10] Add a battle balance report from 100 seeded runs to qaz_app/rpg.py with a unit test
- **F1714** [P10] Add a battle balance report from 100 seeded runs to the RPG terminal subcommands and web view
- **F1715** [P10] Add a battle balance report from 100 seeded runs with mobile and desktop layout parity
- **F1716** [P10] Add a battle balance report from 100 seeded runs with deterministic seeded tests
- **F1717** [P10] Add a battle balance report from 100 seeded runs with save-file safety checks
- **F1718** [P10] Add a battle balance report from 100 seeded runs and document the rules in the Store help
- **F1719** [P10] Add a journal entry template per zone to qaz_app/rpg.py with a unit test
- **F1720** [P10] Add a journal entry template per zone to the RPG terminal subcommands and web view
- **F1721** [P10] Add a journal entry template per zone with mobile and desktop layout parity
- **F1722** [P10] Add a journal entry template per zone with deterministic seeded tests
- **F1723** [P10] Add a journal entry template per zone with save-file safety checks
- **F1724** [P10] Add a journal entry template per zone and document the rules in the Store help
- **F1725** [P10] Add a terminal completion for rpg subcommands to qaz_app/rpg.py with a unit test
- **F1726** [P10] Add a terminal completion for rpg subcommands to the RPG terminal subcommands and web view
- **F1727** [P10] Add a terminal completion for rpg subcommands with mobile and desktop layout parity
- **F1728** [P10] Add a terminal completion for rpg subcommands with deterministic seeded tests
- **F1729** [P10] Add a terminal completion for rpg subcommands with save-file safety checks
- **F1730** [P10] Add a terminal completion for rpg subcommands and document the rules in the Store help
- **F1731** [P10] Add a dry-run mode for battle actions to qaz_app/rpg.py with a unit test
- **F1732** [P10] Add a dry-run mode for battle actions to the RPG terminal subcommands and web view
- **F1733** [P10] Add a dry-run mode for battle actions with mobile and desktop layout parity
- **F1734** [P10] Add a dry-run mode for battle actions with deterministic seeded tests
- **F1735** [P10] Add a dry-run mode for battle actions with save-file safety checks
- **F1736** [P10] Add a dry-run mode for battle actions and document the rules in the Store help
- **F1737** [P10] Add a corrupted-save recovery path to qaz_app/rpg.py with a unit test
- **F1738** [P10] Add a corrupted-save recovery path to the RPG terminal subcommands and web view
- **F1739** [P10] Add a corrupted-save recovery path with mobile and desktop layout parity
- **F1740** [P10] Add a corrupted-save recovery path with deterministic seeded tests
- **F1741** [P10] Add a corrupted-save recovery path with save-file safety checks
- **F1742** [P10] Add a corrupted-save recovery path and document the rules in the Store help
- **F1743** [P10] Add a locked-slot permission check to qaz_app/rpg.py with a unit test
- **F1744** [P10] Add a locked-slot permission check to the RPG terminal subcommands and web view
- **F1745** [P10] Add a locked-slot permission check with mobile and desktop layout parity
- **F1746** [P10] Add a locked-slot permission check with deterministic seeded tests
- **F1747** [P10] Add a locked-slot permission check with save-file safety checks
- **F1748** [P10] Add a locked-slot permission check and document the rules in the Store help
- **F1749** [P10] Add a deterministic ending checklist to qaz_app/rpg.py with a unit test
- **F1750** [P10] Add a deterministic ending checklist to the RPG terminal subcommands and web view

### 10.8 Personas - 250 items (P10)

- **F1751** [P10] Add a strict scope policy test for every memory write to qaz_app/personas.py with a scope test
- **F1752** [P10] Add a strict scope policy test for every memory write to the QAZ AI and Vera Bishop Store views
- **F1753** [P10] Add a strict scope policy test for every memory write to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1754** [P10] Add a strict scope policy test for every memory write with an offline fixture and no fabricated answers
- **F1755** [P10] Add a strict scope policy test for every memory write and document the memory-scope boundary
- **F1756** [P10] Add a strict scope policy test for every memory write with a privacy and retention check
- **F1757** [P10] Add separate JSONL files for QAZ and Vera memory to qaz_app/personas.py with a scope test
- **F1758** [P10] Add separate JSONL files for QAZ and Vera memory to the QAZ AI and Vera Bishop Store views
- **F1759** [P10] Add separate JSONL files for QAZ and Vera memory to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1760** [P10] Add separate JSONL files for QAZ and Vera memory with an offline fixture and no fabricated answers
- **F1761** [P10] Add separate JSONL files for QAZ and Vera memory and document the memory-scope boundary
- **F1762** [P10] Add separate JSONL files for QAZ and Vera memory with a privacy and retention check
- **F1763** [P10] Add a memory redaction command to qaz_app/personas.py with a scope test
- **F1764** [P10] Add a memory redaction command to the QAZ AI and Vera Bishop Store views
- **F1765** [P10] Add a memory redaction command to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1766** [P10] Add a memory redaction command with an offline fixture and no fabricated answers
- **F1767** [P10] Add a memory redaction command and document the memory-scope boundary
- **F1768** [P10] Add a memory redaction command with a privacy and retention check
- **F1769** [P10] Add a memory export in JSONL and Markdown to qaz_app/personas.py with a scope test
- **F1770** [P10] Add a memory export in JSONL and Markdown to the QAZ AI and Vera Bishop Store views
- **F1771** [P10] Add a memory export in JSONL and Markdown to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1772** [P10] Add a memory export in JSONL and Markdown with an offline fixture and no fabricated answers
- **F1773** [P10] Add a memory export in JSONL and Markdown and document the memory-scope boundary
- **F1774** [P10] Add a memory export in JSONL and Markdown with a privacy and retention check
- **F1775** [P10] Add a memory retention policy setting to qaz_app/personas.py with a scope test
- **F1776** [P10] Add a memory retention policy setting to the QAZ AI and Vera Bishop Store views
- **F1777** [P10] Add a memory retention policy setting to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1778** [P10] Add a memory retention policy setting with an offline fixture and no fabricated answers
- **F1779** [P10] Add a memory retention policy setting and document the memory-scope boundary
- **F1780** [P10] Add a memory retention policy setting with a privacy and retention check
- **F1781** [P10] Add a cross-scope read denial test to qaz_app/personas.py with a scope test
- **F1782** [P10] Add a cross-scope read denial test to the QAZ AI and Vera Bishop Store views
- **F1783** [P10] Add a cross-scope read denial test to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1784** [P10] Add a cross-scope read denial test with an offline fixture and no fabricated answers
- **F1785** [P10] Add a cross-scope read denial test and document the memory-scope boundary
- **F1786** [P10] Add a cross-scope read denial test with a privacy and retention check
- **F1787** [P10] Add a persona-routing contract table to qaz_app/personas.py with a scope test
- **F1788** [P10] Add a persona-routing contract table to the QAZ AI and Vera Bishop Store views
- **F1789** [P10] Add a persona-routing contract table to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1790** [P10] Add a persona-routing contract table with an offline fixture and no fabricated answers
- **F1791** [P10] Add a persona-routing contract table and document the memory-scope boundary
- **F1792** [P10] Add a persona-routing contract table with a privacy and retention check
- **F1793** [P10] Add a QAZ route refusal citation to qaz_app/personas.py with a scope test
- **F1794** [P10] Add a QAZ route refusal citation to the QAZ AI and Vera Bishop Store views
- **F1795** [P10] Add a QAZ route refusal citation to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1796** [P10] Add a QAZ route refusal citation with an offline fixture and no fabricated answers
- **F1797** [P10] Add a QAZ route refusal citation and document the memory-scope boundary
- **F1798** [P10] Add a QAZ route refusal citation with a privacy and retention check
- **F1799** [P10] Add a Vera route status code panel to qaz_app/personas.py with a scope test
- **F1800** [P10] Add a Vera route status code panel to the QAZ AI and Vera Bishop Store views
- **F1801** [P10] Add a Vera route status code panel to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1802** [P10] Add a Vera route status code panel with an offline fixture and no fabricated answers
- **F1803** [P10] Add a Vera route status code panel and document the memory-scope boundary
- **F1804** [P10] Add a Vera route status code panel with a privacy and retention check
- **F1805** [P10] Add a Vera tick history view to qaz_app/personas.py with a scope test
- **F1806** [P10] Add a Vera tick history view to the QAZ AI and Vera Bishop Store views
- **F1807** [P10] Add a Vera tick history view to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1808** [P10] Add a Vera tick history view with an offline fixture and no fabricated answers
- **F1809** [P10] Add a Vera tick history view and document the memory-scope boundary
- **F1810** [P10] Add a Vera tick history view with a privacy and retention check
- **F1811** [P10] Add a persona activity audit log to qaz_app/personas.py with a scope test
- **F1812** [P10] Add a persona activity audit log to the QAZ AI and Vera Bishop Store views
- **F1813** [P10] Add a persona activity audit log to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1814** [P10] Add a persona activity audit log with an offline fixture and no fabricated answers
- **F1815** [P10] Add a persona activity audit log and document the memory-scope boundary
- **F1816** [P10] Add a persona activity audit log with a privacy and retention check
- **F1817** [P10] Add a tokenizer-safe message length limit to qaz_app/personas.py with a scope test
- **F1818** [P10] Add a tokenizer-safe message length limit to the QAZ AI and Vera Bishop Store views
- **F1819** [P10] Add a tokenizer-safe message length limit to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1820** [P10] Add a tokenizer-safe message length limit with an offline fixture and no fabricated answers
- **F1821** [P10] Add a tokenizer-safe message length limit and document the memory-scope boundary
- **F1822** [P10] Add a tokenizer-safe message length limit with a privacy and retention check
- **F1823** [P10] Add a prompt-injection filter for tool output to qaz_app/personas.py with a scope test
- **F1824** [P10] Add a prompt-injection filter for tool output to the QAZ AI and Vera Bishop Store views
- **F1825** [P10] Add a prompt-injection filter for tool output to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1826** [P10] Add a prompt-injection filter for tool output with an offline fixture and no fabricated answers
- **F1827** [P10] Add a prompt-injection filter for tool output and document the memory-scope boundary
- **F1828** [P10] Add a prompt-injection filter for tool output with a privacy and retention check
- **F1829** [P10] Add a provenance citation on every cited answer to qaz_app/personas.py with a scope test
- **F1830** [P10] Add a provenance citation on every cited answer to the QAZ AI and Vera Bishop Store views
- **F1831** [P10] Add a provenance citation on every cited answer to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1832** [P10] Add a provenance citation on every cited answer with an offline fixture and no fabricated answers
- **F1833** [P10] Add a provenance citation on every cited answer and document the memory-scope boundary
- **F1834** [P10] Add a provenance citation on every cited answer with a privacy and retention check
- **F1835** [P10] Add an ungrounded-answer warning to qaz_app/personas.py with a scope test
- **F1836** [P10] Add an ungrounded-answer warning to the QAZ AI and Vera Bishop Store views
- **F1837** [P10] Add an ungrounded-answer warning to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1838** [P10] Add an ungrounded-answer warning with an offline fixture and no fabricated answers
- **F1839** [P10] Add an ungrounded-answer warning and document the memory-scope boundary
- **F1840** [P10] Add an ungrounded-answer warning with a privacy and retention check
- **F1841** [P10] Add a deterministic offline persona test corpus to qaz_app/personas.py with a scope test
- **F1842** [P10] Add a deterministic offline persona test corpus to the QAZ AI and Vera Bishop Store views
- **F1843** [P10] Add a deterministic offline persona test corpus to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1844** [P10] Add a deterministic offline persona test corpus with an offline fixture and no fabricated answers
- **F1845** [P10] Add a deterministic offline persona test corpus and document the memory-scope boundary
- **F1846** [P10] Add a deterministic offline persona test corpus with a privacy and retention check
- **F1847** [P10] Add a QAZ 4.0 charter conformance checklist to qaz_app/personas.py with a scope test
- **F1848** [P10] Add a QAZ 4.0 charter conformance checklist to the QAZ AI and Vera Bishop Store views
- **F1849** [P10] Add a QAZ 4.0 charter conformance checklist to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1850** [P10] Add a QAZ 4.0 charter conformance checklist with an offline fixture and no fabricated answers
- **F1851** [P10] Add a QAZ 4.0 charter conformance checklist and document the memory-scope boundary
- **F1852** [P10] Add a QAZ 4.0 charter conformance checklist with a privacy and retention check
- **F1853** [P10] Add a D00-D15 knowledge-matrix query to qaz_app/personas.py with a scope test
- **F1854** [P10] Add a D00-D15 knowledge-matrix query to the QAZ AI and Vera Bishop Store views
- **F1855** [P10] Add a D00-D15 knowledge-matrix query to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1856** [P10] Add a D00-D15 knowledge-matrix query with an offline fixture and no fabricated answers
- **F1857** [P10] Add a D00-D15 knowledge-matrix query and document the memory-scope boundary
- **F1858** [P10] Add a D00-D15 knowledge-matrix query with a privacy and retention check
- **F1859** [P10] Add a research-engine intake queue to qaz_app/personas.py with a scope test
- **F1860** [P10] Add a research-engine intake queue to the QAZ AI and Vera Bishop Store views
- **F1861** [P10] Add a research-engine intake queue to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1862** [P10] Add a research-engine intake queue with an offline fixture and no fabricated answers
- **F1863** [P10] Add a research-engine intake queue and document the memory-scope boundary
- **F1864** [P10] Add a research-engine intake queue with a privacy and retention check
- **F1865** [P10] Add a persona comparison view in the Store to qaz_app/personas.py with a scope test
- **F1866** [P10] Add a persona comparison view in the Store to the QAZ AI and Vera Bishop Store views
- **F1867** [P10] Add a persona comparison view in the Store to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1868** [P10] Add a persona comparison view in the Store with an offline fixture and no fabricated answers
- **F1869** [P10] Add a persona comparison view in the Store and document the memory-scope boundary
- **F1870** [P10] Add a persona comparison view in the Store with a privacy and retention check
- **F1871** [P10] Add a conversation search over local memory to qaz_app/personas.py with a scope test
- **F1872** [P10] Add a conversation search over local memory to the QAZ AI and Vera Bishop Store views
- **F1873** [P10] Add a conversation search over local memory to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1874** [P10] Add a conversation search over local memory with an offline fixture and no fabricated answers
- **F1875** [P10] Add a conversation search over local memory and document the memory-scope boundary
- **F1876** [P10] Add a conversation search over local memory with a privacy and retention check
- **F1877** [P10] Add a reset-memory confirmation dialog to qaz_app/personas.py with a scope test
- **F1878** [P10] Add a reset-memory confirmation dialog to the QAZ AI and Vera Bishop Store views
- **F1879** [P10] Add a reset-memory confirmation dialog to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1880** [P10] Add a reset-memory confirmation dialog with an offline fixture and no fabricated answers
- **F1881** [P10] Add a reset-memory confirmation dialog and document the memory-scope boundary
- **F1882** [P10] Add a reset-memory confirmation dialog with a privacy and retention check
- **F1883** [P10] Add a per-conversation thread ID to qaz_app/personas.py with a scope test
- **F1884** [P10] Add a per-conversation thread ID to the QAZ AI and Vera Bishop Store views
- **F1885** [P10] Add a per-conversation thread ID to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1886** [P10] Add a per-conversation thread ID with an offline fixture and no fabricated answers
- **F1887** [P10] Add a per-conversation thread ID and document the memory-scope boundary
- **F1888** [P10] Add a per-conversation thread ID with a privacy and retention check
- **F1889** [P10] Add a persona latency budget panel to qaz_app/personas.py with a scope test
- **F1890** [P10] Add a persona latency budget panel to the QAZ AI and Vera Bishop Store views
- **F1891** [P10] Add a persona latency budget panel to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1892** [P10] Add a persona latency budget panel with an offline fixture and no fabricated answers
- **F1893** [P10] Add a persona latency budget panel and document the memory-scope boundary
- **F1894** [P10] Add a persona latency budget panel with a privacy and retention check
- **F1895** [P10] Add a refusal-reason catalog to qaz_app/personas.py with a scope test
- **F1896** [P10] Add a refusal-reason catalog to the QAZ AI and Vera Bishop Store views
- **F1897** [P10] Add a refusal-reason catalog to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1898** [P10] Add a refusal-reason catalog with an offline fixture and no fabricated answers
- **F1899** [P10] Add a refusal-reason catalog and document the memory-scope boundary
- **F1900** [P10] Add a refusal-reason catalog with a privacy and retention check
- **F1901** [P10] Add a policy-evaluation trace in debug mode to qaz_app/personas.py with a scope test
- **F1902** [P10] Add a policy-evaluation trace in debug mode to the QAZ AI and Vera Bishop Store views
- **F1903** [P10] Add a policy-evaluation trace in debug mode to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1904** [P10] Add a policy-evaluation trace in debug mode with an offline fixture and no fabricated answers
- **F1905** [P10] Add a policy-evaluation trace in debug mode and document the memory-scope boundary
- **F1906** [P10] Add a policy-evaluation trace in debug mode with a privacy and retention check
- **F1907** [P10] Add a Vera front-router integration test to qaz_app/personas.py with a scope test
- **F1908** [P10] Add a Vera front-router integration test to the QAZ AI and Vera Bishop Store views
- **F1909** [P10] Add a Vera front-router integration test to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1910** [P10] Add a Vera front-router integration test with an offline fixture and no fabricated answers
- **F1911** [P10] Add a Vera front-router integration test and document the memory-scope boundary
- **F1912** [P10] Add a Vera front-router integration test with a privacy and retention check
- **F1913** [P10] Add a QAZ session move, reason and citation display to qaz_app/personas.py with a scope test
- **F1914** [P10] Add a QAZ session move, reason and citation display to the QAZ AI and Vera Bishop Store views
- **F1915** [P10] Add a QAZ session move, reason and citation display to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1916** [P10] Add a QAZ session move, reason and citation display with an offline fixture and no fabricated answers
- **F1917** [P10] Add a QAZ session move, reason and citation display and document the memory-scope boundary
- **F1918** [P10] Add a QAZ session move, reason and citation display with a privacy and retention check
- **F1919** [P10] Add a shared terminal surface with separate memory labels to qaz_app/personas.py with a scope test
- **F1920** [P10] Add a shared terminal surface with separate memory labels to the QAZ AI and Vera Bishop Store views
- **F1921** [P10] Add a shared terminal surface with separate memory labels to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1922** [P10] Add a shared terminal surface with separate memory labels with an offline fixture and no fabricated answers
- **F1923** [P10] Add a shared terminal surface with separate memory labels and document the memory-scope boundary
- **F1924** [P10] Add a shared terminal surface with separate memory labels with a privacy and retention check
- **F1925** [P10] Add a daily memory compaction job to qaz_app/personas.py with a scope test
- **F1926** [P10] Add a daily memory compaction job to the QAZ AI and Vera Bishop Store views
- **F1927** [P10] Add a daily memory compaction job to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1928** [P10] Add a daily memory compaction job with an offline fixture and no fabricated answers
- **F1929** [P10] Add a daily memory compaction job and document the memory-scope boundary
- **F1930** [P10] Add a daily memory compaction job with a privacy and retention check
- **F1931** [P10] Add a corrupted JSONL recovery test to qaz_app/personas.py with a scope test
- **F1932** [P10] Add a corrupted JSONL recovery test to the QAZ AI and Vera Bishop Store views
- **F1933** [P10] Add a corrupted JSONL recovery test to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1934** [P10] Add a corrupted JSONL recovery test with an offline fixture and no fabricated answers
- **F1935** [P10] Add a corrupted JSONL recovery test and document the memory-scope boundary
- **F1936** [P10] Add a corrupted JSONL recovery test with a privacy and retention check
- **F1937** [P10] Add a privacy note in the Store personas app to qaz_app/personas.py with a scope test
- **F1938** [P10] Add a privacy note in the Store personas app to the QAZ AI and Vera Bishop Store views
- **F1939** [P10] Add a privacy note in the Store personas app to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1940** [P10] Add a privacy note in the Store personas app with an offline fixture and no fabricated answers
- **F1941** [P10] Add a privacy note in the Store personas app and document the memory-scope boundary
- **F1942** [P10] Add a privacy note in the Store personas app with a privacy and retention check
- **F1943** [P10] Add a no-network-by-default check for personas to qaz_app/personas.py with a scope test
- **F1944** [P10] Add a no-network-by-default check for personas to the QAZ AI and Vera Bishop Store views
- **F1945** [P10] Add a no-network-by-default check for personas to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1946** [P10] Add a no-network-by-default check for personas with an offline fixture and no fabricated answers
- **F1947** [P10] Add a no-network-by-default check for personas and document the memory-scope boundary
- **F1948** [P10] Add a no-network-by-default check for personas with a privacy and retention check
- **F1949** [P10] Add a local model adapter seam that is disabled by default to qaz_app/personas.py with a scope test
- **F1950** [P10] Add a local model adapter seam that is disabled by default to the QAZ AI and Vera Bishop Store views
- **F1951** [P10] Add a local model adapter seam that is disabled by default to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1952** [P10] Add a local model adapter seam that is disabled by default with an offline fixture and no fabricated answers
- **F1953** [P10] Add a local model adapter seam that is disabled by default and document the memory-scope boundary
- **F1954** [P10] Add a local model adapter seam that is disabled by default with a privacy and retention check
- **F1955** [P10] Add a knowledge-source registry entry per lesson to qaz_app/personas.py with a scope test
- **F1956** [P10] Add a knowledge-source registry entry per lesson to the QAZ AI and Vera Bishop Store views
- **F1957** [P10] Add a knowledge-source registry entry per lesson to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1958** [P10] Add a knowledge-source registry entry per lesson with an offline fixture and no fabricated answers
- **F1959** [P10] Add a knowledge-source registry entry per lesson and document the memory-scope boundary
- **F1960** [P10] Add a knowledge-source registry entry per lesson with a privacy and retention check
- **F1961** [P10] Add a persona settings export to qaz_app/personas.py with a scope test
- **F1962** [P10] Add a persona settings export to the QAZ AI and Vera Bishop Store views
- **F1963** [P10] Add a persona settings export to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1964** [P10] Add a persona settings export with an offline fixture and no fabricated answers
- **F1965** [P10] Add a persona settings export and document the memory-scope boundary
- **F1966** [P10] Add a persona settings export with a privacy and retention check
- **F1967** [P10] Add a multi-turn context window bound to qaz_app/personas.py with a scope test
- **F1968** [P10] Add a multi-turn context window bound to the QAZ AI and Vera Bishop Store views
- **F1969** [P10] Add a multi-turn context window bound to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1970** [P10] Add a multi-turn context window bound with an offline fixture and no fabricated answers
- **F1971** [P10] Add a multi-turn context window bound and document the memory-scope boundary
- **F1972** [P10] Add a multi-turn context window bound with a privacy and retention check
- **F1973** [P10] Add a safe Markdown renderer for persona replies to qaz_app/personas.py with a scope test
- **F1974** [P10] Add a safe Markdown renderer for persona replies to the QAZ AI and Vera Bishop Store views
- **F1975** [P10] Add a safe Markdown renderer for persona replies to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1976** [P10] Add a safe Markdown renderer for persona replies with an offline fixture and no fabricated answers
- **F1977** [P10] Add a safe Markdown renderer for persona replies and document the memory-scope boundary
- **F1978** [P10] Add a safe Markdown renderer for persona replies with a privacy and retention check
- **F1979** [P10] Add a persona rate limit shared with the Store server to qaz_app/personas.py with a scope test
- **F1980** [P10] Add a persona rate limit shared with the Store server to the QAZ AI and Vera Bishop Store views
- **F1981** [P10] Add a persona rate limit shared with the Store server to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1982** [P10] Add a persona rate limit shared with the Store server with an offline fixture and no fabricated answers
- **F1983** [P10] Add a persona rate limit shared with the Store server and document the memory-scope boundary
- **F1984** [P10] Add a persona rate limit shared with the Store server with a privacy and retention check
- **F1985** [P10] Add a persona test for empty and invalid input to qaz_app/personas.py with a scope test
- **F1986** [P10] Add a persona test for empty and invalid input to the QAZ AI and Vera Bishop Store views
- **F1987** [P10] Add a persona test for empty and invalid input to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1988** [P10] Add a persona test for empty and invalid input with an offline fixture and no fabricated answers
- **F1989** [P10] Add a persona test for empty and invalid input and document the memory-scope boundary
- **F1990** [P10] Add a persona test for empty and invalid input with a privacy and retention check
- **F1991** [P10] Add a memory file permission check to qaz_app/personas.py with a scope test
- **F1992** [P10] Add a memory file permission check to the QAZ AI and Vera Bishop Store views
- **F1993** [P10] Add a memory file permission check to the real qaz_persona and vera_bishop integration without duplicating logic
- **F1994** [P10] Add a memory file permission check with an offline fixture and no fabricated answers
- **F1995** [P10] Add a memory file permission check and document the memory-scope boundary
- **F1996** [P10] Add a memory file permission check with a privacy and retention check
- **F1997** [P10] Add a persona version and scope display test to qaz_app/personas.py with a scope test
- **F1998** [P10] Add a persona version and scope display test to the QAZ AI and Vera Bishop Store views
- **F1999** [P10] Add a persona version and scope display test to the real qaz_persona and vera_bishop integration without duplicating logic
- **F2000** [P10] Add a persona version and scope display test with an offline fixture and no fabricated answers

### 10.9 Android Platform - 200 items (P9)

- **F2001** [P9] Add a versionCode and versionName block in AndroidManifest.xml and build.sh to the Android platform track with a source-only test
- **F2002** [P9] Add a versionCode and versionName block in AndroidManifest.xml and build.sh to android_host and document the device limits
- **F2003** [P9] Add a versionCode and versionName block in AndroidManifest.xml and build.sh to the QAZ-GEMSTONE integration plan with exit evidence
- **F2004** [P9] Add a versionCode and versionName block in AndroidManifest.xml and build.sh with a manifest or build-script check
- **F2005** [P9] Add a versionCode and versionName block in AndroidManifest.xml and build.sh and record what cannot be verified without a device or SDK
- **F2006** [P9] Add a versionCode and versionName block in AndroidManifest.xml and build.sh with a security review note
- **F2007** [P9] Add a signed release build check for android_host to the Android platform track with a source-only test
- **F2008** [P9] Add a signed release build check for android_host to android_host and document the device limits
- **F2009** [P9] Add a signed release build check for android_host to the QAZ-GEMSTONE integration plan with exit evidence
- **F2010** [P9] Add a signed release build check for android_host with a manifest or build-script check
- **F2011** [P9] Add a signed release build check for android_host and record what cannot be verified without a device or SDK
- **F2012** [P9] Add a signed release build check for android_host with a security review note
- **F2013** [P9] Add a device-test evidence bundle format to the Android platform track with a source-only test
- **F2014** [P9] Add a device-test evidence bundle format to android_host and document the device limits
- **F2015** [P9] Add a device-test evidence bundle format to the QAZ-GEMSTONE integration plan with exit evidence
- **F2016** [P9] Add a device-test evidence bundle format with a manifest or build-script check
- **F2017** [P9] Add a device-test evidence bundle format and record what cannot be verified without a device or SDK
- **F2018** [P9] Add a device-test evidence bundle format with a security review note
- **F2019** [P9] Add a loopback-only bind test on the phone host to the Android platform track with a source-only test
- **F2020** [P9] Add a loopback-only bind test on the phone host to android_host and document the device limits
- **F2021** [P9] Add a loopback-only bind test on the phone host to the QAZ-GEMSTONE integration plan with exit evidence
- **F2022** [P9] Add a loopback-only bind test on the phone host with a manifest or build-script check
- **F2023** [P9] Add a loopback-only bind test on the phone host and record what cannot be verified without a device or SDK
- **F2024** [P9] Add a loopback-only bind test on the phone host with a security review note
- **F2025** [P9] Add a read-only CAPS capability test to the Android platform track with a source-only test
- **F2026** [P9] Add a read-only CAPS capability test to android_host and document the device limits
- **F2027** [P9] Add a read-only CAPS capability test to the QAZ-GEMSTONE integration plan with exit evidence
- **F2028** [P9] Add a read-only CAPS capability test with a manifest or build-script check
- **F2029** [P9] Add a read-only CAPS capability test and record what cannot be verified without a device or SDK
- **F2030** [P9] Add a read-only CAPS capability test with a security review note
- **F2031** [P9] Add a protocol fuzz corpus for vera-host/1 to the Android platform track with a source-only test
- **F2032** [P9] Add a protocol fuzz corpus for vera-host/1 to android_host and document the device limits
- **F2033** [P9] Add a protocol fuzz corpus for vera-host/1 to the QAZ-GEMSTONE integration plan with exit evidence
- **F2034** [P9] Add a protocol fuzz corpus for vera-host/1 with a manifest or build-script check
- **F2035** [P9] Add a protocol fuzz corpus for vera-host/1 and record what cannot be verified without a device or SDK
- **F2036** [P9] Add a protocol fuzz corpus for vera-host/1 with a security review note
- **F2037** [P9] Add a write-mode design gate tied to A02/A07 to the Android platform track with a source-only test
- **F2038** [P9] Add a write-mode design gate tied to A02/A07 to android_host and document the device limits
- **F2039** [P9] Add a write-mode design gate tied to A02/A07 to the QAZ-GEMSTONE integration plan with exit evidence
- **F2040** [P9] Add a write-mode design gate tied to A02/A07 with a manifest or build-script check
- **F2041** [P9] Add a write-mode design gate tied to A02/A07 and record what cannot be verified without a device or SDK
- **F2042** [P9] Add a write-mode design gate tied to A02/A07 with a security review note
- **F2043** [P9] Add a TLS-free loopback threat note to the Android platform track with a source-only test
- **F2044** [P9] Add a TLS-free loopback threat note to android_host and document the device limits
- **F2045** [P9] Add a TLS-free loopback threat note to the QAZ-GEMSTONE integration plan with exit evidence
- **F2046** [P9] Add a TLS-free loopback threat note with a manifest or build-script check
- **F2047** [P9] Add a TLS-free loopback threat note and record what cannot be verified without a device or SDK
- **F2048** [P9] Add a TLS-free loopback threat note with a security review note
- **F2049** [P9] Add a shared IME-to-host keybridge contract to the Android platform track with a source-only test
- **F2050** [P9] Add a shared IME-to-host keybridge contract to android_host and document the device limits
- **F2051** [P9] Add a shared IME-to-host keybridge contract to the QAZ-GEMSTONE integration plan with exit evidence
- **F2052** [P9] Add a shared IME-to-host keybridge contract with a manifest or build-script check
- **F2053** [P9] Add a shared IME-to-host keybridge contract and record what cannot be verified without a device or SDK
- **F2054** [P9] Add a shared IME-to-host keybridge contract with a security review note
- **F2055** [P9] Add a QAZ-GEMSTONE module boundary for the keyboard to the Android platform track with a source-only test
- **F2056** [P9] Add a QAZ-GEMSTONE module boundary for the keyboard to android_host and document the device limits
- **F2057** [P9] Add a QAZ-GEMSTONE module boundary for the keyboard to the QAZ-GEMSTONE integration plan with exit evidence
- **F2058** [P9] Add a QAZ-GEMSTONE module boundary for the keyboard with a manifest or build-script check
- **F2059** [P9] Add a QAZ-GEMSTONE module boundary for the keyboard and record what cannot be verified without a device or SDK
- **F2060** [P9] Add a QAZ-GEMSTONE module boundary for the keyboard with a security review note
- **F2061** [P9] Add a Gradle-free android_host build reproduction check to the Android platform track with a source-only test
- **F2062** [P9] Add a Gradle-free android_host build reproduction check to android_host and document the device limits
- **F2063** [P9] Add a Gradle-free android_host build reproduction check to the QAZ-GEMSTONE integration plan with exit evidence
- **F2064** [P9] Add a Gradle-free android_host build reproduction check with a manifest or build-script check
- **F2065** [P9] Add a Gradle-free android_host build reproduction check and record what cannot be verified without a device or SDK
- **F2066** [P9] Add a Gradle-free android_host build reproduction check with a security review note
- **F2067** [P9] Add an Android SDK 36 target upgrade plan to the Android platform track with a source-only test
- **F2068** [P9] Add an Android SDK 36 target upgrade plan to android_host and document the device limits
- **F2069** [P9] Add an Android SDK 36 target upgrade plan to the QAZ-GEMSTONE integration plan with exit evidence
- **F2070** [P9] Add an Android SDK 36 target upgrade plan with a manifest or build-script check
- **F2071** [P9] Add an Android SDK 36 target upgrade plan and record what cannot be verified without a device or SDK
- **F2072** [P9] Add an Android SDK 36 target upgrade plan with a security review note
- **F2073** [P9] Add a 16 KB page-size check for native libraries to the Android platform track with a source-only test
- **F2074** [P9] Add a 16 KB page-size check for native libraries to android_host and document the device limits
- **F2075** [P9] Add a 16 KB page-size check for native libraries to the QAZ-GEMSTONE integration plan with exit evidence
- **F2076** [P9] Add a 16 KB page-size check for native libraries with a manifest or build-script check
- **F2077** [P9] Add a 16 KB page-size check for native libraries and record what cannot be verified without a device or SDK
- **F2078** [P9] Add a 16 KB page-size check for native libraries with a security review note
- **F2079** [P9] Add a package visibility queries entry for IME discovery to the Android platform track with a source-only test
- **F2080** [P9] Add a package visibility queries entry for IME discovery to android_host and document the device limits
- **F2081** [P9] Add a package visibility queries entry for IME discovery to the QAZ-GEMSTONE integration plan with exit evidence
- **F2082** [P9] Add a package visibility queries entry for IME discovery with a manifest or build-script check
- **F2083** [P9] Add a package visibility queries entry for IME discovery and record what cannot be verified without a device or SDK
- **F2084** [P9] Add a package visibility queries entry for IME discovery with a security review note
- **F2085** [P9] Add a Room database migration test aligned with KSP to the Android platform track with a source-only test
- **F2086** [P9] Add a Room database migration test aligned with KSP to android_host and document the device limits
- **F2087** [P9] Add a Room database migration test aligned with KSP to the QAZ-GEMSTONE integration plan with exit evidence
- **F2088** [P9] Add a Room database migration test aligned with KSP with a manifest or build-script check
- **F2089** [P9] Add a Room database migration test aligned with KSP and record what cannot be verified without a device or SDK
- **F2090** [P9] Add a Room database migration test aligned with KSP with a security review note
- **F2091** [P9] Add a lint baseline and release lint gate in GEMSTONE to the Android platform track with a source-only test
- **F2092** [P9] Add a lint baseline and release lint gate in GEMSTONE to android_host and document the device limits
- **F2093** [P9] Add a lint baseline and release lint gate in GEMSTONE to the QAZ-GEMSTONE integration plan with exit evidence
- **F2094** [P9] Add a lint baseline and release lint gate in GEMSTONE with a manifest or build-script check
- **F2095** [P9] Add a lint baseline and release lint gate in GEMSTONE and record what cannot be verified without a device or SDK
- **F2096** [P9] Add a lint baseline and release lint gate in GEMSTONE with a security review note
- **F2097** [P9] Add a debug keystore non-commit guard to the Android platform track with a source-only test
- **F2098** [P9] Add a debug keystore non-commit guard to android_host and document the device limits
- **F2099** [P9] Add a debug keystore non-commit guard to the QAZ-GEMSTONE integration plan with exit evidence
- **F2100** [P9] Add a debug keystore non-commit guard with a manifest or build-script check
- **F2101** [P9] Add a debug keystore non-commit guard and record what cannot be verified without a device or SDK
- **F2102** [P9] Add a debug keystore non-commit guard with a security review note
- **F2103** [P9] Add an APK artifact provenance manifest to the Android platform track with a source-only test
- **F2104** [P9] Add an APK artifact provenance manifest to android_host and document the device limits
- **F2105** [P9] Add an APK artifact provenance manifest to the QAZ-GEMSTONE integration plan with exit evidence
- **F2106** [P9] Add an APK artifact provenance manifest with a manifest or build-script check
- **F2107** [P9] Add an APK artifact provenance manifest and record what cannot be verified without a device or SDK
- **F2108** [P9] Add an APK artifact provenance manifest with a security review note
- **F2109** [P9] Add a device matrix note for Pixel, Samsung and AOSP to the Android platform track with a source-only test
- **F2110** [P9] Add a device matrix note for Pixel, Samsung and AOSP to android_host and document the device limits
- **F2111** [P9] Add a device matrix note for Pixel, Samsung and AOSP to the QAZ-GEMSTONE integration plan with exit evidence
- **F2112** [P9] Add a device matrix note for Pixel, Samsung and AOSP with a manifest or build-script check
- **F2113** [P9] Add a device matrix note for Pixel, Samsung and AOSP and record what cannot be verified without a device or SDK
- **F2114** [P9] Add a device matrix note for Pixel, Samsung and AOSP with a security review note
- **F2115** [P9] Add an ADB-only IME verification script to the Android platform track with a source-only test
- **F2116** [P9] Add an ADB-only IME verification script to android_host and document the device limits
- **F2117** [P9] Add an ADB-only IME verification script to the QAZ-GEMSTONE integration plan with exit evidence
- **F2118** [P9] Add an ADB-only IME verification script with a manifest or build-script check
- **F2119** [P9] Add an ADB-only IME verification script and record what cannot be verified without a device or SDK
- **F2120** [P9] Add an ADB-only IME verification script with a security review note
- **F2121** [P9] Add a no-root capability statement for switching to the Android platform track with a source-only test
- **F2122** [P9] Add a no-root capability statement for switching to android_host and document the device limits
- **F2123** [P9] Add a no-root capability statement for switching to the QAZ-GEMSTONE integration plan with exit evidence
- **F2124** [P9] Add a no-root capability statement for switching with a manifest or build-script check
- **F2125** [P9] Add a no-root capability statement for switching and record what cannot be verified without a device or SDK
- **F2126** [P9] Add a no-root capability statement for switching with a security review note
- **F2127** [P9] Add a shared version endpoint in the host CAPS reply to the Android platform track with a source-only test
- **F2128** [P9] Add a shared version endpoint in the host CAPS reply to android_host and document the device limits
- **F2129** [P9] Add a shared version endpoint in the host CAPS reply to the QAZ-GEMSTONE integration plan with exit evidence
- **F2130** [P9] Add a shared version endpoint in the host CAPS reply with a manifest or build-script check
- **F2131** [P9] Add a shared version endpoint in the host CAPS reply and record what cannot be verified without a device or SDK
- **F2132** [P9] Add a shared version endpoint in the host CAPS reply with a security review note
- **F2133** [P9] Add a host protocol conformance test runner to the Android platform track with a source-only test
- **F2134** [P9] Add a host protocol conformance test runner to android_host and document the device limits
- **F2135** [P9] Add a host protocol conformance test runner to the QAZ-GEMSTONE integration plan with exit evidence
- **F2136** [P9] Add a host protocol conformance test runner with a manifest or build-script check
- **F2137** [P9] Add a host protocol conformance test runner and record what cannot be verified without a device or SDK
- **F2138** [P9] Add a host protocol conformance test runner with a security review note
- **F2139** [P9] Add a read limit and 64 KiB boundary test to the Android platform track with a source-only test
- **F2140** [P9] Add a read limit and 64 KiB boundary test to android_host and document the device limits
- **F2141** [P9] Add a read limit and 64 KiB boundary test to the QAZ-GEMSTONE integration plan with exit evidence
- **F2142** [P9] Add a read limit and 64 KiB boundary test with a manifest or build-script check
- **F2143** [P9] Add a read limit and 64 KiB boundary test and record what cannot be verified without a device or SDK
- **F2144** [P9] Add a read limit and 64 KiB boundary test with a security review note
- **F2145** [P9] Add a path traversal case table extension to the Android platform track with a source-only test
- **F2146** [P9] Add a path traversal case table extension to android_host and document the device limits
- **F2147** [P9] Add a path traversal case table extension to the QAZ-GEMSTONE integration plan with exit evidence
- **F2148** [P9] Add a path traversal case table extension with a manifest or build-script check
- **F2149** [P9] Add a path traversal case table extension and record what cannot be verified without a device or SDK
- **F2150** [P9] Add a path traversal case table extension with a security review note
- **F2151** [P9] Add a storage root parameter check to the Android platform track with a source-only test
- **F2152** [P9] Add a storage root parameter check to android_host and document the device limits
- **F2153** [P9] Add a storage root parameter check to the QAZ-GEMSTONE integration plan with exit evidence
- **F2154** [P9] Add a storage root parameter check with a manifest or build-script check
- **F2155** [P9] Add a storage root parameter check and record what cannot be verified without a device or SDK
- **F2156** [P9] Add a storage root parameter check with a security review note
- **F2157** [P9] Add a Termux client smoke test to the Android platform track with a source-only test
- **F2158** [P9] Add a Termux client smoke test to android_host and document the device limits
- **F2159** [P9] Add a Termux client smoke test to the QAZ-GEMSTONE integration plan with exit evidence
- **F2160** [P9] Add a Termux client smoke test with a manifest or build-script check
- **F2161** [P9] Add a Termux client smoke test and record what cannot be verified without a device or SDK
- **F2162** [P9] Add a Termux client smoke test with a security review note
- **F2163** [P9] Add an Android host log redaction rule to the Android platform track with a source-only test
- **F2164** [P9] Add an Android host log redaction rule to android_host and document the device limits
- **F2165** [P9] Add an Android host log redaction rule to the QAZ-GEMSTONE integration plan with exit evidence
- **F2166** [P9] Add an Android host log redaction rule with a manifest or build-script check
- **F2167** [P9] Add an Android host log redaction rule and record what cannot be verified without a device or SDK
- **F2168** [P9] Add an Android host log redaction rule with a security review note
- **F2169** [P9] Add a backup-disabled and cleartext-traffic-off manifest check to the Android platform track with a source-only test
- **F2170** [P9] Add a backup-disabled and cleartext-traffic-off manifest check to android_host and document the device limits
- **F2171** [P9] Add a backup-disabled and cleartext-traffic-off manifest check to the QAZ-GEMSTONE integration plan with exit evidence
- **F2172** [P9] Add a backup-disabled and cleartext-traffic-off manifest check with a manifest or build-script check
- **F2173** [P9] Add a backup-disabled and cleartext-traffic-off manifest check and record what cannot be verified without a device or SDK
- **F2174** [P9] Add a backup-disabled and cleartext-traffic-off manifest check with a security review note
- **F2175** [P9] Add a foreground-service avoidance note to the Android platform track with a source-only test
- **F2176** [P9] Add a foreground-service avoidance note to android_host and document the device limits
- **F2177** [P9] Add a foreground-service avoidance note to the QAZ-GEMSTONE integration plan with exit evidence
- **F2178** [P9] Add a foreground-service avoidance note with a manifest or build-script check
- **F2179** [P9] Add a foreground-service avoidance note and record what cannot be verified without a device or SDK
- **F2180** [P9] Add a foreground-service avoidance note with a security review note
- **F2181** [P9] Add a Play data-safety checklist for GEMSTONE to the Android platform track with a source-only test
- **F2182** [P9] Add a Play data-safety checklist for GEMSTONE to android_host and document the device limits
- **F2183** [P9] Add a Play data-safety checklist for GEMSTONE to the QAZ-GEMSTONE integration plan with exit evidence
- **F2184** [P9] Add a Play data-safety checklist for GEMSTONE with a manifest or build-script check
- **F2185** [P9] Add a Play data-safety checklist for GEMSTONE and record what cannot be verified without a device or SDK
- **F2186** [P9] Add a Play data-safety checklist for GEMSTONE with a security review note
- **F2187** [P9] Add a reproducible build note for the APK toolchain to the Android platform track with a source-only test
- **F2188** [P9] Add a reproducible build note for the APK toolchain to android_host and document the device limits
- **F2189** [P9] Add a reproducible build note for the APK toolchain to the QAZ-GEMSTONE integration plan with exit evidence
- **F2190** [P9] Add a reproducible build note for the APK toolchain with a manifest or build-script check
- **F2191** [P9] Add a reproducible build note for the APK toolchain and record what cannot be verified without a device or SDK
- **F2192** [P9] Add a reproducible build note for the APK toolchain with a security review note
- **F2193** [P9] Add a QAZ Store Android WebView handoff spec to the Android platform track with a source-only test
- **F2194** [P9] Add a QAZ Store Android WebView handoff spec to android_host and document the device limits
- **F2195** [P9] Add a QAZ Store Android WebView handoff spec to the QAZ-GEMSTONE integration plan with exit evidence
- **F2196** [P9] Add a QAZ Store Android WebView handoff spec with a manifest or build-script check
- **F2197** [P9] Add a QAZ Store Android WebView handoff spec and record what cannot be verified without a device or SDK
- **F2198** [P9] Add a QAZ Store Android WebView handoff spec with a security review note
- **F2199** [P9] Add a keyboard preview screen in the host app to the Android platform track with a source-only test
- **F2200** [P9] Add a keyboard preview screen in the host app to android_host and document the device limits

### 10.10 Linux Platform - 200 items (P10)

- **F2201** [P10] Add a keyboard-layout selection entry for QAZ Pro in the Linux setup guide to the Linux platform track with a source-level test
- **F2202** [P10] Add a keyboard-layout selection entry for QAZ Pro in the Linux setup guide and wire it into the release-gate checks
- **F2203** [P10] Add a keyboard-layout selection entry for QAZ Pro in the Linux setup guide with an offline help page and evidence note
- **F2204** [P10] Add a keyboard-layout selection entry for QAZ Pro in the Linux setup guide and keep it out of the image until it passes its gate
- **F2205** [P10] Add a keyboard-layout selection entry for QAZ Pro in the Linux setup guide with a package-budget and licence check
- **F2206** [P10] Add a keyboard-layout selection entry for QAZ Pro in the Linux setup guide and record any host-only verification gap
- **F2207** [P10] Add a GNOME input-source compatibility note for the Android keyboard to the Linux platform track with a source-level test
- **F2208** [P10] Add a GNOME input-source compatibility note for the Android keyboard and wire it into the release-gate checks
- **F2209** [P10] Add a GNOME input-source compatibility note for the Android keyboard with an offline help page and evidence note
- **F2210** [P10] Add a GNOME input-source compatibility note for the Android keyboard and keep it out of the image until it passes its gate
- **F2211** [P10] Add a GNOME input-source compatibility note for the Android keyboard with a package-budget and licence check
- **F2212** [P10] Add a GNOME input-source compatibility note for the Android keyboard and record any host-only verification gap
- **F2213** [P10] Add an xkb layout variant for terminal-friendly compose keys to the Linux platform track with a source-level test
- **F2214** [P10] Add an xkb layout variant for terminal-friendly compose keys and wire it into the release-gate checks
- **F2215** [P10] Add an xkb layout variant for terminal-friendly compose keys with an offline help page and evidence note
- **F2216** [P10] Add an xkb layout variant for terminal-friendly compose keys and keep it out of the image until it passes its gate
- **F2217** [P10] Add an xkb layout variant for terminal-friendly compose keys with a package-budget and licence check
- **F2218** [P10] Add an xkb layout variant for terminal-friendly compose keys and record any host-only verification gap
- **F2219** [P10] Add a Super+Shift+T terminal accelerator test to the Linux platform track with a source-level test
- **F2220** [P10] Add a Super+Shift+T terminal accelerator test and wire it into the release-gate checks
- **F2221** [P10] Add a Super+Shift+T terminal accelerator test with an offline help page and evidence note
- **F2222** [P10] Add a Super+Shift+T terminal accelerator test and keep it out of the image until it passes its gate
- **F2223** [P10] Add a Super+Shift+T terminal accelerator test with a package-budget and licence check
- **F2224** [P10] Add a Super+Shift+T terminal accelerator test and record any host-only verification gap
- **F2225** [P10] Add an offline help page for terminal key bindings to the Linux platform track with a source-level test
- **F2226** [P10] Add an offline help page for terminal key bindings and wire it into the release-gate checks
- **F2227** [P10] Add an offline help page for terminal key bindings with an offline help page and evidence note
- **F2228** [P10] Add an offline help page for terminal key bindings and keep it out of the image until it passes its gate
- **F2229** [P10] Add an offline help page for terminal key bindings with a package-budget and licence check
- **F2230** [P10] Add an offline help page for terminal key bindings and record any host-only verification gap
- **F2231** [P10] Add a keyboard-surface config schema version field to the Linux platform track with a source-level test
- **F2232** [P10] Add a keyboard-surface config schema version field and wire it into the release-gate checks
- **F2233** [P10] Add a keyboard-surface config schema version field with an offline help page and evidence note
- **F2234** [P10] Add a keyboard-surface config schema version field and keep it out of the image until it passes its gate
- **F2235** [P10] Add a keyboard-surface config schema version field with a package-budget and licence check
- **F2236** [P10] Add a keyboard-surface config schema version field and record any host-only verification gap
- **F2237** [P10] Add a package-ledger check for new payload files to the Linux platform track with a source-level test
- **F2238** [P10] Add a package-ledger check for new payload files and wire it into the release-gate checks
- **F2239** [P10] Add a package-ledger check for new payload files with an offline help page and evidence note
- **F2240** [P10] Add a package-ledger check for new payload files and keep it out of the image until it passes its gate
- **F2241** [P10] Add a package-ledger check for new payload files with a package-budget and licence check
- **F2242** [P10] Add a package-ledger check for new payload files and record any host-only verification gap
- **F2243** [P10] Add a payload-budget update for keyboard layouts to the Linux platform track with a source-level test
- **F2244** [P10] Add a payload-budget update for keyboard layouts and wire it into the release-gate checks
- **F2245** [P10] Add a payload-budget update for keyboard layouts with an offline help page and evidence note
- **F2246** [P10] Add a payload-budget update for keyboard layouts and keep it out of the image until it passes its gate
- **F2247** [P10] Add a payload-budget update for keyboard layouts with a package-budget and licence check
- **F2248** [P10] Add a payload-budget update for keyboard layouts and record any host-only verification gap
- **F2249** [P10] Add an ISO recipe doc sync check to the Linux platform track with a source-level test
- **F2250** [P10] Add an ISO recipe doc sync check and wire it into the release-gate checks
- **F2251** [P10] Add an ISO recipe doc sync check with an offline help page and evidence note
- **F2252** [P10] Add an ISO recipe doc sync check and keep it out of the image until it passes its gate
- **F2253** [P10] Add an ISO recipe doc sync check with a package-budget and licence check
- **F2254** [P10] Add an ISO recipe doc sync check and record any host-only verification gap
- **F2255** [P10] Add a Debian 13.8 host-gate test to the Linux platform track with a source-level test
- **F2256** [P10] Add a Debian 13.8 host-gate test and wire it into the release-gate checks
- **F2257** [P10] Add a Debian 13.8 host-gate test with an offline help page and evidence note
- **F2258** [P10] Add a Debian 13.8 host-gate test and keep it out of the image until it passes its gate
- **F2259** [P10] Add a Debian 13.8 host-gate test with a package-budget and licence check
- **F2260** [P10] Add a Debian 13.8 host-gate test and record any host-only verification gap
- **F2261** [P10] Add a staged payload check for QAZ Store to the Linux platform track with a source-level test
- **F2262** [P10] Add a staged payload check for QAZ Store and wire it into the release-gate checks
- **F2263** [P10] Add a staged payload check for QAZ Store with an offline help page and evidence note
- **F2264** [P10] Add a staged payload check for QAZ Store and keep it out of the image until it passes its gate
- **F2265** [P10] Add a staged payload check for QAZ Store with a package-budget and licence check
- **F2266** [P10] Add a staged payload check for QAZ Store and record any host-only verification gap
- **F2267** [P10] Add a packaging check that includes the restructured folder to the Linux platform track with a source-level test
- **F2268** [P10] Add a packaging check that includes the restructured folder and wire it into the release-gate checks
- **F2269** [P10] Add a packaging check that includes the restructured folder with an offline help page and evidence note
- **F2270** [P10] Add a packaging check that includes the restructured folder and keep it out of the image until it passes its gate
- **F2271** [P10] Add a packaging check that includes the restructured folder with a package-budget and licence check
- **F2272** [P10] Add a packaging check that includes the restructured folder and record any host-only verification gap
- **F2273** [P10] Add a .deb file-list snapshot test to the Linux platform track with a source-level test
- **F2274** [P10] Add a .deb file-list snapshot test and wire it into the release-gate checks
- **F2275** [P10] Add a .deb file-list snapshot test with an offline help page and evidence note
- **F2276** [P10] Add a .deb file-list snapshot test and keep it out of the image until it passes its gate
- **F2277** [P10] Add a .deb file-list snapshot test with a package-budget and licence check
- **F2278** [P10] Add a .deb file-list snapshot test and record any host-only verification gap
- **F2279** [P10] Add a launcher entry for QAZ Store in the GNOME menu to the Linux platform track with a source-level test
- **F2280** [P10] Add a launcher entry for QAZ Store in the GNOME menu and wire it into the release-gate checks
- **F2281** [P10] Add a launcher entry for QAZ Store in the GNOME menu with an offline help page and evidence note
- **F2282** [P10] Add a launcher entry for QAZ Store in the GNOME menu and keep it out of the image until it passes its gate
- **F2283** [P10] Add a launcher entry for QAZ Store in the GNOME menu with a package-budget and licence check
- **F2284** [P10] Add a launcher entry for QAZ Store in the GNOME menu and record any host-only verification gap
- **F2285** [P10] Add a desktop file validation test to the Linux platform track with a source-level test
- **F2286** [P10] Add a desktop file validation test and wire it into the release-gate checks
- **F2287** [P10] Add a desktop file validation test with an offline help page and evidence note
- **F2288** [P10] Add a desktop file validation test and keep it out of the image until it passes its gate
- **F2289** [P10] Add a desktop file validation test with a package-budget and licence check
- **F2290** [P10] Add a desktop file validation test and record any host-only verification gap
- **F2291** [P10] Add a keyboard accelerator conflict report to the Linux platform track with a source-level test
- **F2292** [P10] Add a keyboard accelerator conflict report and wire it into the release-gate checks
- **F2293** [P10] Add a keyboard accelerator conflict report with an offline help page and evidence note
- **F2294** [P10] Add a keyboard accelerator conflict report and keep it out of the image until it passes its gate
- **F2295** [P10] Add a keyboard accelerator conflict report with a package-budget and licence check
- **F2296** [P10] Add a keyboard accelerator conflict report and record any host-only verification gap
- **F2297** [P10] Add a locale and keyboard defaults consistency test to the Linux platform track with a source-level test
- **F2298** [P10] Add a locale and keyboard defaults consistency test and wire it into the release-gate checks
- **F2299** [P10] Add a locale and keyboard defaults consistency test with an offline help page and evidence note
- **F2300** [P10] Add a locale and keyboard defaults consistency test and keep it out of the image until it passes its gate
- **F2301** [P10] Add a locale and keyboard defaults consistency test with a package-budget and licence check
- **F2302** [P10] Add a locale and keyboard defaults consistency test and record any host-only verification gap
- **F2303** [P10] Add a font-coverage check for keyboard symbol glyphs to the Linux platform track with a source-level test
- **F2304** [P10] Add a font-coverage check for keyboard symbol glyphs and wire it into the release-gate checks
- **F2305** [P10] Add a font-coverage check for keyboard symbol glyphs with an offline help page and evidence note
- **F2306** [P10] Add a font-coverage check for keyboard symbol glyphs and keep it out of the image until it passes its gate
- **F2307** [P10] Add a font-coverage check for keyboard symbol glyphs with a package-budget and licence check
- **F2308** [P10] Add a font-coverage check for keyboard symbol glyphs and record any host-only verification gap
- **F2309** [P10] Add a recovery-policy note for keyboard settings to the Linux platform track with a source-level test
- **F2310** [P10] Add a recovery-policy note for keyboard settings and wire it into the release-gate checks
- **F2311** [P10] Add a recovery-policy note for keyboard settings with an offline help page and evidence note
- **F2312** [P10] Add a recovery-policy note for keyboard settings and keep it out of the image until it passes its gate
- **F2313** [P10] Add a recovery-policy note for keyboard settings with a package-budget and licence check
- **F2314** [P10] Add a recovery-policy note for keyboard settings and record any host-only verification gap
- **F2315** [P10] Add a minimal-variant package list check to the Linux platform track with a source-level test
- **F2316** [P10] Add a minimal-variant package list check and wire it into the release-gate checks
- **F2317** [P10] Add a minimal-variant package list check with an offline help page and evidence note
- **F2318** [P10] Add a minimal-variant package list check and keep it out of the image until it passes its gate
- **F2319** [P10] Add a minimal-variant package list check with a package-budget and licence check
- **F2320** [P10] Add a minimal-variant package list check and record any host-only verification gap
- **F2321** [P10] Add an uninstall cleanliness check for Store state to the Linux platform track with a source-level test
- **F2322** [P10] Add an uninstall cleanliness check for Store state and wire it into the release-gate checks
- **F2323** [P10] Add an uninstall cleanliness check for Store state with an offline help page and evidence note
- **F2324** [P10] Add an uninstall cleanliness check for Store state and keep it out of the image until it passes its gate
- **F2325** [P10] Add an uninstall cleanliness check for Store state with a package-budget and licence check
- **F2326** [P10] Add an uninstall cleanliness check for Store state and record any host-only verification gap
- **F2327** [P10] Add a welcome page link to the keyboard setup guide to the Linux platform track with a source-level test
- **F2328** [P10] Add a welcome page link to the keyboard setup guide and wire it into the release-gate checks
- **F2329** [P10] Add a welcome page link to the keyboard setup guide with an offline help page and evidence note
- **F2330** [P10] Add a welcome page link to the keyboard setup guide and keep it out of the image until it passes its gate
- **F2331** [P10] Add a welcome page link to the keyboard setup guide with a package-budget and licence check
- **F2332** [P10] Add a welcome page link to the keyboard setup guide and record any host-only verification gap
- **F2333** [P10] Add an offline docs bundle entry for the masterplan to the Linux platform track with a source-level test
- **F2334** [P10] Add an offline docs bundle entry for the masterplan and wire it into the release-gate checks
- **F2335** [P10] Add an offline docs bundle entry for the masterplan with an offline help page and evidence note
- **F2336** [P10] Add an offline docs bundle entry for the masterplan and keep it out of the image until it passes its gate
- **F2337** [P10] Add an offline docs bundle entry for the masterplan with a package-budget and licence check
- **F2338** [P10] Add an offline docs bundle entry for the masterplan and record any host-only verification gap
- **F2339** [P10] Add a shell integration test for the QAZ terminal launcher to the Linux platform track with a source-level test
- **F2340** [P10] Add a shell integration test for the QAZ terminal launcher and wire it into the release-gate checks
- **F2341** [P10] Add a shell integration test for the QAZ terminal launcher with an offline help page and evidence note
- **F2342** [P10] Add a shell integration test for the QAZ terminal launcher and keep it out of the image until it passes its gate
- **F2343** [P10] Add a shell integration test for the QAZ terminal launcher with a package-budget and licence check
- **F2344** [P10] Add a shell integration test for the QAZ terminal launcher and record any host-only verification gap
- **F2345** [P10] Add a systemd user unit hardening review to the Linux platform track with a source-level test
- **F2346** [P10] Add a systemd user unit hardening review and wire it into the release-gate checks
- **F2347** [P10] Add a systemd user unit hardening review with an offline help page and evidence note
- **F2348** [P10] Add a systemd user unit hardening review and keep it out of the image until it passes its gate
- **F2349** [P10] Add a systemd user unit hardening review with a package-budget and licence check
- **F2350** [P10] Add a systemd user unit hardening review and record any host-only verification gap
- **F2351** [P10] Add a no-network-by-default test for the Store server unit to the Linux platform track with a source-level test
- **F2352** [P10] Add a no-network-by-default test for the Store server unit and wire it into the release-gate checks
- **F2353** [P10] Add a no-network-by-default test for the Store server unit with an offline help page and evidence note
- **F2354** [P10] Add a no-network-by-default test for the Store server unit and keep it out of the image until it passes its gate
- **F2355** [P10] Add a no-network-by-default test for the Store server unit with a package-budget and licence check
- **F2356** [P10] Add a no-network-by-default test for the Store server unit and record any host-only verification gap
- **F2357** [P10] Add a desktop portal note for IME switching on Linux to the Linux platform track with a source-level test
- **F2358** [P10] Add a desktop portal note for IME switching on Linux and wire it into the release-gate checks
- **F2359** [P10] Add a desktop portal note for IME switching on Linux with an offline help page and evidence note
- **F2360** [P10] Add a desktop portal note for IME switching on Linux and keep it out of the image until it passes its gate
- **F2361** [P10] Add a desktop portal note for IME switching on Linux with a package-budget and licence check
- **F2362** [P10] Add a desktop portal note for IME switching on Linux and record any host-only verification gap
- **F2363** [P10] Add a QEMU headless smoke test plan for the Store to the Linux platform track with a source-level test
- **F2364** [P10] Add a QEMU headless smoke test plan for the Store and wire it into the release-gate checks
- **F2365** [P10] Add a QEMU headless smoke test plan for the Store with an offline help page and evidence note
- **F2366** [P10] Add a QEMU headless smoke test plan for the Store and keep it out of the image until it passes its gate
- **F2367** [P10] Add a QEMU headless smoke test plan for the Store with a package-budget and licence check
- **F2368** [P10] Add a QEMU headless smoke test plan for the Store and record any host-only verification gap
- **F2369** [P10] Add a Linux README test-count refresh check to the Linux platform track with a source-level test
- **F2370** [P10] Add a Linux README test-count refresh check and wire it into the release-gate checks
- **F2371** [P10] Add a Linux README test-count refresh check with an offline help page and evidence note
- **F2372** [P10] Add a Linux README test-count refresh check and keep it out of the image until it passes its gate
- **F2373** [P10] Add a Linux README test-count refresh check with a package-budget and licence check
- **F2374** [P10] Add a Linux README test-count refresh check and record any host-only verification gap
- **F2375** [P10] Add a package provenance note for new assets to the Linux platform track with a source-level test
- **F2376** [P10] Add a package provenance note for new assets and wire it into the release-gate checks
- **F2377** [P10] Add a package provenance note for new assets with an offline help page and evidence note
- **F2378** [P10] Add a package provenance note for new assets and keep it out of the image until it passes its gate
- **F2379** [P10] Add a package provenance note for new assets with a package-budget and licence check
- **F2380** [P10] Add a package provenance note for new assets and record any host-only verification gap
- **F2381** [P10] Add a keyboard theme asset check to the Linux platform track with a source-level test
- **F2382** [P10] Add a keyboard theme asset check and wire it into the release-gate checks
- **F2383** [P10] Add a keyboard theme asset check with an offline help page and evidence note
- **F2384** [P10] Add a keyboard theme asset check and keep it out of the image until it passes its gate
- **F2385** [P10] Add a keyboard theme asset check with a package-budget and licence check
- **F2386** [P10] Add a keyboard theme asset check and record any host-only verification gap
- **F2387** [P10] Add a Wayland and X11 input-method note to the Linux platform track with a source-level test
- **F2388** [P10] Add a Wayland and X11 input-method note and wire it into the release-gate checks
- **F2389** [P10] Add a Wayland and X11 input-method note with an offline help page and evidence note
- **F2390** [P10] Add a Wayland and X11 input-method note and keep it out of the image until it passes its gate
- **F2391** [P10] Add a Wayland and X11 input-method note with a package-budget and licence check
- **F2392** [P10] Add a Wayland and X11 input-method note and record any host-only verification gap
- **F2393** [P10] Add a GNOME keyboard shortcut registry sync test to the Linux platform track with a source-level test
- **F2394** [P10] Add a GNOME keyboard shortcut registry sync test and wire it into the release-gate checks
- **F2395** [P10] Add a GNOME keyboard shortcut registry sync test with an offline help page and evidence note
- **F2396** [P10] Add a GNOME keyboard shortcut registry sync test and keep it out of the image until it passes its gate
- **F2397** [P10] Add a GNOME keyboard shortcut registry sync test with a package-budget and licence check
- **F2398** [P10] Add a GNOME keyboard shortcut registry sync test and record any host-only verification gap
- **F2399** [P10] Add an offline install test for the QAZ Pro preview page to the Linux platform track with a source-level test
- **F2400** [P10] Add an offline install test for the QAZ Pro preview page and wire it into the release-gate checks

### 10.11 Hardening and Wiring - 300 items (P8)

- **F2401** [P8] Add a single check runner with machine-readable JSON output to scripts/ and wire it into make check
- **F2402** [P8] Add a single check runner with machine-readable JSON output to the release gate with a passing and failing fixture
- **F2403** [P8] Add a single check runner with machine-readable JSON output as a stdlib-only Python helper with unit tests
- **F2404** [P8] Add a single check runner with machine-readable JSON output and update the hardening ledger
- **F2405** [P8] Add a single check runner with machine-readable JSON output with a short usage note in CONTRIBUTING.md
- **F2406** [P8] Add a single check runner with machine-readable JSON output and make failures actionable with file and line detail
- **F2407** [P8] Add a single check runner with machine-readable JSON output and keep it runnable offline without extra packages
- **F2408** [P8] Add a fail-closed exit-code contract for every script to scripts/ and wire it into make check
- **F2409** [P8] Add a fail-closed exit-code contract for every script to the release gate with a passing and failing fixture
- **F2410** [P8] Add a fail-closed exit-code contract for every script as a stdlib-only Python helper with unit tests
- **F2411** [P8] Add a fail-closed exit-code contract for every script and update the hardening ledger
- **F2412** [P8] Add a fail-closed exit-code contract for every script with a short usage note in CONTRIBUTING.md
- **F2413** [P8] Add a fail-closed exit-code contract for every script and make failures actionable with file and line detail
- **F2414** [P8] Add a fail-closed exit-code contract for every script and keep it runnable offline without extra packages
- **F2415** [P8] Add a no-commit-of-secrets scanner to scripts/ and wire it into make check
- **F2416** [P8] Add a no-commit-of-secrets scanner to the release gate with a passing and failing fixture
- **F2417** [P8] Add a no-commit-of-secrets scanner as a stdlib-only Python helper with unit tests
- **F2418** [P8] Add a no-commit-of-secrets scanner and update the hardening ledger
- **F2419** [P8] Add a no-commit-of-secrets scanner with a short usage note in CONTRIBUTING.md
- **F2420** [P8] Add a no-commit-of-secrets scanner and make failures actionable with file and line detail
- **F2421** [P8] Add a no-commit-of-secrets scanner and keep it runnable offline without extra packages
- **F2422** [P8] Add a secret-redaction test for logs to scripts/ and wire it into make check
- **F2423** [P8] Add a secret-redaction test for logs to the release gate with a passing and failing fixture
- **F2424** [P8] Add a secret-redaction test for logs as a stdlib-only Python helper with unit tests
- **F2425** [P8] Add a secret-redaction test for logs and update the hardening ledger
- **F2426** [P8] Add a secret-redaction test for logs with a short usage note in CONTRIBUTING.md
- **F2427** [P8] Add a secret-redaction test for logs and make failures actionable with file and line detail
- **F2428** [P8] Add a secret-redaction test for logs and keep it runnable offline without extra packages
- **F2429** [P8] Add a shellcheck gate for every shell script to scripts/ and wire it into make check
- **F2430** [P8] Add a shellcheck gate for every shell script to the release gate with a passing and failing fixture
- **F2431** [P8] Add a shellcheck gate for every shell script as a stdlib-only Python helper with unit tests
- **F2432** [P8] Add a shellcheck gate for every shell script and update the hardening ledger
- **F2433** [P8] Add a shellcheck gate for every shell script with a short usage note in CONTRIBUTING.md
- **F2434** [P8] Add a shellcheck gate for every shell script and make failures actionable with file and line detail
- **F2435** [P8] Add a shellcheck gate for every shell script and keep it runnable offline without extra packages
- **F2436** [P8] Add a Python compile and import smoke check to scripts/ and wire it into make check
- **F2437** [P8] Add a Python compile and import smoke check to the release gate with a passing and failing fixture
- **F2438** [P8] Add a Python compile and import smoke check as a stdlib-only Python helper with unit tests
- **F2439** [P8] Add a Python compile and import smoke check and update the hardening ledger
- **F2440** [P8] Add a Python compile and import smoke check with a short usage note in CONTRIBUTING.md
- **F2441** [P8] Add a Python compile and import smoke check and make failures actionable with file and line detail
- **F2442** [P8] Add a Python compile and import smoke check and keep it runnable offline without extra packages
- **F2443** [P8] Add a timeout wrapper for every test subprocess to scripts/ and wire it into make check
- **F2444** [P8] Add a timeout wrapper for every test subprocess to the release gate with a passing and failing fixture
- **F2445** [P8] Add a timeout wrapper for every test subprocess as a stdlib-only Python helper with unit tests
- **F2446** [P8] Add a timeout wrapper for every test subprocess and update the hardening ledger
- **F2447** [P8] Add a timeout wrapper for every test subprocess with a short usage note in CONTRIBUTING.md
- **F2448** [P8] Add a timeout wrapper for every test subprocess and make failures actionable with file and line detail
- **F2449** [P8] Add a timeout wrapper for every test subprocess and keep it runnable offline without extra packages
- **F2450** [P8] Add a subprocess argument-allowlist helper to scripts/ and wire it into make check
- **F2451** [P8] Add a subprocess argument-allowlist helper to the release gate with a passing and failing fixture
- **F2452** [P8] Add a subprocess argument-allowlist helper as a stdlib-only Python helper with unit tests
- **F2453** [P8] Add a subprocess argument-allowlist helper and update the hardening ledger
- **F2454** [P8] Add a subprocess argument-allowlist helper with a short usage note in CONTRIBUTING.md
- **F2455** [P8] Add a subprocess argument-allowlist helper and make failures actionable with file and line detail
- **F2456** [P8] Add a subprocess argument-allowlist helper and keep it runnable offline without extra packages
- **F2457** [P8] Add a path-containment helper for all file reads to scripts/ and wire it into make check
- **F2458** [P8] Add a path-containment helper for all file reads to the release gate with a passing and failing fixture
- **F2459** [P8] Add a path-containment helper for all file reads as a stdlib-only Python helper with unit tests
- **F2460** [P8] Add a path-containment helper for all file reads and update the hardening ledger
- **F2461** [P8] Add a path-containment helper for all file reads with a short usage note in CONTRIBUTING.md
- **F2462** [P8] Add a path-containment helper for all file reads and make failures actionable with file and line detail
- **F2463** [P8] Add a path-containment helper for all file reads and keep it runnable offline without extra packages
- **F2464** [P8] Add a symlink-escape test for static file servers to scripts/ and wire it into make check
- **F2465** [P8] Add a symlink-escape test for static file servers to the release gate with a passing and failing fixture
- **F2466** [P8] Add a symlink-escape test for static file servers as a stdlib-only Python helper with unit tests
- **F2467** [P8] Add a symlink-escape test for static file servers and update the hardening ledger
- **F2468** [P8] Add a symlink-escape test for static file servers with a short usage note in CONTRIBUTING.md
- **F2469** [P8] Add a symlink-escape test for static file servers and make failures actionable with file and line detail
- **F2470** [P8] Add a symlink-escape test for static file servers and keep it runnable offline without extra packages
- **F2471** [P8] Add a JSON body-size guard test to scripts/ and wire it into make check
- **F2472** [P8] Add a JSON body-size guard test to the release gate with a passing and failing fixture
- **F2473** [P8] Add a JSON body-size guard test as a stdlib-only Python helper with unit tests
- **F2474** [P8] Add a JSON body-size guard test and update the hardening ledger
- **F2475** [P8] Add a JSON body-size guard test with a short usage note in CONTRIBUTING.md
- **F2476** [P8] Add a JSON body-size guard test and make failures actionable with file and line detail
- **F2477** [P8] Add a JSON body-size guard test and keep it runnable offline without extra packages
- **F2478** [P8] Add an Origin and Host check test for POST endpoints to scripts/ and wire it into make check
- **F2479** [P8] Add an Origin and Host check test for POST endpoints to the release gate with a passing and failing fixture
- **F2480** [P8] Add an Origin and Host check test for POST endpoints as a stdlib-only Python helper with unit tests
- **F2481** [P8] Add an Origin and Host check test for POST endpoints and update the hardening ledger
- **F2482** [P8] Add an Origin and Host check test for POST endpoints with a short usage note in CONTRIBUTING.md
- **F2483** [P8] Add an Origin and Host check test for POST endpoints and make failures actionable with file and line detail
- **F2484** [P8] Add an Origin and Host check test for POST endpoints and keep it runnable offline without extra packages
- **F2485** [P8] Add a Content-Security-Policy header regression test to scripts/ and wire it into make check
- **F2486** [P8] Add a Content-Security-Policy header regression test to the release gate with a passing and failing fixture
- **F2487** [P8] Add a Content-Security-Policy header regression test as a stdlib-only Python helper with unit tests
- **F2488** [P8] Add a Content-Security-Policy header regression test and update the hardening ledger
- **F2489** [P8] Add a Content-Security-Policy header regression test with a short usage note in CONTRIBUTING.md
- **F2490** [P8] Add a Content-Security-Policy header regression test and make failures actionable with file and line detail
- **F2491** [P8] Add a Content-Security-Policy header regression test and keep it runnable offline without extra packages
- **F2492** [P8] Add a rate-limit test for loopback endpoints to scripts/ and wire it into make check
- **F2493** [P8] Add a rate-limit test for loopback endpoints to the release gate with a passing and failing fixture
- **F2494** [P8] Add a rate-limit test for loopback endpoints as a stdlib-only Python helper with unit tests
- **F2495** [P8] Add a rate-limit test for loopback endpoints and update the hardening ledger
- **F2496** [P8] Add a rate-limit test for loopback endpoints with a short usage note in CONTRIBUTING.md
- **F2497** [P8] Add a rate-limit test for loopback endpoints and make failures actionable with file and line detail
- **F2498** [P8] Add a rate-limit test for loopback endpoints and keep it runnable offline without extra packages
- **F2499** [P8] Add a token optional-auth design check to scripts/ and wire it into make check
- **F2500** [P8] Add a token optional-auth design check to the release gate with a passing and failing fixture
- **F2501** [P8] Add a token optional-auth design check as a stdlib-only Python helper with unit tests
- **F2502** [P8] Add a token optional-auth design check and update the hardening ledger
- **F2503** [P8] Add a token optional-auth design check with a short usage note in CONTRIBUTING.md
- **F2504** [P8] Add a token optional-auth design check and make failures actionable with file and line detail
- **F2505** [P8] Add a token optional-auth design check and keep it runnable offline without extra packages
- **F2506** [P8] Add a state-directory permission test to scripts/ and wire it into make check
- **F2507** [P8] Add a state-directory permission test to the release gate with a passing and failing fixture
- **F2508** [P8] Add a state-directory permission test as a stdlib-only Python helper with unit tests
- **F2509** [P8] Add a state-directory permission test and update the hardening ledger
- **F2510** [P8] Add a state-directory permission test with a short usage note in CONTRIBUTING.md
- **F2511** [P8] Add a state-directory permission test and make failures actionable with file and line detail
- **F2512** [P8] Add a state-directory permission test and keep it runnable offline without extra packages
- **F2513** [P8] Add a lockfile for the Node math harness invocation to scripts/ and wire it into make check
- **F2514** [P8] Add a lockfile for the Node math harness invocation to the release gate with a passing and failing fixture
- **F2515** [P8] Add a lockfile for the Node math harness invocation as a stdlib-only Python helper with unit tests
- **F2516** [P8] Add a lockfile for the Node math harness invocation and update the hardening ledger
- **F2517** [P8] Add a lockfile for the Node math harness invocation with a short usage note in CONTRIBUTING.md
- **F2518** [P8] Add a lockfile for the Node math harness invocation and make failures actionable with file and line detail
- **F2519** [P8] Add a lockfile for the Node math harness invocation and keep it runnable offline without extra packages
- **F2520** [P8] Add a Node path discovery check without shell interpolation to scripts/ and wire it into make check
- **F2521** [P8] Add a Node path discovery check without shell interpolation to the release gate with a passing and failing fixture
- **F2522** [P8] Add a Node path discovery check without shell interpolation as a stdlib-only Python helper with unit tests
- **F2523** [P8] Add a Node path discovery check without shell interpolation and update the hardening ledger
- **F2524** [P8] Add a Node path discovery check without shell interpolation with a short usage note in CONTRIBUTING.md
- **F2525** [P8] Add a Node path discovery check without shell interpolation and make failures actionable with file and line detail
- **F2526** [P8] Add a Node path discovery check without shell interpolation and keep it runnable offline without extra packages
- **F2527** [P8] Add a dependency-free import audit to scripts/ and wire it into make check
- **F2528** [P8] Add a dependency-free import audit to the release gate with a passing and failing fixture
- **F2529** [P8] Add a dependency-free import audit as a stdlib-only Python helper with unit tests
- **F2530** [P8] Add a dependency-free import audit and update the hardening ledger
- **F2531** [P8] Add a dependency-free import audit with a short usage note in CONTRIBUTING.md
- **F2532** [P8] Add a dependency-free import audit and make failures actionable with file and line detail
- **F2533** [P8] Add a dependency-free import audit and keep it runnable offline without extra packages
- **F2534** [P8] Add a third-party licence inventory update to scripts/ and wire it into make check
- **F2535** [P8] Add a third-party licence inventory update to the release gate with a passing and failing fixture
- **F2536** [P8] Add a third-party licence inventory update as a stdlib-only Python helper with unit tests
- **F2537** [P8] Add a third-party licence inventory update and update the hardening ledger
- **F2538** [P8] Add a third-party licence inventory update with a short usage note in CONTRIBUTING.md
- **F2539** [P8] Add a third-party licence inventory update and make failures actionable with file and line detail
- **F2540** [P8] Add a third-party licence inventory update and keep it runnable offline without extra packages
- **F2541** [P8] Add a provenance hash check for converted assets to scripts/ and wire it into make check
- **F2542** [P8] Add a provenance hash check for converted assets to the release gate with a passing and failing fixture
- **F2543** [P8] Add a provenance hash check for converted assets as a stdlib-only Python helper with unit tests
- **F2544** [P8] Add a provenance hash check for converted assets and update the hardening ledger
- **F2545** [P8] Add a provenance hash check for converted assets with a short usage note in CONTRIBUTING.md
- **F2546** [P8] Add a provenance hash check for converted assets and make failures actionable with file and line detail
- **F2547** [P8] Add a provenance hash check for converted assets and keep it runnable offline without extra packages
- **F2548** [P8] Add a .gitignore rule for StitchRIP archives and manifests to scripts/ and wire it into make check
- **F2549** [P8] Add a .gitignore rule for StitchRIP archives and manifests to the release gate with a passing and failing fixture
- **F2550** [P8] Add a .gitignore rule for StitchRIP archives and manifests as a stdlib-only Python helper with unit tests
- **F2551** [P8] Add a .gitignore rule for StitchRIP archives and manifests and update the hardening ledger
- **F2552** [P8] Add a .gitignore rule for StitchRIP archives and manifests with a short usage note in CONTRIBUTING.md
- **F2553** [P8] Add a .gitignore rule for StitchRIP archives and manifests and make failures actionable with file and line detail
- **F2554** [P8] Add a .gitignore rule for StitchRIP archives and manifests and keep it runnable offline without extra packages
- **F2555** [P8] Add a pre-commit hook that blocks archive files to scripts/ and wire it into make check
- **F2556** [P8] Add a pre-commit hook that blocks archive files to the release gate with a passing and failing fixture
- **F2557** [P8] Add a pre-commit hook that blocks archive files as a stdlib-only Python helper with unit tests
- **F2558** [P8] Add a pre-commit hook that blocks archive files and update the hardening ledger
- **F2559** [P8] Add a pre-commit hook that blocks archive files with a short usage note in CONTRIBUTING.md
- **F2560** [P8] Add a pre-commit hook that blocks archive files and make failures actionable with file and line detail
- **F2561** [P8] Add a pre-commit hook that blocks archive files and keep it runnable offline without extra packages
- **F2562** [P8] Add a tracked-file size budget check to scripts/ and wire it into make check
- **F2563** [P8] Add a tracked-file size budget check to the release gate with a passing and failing fixture
- **F2564** [P8] Add a tracked-file size budget check as a stdlib-only Python helper with unit tests
- **F2565** [P8] Add a tracked-file size budget check and update the hardening ledger
- **F2566** [P8] Add a tracked-file size budget check with a short usage note in CONTRIBUTING.md
- **F2567** [P8] Add a tracked-file size budget check and make failures actionable with file and line detail
- **F2568** [P8] Add a tracked-file size budget check and keep it runnable offline without extra packages
- **F2569** [P8] Add a duplicate test-count source check to scripts/ and wire it into make check
- **F2570** [P8] Add a duplicate test-count source check to the release gate with a passing and failing fixture
- **F2571** [P8] Add a duplicate test-count source check as a stdlib-only Python helper with unit tests
- **F2572** [P8] Add a duplicate test-count source check and update the hardening ledger
- **F2573** [P8] Add a duplicate test-count source check with a short usage note in CONTRIBUTING.md
- **F2574** [P8] Add a duplicate test-count source check and make failures actionable with file and line detail
- **F2575** [P8] Add a duplicate test-count source check and keep it runnable offline without extra packages
- **F2576** [P8] Add a docs link check in strict mode to scripts/ and wire it into make check
- **F2577** [P8] Add a docs link check in strict mode to the release gate with a passing and failing fixture
- **F2578** [P8] Add a docs link check in strict mode as a stdlib-only Python helper with unit tests
- **F2579** [P8] Add a docs link check in strict mode and update the hardening ledger
- **F2580** [P8] Add a docs link check in strict mode with a short usage note in CONTRIBUTING.md
- **F2581** [P8] Add a docs link check in strict mode and make failures actionable with file and line detail
- **F2582** [P8] Add a docs link check in strict mode and keep it runnable offline without extra packages
- **F2583** [P8] Add a script shebang and executable-bit check to scripts/ and wire it into make check
- **F2584** [P8] Add a script shebang and executable-bit check to the release gate with a passing and failing fixture
- **F2585** [P8] Add a script shebang and executable-bit check as a stdlib-only Python helper with unit tests
- **F2586** [P8] Add a script shebang and executable-bit check and update the hardening ledger
- **F2587** [P8] Add a script shebang and executable-bit check with a short usage note in CONTRIBUTING.md
- **F2588** [P8] Add a script shebang and executable-bit check and make failures actionable with file and line detail
- **F2589** [P8] Add a script shebang and executable-bit check and keep it runnable offline without extra packages
- **F2590** [P8] Add a Windows-safe newline check for JSON fixtures to scripts/ and wire it into make check
- **F2591** [P8] Add a Windows-safe newline check for JSON fixtures to the release gate with a passing and failing fixture
- **F2592** [P8] Add a Windows-safe newline check for JSON fixtures as a stdlib-only Python helper with unit tests
- **F2593** [P8] Add a Windows-safe newline check for JSON fixtures and update the hardening ledger
- **F2594** [P8] Add a Windows-safe newline check for JSON fixtures with a short usage note in CONTRIBUTING.md
- **F2595** [P8] Add a Windows-safe newline check for JSON fixtures and make failures actionable with file and line detail
- **F2596** [P8] Add a Windows-safe newline check for JSON fixtures and keep it runnable offline without extra packages
- **F2597** [P8] Add a UTF-8 encoding guard for Python file reads to scripts/ and wire it into make check
- **F2598** [P8] Add a UTF-8 encoding guard for Python file reads to the release gate with a passing and failing fixture
- **F2599** [P8] Add a UTF-8 encoding guard for Python file reads as a stdlib-only Python helper with unit tests
- **F2600** [P8] Add a UTF-8 encoding guard for Python file reads and update the hardening ledger
- **F2601** [P8] Add a UTF-8 encoding guard for Python file reads with a short usage note in CONTRIBUTING.md
- **F2602** [P8] Add a UTF-8 encoding guard for Python file reads and make failures actionable with file and line detail
- **F2603** [P8] Add a UTF-8 encoding guard for Python file reads and keep it runnable offline without extra packages
- **F2604** [P8] Add an atomic-write helper for RPG saves to scripts/ and wire it into make check
- **F2605** [P8] Add an atomic-write helper for RPG saves to the release gate with a passing and failing fixture
- **F2606** [P8] Add an atomic-write helper for RPG saves as a stdlib-only Python helper with unit tests
- **F2607** [P8] Add an atomic-write helper for RPG saves and update the hardening ledger
- **F2608** [P8] Add an atomic-write helper for RPG saves with a short usage note in CONTRIBUTING.md
- **F2609** [P8] Add an atomic-write helper for RPG saves and make failures actionable with file and line detail
- **F2610** [P8] Add an atomic-write helper for RPG saves and keep it runnable offline without extra packages
- **F2611** [P8] Add a backup-before-migrate helper for save files to scripts/ and wire it into make check
- **F2612** [P8] Add a backup-before-migrate helper for save files to the release gate with a passing and failing fixture
- **F2613** [P8] Add a backup-before-migrate helper for save files as a stdlib-only Python helper with unit tests
- **F2614** [P8] Add a backup-before-migrate helper for save files and update the hardening ledger
- **F2615** [P8] Add a backup-before-migrate helper for save files with a short usage note in CONTRIBUTING.md
- **F2616** [P8] Add a backup-before-migrate helper for save files and make failures actionable with file and line detail
- **F2617** [P8] Add a backup-before-migrate helper for save files and keep it runnable offline without extra packages
- **F2618** [P8] Add a crash-safe JSONL append test for persona memory to scripts/ and wire it into make check
- **F2619** [P8] Add a crash-safe JSONL append test for persona memory to the release gate with a passing and failing fixture
- **F2620** [P8] Add a crash-safe JSONL append test for persona memory as a stdlib-only Python helper with unit tests
- **F2621** [P8] Add a crash-safe JSONL append test for persona memory and update the hardening ledger
- **F2622** [P8] Add a crash-safe JSONL append test for persona memory with a short usage note in CONTRIBUTING.md
- **F2623** [P8] Add a crash-safe JSONL append test for persona memory and make failures actionable with file and line detail
- **F2624** [P8] Add a crash-safe JSONL append test for persona memory and keep it runnable offline without extra packages
- **F2625** [P8] Add a request-ID correlation log test to scripts/ and wire it into make check
- **F2626** [P8] Add a request-ID correlation log test to the release gate with a passing and failing fixture
- **F2627** [P8] Add a request-ID correlation log test as a stdlib-only Python helper with unit tests
- **F2628** [P8] Add a request-ID correlation log test and update the hardening ledger
- **F2629** [P8] Add a request-ID correlation log test with a short usage note in CONTRIBUTING.md
- **F2630** [P8] Add a request-ID correlation log test and make failures actionable with file and line detail
- **F2631** [P8] Add a request-ID correlation log test and keep it runnable offline without extra packages
- **F2632** [P8] Add a structured error type hierarchy check to scripts/ and wire it into make check
- **F2633** [P8] Add a structured error type hierarchy check to the release gate with a passing and failing fixture
- **F2634** [P8] Add a structured error type hierarchy check as a stdlib-only Python helper with unit tests
- **F2635** [P8] Add a structured error type hierarchy check and update the hardening ledger
- **F2636** [P8] Add a structured error type hierarchy check with a short usage note in CONTRIBUTING.md
- **F2637** [P8] Add a structured error type hierarchy check and make failures actionable with file and line detail
- **F2638** [P8] Add a structured error type hierarchy check and keep it runnable offline without extra packages
- **F2639** [P8] Add a no-broad-except lint rule in server handlers to scripts/ and wire it into make check
- **F2640** [P8] Add a no-broad-except lint rule in server handlers to the release gate with a passing and failing fixture
- **F2641** [P8] Add a no-broad-except lint rule in server handlers as a stdlib-only Python helper with unit tests
- **F2642** [P8] Add a no-broad-except lint rule in server handlers and update the hardening ledger
- **F2643** [P8] Add a no-broad-except lint rule in server handlers with a short usage note in CONTRIBUTING.md
- **F2644** [P8] Add a no-broad-except lint rule in server handlers and make failures actionable with file and line detail
- **F2645** [P8] Add a no-broad-except lint rule in server handlers and keep it runnable offline without extra packages
- **F2646** [P8] Add a test that no response leaks stack traces to scripts/ and wire it into make check
- **F2647** [P8] Add a test that no response leaks stack traces to the release gate with a passing and failing fixture
- **F2648** [P8] Add a test that no response leaks stack traces as a stdlib-only Python helper with unit tests
- **F2649** [P8] Add a test that no response leaks stack traces and update the hardening ledger
- **F2650** [P8] Add a test that no response leaks stack traces with a short usage note in CONTRIBUTING.md
- **F2651** [P8] Add a test that no response leaks stack traces and make failures actionable with file and line detail
- **F2652** [P8] Add a test that no response leaks stack traces and keep it runnable offline without extra packages
- **F2653** [P8] Add a check that no innerHTML call exists in the web client to scripts/ and wire it into make check
- **F2654** [P8] Add a check that no innerHTML call exists in the web client to the release gate with a passing and failing fixture
- **F2655** [P8] Add a check that no innerHTML call exists in the web client as a stdlib-only Python helper with unit tests
- **F2656** [P8] Add a check that no innerHTML call exists in the web client and update the hardening ledger
- **F2657** [P8] Add a check that no innerHTML call exists in the web client with a short usage note in CONTRIBUTING.md
- **F2658** [P8] Add a check that no innerHTML call exists in the web client and make failures actionable with file and line detail
- **F2659** [P8] Add a check that no innerHTML call exists in the web client and keep it runnable offline without extra packages
- **F2660** [P8] Add a check that every API route has a negative test to scripts/ and wire it into make check
- **F2661** [P8] Add a check that every API route has a negative test to the release gate with a passing and failing fixture
- **F2662** [P8] Add a check that every API route has a negative test as a stdlib-only Python helper with unit tests
- **F2663** [P8] Add a check that every API route has a negative test and update the hardening ledger
- **F2664** [P8] Add a check that every API route has a negative test with a short usage note in CONTRIBUTING.md
- **F2665** [P8] Add a check that every API route has a negative test and make failures actionable with file and line detail
- **F2666** [P8] Add a check that every API route has a negative test and keep it runnable offline without extra packages
- **F2667** [P8] Add a check that every Makefile target is documented in help to scripts/ and wire it into make check
- **F2668** [P8] Add a check that every Makefile target is documented in help to the release gate with a passing and failing fixture
- **F2669** [P8] Add a check that every Makefile target is documented in help as a stdlib-only Python helper with unit tests
- **F2670** [P8] Add a check that every Makefile target is documented in help and update the hardening ledger
- **F2671** [P8] Add a check that every Makefile target is documented in help with a short usage note in CONTRIBUTING.md
- **F2672** [P8] Add a check that every Makefile target is documented in help and make failures actionable with file and line detail
- **F2673** [P8] Add a check that every Makefile target is documented in help and keep it runnable offline without extra packages
- **F2674** [P8] Add a CI matrix parity check for Python 3.11 and 3.12 to scripts/ and wire it into make check
- **F2675** [P8] Add a CI matrix parity check for Python 3.11 and 3.12 to the release gate with a passing and failing fixture
- **F2676** [P8] Add a CI matrix parity check for Python 3.11 and 3.12 as a stdlib-only Python helper with unit tests
- **F2677** [P8] Add a CI matrix parity check for Python 3.11 and 3.12 and update the hardening ledger
- **F2678** [P8] Add a CI matrix parity check for Python 3.11 and 3.12 with a short usage note in CONTRIBUTING.md
- **F2679** [P8] Add a CI matrix parity check for Python 3.11 and 3.12 and make failures actionable with file and line detail
- **F2680** [P8] Add a CI matrix parity check for Python 3.11 and 3.12 and keep it runnable offline without extra packages
- **F2681** [P8] Add a workflow YAML lint gate to scripts/ and wire it into make check
- **F2682** [P8] Add a workflow YAML lint gate to the release gate with a passing and failing fixture
- **F2683** [P8] Add a workflow YAML lint gate as a stdlib-only Python helper with unit tests
- **F2684** [P8] Add a workflow YAML lint gate and update the hardening ledger
- **F2685** [P8] Add a workflow YAML lint gate with a short usage note in CONTRIBUTING.md
- **F2686** [P8] Add a workflow YAML lint gate and make failures actionable with file and line detail
- **F2687** [P8] Add a workflow YAML lint gate and keep it runnable offline without extra packages
- **F2688** [P8] Add a clean-clone release-gate smoke test to scripts/ and wire it into make check
- **F2689** [P8] Add a clean-clone release-gate smoke test to the release gate with a passing and failing fixture
- **F2690** [P8] Add a clean-clone release-gate smoke test as a stdlib-only Python helper with unit tests
- **F2691** [P8] Add a clean-clone release-gate smoke test and update the hardening ledger
- **F2692** [P8] Add a clean-clone release-gate smoke test with a short usage note in CONTRIBUTING.md
- **F2693** [P8] Add a clean-clone release-gate smoke test and make failures actionable with file and line detail
- **F2694** [P8] Add a clean-clone release-gate smoke test and keep it runnable offline without extra packages
- **F2695** [P8] Add an environment variable allowlist check to scripts/ and wire it into make check
- **F2696** [P8] Add an environment variable allowlist check to the release gate with a passing and failing fixture
- **F2697** [P8] Add an environment variable allowlist check as a stdlib-only Python helper with unit tests
- **F2698** [P8] Add an environment variable allowlist check and update the hardening ledger
- **F2699** [P8] Add an environment variable allowlist check with a short usage note in CONTRIBUTING.md
- **F2700** [P8] Add an environment variable allowlist check and make failures actionable with file and line detail

### 10.12 Version Docs CI Release - 300 items (P1-P2)

- **F2701** [P1-P2] Add a root VERSION.json registry with one entry per product and cover it with a failing-first fixture
- **F2702** [P1-P2] Add a root VERSION.json registry with one entry per product to the version and release tooling
- **F2703** [P1-P2] Add a root VERSION.json registry with one entry per product to the docs and CI checks
- **F2704** [P1-P2] Add a root VERSION.json registry with one entry per product with a clear owner and exit evidence
- **F2705** [P1-P2] Add a root VERSION.json registry with one entry per product and update README or CONTRIBUTING.md
- **F2706** [P1-P2] Add a root VERSION.json registry with one entry per product without rewriting frozen snapshots
- **F2707** [P1-P2] Add a root VERSION.json registry with one entry per product with a dry-run mode
- **F2708** [P1-P2] Add a single version-resolution helper shared by scripts and packages and cover it with a failing-first fixture
- **F2709** [P1-P2] Add a single version-resolution helper shared by scripts and packages to the version and release tooling
- **F2710** [P1-P2] Add a single version-resolution helper shared by scripts and packages to the docs and CI checks
- **F2711** [P1-P2] Add a single version-resolution helper shared by scripts and packages with a clear owner and exit evidence
- **F2712** [P1-P2] Add a single version-resolution helper shared by scripts and packages and update README or CONTRIBUTING.md
- **F2713** [P1-P2] Add a single version-resolution helper shared by scripts and packages without rewriting frozen snapshots
- **F2714** [P1-P2] Add a single version-resolution helper shared by scripts and packages with a dry-run mode
- **F2715** [P1-P2] Add a parity check between VERSION files and pyproject.toml and cover it with a failing-first fixture
- **F2716** [P1-P2] Add a parity check between VERSION files and pyproject.toml to the version and release tooling
- **F2717** [P1-P2] Add a parity check between VERSION files and pyproject.toml to the docs and CI checks
- **F2718** [P1-P2] Add a parity check between VERSION files and pyproject.toml with a clear owner and exit evidence
- **F2719** [P1-P2] Add a parity check between VERSION files and pyproject.toml and update README or CONTRIBUTING.md
- **F2720** [P1-P2] Add a parity check between VERSION files and pyproject.toml without rewriting frozen snapshots
- **F2721** [P1-P2] Add a parity check between VERSION files and pyproject.toml with a dry-run mode
- **F2722** [P1-P2] Add a check that QAZ Store and QAZ-GEMSTONE do not reuse the same version by accident and cover it with a failing-first fixture
- **F2723** [P1-P2] Add a check that QAZ Store and QAZ-GEMSTONE do not reuse the same version by accident to the version and release tooling
- **F2724** [P1-P2] Add a check that QAZ Store and QAZ-GEMSTONE do not reuse the same version by accident to the docs and CI checks
- **F2725** [P1-P2] Add a check that QAZ Store and QAZ-GEMSTONE do not reuse the same version by accident with a clear owner and exit evidence
- **F2726** [P1-P2] Add a check that QAZ Store and QAZ-GEMSTONE do not reuse the same version by accident and update README or CONTRIBUTING.md
- **F2727** [P1-P2] Add a check that QAZ Store and QAZ-GEMSTONE do not reuse the same version by accident without rewriting frozen snapshots
- **F2728** [P1-P2] Add a check that QAZ Store and QAZ-GEMSTONE do not reuse the same version by accident with a dry-run mode
- **F2729** [P1-P2] Add a semantic versioning policy note for each product and cover it with a failing-first fixture
- **F2730** [P1-P2] Add a semantic versioning policy note for each product to the version and release tooling
- **F2731** [P1-P2] Add a semantic versioning policy note for each product to the docs and CI checks
- **F2732** [P1-P2] Add a semantic versioning policy note for each product with a clear owner and exit evidence
- **F2733** [P1-P2] Add a semantic versioning policy note for each product and update README or CONTRIBUTING.md
- **F2734** [P1-P2] Add a semantic versioning policy note for each product without rewriting frozen snapshots
- **F2735** [P1-P2] Add a semantic versioning policy note for each product with a dry-run mode
- **F2736** [P1-P2] Add a versionCode derivation rule for Android builds and cover it with a failing-first fixture
- **F2737** [P1-P2] Add a versionCode derivation rule for Android builds to the version and release tooling
- **F2738** [P1-P2] Add a versionCode derivation rule for Android builds to the docs and CI checks
- **F2739** [P1-P2] Add a versionCode derivation rule for Android builds with a clear owner and exit evidence
- **F2740** [P1-P2] Add a versionCode derivation rule for Android builds and update README or CONTRIBUTING.md
- **F2741** [P1-P2] Add a versionCode derivation rule for Android builds without rewriting frozen snapshots
- **F2742** [P1-P2] Add a versionCode derivation rule for Android builds with a dry-run mode
- **F2743** [P1-P2] Add a versionName tag convention for releases and cover it with a failing-first fixture
- **F2744** [P1-P2] Add a versionName tag convention for releases to the version and release tooling
- **F2745** [P1-P2] Add a versionName tag convention for releases to the docs and CI checks
- **F2746** [P1-P2] Add a versionName tag convention for releases with a clear owner and exit evidence
- **F2747** [P1-P2] Add a versionName tag convention for releases and update README or CONTRIBUTING.md
- **F2748** [P1-P2] Add a versionName tag convention for releases without rewriting frozen snapshots
- **F2749** [P1-P2] Add a versionName tag convention for releases with a dry-run mode
- **F2750** [P1-P2] Add a frozen-snapshot immutability check and cover it with a failing-first fixture
- **F2751** [P1-P2] Add a frozen-snapshot immutability check to the version and release tooling
- **F2752** [P1-P2] Add a frozen-snapshot immutability check to the docs and CI checks
- **F2753** [P1-P2] Add a frozen-snapshot immutability check with a clear owner and exit evidence
- **F2754** [P1-P2] Add a frozen-snapshot immutability check and update README or CONTRIBUTING.md
- **F2755** [P1-P2] Add a frozen-snapshot immutability check without rewriting frozen snapshots
- **F2756** [P1-P2] Add a frozen-snapshot immutability check with a dry-run mode
- **F2757** [P1-P2] Add a split-repo mirror drift report and cover it with a failing-first fixture
- **F2758** [P1-P2] Add a split-repo mirror drift report to the version and release tooling
- **F2759** [P1-P2] Add a split-repo mirror drift report to the docs and CI checks
- **F2760** [P1-P2] Add a split-repo mirror drift report with a clear owner and exit evidence
- **F2761** [P1-P2] Add a split-repo mirror drift report and update README or CONTRIBUTING.md
- **F2762** [P1-P2] Add a split-repo mirror drift report without rewriting frozen snapshots
- **F2763** [P1-P2] Add a split-repo mirror drift report with a dry-run mode
- **F2764** [P1-P2] Add an android_host versionName and versionCode field and cover it with a failing-first fixture
- **F2765** [P1-P2] Add an android_host versionName and versionCode field to the version and release tooling
- **F2766** [P1-P2] Add an android_host versionName and versionCode field to the docs and CI checks
- **F2767** [P1-P2] Add an android_host versionName and versionCode field with a clear owner and exit evidence
- **F2768** [P1-P2] Add an android_host versionName and versionCode field and update README or CONTRIBUTING.md
- **F2769** [P1-P2] Add an android_host versionName and versionCode field without rewriting frozen snapshots
- **F2770** [P1-P2] Add an android_host versionName and versionCode field with a dry-run mode
- **F2771** [P1-P2] Add a pyproject package list that includes apps and qaz_app and cover it with a failing-first fixture
- **F2772** [P1-P2] Add a pyproject package list that includes apps and qaz_app to the version and release tooling
- **F2773** [P1-P2] Add a pyproject package list that includes apps and qaz_app to the docs and CI checks
- **F2774** [P1-P2] Add a pyproject package list that includes apps and qaz_app with a clear owner and exit evidence
- **F2775** [P1-P2] Add a pyproject package list that includes apps and qaz_app and update README or CONTRIBUTING.md
- **F2776** [P1-P2] Add a pyproject package list that includes apps and qaz_app without rewriting frozen snapshots
- **F2777** [P1-P2] Add a pyproject package list that includes apps and qaz_app with a dry-run mode
- **F2778** [P1-P2] Add a console-script entry point for the QAZ Store and cover it with a failing-first fixture
- **F2779** [P1-P2] Add a console-script entry point for the QAZ Store to the version and release tooling
- **F2780** [P1-P2] Add a console-script entry point for the QAZ Store to the docs and CI checks
- **F2781** [P1-P2] Add a console-script entry point for the QAZ Store with a clear owner and exit evidence
- **F2782** [P1-P2] Add a console-script entry point for the QAZ Store and update README or CONTRIBUTING.md
- **F2783** [P1-P2] Add a console-script entry point for the QAZ Store without rewriting frozen snapshots
- **F2784** [P1-P2] Add a console-script entry point for the QAZ Store with a dry-run mode
- **F2785** [P1-P2] Add a package-data rule for qaz_app/web assets and cover it with a failing-first fixture
- **F2786** [P1-P2] Add a package-data rule for qaz_app/web assets to the version and release tooling
- **F2787** [P1-P2] Add a package-data rule for qaz_app/web assets to the docs and CI checks
- **F2788** [P1-P2] Add a package-data rule for qaz_app/web assets with a clear owner and exit evidence
- **F2789** [P1-P2] Add a package-data rule for qaz_app/web assets and update README or CONTRIBUTING.md
- **F2790** [P1-P2] Add a package-data rule for qaz_app/web assets without rewriting frozen snapshots
- **F2791** [P1-P2] Add a package-data rule for qaz_app/web assets with a dry-run mode
- **F2792** [P1-P2] Add a package-data rule for applications JSON files and cover it with a failing-first fixture
- **F2793** [P1-P2] Add a package-data rule for applications JSON files to the version and release tooling
- **F2794** [P1-P2] Add a package-data rule for applications JSON files to the docs and CI checks
- **F2795** [P1-P2] Add a package-data rule for applications JSON files with a clear owner and exit evidence
- **F2796** [P1-P2] Add a package-data rule for applications JSON files and update README or CONTRIBUTING.md
- **F2797** [P1-P2] Add a package-data rule for applications JSON files without rewriting frozen snapshots
- **F2798** [P1-P2] Add a package-data rule for applications JSON files with a dry-run mode
- **F2799** [P1-P2] Add a generated version command output golden test and cover it with a failing-first fixture
- **F2800** [P1-P2] Add a generated version command output golden test to the version and release tooling
- **F2801** [P1-P2] Add a generated version command output golden test to the docs and CI checks
- **F2802** [P1-P2] Add a generated version command output golden test with a clear owner and exit evidence
- **F2803** [P1-P2] Add a generated version command output golden test and update README or CONTRIBUTING.md
- **F2804** [P1-P2] Add a generated version command output golden test without rewriting frozen snapshots
- **F2805** [P1-P2] Add a generated version command output golden test with a dry-run mode
- **F2806** [P1-P2] Add a docs rebuild after every tracked-file change and cover it with a failing-first fixture
- **F2807** [P1-P2] Add a docs rebuild after every tracked-file change to the version and release tooling
- **F2808** [P1-P2] Add a docs rebuild after every tracked-file change to the docs and CI checks
- **F2809** [P1-P2] Add a docs rebuild after every tracked-file change with a clear owner and exit evidence
- **F2810** [P1-P2] Add a docs rebuild after every tracked-file change and update README or CONTRIBUTING.md
- **F2811** [P1-P2] Add a docs rebuild after every tracked-file change without rewriting frozen snapshots
- **F2812** [P1-P2] Add a docs rebuild after every tracked-file change with a dry-run mode
- **F2813** [P1-P2] Add a docs-check-strict clean-index fixture and cover it with a failing-first fixture
- **F2814** [P1-P2] Add a docs-check-strict clean-index fixture to the version and release tooling
- **F2815** [P1-P2] Add a docs-check-strict clean-index fixture to the docs and CI checks
- **F2816** [P1-P2] Add a docs-check-strict clean-index fixture with a clear owner and exit evidence
- **F2817** [P1-P2] Add a docs-check-strict clean-index fixture and update README or CONTRIBUTING.md
- **F2818** [P1-P2] Add a docs-check-strict clean-index fixture without rewriting frozen snapshots
- **F2819** [P1-P2] Add a docs-check-strict clean-index fixture with a dry-run mode
- **F2820** [P1-P2] Add a docs test-count single source in check_estate and cover it with a failing-first fixture
- **F2821** [P1-P2] Add a docs test-count single source in check_estate to the version and release tooling
- **F2822** [P1-P2] Add a docs test-count single source in check_estate to the docs and CI checks
- **F2823** [P1-P2] Add a docs test-count single source in check_estate with a clear owner and exit evidence
- **F2824** [P1-P2] Add a docs test-count single source in check_estate and update README or CONTRIBUTING.md
- **F2825** [P1-P2] Add a docs test-count single source in check_estate without rewriting frozen snapshots
- **F2826** [P1-P2] Add a docs test-count single source in check_estate with a dry-run mode
- **F2827** [P1-P2] Add a recount_estate derived test count and cover it with a failing-first fixture
- **F2828** [P1-P2] Add a recount_estate derived test count to the version and release tooling
- **F2829** [P1-P2] Add a recount_estate derived test count to the docs and CI checks
- **F2830** [P1-P2] Add a recount_estate derived test count with a clear owner and exit evidence
- **F2831** [P1-P2] Add a recount_estate derived test count and update README or CONTRIBUTING.md
- **F2832** [P1-P2] Add a recount_estate derived test count without rewriting frozen snapshots
- **F2833** [P1-P2] Add a recount_estate derived test count with a dry-run mode
- **F2834** [P1-P2] Add a change-log order check in check_estate and cover it with a failing-first fixture
- **F2835** [P1-P2] Add a change-log order check in check_estate to the version and release tooling
- **F2836** [P1-P2] Add a change-log order check in check_estate to the docs and CI checks
- **F2837** [P1-P2] Add a change-log order check in check_estate with a clear owner and exit evidence
- **F2838** [P1-P2] Add a change-log order check in check_estate and update README or CONTRIBUTING.md
- **F2839** [P1-P2] Add a change-log order check in check_estate without rewriting frozen snapshots
- **F2840** [P1-P2] Add a change-log order check in check_estate with a dry-run mode
- **F2841** [P1-P2] Add a masterplan version header sync check and cover it with a failing-first fixture
- **F2842** [P1-P2] Add a masterplan version header sync check to the version and release tooling
- **F2843** [P1-P2] Add a masterplan version header sync check to the docs and CI checks
- **F2844** [P1-P2] Add a masterplan version header sync check with a clear owner and exit evidence
- **F2845** [P1-P2] Add a masterplan version header sync check and update README or CONTRIBUTING.md
- **F2846** [P1-P2] Add a masterplan version header sync check without rewriting frozen snapshots
- **F2847** [P1-P2] Add a masterplan version header sync check with a dry-run mode
- **F2848** [P1-P2] Add a README measured-count update script and cover it with a failing-first fixture
- **F2849** [P1-P2] Add a README measured-count update script to the version and release tooling
- **F2850** [P1-P2] Add a README measured-count update script to the docs and CI checks
- **F2851** [P1-P2] Add a README measured-count update script with a clear owner and exit evidence
- **F2852** [P1-P2] Add a README measured-count update script and update README or CONTRIBUTING.md
- **F2853** [P1-P2] Add a README measured-count update script without rewriting frozen snapshots
- **F2854** [P1-P2] Add a README measured-count update script with a dry-run mode
- **F2855** [P1-P2] Add a stale 580-item backlog string check and cover it with a failing-first fixture
- **F2856** [P1-P2] Add a stale 580-item backlog string check to the version and release tooling
- **F2857** [P1-P2] Add a stale 580-item backlog string check to the docs and CI checks
- **F2858** [P1-P2] Add a stale 580-item backlog string check with a clear owner and exit evidence
- **F2859** [P1-P2] Add a stale 580-item backlog string check and update README or CONTRIBUTING.md
- **F2860** [P1-P2] Add a stale 580-item backlog string check without rewriting frozen snapshots
- **F2861** [P1-P2] Add a stale 580-item backlog string check with a dry-run mode
- **F2862** [P1-P2] Add a stale Plasma and Hyprland recommendation check and cover it with a failing-first fixture
- **F2863** [P1-P2] Add a stale Plasma and Hyprland recommendation check to the version and release tooling
- **F2864** [P1-P2] Add a stale Plasma and Hyprland recommendation check to the docs and CI checks
- **F2865** [P1-P2] Add a stale Plasma and Hyprland recommendation check with a clear owner and exit evidence
- **F2866** [P1-P2] Add a stale Plasma and Hyprland recommendation check and update README or CONTRIBUTING.md
- **F2867** [P1-P2] Add a stale Plasma and Hyprland recommendation check without rewriting frozen snapshots
- **F2868** [P1-P2] Add a stale Plasma and Hyprland recommendation check with a dry-run mode
- **F2869** [P1-P2] Add a CI job for QAZ Store tests and cover it with a failing-first fixture
- **F2870** [P1-P2] Add a CI job for QAZ Store tests to the version and release tooling
- **F2871** [P1-P2] Add a CI job for QAZ Store tests to the docs and CI checks
- **F2872** [P1-P2] Add a CI job for QAZ Store tests with a clear owner and exit evidence
- **F2873** [P1-P2] Add a CI job for QAZ Store tests and update README or CONTRIBUTING.md
- **F2874** [P1-P2] Add a CI job for QAZ Store tests without rewriting frozen snapshots
- **F2875** [P1-P2] Add a CI job for QAZ Store tests with a dry-run mode
- **F2876** [P1-P2] Add a CI job for apps tests and cover it with a failing-first fixture
- **F2877** [P1-P2] Add a CI job for apps tests to the version and release tooling
- **F2878** [P1-P2] Add a CI job for apps tests to the docs and CI checks
- **F2879** [P1-P2] Add a CI job for apps tests with a clear owner and exit evidence
- **F2880** [P1-P2] Add a CI job for apps tests and update README or CONTRIBUTING.md
- **F2881** [P1-P2] Add a CI job for apps tests without rewriting frozen snapshots
- **F2882** [P1-P2] Add a CI job for apps tests with a dry-run mode
- **F2883** [P1-P2] Add a CI job for the docs generated-part check and cover it with a failing-first fixture
- **F2884** [P1-P2] Add a CI job for the docs generated-part check to the version and release tooling
- **F2885** [P1-P2] Add a CI job for the docs generated-part check to the docs and CI checks
- **F2886** [P1-P2] Add a CI job for the docs generated-part check with a clear owner and exit evidence
- **F2887** [P1-P2] Add a CI job for the docs generated-part check and update README or CONTRIBUTING.md
- **F2888** [P1-P2] Add a CI job for the docs generated-part check without rewriting frozen snapshots
- **F2889** [P1-P2] Add a CI job for the docs generated-part check with a dry-run mode
- **F2890** [P1-P2] Add a CI job for scripts/check_estate.py and cover it with a failing-first fixture
- **F2891** [P1-P2] Add a CI job for scripts/check_estate.py to the version and release tooling
- **F2892** [P1-P2] Add a CI job for scripts/check_estate.py to the docs and CI checks
- **F2893** [P1-P2] Add a CI job for scripts/check_estate.py with a clear owner and exit evidence
- **F2894** [P1-P2] Add a CI job for scripts/check_estate.py and update README or CONTRIBUTING.md
- **F2895** [P1-P2] Add a CI job for scripts/check_estate.py without rewriting frozen snapshots
- **F2896** [P1-P2] Add a CI job for scripts/check_estate.py with a dry-run mode
- **F2897** [P1-P2] Add a branch-protection note for required checks and cover it with a failing-first fixture
- **F2898** [P1-P2] Add a branch-protection note for required checks to the version and release tooling
- **F2899** [P1-P2] Add a branch-protection note for required checks to the docs and CI checks
- **F2900** [P1-P2] Add a branch-protection note for required checks with a clear owner and exit evidence
- **F2901** [P1-P2] Add a branch-protection note for required checks and update README or CONTRIBUTING.md
- **F2902** [P1-P2] Add a branch-protection note for required checks without rewriting frozen snapshots
- **F2903** [P1-P2] Add a branch-protection note for required checks with a dry-run mode
- **F2904** [P1-P2] Add a release checklist template with evidence links and cover it with a failing-first fixture
- **F2905** [P1-P2] Add a release checklist template with evidence links to the version and release tooling
- **F2906** [P1-P2] Add a release checklist template with evidence links to the docs and CI checks
- **F2907** [P1-P2] Add a release checklist template with evidence links with a clear owner and exit evidence
- **F2908** [P1-P2] Add a release checklist template with evidence links and update README or CONTRIBUTING.md
- **F2909** [P1-P2] Add a release checklist template with evidence links without rewriting frozen snapshots
- **F2910** [P1-P2] Add a release checklist template with evidence links with a dry-run mode
- **F2911** [P1-P2] Add a CHANGELOG entry format check and cover it with a failing-first fixture
- **F2912** [P1-P2] Add a CHANGELOG entry format check to the version and release tooling
- **F2913** [P1-P2] Add a CHANGELOG entry format check to the docs and CI checks
- **F2914** [P1-P2] Add a CHANGELOG entry format check with a clear owner and exit evidence
- **F2915** [P1-P2] Add a CHANGELOG entry format check and update README or CONTRIBUTING.md
- **F2916** [P1-P2] Add a CHANGELOG entry format check without rewriting frozen snapshots
- **F2917** [P1-P2] Add a CHANGELOG entry format check with a dry-run mode
- **F2918** [P1-P2] Add an architecture decision record folder and cover it with a failing-first fixture
- **F2919** [P1-P2] Add an architecture decision record folder to the version and release tooling
- **F2920** [P1-P2] Add an architecture decision record folder to the docs and CI checks
- **F2921** [P1-P2] Add an architecture decision record folder with a clear owner and exit evidence
- **F2922** [P1-P2] Add an architecture decision record folder and update README or CONTRIBUTING.md
- **F2923** [P1-P2] Add an architecture decision record folder without rewriting frozen snapshots
- **F2924** [P1-P2] Add an architecture decision record folder with a dry-run mode
- **F2925** [P1-P2] Add a migration guide template per version bump and cover it with a failing-first fixture
- **F2926** [P1-P2] Add a migration guide template per version bump to the version and release tooling
- **F2927** [P1-P2] Add a migration guide template per version bump to the docs and CI checks
- **F2928** [P1-P2] Add a migration guide template per version bump with a clear owner and exit evidence
- **F2929** [P1-P2] Add a migration guide template per version bump and update README or CONTRIBUTING.md
- **F2930** [P1-P2] Add a migration guide template per version bump without rewriting frozen snapshots
- **F2931** [P1-P2] Add a migration guide template per version bump with a dry-run mode
- **F2932** [P1-P2] Add a release manifest update check and cover it with a failing-first fixture
- **F2933** [P1-P2] Add a release manifest update check to the version and release tooling
- **F2934** [P1-P2] Add a release manifest update check to the docs and CI checks
- **F2935** [P1-P2] Add a release manifest update check with a clear owner and exit evidence
- **F2936** [P1-P2] Add a release manifest update check and update README or CONTRIBUTING.md
- **F2937** [P1-P2] Add a release manifest update check without rewriting frozen snapshots
- **F2938** [P1-P2] Add a release manifest update check with a dry-run mode
- **F2939** [P1-P2] Add a tag-to-commit verification test and cover it with a failing-first fixture
- **F2940** [P1-P2] Add a tag-to-commit verification test to the version and release tooling
- **F2941** [P1-P2] Add a tag-to-commit verification test to the docs and CI checks
- **F2942** [P1-P2] Add a tag-to-commit verification test with a clear owner and exit evidence
- **F2943** [P1-P2] Add a tag-to-commit verification test and update README or CONTRIBUTING.md
- **F2944** [P1-P2] Add a tag-to-commit verification test without rewriting frozen snapshots
- **F2945** [P1-P2] Add a tag-to-commit verification test with a dry-run mode
- **F2946** [P1-P2] Add an offline docs bundle test for the masterplan and cover it with a failing-first fixture
- **F2947** [P1-P2] Add an offline docs bundle test for the masterplan to the version and release tooling
- **F2948** [P1-P2] Add an offline docs bundle test for the masterplan to the docs and CI checks
- **F2949** [P1-P2] Add an offline docs bundle test for the masterplan with a clear owner and exit evidence
- **F2950** [P1-P2] Add an offline docs bundle test for the masterplan and update README or CONTRIBUTING.md
- **F2951** [P1-P2] Add an offline docs bundle test for the masterplan without rewriting frozen snapshots
- **F2952** [P1-P2] Add an offline docs bundle test for the masterplan with a dry-run mode
- **F2953** [P1-P2] Add a documentation file-size guard note for large plans and cover it with a failing-first fixture
- **F2954** [P1-P2] Add a documentation file-size guard note for large plans to the version and release tooling
- **F2955** [P1-P2] Add a documentation file-size guard note for large plans to the docs and CI checks
- **F2956** [P1-P2] Add a documentation file-size guard note for large plans with a clear owner and exit evidence
- **F2957** [P1-P2] Add a documentation file-size guard note for large plans and update README or CONTRIBUTING.md
- **F2958** [P1-P2] Add a documentation file-size guard note for large plans without rewriting frozen snapshots
- **F2959** [P1-P2] Add a documentation file-size guard note for large plans with a dry-run mode
- **F2960** [P1-P2] Add a plan for this masterplan to live outside the 64 KB planning set and cover it with a failing-first fixture
- **F2961** [P1-P2] Add a plan for this masterplan to live outside the 64 KB planning set to the version and release tooling
- **F2962** [P1-P2] Add a plan for this masterplan to live outside the 64 KB planning set to the docs and CI checks
- **F2963** [P1-P2] Add a plan for this masterplan to live outside the 64 KB planning set with a clear owner and exit evidence
- **F2964** [P1-P2] Add a plan for this masterplan to live outside the 64 KB planning set and update README or CONTRIBUTING.md
- **F2965** [P1-P2] Add a plan for this masterplan to live outside the 64 KB planning set without rewriting frozen snapshots
- **F2966** [P1-P2] Add a plan for this masterplan to live outside the 64 KB planning set with a dry-run mode
- **F2967** [P1-P2] Add a docs link check for the new masterplan PDF and cover it with a failing-first fixture
- **F2968** [P1-P2] Add a docs link check for the new masterplan PDF to the version and release tooling
- **F2969** [P1-P2] Add a docs link check for the new masterplan PDF to the docs and CI checks
- **F2970** [P1-P2] Add a docs link check for the new masterplan PDF with a clear owner and exit evidence
- **F2971** [P1-P2] Add a docs link check for the new masterplan PDF and update README or CONTRIBUTING.md
- **F2972** [P1-P2] Add a docs link check for the new masterplan PDF without rewriting frozen snapshots
- **F2973** [P1-P2] Add a docs link check for the new masterplan PDF with a dry-run mode
- **F2974** [P1-P2] Add a PDF build reproducibility note and cover it with a failing-first fixture
- **F2975** [P1-P2] Add a PDF build reproducibility note to the version and release tooling
- **F2976** [P1-P2] Add a PDF build reproducibility note to the docs and CI checks
- **F2977** [P1-P2] Add a PDF build reproducibility note with a clear owner and exit evidence
- **F2978** [P1-P2] Add a PDF build reproducibility note and update README or CONTRIBUTING.md
- **F2979** [P1-P2] Add a PDF build reproducibility note without rewriting frozen snapshots
- **F2980** [P1-P2] Add a PDF build reproducibility note with a dry-run mode
- **F2981** [P1-P2] Add a docs index entry for the update masterplan and cover it with a failing-first fixture
- **F2982** [P1-P2] Add a docs index entry for the update masterplan to the version and release tooling
- **F2983** [P1-P2] Add a docs index entry for the update masterplan to the docs and CI checks
- **F2984** [P1-P2] Add a docs index entry for the update masterplan with a clear owner and exit evidence
- **F2985** [P1-P2] Add a docs index entry for the update masterplan and update README or CONTRIBUTING.md
- **F2986** [P1-P2] Add a docs index entry for the update masterplan without rewriting frozen snapshots
- **F2987** [P1-P2] Add a docs index entry for the update masterplan with a dry-run mode
- **F2988** [P1-P2] Add a version bump checklist per package and cover it with a failing-first fixture
- **F2989** [P1-P2] Add a version bump checklist per package to the version and release tooling
- **F2990** [P1-P2] Add a version bump checklist per package to the docs and CI checks
- **F2991** [P1-P2] Add a version bump checklist per package with a clear owner and exit evidence
- **F2992** [P1-P2] Add a version bump checklist per package and update README or CONTRIBUTING.md
- **F2993** [P1-P2] Add a version bump checklist per package without rewriting frozen snapshots
- **F2994** [P1-P2] Add a version bump checklist per package with a dry-run mode
- **F2995** [P1-P2] Add a deprecation notice format for old versions and cover it with a failing-first fixture
- **F2996** [P1-P2] Add a deprecation notice format for old versions to the version and release tooling
- **F2997** [P1-P2] Add a deprecation notice format for old versions to the docs and CI checks
- **F2998** [P1-P2] Add a deprecation notice format for old versions with a clear owner and exit evidence
- **F2999** [P1-P2] Add a deprecation notice format for old versions and update README or CONTRIBUTING.md
- **F3000** [P1-P2] Add a deprecation notice format for old versions without rewriting frozen snapshots

---

## 11. Verification, limits and next actions

### 11.1 What was checked while writing this plan (2026-12-16)

| Check | Result |
| --- | --- |
| `python3 -m applications.check` | Exit 0: `OK applications=15 approved=12 incomplete=3 suites=valid registry=applications/registry.json` |
| `python3 scripts/check_terminal_ownership.py` | Exit 0: `terminal ownership: ok (scanned 524 source files; 2 owner file(s))` |
| `python3 -m unittest discover -s apps/tests -t .` | Exit 0: 17 tests OK |
| `python3 -m unittest discover -s "QAZ app restructured/tests" -t "QAZ app restructured"` | Exit 0: 64 tests OK |
| `python3 -m unittest discover -s docs/tests -t .` | Exit 1: 13 tests run, 1 failure (`test_working_tree_mode_renders_the_current_generated_set`) - ERR-02 |
| `python3 docs/build_all.py --check` | Exit 1: 4 generated parts stale (2 of 14 and 2 of 32) - ERR-01 |
| `python3 documentation/tools/check_plan.py` | Exit 0 |
| `python3 documentation/tools/check_estate.py` | Exit 1: 4 problems (test count x3 and change-log order) - ERR-03 |
| `python3 docs/check_counts.py` | Exit 0: `counts match: 121 modules, 374 lessons, 373.2 learner hours, 1,614 tracked test functions` |
| `python3 -m qaz_academy validate` | Exit 0: `0 error(s), 0 warning(s)` |
| `python3 -m compileall -q apps applications "QAZ app restructured" stitchreaperos vera_bishop qaz_academy scripts documentation/tools docs` | Exit 0 |
| `make -n release-gate` (dry run only) | Lists the `apps` test once; confirmed redundant declaration, not a double run - ERR-06 |
| Google Drive search (read-only) | Listed files used in Section 8; no file was downloaded |

**Not run:** the full `make test`, `make check` and `make release-gate` suites; Vera, StitchRIP and QAZ Academy unit suites; Android/Kotlin compilation; Gradle unit tests or lint; device or emulator tests; ISO build; any Play Console or F-Droid action. This environment has Python 3.12, Node and standard shell tools, but no JDK, Android SDK, kotlinc, device or emulator. None of those checks is claimed as passed.

### 11.2 Limits of this plan

- The 3,000 catalogue items are proposals, not delivered features. Many are generated combinations of domain stems and templates; each is a concrete backlog task, but no code exists for them yet.
- Version numbers in Section 4 (1.1.0 estate, 1.01 Store, 0.1.0-dev keyboard, 0.2.0 android_host) are suggested starting points for the owner to confirm.
- Storage conversion depends on licence and provenance review; files of unknown licence stay reference-only.
- Switching from Gboard to QAZ Pro cannot be forced silently by an app without root; the plan uses the Android system switcher, Gboard globe, picker and companion shortcut. Do not promise a one-tap Gboard-to-QAZ switch unless Android changes its framework.
- The PDF was built from the Markdown and checked by extracting its text for the title, sections and the first and last catalogue IDs; it was not reviewed page by page in a desktop PDF viewer.

### 11.3 Immediate next actions

1. **P0-01 to P0-04:** regenerate docs, make `check_estate` derive its test count, fix the prose counts and reorder/repair the master plan rows and header. Run the three failing checks again.
2. **P0-05 to P0-08:** update README and Makefile, add `store-test` and the archive ignore rules, then run the docs suite, Store suite, apps suite and `make -k test`.
3. **P1-01 to P1-03:** add `VERSION.json` and `scripts/version_check.py`; fix the distribution name/version and wheel contents; stop hard-coding `1.00`.
4. **P4-01 to P4-03:** write the keyboard layout schema, `qwerty-hacker.json` and the Python chord resolver; these are pure local work that can be tested without Android tools.
5. **P5-01, P6-01, P8-01:** start the Android IME manifest/service and the Store server hardening with tests that run without a device.
6. **P9-01:** run the storage inventory and licence gate; pilot the QAZ 3.0 unit conversion.

### 11.4 Change control for this document

- This file is a planning artifact at the repository root; it is not part of the `documentation/` count-checked set and does not change `check_estate.py` counts.
- Tick a checkbox only with an evidence link (command, exit code, commit, date, limits). Do not rewrite a ticked row to hide a regression; add a new dated note.
- Keep the 3,000-item catalogue immutable as an ID set. Mark status in a separate ledger keyed by `F####` so IDs never change.
