# GitHub push and Drive publication — 2026-12-07

**Published:** 2026-12-07, 02:14–02:22 UTC, from `catalog-pass`.
Remote: `github.com:asturiaspendergast-png/Untitled.git` (private; `catalog-pass`
is the default branch).

This note records a publication, not a code change. The published commit is
`9fc0efa`; this file travels in the documentation commit after it, so the branch
head moves once more by design, exactly as earlier sync notes recorded.

---

## 1. The push

| Measure | Value |
|---|---|
| Local `HEAD` at the push | `9fc0efaf64c5e44698f141858a943e6c03531985` |
| `origin/catalog-pass` before | `3e13630ecd684363f2d7bb40f5e0bc1eef439fc5` |
| `origin/catalog-pass` after | `9fc0efaf64c5e44698f141858a943e6c03531985` |
| Commits pushed | 32 (§2) |
| Files differing in the push | 635 |
| Ahead / behind after the push | 0 / 0 |

The first attempt was refused:

```text
git@github.com: Permission denied (publickey).
fatal: Could not read from remote repository.
```

The runner has no `id_*` default and no ssh-agent. The project's own table in
[`scripts/push_all.py`](../scripts/push_all.py) records which key opens which
remote, so the push named the key explicitly:

```bash
export GIT_SSH_COMMAND="ssh -i $HOME/.ssh/qaz_untitled2 -o IdentitiesOnly=yes"
git push origin catalog-pass
#    3e13630..9fc0efa  catalog-pass -> catalog-pass
```

Fast-forward, no force. No key material, token or password is stored in this
repository; the note names the key path only.

## 2. Commits pushed

| Commit | Subject |
|---|---|
| `9fc0efa` | docs: track the working-tree evidence and fix the stale migration records |
| `2f8d923` | docs: regenerate the appendix after the plan split |
| `e4d5f9d` | docs: split the master plan and reconcile the OS ledgers |
| `ed7d2e8` | linux: build and boot the Hyprland ISO |
| `1759b07` | linux: ship user-setup and derive L4 from a session bundle |
| `6d338cb` | docs: add the headless VNC path to the session proof |
| `fb5bc20` | docs: regenerate the appendix ledger on the committed tree |
| `91afa24` | docs: gate the E4 session bundle with a fail-closed checker |
| `80b4b94` | docs: define the minimal E4 GNOME/UEFI proof run |
| `615afa1` | docs: label the Juniper master file as narrative source |
| `5f7ada8` | docs: prove the planning index and reconcile intake roadmaps |
| `d86a5e5` | qaz: integrate the 4.0 charter and knowledge architecture |
| `f18429f` | docs: finish the OS-layer expansion audit |
| `f8c0e4b` | docs: expand the OS layer into seven project tracks |
| `b411f61` | docs: record the clean 9597678 baseline across the plan |
| `9597678` | plan: consolidate the v4.21 estate and green the suites |
| `a1dc9aa` | catalog: reconcile inventory and publish status surface |
| `cb9f69d` | docs: narrow and de-duplicate count checks |
| `b59f16b` | docs: extend count checks to modules and hours |
| `20d73e8` | docs: simplify the count checker |
| `9ecb4f1` | docs: run the count check in the docs gate |
| `fcf79ec` | docs: separate tracked tests from working-tree runs |
| `fb480e7` | docs: label the test count as tracked test functions |
| `f4c2e13` | docs: record the tracked 1,420-test count |
| `8ca329d` | fix: ignore generated boot frames in the mirror check |
| `507f76e` | fix: mirror only Git-tracked source into the split copy |
| `c3a6fab` | docs: reconcile project counts and refresh the generated ledger |
| `da92970` | docs: add ownership and licence ledger |
| `343eb77` | refactor: retire the bookworm kiosk ISO path |
| `109fe3e` | ci: make the clean-checkout release gate the CI gate |
| `38c1b6f` | ci(linux): track the staged QAZ browser workflow |
| `378aa25` | ci(linux): add unprivileged pull-request test workflow |

## 3. Remote SHAs after publication

| Repository | Remote | Branch | Before | After |
|---|---|---|---|---|
| `Untitled` | `asturiaspendergast-png/Untitled` | `catalog-pass` | `3e13630` | `9fc0efa` |
| `Vera-Bishop` | `asturiaspendergast-png/Vera-Bishop` | `main` | `5fcc9f3` | `cff1646` |
| `QAZ-Academy` | `asturiaspendergast-png/QAZ-Academy` | `main` | `62678ec` | `62678ec` (already current) |
| `qaz-persona` | `asturiaspendergast-png/qaz-persona` | `main` | `6f48786` | `6f48786` (already current) |
| `StitchReaperOS` | `asturiaspendergast-png/stitchreaperos` | `main` | `57aaf6f` | `57aaf6f` (already current) |

`Vera-Bishop` carried three commits (`5fcc9f3..cff1646`). The read-back after
the run:

```text
$ python3 scripts/push_all.py --status
5 repos · 5 clean and level · 0 with work to push
```

## 4. Drive

Folder: [StitchReaperOS snapshot 2026-12-05](https://drive.google.com/drive/folders/1MrxoXiXw9p1Suk4wMkbHstTgnW5-k7Uw)
under `StitchReaperOS_dev`. The folder label follows the work session; the
publication date is 2026-12-07.

Plain-text files, each verified byte for byte against the local copy:

| File | Size | md5 |
|---|---|---|
| [`SNAPSHOT_2026-12-05.txt`](https://drive.google.com/file/d/118FUe-iZB9NCNLLtdZTvWK01F_OcvXtk/view) | 2,473 B | `05ba9ec541d34ad22e1c0231f24b5028` |
| [`ONLINE_REPOSITORIES_2026-12-05.txt`](https://drive.google.com/file/d/1AdNyILzl3e3d9DDiD4Pult72GI4KIQyN/view) | 898 B | `6aa9cb1c650ce608610fc08d4d77d3b0` |
| [`commits-pushed-2026-12-05.txt`](https://drive.google.com/file/d/1fzstX9yWJOJqVxaxI2dyAUfiZ0hvTLKI/view) | 2,303 B | `2d00666896d50446473c900f01945109` |

The two Markdown copies first uploaded were converted to Google Docs by Drive;
both are in the Drive trash, replaced by the `.txt` copies above because those
keep the exact bytes.

**Not uploaded:** the full-tree archive built at the commit —
`git archive --format=tar.gz --prefix=stitchreaperos-9fc0efa/ 9fc0efa` —
242,104,957 bytes, sha256
`d5297e380ca5b31098639a3b7d6ff88b2e38501acbfbfda4dd2b3f48e07ac74f`.
The Drive connector accepts text content or a public URL; the repository is
private and the session file bridge refused the sandbox path, so the archive
stays local and is reproducible from the published commit.

## 5. Verification

```text
$ git rev-parse HEAD
9fc0efaf64c5e44698f141858a943e6c03531985
$ git ls-remote origin refs/heads/catalog-pass
9fc0efaf64c5e44698f141858a943e6c03531985  refs/heads/catalog-pass
$ git status --short
(empty)
```

The GitHub contents API independently lists the newly published probe bundle at
`catalog-pass` with the recorded byte sizes: `serial.log` 23,501 B,
`vnc-framebuffer.png` 6,887 B, `guest-probe.txt` 615 B,
`host-result.json` 3,834 B and `README.md` 3,863 B. The log kept its CRLF bytes,
which is why `.gitattributes` marks evidence logs `-text`.

## 6. What this does not claim

- GitHub's rendered UI, Actions runs, issues and releases were not checked; this
  is a statement about git objects and file bytes.
- No tag, release or branch protection was created.
- The push publishes the existing evidence; it does not change any Linux cell,
  session claim or test result recorded at `9fc0efa`.
