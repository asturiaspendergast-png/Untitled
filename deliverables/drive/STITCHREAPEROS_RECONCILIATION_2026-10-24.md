# STITCHREAPEROS — reconciliation record

**2026-10-24 · one scaffolding, one Vera, one book store**

Everything related to StitchReaper, QAZ, Vera Bishop and the books now lives
under a single root. Nothing was deleted; every change below is a move, and a
move can be reversed.

## 1. The canonical root

```
STITCHREAPER OS HIERARCHY            id 1wTWRBX7DRs1yWT52OWOYEw64SZ01s5t-
├── MASTER_INDEX.md                  id 1MV3We6J6nktsf_ah97JgmQF5b6YAyf_1i
└── StitchReaperguildOS              id 1jdljib9JzzcAD58BUgX7aBrKEQGgzY_d
    ├── 00_CONTROL
    ├── 01_ANDROID_HOST
    │   └── storage
    │       └── BOOKS_AND_NOVELS     id 1SZxpeGn6p4Tcuw6p3mYrOpG33LH648v5
    ├── 02_BOOT_EXPERIENCE
    ├── 03_SESSION_IDENTITY
    ├── 04_ENVIRONMENT
    ├── 05_LINUX_RUNTIME
    ├── 06_STITCH_SHELL
    ├── 07_VFS
    ├── 08_VERA_BISHOP
    │   └── 10_LIVING_TREE           id 10cOlqCO15oLCfDVRf_cwap36kEm5qZnu
    ├── 09_DEVELOPMENT
    ├── 10_RPG
    ├── 11_BRIDGES
    ├── 12_SHARED_STATE
    ├── 13_SECURITY
    ├── 14_UPDATE_SYSTEM
    ├── 15_TESTING
    ├── 16_BUILD_SYSTEM
    ├── 17_DOCUMENTATION
    ├── 18_RESEARCH
    ├── 19_LEGACY_AND_ARCHIVE       id 1uAJlM4HYKaCx1tX21zLQA4lSKxfdGz8t
    ├── 20_QAZ_ACADEMY              id 1sb-sxxkvBUU0qUIdAdfbOprzNxYKGLLs
    ├── assets · build · dist · licenses
```

`Kat` (id `1tCdeufqnaypt3DIbn4n747VRlsazAKPN`) is no longer a project root. It
keeps only the `KAT_ADDENDUM_*` history notes, which are a record of *how* the
tree got here and belong together.

## 2. Moves performed

| Object | From | To | Reason |
|---|---|---|---|
| `QAZ` (id `1tEeEeyEEquNE1Y1bz8ZMrGf9LU48obiN`) | Drive root | `20_QAZ_ACADEMY` | curriculum is part of the OS, not a sibling of it |
| `BOOK_NOVEL` (id `1fiWbhcOgyqeGcUYut1zN7mYjYi0qM8jw`) | Drive root | `01_ANDROID_HOST/storage/BOOKS_AND_NOVELS` | single book store |
| `Found some book novels` (id `1vEKXq4qlkFiV8aJUINKp9SSQDeNdKY2_`) | Drive root | same | duplicate name for the same content class |
| `Possible books a thesis materials` (id `1fRa1OePG5RTE_SWq2d8Dny1LspYRcSO1`) | Drive root | same | source material, not a second library |
| `QAZ folder` (id `11_xO6R9G9c_XOfEO6Hgm4dokeVIp7l5t`) | Drive root | `19_LEGACY_AND_ARCHIVE` | emptied during the earlier duplicate cleanup; retained rather than deleted |
| `08_VERA_BISHOP/10_LIVING_TREE` contents | workspace build | mirror of `vera_bishop/` v1.0.0 | the runnable tree now exists in Drive, layer by layer |

Four book roots became one; one curriculum root became one; QAZ stopped being
a top-level sibling of the OS it belongs to.

## 3. What `08_VERA_BISHOP/10_LIVING_TREE` contains

A directory-for-directory mirror of the package, so the Drive copy is readable
without unzipping anything:

```
00_root · 01_trunk · 02_bark · 03_branches · 04_limbs · 05_leaves
06_sandbox · 07_tests · 08_vendor_veracodex · 10_LIVING_TREE_source_archive
01_TREE_MAP_v1.0.0.md · VERA_TREE_v1.0.0_README_part1.md
VERA_TREE_v1.0.0_README_part2.md · VERA_TREE_v1.0.0_SOURCE_INDEX.md
```

The source index lists all 74 shipped files with line counts and SHA-256
prefixes, so any copy can be checked against the original.

## 4. Naming rules now in force

1. **`NN_LAYER` at the OS root**, numeric, zero-padded, one meaning per number.
   New work appends; it does not invent a parallel root.
2. **`storage/` is for user content** (books, novels, manuscripts). Code does
   not live there.
3. **One canonical folder per content class.** If a second folder appears with
   the same class of content, it moves into the first; it does not become a
   synonym.
4. **Never rename to fix a location.** Moves are reversible, renames in this
   workspace have already produced one false success that trashed a target.
5. **Historical notes keep their `KAT_ADDENDUM_*` names.** They are dated
   evidence, not live structure.

## 5. Known residue

* `08_VERA_BISHOP` still holds older numbered folders (`01_core_engine`,
  `02_shell_terminal`, `03_game_world`, `04_art_assets`, `05_docs_planning`,
  `06_reference_legacy`, `07_quarantine_nonfunctional`,
  `_UNRELATED_NOT_MIGRATED`) beside `10_LIVING_TREE`. They are left in place
  deliberately: they are the most likely home of the unmerged 210-script
  archive, and classifying that archive is the next engineering pass, not a
  bulk move.
* Two files share the name
  `KAT_ADDENDUM_4_QAZ_CURRICULUM_DUPLICATION_AND_MISPLACEMENT.md` (ids
  `1Q2MeN1JrRZR-OnwJKX-c-YDBCIZU47Yo` and
  `16dNRZfpfTzANJETAKyQctVUF2aljeFRQ`). They are kept until compared.
* `01_ANDROID_HOST/storage/BOOKS_AND_NOVELS` contains `Home for my books` plus
  the three moved folders. A per-folder content scan (title-level dedupe
  inside the books) is still owed; the structural dedupe is done.

## 6. Verification

```
StitchReaperguildOS/20_QAZ_ACADEMY                       → QAZ present
StitchReaperguildOS/01_ANDROID_HOST/storage/BOOKS_AND_NOVELS → 3 moved + 1 existing
StitchReaperguildOS/19_LEGACY_AND_ARCHIVE/QAZ folder      → retired, empty, kept
StitchReaperguildOS/08_VERA_BISHOP/10_LIVING_TREE         → mirrors vera_bishop/ v1.0.0
Drive root                                               → Base, Kat, STITCHREAPER OS HIERARCHY, one legal doc
```
