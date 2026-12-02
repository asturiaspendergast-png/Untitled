# Font coverage

The exit test for OS-T-023 is “no tofu in lesson samples”. This gate proves the
recipe side of that: every non-ASCII character in the shipped lesson markdown
falls in a declared Unicode block whose provider package ships in the shared
common base, every shipped `fonts-*` package is accounted for, and the declared
locale matches the locale defaults. It does not open a font binary or render a
glyph; see “What this does not prove”.

## The record

`config/font-coverage.json` is the declaration. It names the corpus, the locale
mapping, one row per script, and the shipped fonts that lessons do not depend on.

| Script | Unicode blocks | Providers | Sample |
|---|---|---|---|
| `latin` | U+0000–U+024F | `fonts-dejavu-core`, `fonts-inter` | `café · schön` |
| `ipa` | U+0250–U+02FF, U+0300–U+036F, U+1D00–U+1D7F | `fonts-dejavu-core` | `ɪʃːˣᵀ` |
| `greek` | U+0370–U+03FF | `fonts-dejavu-core` | `π θ λ Σ Δ` |
| `punctuation` | U+2000–U+206F, U+2070–U+209F | `fonts-dejavu-core`, `fonts-inter` | `— “ ” ’ … ₀` |
| `symbols` | U+2100–U+214F, U+2190–U+21FF, U+2200–U+243F, U+27C0–U+27EF | `fonts-dejavu-core` | `∀ ∃ ∈ √ ∫ ≈ ≤ ⌊x⌋ ⟨x⟩ ␣` |

The shared base ships four `fonts-*` packages. Two are providers above; the other
two are declared as not required by lesson samples:

| Package | Why it is not a lesson provider |
|---|---|
| `fonts-jetbrains-mono` | terminal and code face; no lesson sample depends on it |
| `fonts-noto-color-emoji` | emoji presentation; the lesson corpus contains no emoji codepoint |

`en_US.UTF-8` maps to `latin` and `punctuation` in the record, and the checker
requires that locale to be the one in `config/locale-defaults.json`.

## The corpus

`qaz_academy/lessons` — 374 markdown files. The measured baseline is **88
distinct non-ASCII characters in 10,099 occurrences**: punctuation 6,765, latin
2,160, symbols 658, greek 499, IPA 17. The numbers are the gate's output, not an
estimate; a lesson edit that adds an uncovered character fails staging.

## Commands

```bash
cd linux
make font-coverage          # standalone report
make stage-gnome            # staging runs it after the payload budget and locale defaults
```

The checker reads the real `config/common/package-lists`, the real
`config/locale-defaults.json` and the real lesson files. It never edits them.

## What it refuses

- A script with no declared provider in the shared common base: `greek: no
  declared provider is in the shared common package lists (declared:
  fonts-dejavu-core)`.
- A shipped `fonts-*` package that is neither a provider nor in `not_required`,
  and a `not_required` package that is not shipped.
- A lesson character outside every declared block: it names the file, line,
  codepoint and Unicode name, for example `qaz_academy/lessons/...md:12: U+6F22
  CJK UNIFIED IDEOGRAPH-6F22 has no declared font block`.
- A locale default with no script mapping, and a locale row naming an unknown
  script.
- A declared script with no characters in the corpus (a stale declaration), a
  sample character outside its own blocks, and overlapping or malformed blocks.

A malformed record or a missing corpus exits 2: the gate cannot run, which is
different from a coverage gap. A coverage gap exits 1.

## What this proves

- The declared provider packages are present in the shared common package lists.
- Every shipped `fonts-*` package is a provider or has a recorded reason not to be.
- Every non-ASCII character in the shipped lesson markdown is inside a declared
  block, and every declared script is used by the corpus.
- The record's locale matches the locale-defaults record.

## What this does not prove

- **No glyph inspection and no rendering.** The gate reads declarations and
  source text; it does not open a `.ttf`/`.otf`, run `fc-match`, or draw a
  character. A font package can be present and still lack a glyph. The sample
  strings are a declaration, not a rendering test.
- **No package install, no `apt`/`dpkg`, no ISO rebuild, no live session.** The
  image was not built; nothing was launched.
- **Fallback order is not tested.** Fontconfig chooses a face at runtime; this
  gate only proves a declared provider is in the package list.
- **The language-art translations are outside the corpus.** `qaz_academy/data/academy.json`
  carries 72 string fields with Mandarin, Japanese and Arabic translations on the
  language-art cards. They are not lesson markdown, no CJK or Arabic font is
  shipped, and they would tofu on that surface. That is a known open gap outside
  OS-T-023; closing it needs a font decision (Noto CJK/Arabic) or a content
  decision, and is not claimed here.

## Adding a lesson character

1. Find the character's script and block. If the block is already declared, no
   record change is needed and the gate passes.
2. If it is a new block, add it to the right script row with a provider that is
   in the shared base, and add a sample character.
3. If no shipped font covers it, add the font to the package lists and the
   ledger, or remove the character. Do not widen a block to hide a gap.
4. Run `make font-coverage` and `make stage-gnome`; both must pass before the
   lesson change is accepted.
