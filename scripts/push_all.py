#!/usr/bin/env python3
"""Push every repository here, each with the key that repository accepts.

Why this exists: every remote is SSH, and the runner has no default identity
and no ssh-agent, so a bare ``git push`` is refused with ``Permission denied
(publickey)`` even though the keys are sitting in ``~/.ssh``. They are
registered per repository under project names, so the key has to be chosen per
repository. That mapping lives here once, instead of in whoever remembers it.

Nothing is ever forced. A dirty worktree is refused rather than pushed. And a
push only counts when ``git ls-remote`` reports the remote branch at the local
commit — the hash is the evidence, not the exit status.

    python3 scripts/push_all.py             # push whatever is ahead
    python3 scripts/push_all.py --dry-run   # say what would move, push nothing
    python3 scripts/push_all.py --status    # one table: worktree, head, remote
    python3 scripts/push_all.py --only Vera-Bishop
"""
from __future__ import annotations

import argparse
import os
import subprocess
import sys
from dataclasses import dataclass
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent


@dataclass(frozen=True)
class Repo:
    label: str
    path: Path
    key: str
    branch: str | None  # None: whichever branch is checked out


#: label, checkout, key file in ~/.ssh, branch. The split trees are ignored by
#: this repository, so a clone without them reports "absent" and moves on.
REPOS = (
    Repo("Untitled", ROOT, "qaz_untitled2", None),
    Repo("Vera-Bishop", ROOT / "split_repos" / "vera-bishop", "split_push", "main"),
    Repo("QAZ-Academy", ROOT / "split_repos" / "qaz-academy", "qaz_test", "main"),
    Repo("qaz-persona", ROOT / "split_repos" / "qaz-persona", "persona_push", "main"),
    Repo("StitchReaperOS", ROOT / "split_repos" / "stitchreaperos", "sro_push", "main"),
)


class PushError(Exception):
    pass


def git(repo: Repo, *args: str, key: str | None = None) -> str:
    env = dict(os.environ)
    if key:
        env["GIT_SSH_COMMAND"] = (
            f"ssh -i {key} -o IdentitiesOnly=yes -o BatchMode=yes "
            "-o StrictHostKeyChecking=accept-new"
        )
    done = subprocess.run(
        ["git", "-C", str(repo.path), *args],
        env=env,
        text=True,
        stdout=subprocess.PIPE,
        stderr=subprocess.STDOUT,
    )
    if done.returncode != 0:
        raise PushError(done.stdout.strip() or f"git {' '.join(args)} failed")
    return done.stdout.strip()


def short(sha: str) -> str:
    return sha[:7] if sha else "(none)"


def branch_of(repo: Repo) -> str:
    if repo.branch:
        return repo.branch
    name = git(repo, "rev-parse", "--abbrev-ref", "HEAD")
    if name == "HEAD":
        raise PushError("detached HEAD; name the branch in REPOS to push it")
    return name


def remote_head(repo: Repo, branch: str, key: str) -> str:
    out = git(repo, "ls-remote", "origin", f"refs/heads/{branch}", key=key)
    return out.split()[0] if out else ""


def git_ok(repo: Repo, *args: str) -> bool:
    try:
        git(repo, *args)
        return True
    except PushError:
        return False


def ahead_count(repo: Repo, remote: str) -> str:
    """Commits the local branch has that the remote branch does not.

    Only computable when the remote commit is present locally; after a fetch or
    a push it always is. Otherwise the answer is "?" rather than a guess.
    """
    if remote and git_ok(repo, "cat-file", "-e", f"{remote}^{{commit}}"):
        return git(repo, "rev-list", "--count", f"{remote}..HEAD")
    return "?"


STATUS_COLUMNS = ("repository", "branch", "worktree", "head", "remote", "ahead")


def status_row(repo: Repo) -> tuple[tuple[str, ...], bool, bool]:
    """(columns, level, readable).

    ``level`` means the worktree is clean and the heads agree; ``readable``
    means the remote could actually be asked. Drift is a report, not an error —
    the table exists to be read — so only an unreadable remote is unhealthy.
    """
    if not repo.path.exists():
        return (repo.label, "-", "absent", "-", "-", "-"), True, True
    key_path = Path.home() / ".ssh" / repo.key
    if not key_path.exists():
        return (repo.label, "-", "no-key", "-", "-", "-"), False, False

    branch = branch_of(repo)
    dirty = [line for line in git(repo, "status", "--porcelain").splitlines() if line]
    local = git(repo, "rev-parse", "HEAD")
    remote = remote_head(repo, branch, str(key_path))
    worktree = f"{len(dirty)} changed" if dirty else "clean"
    row = (repo.label, branch, worktree, short(local), short(remote) or "(none)",
           ahead_count(repo, remote))
    return row, bool(not dirty and local == remote), True


def print_status(chosen: list[Repo]) -> int:
    rows = []
    level = unreadable = 0
    for repo in chosen:
        row, is_level, readable = status_row(repo)
        rows.append(row)
        level += 1 if is_level else 0
        unreadable += 0 if readable else 1

    widths = [max(len(str(row[i])) for row in rows + [STATUS_COLUMNS])
              for i in range(len(STATUS_COLUMNS))]
    print("  ".join(h.ljust(w) for h, w in zip(STATUS_COLUMNS, widths)))
    print("  ".join("-" * w for w in widths))
    for row in rows:
        print("  ".join(str(cell).ljust(w) for cell, w in zip(row, widths)))

    print(f"\n{len(rows)} repos · {level} clean and level · "
          f"{len(rows) - level} with work to push")
    if unreadable:
        print(f"{unreadable} remote(s) could not be read; see the worktree column.")
    return 1 if unreadable else 0


def push(repo: Repo, key: str, dry_run: bool) -> tuple[bool, str]:
    """Return (ok, one-line summary). Raises PushError on a refusal."""
    if not repo.path.exists():
        return True, "absent (no checkout here) — skipped"
    key_path = Path.home() / ".ssh" / key
    if not key_path.exists():
        raise PushError(f"no key at {key_path}; nothing can be pushed without it")

    dirty = [line for line in git(repo, "status", "--porcelain").splitlines() if line]
    if dirty:
        shown = "\n      ".join(dirty[:5])
        more = f"\n      … {len(dirty) - 5} more" if len(dirty) > 5 else ""
        raise PushError(f"{len(dirty)} uncommitted entries; commit first:\n      {shown}{more}")

    branch = branch_of(repo)
    local = git(repo, "rev-parse", "HEAD")
    before = remote_head(repo, branch, str(key_path))
    if local == before:
        return True, f"{branch} {short(local)} already current"

    if dry_run:
        return True, f"{branch} {short(before) or '(new)'} -> {short(local)} would push"

    git(repo, "push", "origin", branch, key=str(key_path))
    after = remote_head(repo, branch, str(key_path))
    if after != local:
        raise PushError(f"remote is {short(after)}, local is {short(local)} — push did not land")
    return True, f"{branch} {short(before) or '(new)'} -> {short(local)} pushed"


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--dry-run", action="store_true", help="report only; push nothing")
    parser.add_argument("--status", action="store_true",
                        help="one table of every repository; pushes nothing")
    parser.add_argument("--only", metavar="LABEL", help="one repository, by label")
    args = parser.parse_args(argv)

    chosen = [r for r in REPOS if not args.only or r.label == args.only]
    if not chosen:
        print(f"no repository labelled {args.only!r}; known: "
              + ", ".join(r.label for r in REPOS), file=sys.stderr)
        return 2

    if args.status:
        return print_status(chosen)

    pushed = current = 0
    failures = 0
    for repo in chosen:
        print(f"== {repo.label} · {repo.path.relative_to(ROOT) if repo.path != ROOT else '.'} ==")
        print(f"   key     {repo.key}")
        try:
            ok, line = push(repo, repo.key, args.dry_run)
        except PushError as exc:
            failures += 1
            print(f"   !!      {exc}")
            continue
        print(f"   result  {line}")
        if "pushed" in line:
            pushed += 1
        else:
            current += 1

    verb = "would push" if args.dry_run else "pushed"
    print(f"\n{len(chosen)} repos · {pushed} {verb} · {current} current or skipped · {failures} failed")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
