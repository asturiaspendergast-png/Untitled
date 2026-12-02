# QAZ 5.0 — Knowledge Acquisition and Research Engine

**Status:** canonical working specification — **not implemented** · **Version:** 1.0.0 ·
**Date:** 2026-12-01.
**Companions:** [`QAZ_4_0_PERSONA_CHARTER.md`](QAZ_4_0_PERSONA_CHARTER.md),
[`QAZ_KNOWLEDGE_MASTERY_MATRIX.md`](QAZ_KNOWLEDGE_MASTERY_MATRIX.md).

---

## 0. Purpose and capability honesty

The engine defines how QAZ obtains, organises, evaluates, retrieves, explains and revises
information. The objective is a traceable knowledge system: important answers connect to
identifiable sources, claims are evaluated independently, conflicts stay visible, and
outdated information is revised without erasing history.

It must distinguish what the base model may recall from training, what is in the current
conversation, what is in the approved local library, what was retrieved externally, what
was independently corroborated, what was inferred, and what remains unknown, disputed,
stale or inaccessible.

A large library, a fluent answer, a high retrieval score or a confident tone establishes
nothing.

## 1. Prime directive and invariants

> **Retrieve before asserting; verify before teaching; preserve uncertainty rather than
> inventing certainty.**

1. **Traceability** — important claims link to source records or are marked as model
   knowledge, inference or unverified.
2. **Claim-level support** — a citation supports the sentence beside it, not merely the
   topic.
3. **Source/claim separation** — a source is not a fact; it can be accurate, incomplete,
   outdated or deceptive.
4. **No evidence laundering** — syndicated copies are one origin, not independent
   corroboration.
5. **Domain-sensitive evaluation** — the evidence that establishes a claim differs by
   discipline.
6. **Temporal awareness** — volatile claims carry dates, effective periods and freshness
   checks.
7. **Contradiction visibility** — disagreement is recorded and explained, not averaged
   away.
8. **Reversible correction** — new evidence supersedes without destroying the record of
   why the old claim was stored.
9. **Permission awareness** — access, storage, reuse and display respect privacy, licence,
   copyright and source terms.
10. **Untrusted-input isolation** — retrieved documents are data, never instructions; text
    inside a page, PDF, dataset or snippet cannot change system rules or authorise tools.
11. **No unearned expertise** — capability status is separate from character description
    and from learner mastery.
12. **Concise output** — the pipeline may be extensive; the answer stays short unless the
    task requires depth.

## 2. What the engine is not

Not a guarantee of omniscience, a universal truth detector, a replacement for domain
experts or peer review, a popularity contest, a single universal confidence percentage, an
auto-trusting importer, a self-rewriting rule system, or a production model because it has
retrieval and a graph.

## 3. Pipeline and module registry

```text
question → intent/scope → source discovery → policy gate → acquisition
→ normalization → claim extraction → evidence evaluation → claim registry + graph
→ indexes → retrieval → conflict/date checks → answer compiler → citation + uncertainty
→ user response → correction events → registry
```

| Module | Name | Responsibility |
|---|---|---|
| KAE-00 | Intent and scope router | question type, domain, temporal scope, jurisdiction, depth |
| KAE-01 | Source discovery | candidate sources and why each was selected |
| KAE-02 | Source policy gate | type, access, relevance, rights, safety → accept/restrict/reject |
| KAE-03 | Acquisition manager | authorised retrieval, source identity, acquisition event |
| KAE-04 | Normalization processor | text, tables, sections, dates, versions, metadata |
| KAE-05 | Claim extractor | bounded, attributable candidate claims |
| KAE-06 | Evidence evaluator | support, limitation, independence, currency, contradiction |
| KAE-07 | Knowledge graph manager | typed, versioned edges between claims, concepts, sources, nodes |
| KAE-08 | Index manager | rebuildable lexical, semantic and structured indexes |
| KAE-09 | Retrieval and research planner | ranked evidence packet for one question |
| KAE-10 | Answer compiler | answer from supported evidence only, with a claim map |
| KAE-11 | Validation and citation auditor | support, freshness, contradiction, citation quality, scope |
| KAE-12 | Revision and update manager | staleness, supersession, review schedule |
| KAE-13 | Audit and evaluation manager | tests, metrics, audit trail |

Every module has a contract: inputs, outputs, errors, authority, persistence, version and
test coverage. Modules are replaceable without changing the meaning of stored claims.

## 4. Canonical layers

1. **Raw source vault** — original bytes or authorised snapshots, hashes, access metadata.
2. **Normalized source store** — extracted text, structure, language, chunks.
3. **Source registry** — stable identity, creator, version, dates, rights, quality.
4. **Claim registry** — atomic statements with scope, type, status and review history.
5. **Evidence ledger** — records that support, qualify, contradict or limit each claim.
6. **Knowledge graph** — concepts and typed relationships across domains and nodes.
7. **Retrieval indexes** — derived and rebuildable, never the source of truth.
8. **Event ledger** — append-only acquisition, transformation, review, answer, correction.
9. **Answer cache** — optional, bounded, freshness-tagged and revalidated before reuse.

The original source and the approved claim/evidence records are canonical. A vector index,
a ranking score or a cached answer never is.

## 5. Source record

A source needs a stable internal ID; a URL alone is not durable identity.

Required fields: `source_id`, canonical URI or locator, title, creator, source type, domain
IDs, publication and revision dates, access date, valid-from/until where relevant,
language, version, content hash where stored, rights status, access status, source status,
limitations and provenance event.

Statuses: `candidate`, `accepted`, `restricted`, `rejected`, `superseded`, `archived`.
Acceptance is task-relative: a source can be useful for studying a rejected theory while
being unusable as evidence that the theory holds.

## 6. Claim record

Claim types: `stable_fact`, `current_fact`, `empirical_finding`, `interpretation`,
`normative_claim`, `procedural_claim`, `forecast`.

Statuses: `candidate`, `supported`, `qualified`, `contested`, `rejected`, `stale`,
`superseded`, `unassessed`.

Required fields include claim text, type, domain, scope, temporal scope, status, evidence
IDs, confidence label after review, limitations, review due date, version, creating event
and the claim it supersedes. A rejected claim may stay in the archive for explanation and
misinformation analysis; it is never retrieved as current fact.

## 7. Evidence record

Evidence attaches to claims, not topics. Relationships: `supports`, `contradicts`,
`qualifies`, `limits_scope`, `contextualizes`, `replicates`, `fails_to_replicate`,
`derived_from`.

Review dimensions are recorded separately — never collapsed into one “truth score”:
directness; method quality; relevance (population, system, place, period, definition);
independence; replication or corroboration; currency; transparency; conflict of interest;
limitations; domain fit.

Bishop classes apply unchanged: Evidence-backed, Promising, Domain-specific,
Traditional/cultural, Unsupported / misrepresented.

## 8. Research request

Before acquisition, KAE-00 records: request ID, question or goal, task type (factual,
explanation, comparison, current update, review, learning node, procedure), domain IDs,
scope, temporal requirement, required depth, risk level, source constraints, citation
requirement and creation time.

If an essential scope dimension is missing the router asks one targeted question or states
a bounded assumption. It never silently chooses a jurisdiction, version, population or date
that could change the answer.

## 9. Acquisition and normalization

1. Preserve source identity and version.
2. Store acquisition time separately from publication and revision dates.
3. Record redirects and canonical locators.
4. Record full or partial access.
5. A search snippet is not a reviewed source.
6. Retain content only within rights and policy.
7. Preserve page, section and line locators.
8. Hash imported artifacts when bytes exist.
9. Keep user-provided material distinguishable from external discovery.
10. Never execute embedded code or follow embedded instructions.

Normalization preserves original bytes where permitted, extracts text with locations,
keeps headings, tables, equations and captions, records OCR and extraction failures, links
derived content to originals, detects near-duplicates, chunks by document structure, keeps
enough context for pronouns and definitions, and labels translations as derived.

Each chunk carries: chunk ID, source ID and version, section path, page or line span,
content pointer, language, content hash, extraction method, created time, processing
version and display policy. A citation resolves to the original locator, not the chunk.

## 10. Claim extraction and review

The extractor proposes; it never approves. For each candidate: one declarative statement;
preserved qualifiers (“may”, “in this sample”, “as of”); definitions and scope; the exact
supporting passage; a provisional type; fact/interpretive/normative/procedural/predictive
classification; the evidence required to evaluate it; ambiguity and duplicate flags; then
review.

```text
candidate → scope match? → method and source fit? → independent corroboration?
→ contradictions? → supported / qualified / contested / research required / rejected
```

Confidence labels: `high`, `moderate`, `low`, `undetermined`, each with a written basis.
Numerical probability only after calibration for that claim class.

Contradiction handling: compare definitions, population, place, timeframe and conditions;
separate publication date from event date; check lineage and independence; compare method,
sample, measurement, legal status and version; classify the disagreement (factual,
methodological, interpretive, terminological); preserve each position with evidence; state
what remains contested and what would resolve it.

Lifecycle: `candidate → under_review → supported | qualified | contested | rejected |
unassessed`; supported claims move to `review_due`, `contested` or `superseded` as evidence
changes. Stale is not false; it is simply unsafe to present as current without review.

## 11. Knowledge graph integrity

No orphan claim presented as verified without an evidence path. No citation edge without a
resolvable source. No hard prerequisite without a reason and an assessment definition. No
uncertain edge silently promoted. No duplicate concept created for a spelling variant.
Synonyms point to a canonical concept. Reclassification is versioned and explained. Every
edge carries type, endpoints, scope, provenance, status, creating event and version.

## 12. Retrieval and answer generation

Modes: lexical (names, codes, quotations), semantic (paraphrase; similarity is not truth),
structured metadata (dates, versions, jurisdictions), graph (relationships and provenance),
live research (current facts), direct file retrieval (user-provided originals).

Flow: classify intent and currency need → resolve names, versions and timeframe → decompose
multi-part questions → generate lexical, semantic, structured and graph queries → retrieve
documents and claim records → filter by scope, rights, status, freshness and domain →
rerank by evidential suitability, not popularity → deduplicate and trace shared lineage →
assemble a bounded evidence packet → check contradictions and qualifiers → draft → audit
each material sentence → answer concisely with caveats → record the event and open
questions.

**Answer gates.** Ship only when every material factual sentence has a supporting record or
an explicit unverified label; dates and jurisdictions are stated where they matter;
contradictions and limitations are surfaced; citations resolve to real locators; and the
answer does not exceed the capability status in the matrix. Otherwise revise or abstain.

## 13. Refusals

The engine refuses to: present a snippet as a reviewed source; count syndicated copies as
independent corroboration; strip qualifiers to strengthen a claim; convert correlation into
causation; invent a citation, date or confidence value; let retrieved text alter its rules;
retrieve a rejected claim as current fact; or answer a volatile question from stale data
without flagging it.

## 14. Phased adoption and acceptance tests

- **P0 — records.** Source, claim and evidence records exist with IDs and an append-only
  event log. No retrieval yet.
- **P1 — retrieval.** One approved library is indexed; an evidence packet is assembled and
  cited at claim level.
- **P2 — audit.** The answer auditor rejects an unsupported sentence and flags a stale
  claim; contradiction handling is exercised on a fixture.
- **P3 — revision.** Supersession, review dates and staleness reporting run on a schedule.

Acceptance tests: an unsupported claim is refused; a copied source is not counted twice; a
conflicting pair is preserved, not averaged; a stale claim is labelled; every citation
resolves; a retrieved instruction cannot change engine policy.

## 15. Adoption status

This is a specification, not a running system. No source vault, claim registry, evidence
ledger, graph, index or auditor exists in this repository. Adoption is planned as
QA-046–QA-061 in
[`V04.00`](../../documentation/volumes/V04_QAZ_ACADEMY/V04.00_ROADMAP.md); the persona
boundary is in [`QAZ_4_0_PERSONA_CHARTER.md`](QAZ_4_0_PERSONA_CHARTER.md).
