# REVIEW QUEUE — decisions needed before the next pass

Per charter §31, anything materially uncertain goes here rather than being guessed into the hierarchy. Each item names the files, the evidence, the options, and what goes wrong if the call is wrong.

---

## R-01 — Two competing Vera structures (blocking)
**Files:** `VBStruct` (`1yPbJDAP…`), `scaffolding VB` (`1NYGqGoCD…`), `VBProject` (`1PxxvYeb…`), `Project_Vera` (`1ttWk8v7…`), `Project Bishop` (`1-54Ota9b…`)
**Evidence:** `MASTER_ROADMAP_AND_INDEX.md` §3.1 and §6 both flag this as unresolved and say it must be settled before OS-level engineering. `VBStruct` is the four-environment model, built 2026-09-19, populated, and referenced by other docs. `scaffolding VB` is a later numbered scheme, shallow so far. `Project_Vera` is the 2023 original. `Project Bishop` may be a different project entirely ("mempalace") misnamed after Bishop.
**Options:** (a) `VBStruct` canonical, fold or archive the rest — the documented recommendation; (b) merge into a fresh tree; (c) keep all four as distinct branches.
**Risk if wrong:** building on the wrong base duplicates months of work, or an archive gets treated as live code.

## R-02 — `Base` itself
**Files:** 38 remaining entries in `1JLL0P60J…`
**Issue:** `Base` is the pre-consolidation root. It is not part of any documented hierarchy. The current project folders could move under `STITCHREAPER OS HIERARCHY` (or a project-projects layer), personal items into a `PERSONAL` folder, and novels into `BOOK_NOVEL`.
**Options:** (a) wholesale migrate following the charter's `04_PROJECTS` / `05_BOOKS_NOVELS` split; (b) leave as an explicit `LEGACY_UNSORTED` holding area and only extract clear wins; (c) rename it and stop.
**Risk if wrong:** personal/legal material (tax, lawsuit, resume) lands in a project tree, or project code gets buried.

## R-03 — `QAZ` nested at hierarchy root vs `QAZ Academy` at Drive root
**Files:** `QAZ` (`1tEeEeyE…`) inside `STITCHREAPER OS HIERARCHY`; `MASTER_ROADMAP_AND_INDEX.md` §1/§4 places `QAZ Academy/` at Drive root.
**Issue:** the docs describe QAZ as an independent project with its own Drive home; the live tree nests it under the OS scaffold. Both readings are supportable — QAZ 3.0 is in-universe curriculum for StitchReaperOS, while QAZ Academy is a general-education site.
**Options:** (a) promote `QAZ` to root; (b) keep nested and add a root shortcut; (c) split the in-universe curriculum from the education site.
**Risk if wrong:** the two QAZ scopes get conflated again — the exact confusion the catalog already documents.

## R-04 — Twin `WORKSPACE5_HIERARCHY_REFERENCE_AND_SCAFFOLD_GUIDE.md`
**Files:** `1QSCcouE…` (filed in `14_MIGRATION_POLICY`) and `1HbV9LP0olnxog0Gg1bvXSRqaSFhSaIoY` (left in source folder), identical 6,233 bytes.
**Options:** (a) leave both; (b) move the twin into `14_MIGRATION_POLICY` too; (c) mark the twin as a duplicate record.
**Risk if wrong:** low — no content risk, only clutter.

## R-05 — `README` family (7 copies)
**Files:** in `1lRoOIxLBWLZFCpKly0j6RuIXRuvOTwGX` (2026-10-15): `README.md` (6,801), `README (1)` (9,965), `README (2)` (11,669), `README (3)` (11,669), `README (4)` (13,057), `README (5)` (13,057), `README (6)` (4,573), plus `README_pastel_neon_sorceress_model.md` ×3 at 4,415 each.
**Issue:** three pairs share exact sizes — almost certainly upload-retry duplicates, but none were opened or hashed this pass. Naming does not identify which project they document.
**Options:** (a) hash-compare and keep one per group; (b) open each and rename to the project it documents; (c) leave until that folder's project is identified.
**Risk if wrong:** a distinct document gets discarded as a duplicate.

## R-06 — Loose project assets in `Base`
**Files:** `og.jpg`, `x-banner.jpg`, `VERA_REVIEWED_SCRIPTS_TO_ATTENTION`
**Issue:** share-card art and a review doc sitting at the top of the legacy dump. Likely `17_DOCUMENTATION` or an art layer, but which project owns them is not confirmed.
**Options:** (a) `17_DOCUMENTATION/assets`; (b) an `art/ui_chrome` layer per the Workspace 5 tree; (c) leave.
**Risk if wrong:** low, but splitting a brand asset from its project is annoying later.

## R-07 — Novel consolidation
**Files:** `BOOK_NOVEL` (`1fiWbhcO…`), `Found some book novels` (`1vEKXq4q…`), `Possible books a thesis materials ` (`1fRa1OeP…`), plus 13 loose creative-writing Docs in `Base`, plus the `_INDEX_how_to_read_this_folder.md` / `14_Chapter_10.md` "Chapter 8" folder.
**Issue:** `MASTER_ROADMAP_AND_INDEX.md` §5 says 12 more titles are known and unfiled, and flags a title mismatch (`Bain Of Tempest Lore` vs `Baron Of Tempest Lore`).
**Options:** (a) one `BOOK_NOVEL` home with one subfolder per title per charter §8; (b) keep buckets as-is and only file the loose docs; (c) full book-model reconstruction (out of scope for an organizing pass).
**Risk if wrong:** manuscript versions get separated from each other.

## R-08 — Empty folders
**Files:** `Redundant` (`1JjddWO0…`), `QAZ folder` (`11_xO6R9G9c…` — reported empty in `CLEANUP_LOG_2026-10-01.md`).
**Options:** (a) leave; (b) reuse `Redundant` as the duplicates-holding area instead of creating another; (c) trash.
**Risk if wrong:** negligible. Nothing is deleted without the owner asking.

## R-09 — Deep trees not yet inventoried
`VBProject` 00–19, `VBStruct` full tree, `QAZ Academy`, `QUARANTINE`, `BOOK_NOVEL`, the ~15 `_INDEX_how_to_read_this_folder.md` folders, and `chatGPT_Thomas R Gilbert II (alchamystic)`.
**Issue:** nothing below the administrative layer has been enumerated this pass. Any claim of a full inventory would be false.
**Next action:** recursive enumeration into `MASTER_FILE_INDEX.md`, hashing for exact-duplicate detection where practical.
