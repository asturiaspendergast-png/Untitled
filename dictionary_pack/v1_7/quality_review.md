# Translation Quality Review — v1.7

**Review date:** 2026-10-23 (America/Los_Angeles)
**Release status:** targeted sense/audio correction; pilot remains not publication-ready.

## Confirmed correction

The Cambridge English–Norwegian Dictionary page was rechecked for `address` at <https://dictionary.cambridge.org/dictionary/english-norwegian/address>. It distinguishes the location noun **adresse** from the formal-speech noun **tale**, and lists the example `presidentens tale` for “the presidential address”. [Cambridge English–Norwegian Dictionary](https://dictionary.cambridge.org/dictionary/english-norwegian/address)

In v1.6, one translation record combined the **formal-speech form `tale`** with sense id **A-003-S1 (postal/location address)** while its local audio caption and synthetic clip said **adresse**. Version 1.7 corrects the S1 form to `adresse`, keeps the matching bundled clip there, and adds a distinct S4 record for `tale` with a new local synthetic clip. This prevents both a semantic mismatch and an audio-label mismatch.

## Evidence and verification levels

- **Dictionary source checked:** the source lists or demonstrates a form for the named sense. It does not prove that every context or dialect is covered.
- **Text/audio label aligned:** the record's written form matches the clip's designated spoken text. This check was done for `adresse` and `tale`.
- **Acoustic pronunciation verified:** **not complete**. The clips use synthetic speech generated for offline practice. No competent Norwegian speaker has reviewed the sound, stress, or naturalness.
- **Native-speaker verified:** 0 records in this release.
- **Publication verified:** 0 records in this release.

## Counts after correction

| Headword | Distinct language profiles | Target | Remaining profiles | Sense-record rows |
|---|---:|---:|---:|---:|
| a | 20 | 100 | 80 | 20 |
| ability | 57 | 100 | 43 | 57 |
| address | 61 | 100 | 39 | 132 |
| apple | 102 | 100 | 0 | 102 |
| approximately | 49 | 100 | 51 | 49 |

Total distinct language profiles: **289** across the five headwords. Total translation sense-record rows: **360**. Rows with inherited or v1.7 direct dictionary evidence attached: **64**. The source-evidence CSV contains **70 inherited evidence rows**; 2 Norwegian entries received focused reconciliation in v1.7. Remaining records must not be described as reverified merely because the package was rebuilt.

## Context example

`presidentens tale` — “the presidential address” is included as a short dictionary-published collocation from the Cambridge English–Norwegian page. It is source-supported, but has not been independently reviewed by a native speaker. [Cambridge English–Norwegian Dictionary](https://dictionary.cambridge.org/dictionary/english-norwegian/address)

## Audio bundle checks

- Local audio files in the folder bundle: **114**.
- External audio URLs/fallbacks: **0**.
- Standalone audio tags embedded as data URLs: **105**.
- ZIP integrity: validated by `ZipFile.testzip()` after packaging.
- Remaining limitation: a correctly labelled synthetic clip is not evidence of correct native pronunciation.

## Release gate for future work

Before this pilot is published, have qualified speakers or translators review the written equivalent in context, relevant variety, example sentence, reading/romanization, and audio. Fix any disagreement in the structured JSON first, then regenerate the HTML and worksheets. Keep each source, sense, reading, and audio status separate.
