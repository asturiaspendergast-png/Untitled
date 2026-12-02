# VERA BISHOP — 5.2.16 snapshot index

> **Historical snapshot record.** Current planning: [documentation/00_MASTER_PLAN.md](../../documentation/00_MASTER_PLAN.md).

Date: 2026-10-27
Repo commit: 99a5a57 (branch catalog-pass)
Previous snapshot: 894dd26 (5.2.15, intentions from consolidated memory)

## Archive

Name: VERA_BISHOP_5.2.16_99a5a57_2026-10-27.zip
Size: 4.4 MB, 711 entries (652 files), 21,125,985 bytes uncompressed
SHA-256: f282a7967e9d86e0ab04dbfc0b607fb090f3b440f97658d3a663fe3e248364e5

Built with:

    git archive --format=zip --prefix=VERA_BISHOP_5.2.16/ \
      -o VERA_BISHOP_5.2.16_99a5a57_2026-10-27.zip HEAD -- \
      vera_bishop qaz_academy stitchreaperos catalog scripts deliverables \
      README.md MASTER_ROADMAP.md

Contents: qaz_academy (398 files), vera_bishop (166), stitchreaperos (37),
catalog (33), scripts (15), deliverables (1), README and MASTER_ROADMAP.
Excluded: .git, caches, generated site, and the untouched release archives
v0.4.0/, v5.2.0/, drive_dl/, archive_extract/, math_engine/, intake/.

Delivery note (unchanged): the Drive integration accepts only text bodies or a
previously staged object, so this archive cannot be uploaded from the
workspace. It is opened in the file panel and needs to be dropped into the
folder by the owner; the SHA-256 above proves the copy.

## Behaviour change

**One tick, one commit.** Before 5.2.16 the tick wrote ten stores one file at a
time. Each `os.replace` was atomic; the set was not. A crash between the body
rename and the memory-lifecycle rename left a body at tick N and memory at
N-1: the tick had happened, and its records were gone. `trunk/commit.py`
stages every store's next content into `tick.json` and renames it once. That
rename is the commit point. The ten files are then written from the staged
text and the journal is unlinked. `vera_bishop.build()` replays a journal left
by a cut-short apply before opening any store, so the whole set lands on the
committed tick. Replaying the same journal twice writes the same bytes, because
each entry is a snapshot, not a delta. The Codex stays outside the journal: it
is live SQLite with its own transactions, and that boundary is stated rather
than implied.

**A point is trusted only while true.** `branches/memory/points.py` records
where a subject was and flags it `known:true` or `known:false`, with `deceived`
and `reverified` as history tags. Trust is exactly the last flag being true: a
false point is never trusted, and a subject with no record is not trusted
either. Derivation may now propose a `move` goal for something out of sight,
but only from a trusted point; a cue for a place that lied is dropped, and an
open move goal to a point that is found empty is abandoned on that tick. The
owner's rule for a true point found false is an **observable objection**: she
speaks once, naming the subject and saying it was there when she last looked
(`speak`, target `deception`). Seeing the subject again at a new point
re-trusts the new point without erasing that it lied. Flags, objections and
acknowledgements persist in `points.json`, inside the same commit.

Absence is judged on the world's **raw transduction**, not the tick's capped
`PerceptSet`: the first measurement flagged the kettle as missing because five
more salient objects filled the sight organ while it stood within arm's reach.
That bug was found and fixed before this snapshot.

## Probe output (actually run)

    python -m vera_bishop.tools.tick_commit_probe

    steady                3 ticks, 10 stores staged and applied, cleared=True
      store clocks        body=3 memory=3 intentions=3
    crash                 cut after body.json, before memory_lifecycle.json (crashed=True)
      journal             tick 11, 10 entries, left in place
      mixed on disk       body=11 memory=10 intentions=11
      memory at tick 11  0 records on disk (this is the old lost-tick window)
    recover               build() replayed 10 stores, ok=True, cleared=True
      aligned             body=11 memory=11 intentions=11 resumed=11
      memory restored     tick 11: 3 records
      journal             present=False
    replay again          byte-identical=True
    journaled stores      adaptation.json, association.json, body.json, causal.json, consolidation.json, contradictions.json, intentions.json, memory_lifecycle.json, points.json, reinforcement.json
    codex journaled       False (live SQLite, its own transactions)

    python -m vera_bishop.tools.point_trust_probe

    observed              26 ticks, cat ['known:true'] at (3.1, 2.0)
      summary             {'support': 9, 'last_tick': 9}
    goal while true       move:cat:26  remembered=True
      trusted points      ['cat', 'draft', 'kettle', 'knife', 'lamp', 'moth', 'tea', 'window_frame']
    cat leaves            she walks to the remembered point
      objection           tick 27 speak -> 'cat was there when I last looked, and it is not there now. Something moved it and did not say so. This is grand altogether.'
      flag                ['known:false', 'deceived'] (was tick 26, falsifications=1)
      pending             None (an objection is said once)
      goals abandoned     []
    goal while false      none  remembered=False
    restart               tick 28, flag=false ['known:false', 'deceived']
      trusted after       ['draft', 'kettle', 'knife', 'lamp', 'moth', 'shelf_edge', 'tea', 'window_frame']
    cat returns           ['known:true', 'deceived', 'reverified'] at (4.0, 1.0) (sightings=27, falsifications=1)
    goal after reverify   move:cat:29  remembered=True
    note                  the default sandbox does not remove things, so the probe takes the cat out to produce a true->false transition

Demonstrated: a cut-short apply leaves a mixed disk and a journal; reopening
lands all ten stores on the committed tick, restores that tick's three life
records, and a second replay is byte-identical. Separately: a trusted point
becomes a move goal, the cat's removal produces one spoken objection, the flag
persists across restart, a false point cannot become a goal, and seeing the cat
again re-trusts the new point with the lie still in its tags.

Note on the probe's `goals abandoned []`: the move goal had already completed
on arrival before the cat was removed, so there was no open goal left to
abandon in that transcript. The abandonment path itself is pinned by
`test_a_goal_to_a_point_that_lied_is_abandoned`.

Not demonstrated: any in-engine behaviour — `GODOT_BIN` is unset, so only
Python-tick checks ran. The probe's true→false transition is produced by
removing the cat from a controlled world, not by the default sandbox.

## Verification

    python -m unittest discover -s vera_bishop/tests -t .
      -> Ran 480 tests, OK (skipped=5)

    python -m unittest vera_bishop.tests.test_tick_commit -v
      -> 13 tests, OK

    python -m unittest vera_bishop.tests.test_point_trust -v
      -> 23 tests, OK

    python -m vera_bishop.tools.recovery_smoke --check
      -> exit 0; archive_extract/vera_core_v1/SMOKE.json is current

Runtime code is 20,516 lines of Python outside `tests/`
(`find vera_bishop -name '*.py' -not -path '*/tests/*' | xargs wc -l`).
Two `test_body_persistence` cases were rewritten to the new commit contract:
their old scenario — a body save succeeding and a later save failing — no
longer exists, because the whole set commits or none of it does. The
replacements assert that a committed tick is recovered rather than replayed and
that an uncommitted tick still records its burn exactly once. No other test was
weakened or deleted.

## Restore

    unzip VERA_BISHOP_5.2.16_99a5a57_2026-10-27.zip
    cd VERA_BISHOP_5.2.16
    python -m unittest discover -s vera_bishop/tests -t .
    python -m vera_bishop.tools.tick_commit_probe
    python -m vera_bishop.tools.point_trust_probe
    python -m vera_bishop.leaves.headless --ticks 40

Standard library only; no network, no third-party runtime dependency.

## What remains, in recommended order

1. QAZ Phase 4 — owner decision: reviewed synonym layer or embeddings. Measure
   the chosen adapter against the committed gold set before building it.
2. Android host protocol — the only Android work verifiable here; specify it
   and implement the Python reference. Kotlin needs a JDK and SDK this
   workspace does not have.
3. Parked by the owner: checkpoints (107), entity identity (109) — no
   observable behaviour has been defined for them yet.
4. Blocked or deliberate seams: real sensors; the APK build (export templates,
   JDK, Android SDK); LLM conversation (language is template-built so it cannot
   hallucinate).
5. The Grok workspace archives and `Vera stuff.zip` are still absent from this
   workspace; they need to be uploaded before anything in them can be
   classified or converted.
