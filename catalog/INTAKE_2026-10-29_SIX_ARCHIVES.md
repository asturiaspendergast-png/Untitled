# The six remaining archives, matched by content

The 2026-10-29 pull split nine archives into two groups: two that carried code
(`StitchReaperguildOS_VeraBridge_0_6_1`, `QAZ_v1_7`) and six declared "already
here". That verdict came from matching file **names**, and the same rule was
wrong 119 times on the two code archives — it kept 245 files that existed
nowhere else in the tree. So the six needed the same proof the two got: bytes,
not names.

## The rule

For every entry in every archive, in order:

1. **tree** — do these exact bytes sit anywhere in the worktree outside
   `intake/`, VCS directories and caches?
2. **intake** — do they sit anywhere under `intake/` already, i.e. extracted by
   an earlier pull?
3. **absent** — neither, so the file exists only inside the archive.

Cache junk that travelled with the packages (`.pyc`, `__pycache__/`,
`.pytest_cache/`, `.DS_Store`, `._*`) is counted as an **artifact** and is never
restored. Packaging instructions (`EXTRACT_ME_INTO_08_VERA_BISHOP.md`) are absent
by design and are not treated as missing content.

## The six

| Archive | Entries | Artifacts | In tree | In intake | Absent |
|---|---:|---:|---:|---:|---:|
| `QAZ_v2_1_Computing_IT_Curriculum_Build.zip` | 51 | 3 | 0 | 48 | 0 |
| `QAZ_v2_3_CI02_Programming_Complete_Lesson_Pack.zip` | 33 | 0 | 0 | 33 | 0 |
| `VERA_BISHOP_BUILD_211_RUNTIME_KERNEL.zip` | 226 | 4 | 222 | 0 | 0 |
| `VERA_FULL_REVIEWED_SCRIPT_BUNDLE.zip` | 435 | 216 | 219 | 0 | 0 |
| `Vera_Bishop_Codex_Mobius_0.1.0.zip` | 30 | 0 | 30 | 0 | 0 |
| `vera_remaining_66_files.zip` | 67 | 0 | 66 | 1 | 0 |
| **total** | **842** | **223** | **537** | **82** | **0** |

`ABSENT 0` across all six. Nothing was restored because nothing was missing, and
the earlier "already here" claims hold on content as well as on name.

Two clean splits fall out of the table:

- **All 537 tree matches live under `v5.2.0/`.** The five Vera-side archives are
  a reviewed bundle of that extract, not of `vera_bishop/`.
- **All 82 intake matches belong to the two QAZ archives** (48 + 33, plus one
  QAZ file inside `vera_remaining_66_files`). QAZ v2.1 and the v2.3 CI02 lesson
  pack exist only as raw intake. The CI02 pack has its own triage:
[INTAKE_2026-10-29_CI02_TRIAGE.md](INTAKE_2026-10-29_CI02_TRIAGE.md).

## What a byte match does and does not prove

It proves the file is **preserved**. It does not prove the file is **wired in**:
`v5.2.0/` is an archive extract, so a match there means the bytes survived the
migration, not that `vera_bishop/` imports them. The 223 artifacts are packaging
noise and should not be counted as content at all. Both distinctions matter to
the consolidation question, which is a wiring question, not a presence one.

## The inputs, pinned

First 16 hex digits of SHA-256, so a future pull can prove it is auditing the
same bytes:

| Archive | SHA-256 (16) | Bytes |
|---|---|---:|
| `QAZ_v2_1_Computing_IT_Curriculum_Build.zip` | `d5dfae53946a9072` | 1,331,512 |
| `QAZ_v2_3_CI02_Programming_Complete_Lesson_Pack.zip` | `ce2c42bcb641d4c8` | 3,205,591 |
| `VERA_BISHOP_BUILD_211_RUNTIME_KERNEL.zip` | `ef1003c56dc8762e` | 141,478 |
| `VERA_FULL_REVIEWED_SCRIPT_BUNDLE.zip` | `31a9feda6d03cef5` | 274,030 |
| `Vera_Bishop_Codex_Mobius_0.1.0.zip` | `59b00e890c23c401` | 51,524 |
| `vera_remaining_66_files.zip` | `b17c08d6ec8da682` | 425,046 |

## Reproducing it

The six archives were downloaded from Drive into `intake/drive_pull_2026-10-29/_audit/`
with a small audit script beside them; both the archives and the script are
git-ignored raw material, which is why this record exists. Re-run with:

```bash
python3 intake/drive_pull_2026-10-29/_audit/audit.py
```

It indexes the tree and `intake/` by digest, prints one block per archive, and
writes `_audit/audit.json`. `--restore` additionally writes the absent files
under each archive's intake directory — it wrote nothing in this run, because
the absent count was zero.

## The correction this audit forces

`catalog/INTAKE_2026-10-29_DRIVE_PULL.md` described `vera_remaining_66_files` as
"a scored variant pack, not duplicates wearing different names". The bytes say
otherwise: **all 66 of its entries match content already under `v5.2.0/`**, so the
variants are the same files under different names. The 33 it extracted as "new"
are duplicates, not a new pack, and they are candidates for pruning or for
zipping with a README under the consolidation rule — not for adoption.

That is the general lesson of this page: the pull note's "already here" column
counted **names**, and the audit counts **bytes**. Where the two disagree, the
audit's number is the one that describes the tree.

## Verdict

The six are complete. No restore was needed, no file was lost between Drive and
this tree, and the "already here" verdict stands — but for a weaker reason than
the label suggests: "here" means under `v5.2.0/`, an archive extract awaiting
consolidation, not `vera_bishop/`. The open work is wiring, and it is the same
work the two code archives surfaced.
