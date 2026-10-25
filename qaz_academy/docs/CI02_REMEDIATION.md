# CI-02 Remediation — the unsafe file example

## 1. Finding

The Notion review of CI-02 v2.3 identified two lessons — `CI-02-SC-06-T-03` (validation at trust
boundaries) and `CI-02-SC-06-T-07` (error messages and safe fallbacks) — that shared a snippet
which:

1. opened a **relative** path named `example.txt` in write/truncate mode;
2. wrote and read it;
3. deleted it.

If a learner ran that snippet from an ordinary directory, it could overwrite and delete a real
file with the same name. The example did not create a disposable directory and did not prove
that the path was safe.

The other review finding is also relevant: the pack had 67 lesson records but only 35 distinct
worked-code bodies, with 32 repeated placements. A repeated example is not automatically wrong,
but it needs a pedagogical reason and a contrasting case.

## 2. v5 policy

- A file example must create its own isolated workspace and clean it up.
- A relative-path write is not acceptable as a teaching default.
- A deletion must be the cleanup of something the example created, not a path supplied by the
  caller.
- A code example must be executed in review, in the runtime it claims.
- An example that cannot be executed is labelled conceptual, not presented as tested.

The validator enforces the first three rules by scanning every `code` field in the Programming
track for relative `example.txt`/`output.txt` writes, bare `unlink()` and unsafe `rm -rf /`
patterns.

## 3. Safe replacement pattern

This is the pattern used in `PROG-L1-03-01`:

```python
from pathlib import Path
import tempfile

with tempfile.TemporaryDirectory() as workspace:
    target = Path(workspace) / "note.txt"
    target.write_text("isolated write\n", encoding="utf-8")
    text = target.read_text(encoding="utf-8")
    print(text.strip())
# The directory and its contents are removed when the with-block exits.
```

Why this is safe:

- the path is created by the standard library, not by the learner's current directory;
- the write is inside a directory that the example owns;
- cleanup is automatic and scoped;
- the example does not delete an arbitrary path;
- the learner can inspect the boundary (`workspace`) and the lifetime (`with`).

## 4. What the learner should be able to explain

- Why a relative path is ambiguous in a teaching example.
- What `TemporaryDirectory` guarantees and what it does not (it removes the directory tree, but a
  process crash or an open handle can still leave residue).
- Why "it worked on my machine" is not a safety proof.
- How to test that the cleanup actually happened.

## 5. Replacement lessons

The unsafe content is not reproduced in the v5 catalog. The following lessons carry the safe
pattern or the reasoning:

- `PROG-L1-03-01` — Isolated File I/O
- `PROG-L1-03-02` — Exceptions and Causes
- `PROG-L1-03-03` — JSON and CSV Round-Trip
- `PROG-L4-02-03` — Secrets and Dependency Risk
- `PROG-L3-01-03` — Sanitizers and Undefined Behaviour

The v2.3 archive remains a historical record. v5 is a new release, not a silent patch of the old
ZIP.
