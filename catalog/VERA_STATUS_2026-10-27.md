# VERA BISHOP — the 5.2.16 session: what shipped, what did not

> **Historical session record (2026-10-27); not current status or plan.** Current planning: [documentation/00_MASTER_PLAN.md](../documentation/00_MASTER_PLAN.md).

Date: 2026-10-27. Implementation commit `99a5a57`; snapshot index `23cd345`.
This is the review of one session, not a replacement for
`VERA_STATUS_2026-10-26.md` (the full project inventory) or
`VERA_PRIORITIES_2026-10-26.md` (the ordered backlog). Every number below was
produced by a command in this tree; nothing is estimated.

## 1. What shipped

### One tick, one commit

`vera_bishop/trunk/commit.py` — the tick's ten JSON stores are rendered into
`tick.json` and that single rename is the commit point. The stores are then
written from the staged text; the journal is unlinked after the last file. A
cut-short apply leaves `tick.json`, and `vera_bishop.build()` replays it before
opening any store, so body, memory, goals and the rest land on the same tick.
Entries are snapshots rather than deltas, so applying the same journal twice is
byte-identical.

The journaled set: `causal.json`, `body.json`, `memory_lifecycle.json`,
`reinforcement.json`, `adaptation.json`, `association.json`,
`contradictions.json`, `consolidation.json`, `intentions.json`, `points.json`.

### The trust rule and the objection

`vera_bishop/branches/memory/points.py` — every observed point carries a flag
tag, `known:true` or `known:false`, with `deceived` and `reverified` as history.
**Trust is exactly the last flag being true.** A false point is never trusted,
and a point with no record is not trusted either. Therefore:

* derivation may propose a `move` goal for something out of sight only from a
  trusted point;
* a recollection cue is followed only when its subject is still trusted;
* a `move` goal to a point that is found empty is abandoned on that tick.

When a point that was true is found empty underfoot, the flag flips and one
observable objection is owed. She says it once (`speak`, target `deception`);
the sentence names the subject and says it was there when she last looked.
Seeing the subject again at a new point re-trusts the new point without erasing
that it lied. Flags and objections persist in `points.json`, inside the same
commit.

Absence is judged on the world's raw transduction, not the tick's capped
`PerceptSet` — the first measurement flagged the kettle as missing because five
more salient objects filled the sight organ while it stood within arm's reach.
That bug was found and fixed before this snapshot.

## 2. Measured evidence

`python -m vera_bishop.tools.tick_commit_probe`

```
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
```

`python -m vera_bishop.tools.point_trust_probe`

```
observed              26 ticks, cat ['known:true'] at (3.1, 2.0)
  summary             {'support': 9, 'last_tick': 9}
goal while true       move:cat:26  remembered=True
cat leaves            she walks to the remembered point
  objection           tick 27 speak -> 'cat was there when I last looked, and it is not there now. Something moved it and did not say so. This is grand altogether.'
  flag                ['known:false', 'deceived'] (was tick 26, falsifications=1)
  pending             None (an objection is said once)
  goals abandoned     []
goal while false      none  remembered=False
restart               tick 28, flag=false ['known:false', 'deceived']
cat returns           ['known:true', 'deceived', 'reverified'] at (4.0, 1.0)
goal after reverify   move:cat:29  remembered=True
note                  the default sandbox does not remove things, so the probe takes the cat out to produce a true->false transition
```

`python -m unittest discover -s vera_bishop/tests -t .`

```
Ran 480 tests
OK (skipped=5)
```

`python -m vera_bishop.tools.recovery_smoke --check` → exit 0;
`archive_extract/vera_core_v1/SMOKE.json` is current.

New coverage: `tests/test_tick_commit.py` (13 tests) and
`tests/test_point_trust.py` (23 tests). Two `test_body_persistence` cases were
rewritten to the new commit contract — their old scenario, a body save
succeeding and a later save failing, no longer exists because the set commits
or none of it does. The replacements assert that a committed tick is recovered
rather than replayed and that an uncommitted tick still records its burn once.
No other test was weakened or deleted.

The transcript's `goals abandoned []` is not a failure of the abandonment
path: that move goal had already completed on arrival before the cat was
removed. Abandonment is pinned separately by
`test_a_goal_to_a_point_that_lied_is_abandoned`.

## 3. What was not done, and what the probes do not show

* **The Codex is outside the journal.** It is live SQLite with its own
  transactions; staging an open database would be a copy, not a commit. The
  boundary is stated in `trunk/commit.py` and the docs, not implied.
* **The trust ledger is bounded and narrow.** 128 points, oldest contact
  evicted; 8 objections. One point per subject: two objects sharing a label
  overwrite each other, and there is no reconciliation of two remembered places
  for the same subject, no source ranking, no who-moved-what.
* **"Deception" is an observation, not an attribution of intent.** The module
  records that a trusted point stopped holding. It does not claim a person, a
  cat or the room is responsible, and it has no theory of mind.
* **The true→false transition in the probe is staged.** The default sandbox
  never removes anything, so the probe takes the cat out of a controlled world.
  A default run raises no objection, and a test pins that.
* **No in-engine check ran.** `GODOT_BIN` is unset in this workspace, so only
  Python-tick checks ran. Nothing here proves the Godot scene renders or that
  the avatar moved.
* **No real sensors, no APK, no LLM conversation.** The APK needs export
  templates, a JDK and an Android SDK; sensors need hardware; language remains
  template-built from percepts so it cannot hallucinate.
* **The archive is not in Drive.** The Drive actions accept text or a
  previously staged S3 key; no action here stages a local file, and
  upload-from-URL would require a public link. The zip and its SHA-256 are in
  `deliverables/drive/VERA_BISHOP_SNAPSHOT_5.2.16_2026-10-27.md`; the owner
  must drop it into the folder.

## 4. What is next, in the owner's order

1. **QAZ Phase 4 decision** — reviewed synonym layer or embeddings. Measure the
   chosen adapter against the committed gold set before building it; Phase 3
   attributed the 46% paraphrase miss to corpus vocabulary, not ranking.
2. **Android host protocol** — the only Android work verifiable here: specify
   the protocol and implement the Python reference. Kotlin needs a JDK and SDK
   this workspace does not have.
3. **Checkpoints (107) / entity identity (109)** — parked by the owner until a
   concrete observable behaviour is named. No code should guess one.
4. **Blocked or deliberate seams** — real sensors; the APK build; LLM
   conversation. The Grok archives and `Vera stuff.zip` are still absent from
   this workspace and need to be uploaded before anything in them can be
   classified.

`catalog/VERA_PRIORITIES_2026-10-26.md` carries the same order and marks the
crash and trust items closed.

## 5. How to check this review

```bash
python -m unittest discover -s vera_bishop/tests -t .   # 480 tests, OK, 5 skipped
python -m unittest vera_bishop.tests.test_tick_commit -v
python -m unittest vera_bishop.tests.test_point_trust -v
python -m vera_bishop.tools.tick_commit_probe
python -m vera_bishop.tools.point_trust_probe
python -m vera_bishop.tools.recovery_smoke --check
```
