# 06 — Mathematics status and Gem

**Status:** implemented reference slice, 2026-11-14. This records what the
mathematics ladder and the calculator actually do; it is not a specialist review.

## How far the mathematics course is

The mathematics track in `qaz_academy/data/academy.json` is complete as authored
content, not as reviewed curriculum:

| Level | Modules | Lessons | Learner hours | Status |
|---|---:|---:|---:|---|
| L0 | 4 | 12 | 7.7 | authored |
| L1 | 4 | 12 | 9.2 | authored |
| L2 | 4 | 12 | 10.5 | authored |
| L3 | 4 | 12 | 11.6 | authored |
| L4 | 4 | 12 | 13.2 | authored |
| L5 | 9 | 27 | 35.2 | authored |
| **Total** | **29** | **87** | **87.4** | **87 authored · 0 specialist-reviewed** |

Every one of the 87 lessons has a lesson pack under
`qaz_academy/lessons/mathematics/`. The bridge
`math_engine/src/qaz_math_bridge.json` maps all 87 lessons to at least one
placement skill or workbook subject. The workbook catalog has 33 subjects with
practice templates; the bridge and workbook are checked by the 11
`qaz_academy.tests.test_math_bridge` tests and the math-engine audit.

The gap is review, not inventory. `authored` means the lesson exists and validates;
it does not mean a mathematics specialist reviewed the sequence, examples,
assessment or answer key. The catalog must not be described as a finished course
until that review is recorded.

## Is the GUI fully immersive?

No. The Godot QAZ window is a readable 2D text/dashboard surface. It exposes the
catalog, pathway, learner-state summary, hint receipt and mastery form. It does not
have a 3D graph, a rotatable surface, touch-first interaction or an embedded
calculator. The session shell's 1280×720 visual pass is a composition check, not an
interaction review.

The reference desktop is a separate, browser-based prototype. Gem lives there so it
can be exercised without claiming the Godot shell is finished. Gem is not the QAZ
course window and does not replace it.

## What Gem does now

`desktop/gem.html` is a standalone page and a dock app in the reference desktop.

- **Calculator:** a lexer and recursive-descent parser handles
  `+ - * / ^`, parentheses, implicit multiplication, factorial, percent, the
  constants `pi`/`e`/`tau`, and `sin cos tan asin acos atan log ln sqrt abs exp
  floor ceil round` in DEG or RAD mode. It does not use `eval`.
- **Input behavior:** unbalanced opening parentheses are closed when `=` is
  pressed; errors are displayed without corrupting the previous history.
- **Gem:** a faceted SVG/CSS prism with a prismatic/metallic treatment. The
  topology view is a mode of the calculator panel, reached by the gem button, so
  there is one instrument panel rather than a separate topology window. Pointer
  and touch drag, a TrackPoint-style rotation nib, arrow keys, a gamepad left
  stick and a reset control orient it. It is an interactive visual object, not a
  true 3D graph of a mathematical surface.
- **Hybrid status:** one control combines the current status text, a loading/progress
  track and a live percentage. It is driven by catalogue loading, generation,
  calculation and PDF export.
- **Math engine bridge:** the workbook panel loads all 33 subjects from
  `/api/gem` and drives the existing
  `math_engine/Mathematics_Workbook_Generator_v3.html` page in a hidden
  same-origin iframe. The parent dropdown and subject list select a subject,
  difficulty and question count, then copy the generated problems back into Gem.
- **StitchGems:** the button asks the workbook engine for its practice PDF with the
  answer key. If the jsPDF CDN is unavailable, it opens a print-ready copy instead.
- **Panel and settings:** the calculator and topology share one panel slot; the
  workbook is the second panel. A settings menu holds invert-vertical rotation,
  reduced motion and topology reset. The parked status sheen and idle gem drift
  were removed so manual orientation does not fight an animation.
- **Responsive layout:** two columns at wide aspect ratios, one column on narrow or
  portrait/cast screens, with `100dvh` and safe-area padding. The desktop window
  manager clamps new/resized windows to the available desk instead of letting a
  fixed 1120px Gem window run off-screen.

The Godot project now has `window/stretch/aspect="expand"` so a free-form window or
HDMI/cast target is not letterboxed to the old 16:9 frame. That is a shell-level
setting; the QAZ lesson view still needs a real layout review at those sizes.

## Run and check

```bash
python3 desktop/host.py                 # http://127.0.0.1:8788/
# Gem directly: http://127.0.0.1:8788/desktop/gem.html
python3 -m unittest discover -s desktop/tests -v
```

The desktop tests cover the Gem API projection, the served Gem page and the served
workbook page. The browser pass on 2026-11-14 confirmed:

- `sin(30` + `=` → `0.5` (auto-closed parenthesis);
- `√(9)+2^3` → `11`;
- drag changed the gem readout from `x -12° · y 24°` to `x -23° · y 68°`;
- selecting Algebra — Quadratic Equations and generating produced 10 real problems;
- `StitchGems` produced a `math-workbook.pdf` download;
- the narrow window rendered as one readable column after the window clamp.

Not checked: a mathematics-specialist review, a Godot QAZ interaction pass at
multiple aspect ratios, true 3D topology/graph interaction, exhaustive symbol
coverage, and a stable offline PDF path without the jsPDF CDN. The print fallback is
the offline path. No image-generation service (including Nano Banana) is connected
to this workspace; the gem is drawn locally in SVG/CSS.
