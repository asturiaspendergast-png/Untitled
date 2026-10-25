# QAZ Academy — Governance and Review

## 1. Status vocabulary

| Status | Meaning | May be taught? | May be called canonical? |
|---|---|---|---|
| `candidate` | imported, generated or unverified; provenance may be incomplete | as a labelled draft | no |
| `authored` | specification and prose written; internal consistency checked | yes, with review caveat | no |
| `reviewed` | specialist checked claims, ran examples, piloted assessment | yes | yes, for the recorded scope |

v5 ships `authored` content. It does not silently promote anything to `reviewed`.

## 2. Review workflow

1. **Scope** — identify the lesson, the claims and the declared runtimes.
2. **Source check** — every non-obvious claim maps to a source id, section and version.
3. **Execution** — run every code, command or calculation example in an isolated environment.
4. **Assessment pilot** — try the acceptance task with a learner or a realistic proxy.
5. **Bias and accessibility check** — language, examples, image dependence, time pressure.
6. **Decision** — accept, revise, split, merge or retire. Record the reviewer, date and reason.
7. **Archive** — keep the reviewed version and the previous version; never rewrite history.

A review that only reads the prose is an editorial pass, not a subject review.

## 3. Source rules

- Prefer primary documentation and open textbooks.
- Record the edition or version when a claim depends on one.
- A URL is not a citation unless it resolves to the claim.
- A dictionary entry proves a form, not a pronunciation or a native-speaker's acceptance.
- A language model is not a source.
- A source that disappears must be replaced with an archived copy or a note.

## 4. Change control

- `MAJOR` — changes the curriculum law, mastery scale or prerequisite semantics.
- `MINOR` — adds or removes modules/lessons, changes a track's scope.
- `PATCH` — fixes prose, code, sources or metadata without changing scope.

Every release records:

- version and date;
- counts by track, level and status;
- checks that ran and their results;
- known gaps and review gates;
- the commit that produced it.

## 5. Duplicate and conflict policy

The Notion CI-02 review found 67 lesson records but only 35 distinct worked-code bodies. v5 does
not copy those duplicates. The rule is:

- a repeated example must have a written pedagogical reason and a contrasting second example;
- if there is no reason, replace it with a topic-specific example;
- two lessons may share a *pattern*, but not an unexplained identical code body.

The CI-03 pack mixed natural-language learning with language-runtime labels. v5 separates
`LANG-*` (natural language) from `PROG-*` (programming). A future crosswalk may connect them, but
they are not the same lesson.

## 6. Safety rules for examples

- File examples write only inside a temporary directory the example creates.
- Network examples bind loopback and do not target arbitrary hosts.
- Destructive commands are never the default path; a lab that breaks something must state the
  isolation boundary and the recovery step.
- Secrets never appear in lesson code, tests or the catalog.
- A code example that cannot be run in the declared runtime is marked as conceptual.

## 7. Release gate for v5

The v5 gate is **structural**, not subject-complete:

- catalog parses and validates;
- prerequisite graph is acyclic;
- every module has outcomes, a lab and an acceptance task;
- every lesson has focus, task, evidence and duration;
- every source id resolves;
- every full pack has all 13 sections;
- programming examples pass the isolation scan;
- math bridge targets exist in the placement engine;
- site builds and contains the full catalog;
- CLI commands work from a clean checkout.

Subject review and learner pilots are the next gate and are explicitly not claimed.
