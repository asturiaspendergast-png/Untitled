# v1.8 validation report

Generated 2026-10-24 from `1.7-norwegian-sense-and-audio-alignment-fix`.

## Totals

- translation records: **360**
- distinct language profiles: **289** of 500 targeted
- schema fields enforced per record: **47**
- native-speaker verified / publication verified: **0 / 0** uncompromised

## Fields filled

| field | records |
|---|---|
| `local_audio` | 1 |
| `unique_language_profiles` | 360 |
| `target_language_profiles` | 360 |
| `remaining_language_profiles` | 360 |
| `coverage_definition` | 360 |
| `alternate_forms` | 307 |
| `evidence_level` | 296 |
| `dictionary_audit_edition` | 296 |
| `dictionary_audit_date` | 296 |
| `dictionary_audit_source` | 267 |
| `dictionary_audit_source_name` | 267 |
| `dictionary_audit_form` | 267 |
| `dictionary_audit_note` | 267 |

## Issues found

- A-004 apple: coverage target already met (102/100) yet remaining_candidates_needed=14; retained as a source-expansion wish, flagged not corrected

## What v1.8 does not claim

No translation was added, guessed or 
promoted. No dictionary, acoustic, native-speaker or publication evidence
was manufactured. Every record that previously lacked audit evidence now
says `UNKNOWN` / `NOT_AUDITED` explicitly instead of saying nothing.
