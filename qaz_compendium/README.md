# QAZ // PROGRAMMING COMPENDIUM — QAZ Edition 1.0

**Compiled:** 22 December 2026  
**Research snapshot retained:** 19 December 2026  
**Source edition:** Source Edition 1.0 (three original volumes, preserved unchanged)  
**Voice basis:** QAZ 4.0 Persona Charter, read with the QAZ Academy Charter, Knowledge and Mastery Matrix, and Research Engine.

This package is the improved, compiled QAZ Edition of the three-volume programming compendium. It keeps the technical material of Source Edition 1.0, applies targeted factual and editorial repairs, adds the QAZ teaching method and marker system, and compiles each volume plus a Complete Edition into Markdown, DOCX, and PDF.

---

## 1. Deliverables

| Edition | Title | Markdown | DOCX | PDF pages |
|---|---|---|---|---:|
| Volume I | Language Landscape, Execution Order, and Name Resolution | `Programming_Language_Bibliography_Volume_One_QAZ_Edition.md` | `Programming_Language_Bibliography_Volume_One_QAZ_Edition.docx` | 28 |
| Volume II | Universal Programming Structure & Execution Atlas | `Programming_Language_Execution_Atlas_Volume_Two_QAZ_Edition.md` | `Programming_Language_Execution_Atlas_Volume_Two_QAZ_Edition.docx` | 44 |
| Volume III | The Complete Programming, Computer Science & Secure Software Engineering Compendium | `Final_Programming_Compendium_Volume_Three_QAZ_Edition.md` | `Final_Programming_Compendium_Volume_Three_QAZ_Edition.docx` | 57 |
| Complete Edition | Volumes I–III in one archive copy | `QAZ_Programming_Compendium_Complete_Edition.md` | `QAZ_Programming_Compendium_Complete_Edition.docx` | 121 |

Each title also has a matching `.pdf` file. Every standalone volume contains the shared QAZ guide, a volume preface, chapter frames, the repaired source body, and a volume archive page. The Complete Edition binds all three volumes under one cover and table of contents, with one shared QAZ guide and one complete-edition archive checklist.

Supporting files:

- `manifest.json` — edition metadata, source-file hashes, output hashes, PDF page counts, and build-time validation results.
- `SHA256SUMS.txt` — SHA-256 checksums for the deliverables, manifest, build source, README, and editorial record.
- `QAZ_Programming_Compendium_QAZ_Edition.zip` — complete release archive.
- `EDITORIAL_RECORD.md` — decisions, defect log, and verification record.
- `source_edition_1.0/` — the three original source volumes and their `README.source.md` files, retained unchanged.
- `build_compendium.py`, `edition_content.py` — reproducible build script and curated editorial layer.

---

## 2. What the QAZ Edition adds

The QAZ layer is editorial method, not decorative branding:

- **WHAT / HOW / WHY frames** open every chapter (50 chapters: 9 in Volume I, 21 in Volume II, 20 in Volume III). WHAT names the capability; HOW names the mechanism; WHY names the consequence or failure it prevents.
- **QAZ markers** (`QAZ // NOTE`, `QAZ // VERIFY`, `QAZ // WARNING`, `QAZ // ARCHIVE`) mark a reading instruction. They are used where a distinction, check, risk, or durable record matters.
- **Voice contract** — sharp, analytical, skeptical, direct, concise, protective, professional; no filler, flattery, emojis, or lore substituting for evidence.
- **Evidence classes** — Evidence-backed, Domain-specific, Promising/provisional, Traditional/cultural, and Unsupported/misrepresented are used as editorial labels borrowed from the knowledge matrix.
- **Mastery bridge** — the M0–M11 ladder is presented as a learner-evidence model. The series supports M0–M3; it does not certify mastery by itself.
- **Version discipline** — the 19 December 2026 research snapshot is retained. The compile date (22 December 2026) is recorded separately and is not presented as a re-verification date.
- **QAZ theme** — covers, headings, callout bars, rules, and accents use the QAZ application palette: navy `#070A11`, cyan `#38D9FF`, amber `#FFC857`, green `#5FF0A8`, coral `#FF7A66`, and violet `#9B7BFF`, printed on light pages for readability.

### Persona boundary

This edition uses QAZ's documented editorial voice and marker convention. It does **not** claim that a running persona system or agent produced the text. No technical claim gains authority from the voice. QAZ and Vera Bishop remain separate identities and memory scopes in the project; this series does not merge Vera's voice, memory, or capability into the reference text.

---

## 3. Repairs made to Source Edition 1.0

Repairs are limited and recorded in each volume preface.

**Volume I**
- Repaired the PostgreSQL `SELECT` reference from `sql-select.htm` to `sql-select.html`.
- Added the OSSU curriculum `[R11]` to the source-tier discussion, where it was already listed in the bibliography.
- Added a QAZ source-use map before Chapter 9 so each reference's job and limits are visible.
- Updated Chapter 9 to describe the completed three-volume series and Complete Edition.
- Added the QAZ frame layer throughout.

**Volume II**
- Corrected the cover and top heading from the Volume I bibliography title to the Execution Atlas title.
- Completed the Go example with `import "fmt"` and clarified that Go imports are file-scoped.
- Added a portability note: `#pragma once` is common but not ISO C++; include guards remain the portable form.
- Clarified the `.js` specifier in the TypeScript `import type` example.
- Clarified C++ nested-class access rights since C++11 and the continued absence of an implicit outer-object pointer.
- Added the nine-language diagnostic clue table in Chapter 16 and the QAZ frame layer throughout.

**Volume III**
- Corrected two Chapter 11 in-text citation keys to match existing bibliography entries: `[R16]` → `[R11]` for Kotlin Coroutines, and `[R17]` → `[R10]` for the Go Memory Model. The bibliography was not duplicated or relettered.
- Corrected the OWASP Top 10 link from `owasp.org/projects/Top-ten` to the canonical `owasp.org/Top10/` location.
- Added a QAZ part-to-source map before the bibliography's editorial note.
- Added the QAZ frame layer throughout.

**Complete Edition**
- Includes all three repaired volume bodies plus the shared QAZ guide, series map, volume prefaces, and complete-edition archive checklist.
- Keeps citation identifiers local to each volume.

---

## 4. Source and verification status

- The technical body is carried from Source Edition 1.0. The original Markdown files remain under `source_edition_1.0/` for comparison.
- This QAZ Edition did not re-request every external URL from the network. The known broken links and mismatched citation keys listed above were repaired; all other links retain the status of the 19 December 2026 snapshot.
- The illustrative code fragments were not compiled or executed as a test suite for this edition. Verify snippets in the target language, compiler or runtime version, SDK, and platform before using them in a project.
- Volume III contains defensive security guidance only; it includes no attack instructions or unauthorized-access procedures.

### Checks run for this build

- **Markdown validation:** all build-time checks passed for all four editions — chapter-frame counts, QAZ marker presence, no placeholder text, repaired URLs present, old broken URL strings absent, and no duplicate `[R16]`/`[R17]` bibliography entries in Volume III. Results are stored in `manifest.json` under `validation`.
- **PDF:** each file rendered; covers, contents, chapter openings, tables, code blocks, callouts, source maps, and archive pages were visually spot-checked. Page counts: Volume I 28, Volume II 44, Volume III 57, Complete Edition 121. Visible text uses embedded Liberation font subsets, and the text layer contains no replacement characters. Outlines and document metadata are present.
- **DOCX:** each file passed ZIP and XML integrity checks and was inspected structurally: cover image, two sections, header and footer text, page numbering, heading styles, hyperlinked citations, shaded callouts, left-bordered callout bars, and tables (7 / 7 / 28 / 34). The DOCX files were **not** opened in Microsoft Word or LibreOffice in this environment, so their visual layout has not been reviewed in a word processor. Do a visual pass in Word before external distribution.
- **Not run:** live re-checking of every URL, compilation or execution of the code samples, PDF accessibility audit (tagged PDF/PDF/UA), and screen-reader testing.

---

## 5. Rebuild

Requirements: Python 3.12 and packages `python-docx`, `reportlab`, `pypdf`, `pymupdf`, `pillow`, and `markdown-it-py`. The build script also expects Liberation fonts at:

```
.tools/chromium-libs/usr/share/fonts/truetype/liberation
```

relative to the repository root. If that path differs on your machine, update `FONT_DIR` near the top of `build_compendium.py`.

From the repository root:

```bash
python qaz_compendium/build_compendium.py
```

This composes and validates the Markdown, regenerates covers, builds all DOCX and PDF files, rewrites `manifest.json` and `SHA256SUMS.txt`, and recreates the release ZIP. Markdown-only composition:

```bash
python qaz_compendium/build_compendium.py --md-only
```

`--md-only` skips DOCX, PDF, manifest, checksums, and ZIP. Run the full build before distributing the package.

Edit `edition_content.py` for editorial-layer changes, or the preserved sources only when deliberately preparing a new source edition. Do not hand-edit generated Markdown, DOCX, or PDF files: the next build will overwrite them. Record any change to a technical claim, its source, and its check in `EDITORIAL_RECORD.md` and update the relevant volume preface.

---

## 6. File rules

- Treat each volume's citation IDs as local to that volume. `[R01]` in Volume I, Volume II, and Volume III points to different entries.
- Keep the source snapshot date with any claim copied out of this package. If you re-check a claim, write the new date and the reason.
- Keep the QAZ voice as a reading aid, not as evidence. The bibliography and named mechanisms carry the proof burden.
