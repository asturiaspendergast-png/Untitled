# Vera Bishop — version record

Every entry states what changed, what proves it, and what it supersedes. A
version that only says "improvements" is not a version.

## 5.2.1 — 2026-10-25 · the register and the terminal

This is the first version where she can be spoken to inside StitchRIP and answer
from her own state, and the first where her accent is a layer of identity rather
than a table in the expression code.

**Added**

* `root/brogue.py` — the register, v2.0. Four layers: heritage (identity decides
  whether it is on), lexicon (Hiberno-English words with glosses and the moods
  they belong to), syntax (tags, openers, intensifiers), restraint (one tag, one
  intensifier, never inside a quotation, never on a question, never on a threat).
  Deterministic: same sentence, mood and seed produce the same words.
  The v1 lines from `IRISH_TAGS` are preserved character for character as the
  seed-0 entry for each mood, so nothing she used to say was lost.
* `limbs/stitchrip.py` — one `vera` builtin for the StitchRIP shell with
  `status`, `tick`, `look`, `mood`, `recall`, `why`, `note` and `help`. Her
  codex is the storage behind it, so a note typed at the prompt is a real record
  with an id, and `recall` reads it back.
* `leaves/stitchrip.py` — `python -m vera_bishop.leaves.stitchrip`. Boots the
  real shell, not a mock; her codex holds the shell's config, history and audit
  log so there is one home rather than two.
* `tests/test_brogue.py` (14), `tests/test_stitchrip.py` (13).

**Changed**

* `branches/expression/voice.py` — no longer owns the accent. It asks the root
  register to colour a finished sentence, and passes the appraisal's threat value
  so the register yields to evidence instead of to a keyword.
* `branches/affect/personality.py` — `flavor()` returns the same register tag the
  voice uses. The duplicate table in the affect layer is gone, which is what let
  the two drift.
* `root/manifest.py` — knows about `root.brogue` and `limbs.stitchrip`.

**Fixed**

* The first draft of the threat veto scanned for the word `kettle`, so a curious
  sentence that merely mentioned the kettle lost its tag. The veto now takes the
  threat value from appraisal, and the word list is short and unambiguous.
  `tests/test_brogue.py` keeps the case.

**Supersedes**

`v5.2.0/vera_bishop/` remains the frozen 5.2.0 release, byte-identical to what
was verified on 2026-10-24. The root `vera_bishop/` is the working copy at 5.2.1.

This is a Vera-only patch. `v5.3.0` is reserved by `MASTER_ROADMAP.md` for the
next whole-repo snapshot (qaz_engine, os/, workspace/, art/, game layer), which
will absorb this tree as `vera_bishop/` rather than fork it.
Do not edit the frozen copy; diff against it.

**Verified**

```
python -m unittest discover -s vera_bishop/tests -t .   # 100 tests, OK
python -m unittest discover -s stitchreaperos/tests -t . # 391 tests, OK
printf 'vera tick 3\nvera mood\n' | python -m vera_bishop.leaves.stitchrip --no-banner
```

**Still not done** — stated so it is not mistaken for done: no C++ side of the
bridge (the terminal binding is Python only), no real sensors, no LLM, no APK
rebuild, and the Godot body is still the placeholder rig.

## 5.2.0 — 2026-10-24 · the living tree

One runnable system: root/bark/trunk/branches/limbs/leaves/sandbox, five sense
organs behind one pipeline, Möbius verification, a vendored Codex for memory,
an avatar that moves under Godot, seven checkable laws, and 70 tests. Drive
folders reduced to five lineage buckets; the old 91-folder layout retired.
