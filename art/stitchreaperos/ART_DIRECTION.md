# Art Direction Update — StitchReaperOS Boot Screen & Window-Frame Chrome
**Date:** 2026-09-22
**Author:** Claude (Anthropic), collaboration session
**Location:** `GROK_log/docs/art_rendering/`

**Amends:** `STITCH_SHELL_ART_DIRECTION_AND_REFERENCE.md` §2.2 (OS / terminal chrome) and the "GUI language" line in `INDEX.md` → Current Canonical Decisions.

**Canonical siblings:** `STITCH_SHELL_NAMING_AND_ART_DIRECTION.md` · `STITCH_SHELL_ART_DIRECTION_AND_REFERENCE.md` · `CEL_SHADING_TECHNIQUES.md` · `INDEX.md`

---

## 1. What changed

The 2026-09-18 lock said StitchReaperOS chrome should be "dark, near-neutral surfaces; one restrained accent... no neon, glassmorphism soup, or loud multi-stop gradients." That rule **still governs window bodies, panels, and general OS surfaces.**

It is now explicitly **superseded for two specific surfaces**, on the user's direction (2026-09-22 session):

1. **Boot splash / OS load screen**
2. **Window-frame chrome** — specifically the title-bar window controls (close / minimize / maximize)

These two surfaces now use a **prismatic crystal / holographic plate** language instead of flat-and-restrained. Nothing else in §2.2 changes.

## 2. Why

The user supplied live reference art predating this session — a faceted cyan crystal/diamond mark, a circuit-diamond motif, and a holographic metal-plate wordmark treatment (the "StitchReapers Guild" card) — and asked for an OS boot screen built directly from that art, with the character card removed and "GUILD" changed to "OS." When the Sept 18 "no neon" rule surfaced as a conflict with that ask, the user chose to keep the holographic direction and have the docs updated to match, rather than flatten the new art to fit the old rule.

## 3. Locked visual language — boot & window-frame chrome only

**Palette**
- Background: near-black void, `#020507` → `#060d15` range
- Primary accent: cyan/teal glow family, `#4de6e0` / `#a4f7ff`
- Secondary accent: warm gold, `#d9b673` — used only in the boot plate border and window-control outlines, not general chrome
- Text/silver: `#cfe1e6` / `#eaf6f7`; muted labels `#6f8d97`

**Boot splash**
- Center-screen faceted crystal/diamond mark: cyan-white gradient fill, soft cyan glow, thin upward light beam
- Wordmark **STITCHREAPEROS** in a serif/display face, inside a thin gold-bordered plate with clipped corner brackets — the metal-plate language from the Guild card, character art removed
- Wordmark carries an animated gold → pale-gold → ice-cyan → teal sheen (the "holographic" effect) where animation is supported; a static sheen gradient where it isn't
- Thin animated progress rule beneath the plate, not a spinner
- Tagline ("coding your heart to heart your code") optional at desktop size; dropped on tablet/phone for legibility

**Window-frame chrome**
- Title bar itself stays dark/flat per the original rule — no glow on the bar
- Window controls are **outlined glyphs** — diamond, hexagon, square — replacing stock traffic-light dots, using the restrained accent trio (coral / gold / cyan), thin stroke only, no fill, no glow
- This is the one place the "no neon" rule bends inside the window frame; title text, borders, and body content all stay flat/muted per the original rule

**Explicitly still flat/restrained — unchanged by this update**
- Window body / content area: monospace, muted silver-on-void, no glow, no gradient text
- General panels, docks, and any other OS chrome not named above

## 4. Reference implementation

A concept board covering laptop, tablet, and Android boot variants plus the window-frame mockup lives alongside this doc:
`GROK_log/docs/art_rendering/stitchreaperos-boot-concepts.html`

Published preview (Claude artifact, private until shared): https://claude.ai/artifact/Gi2aBKhi2oGGxrr6DJ3sa3

## 5. Status

**Locked** for boot screen and window-frame chrome as of 2026-09-22. Everything else in `STITCH_SHELL_ART_DIRECTION_AND_REFERENCE.md` §2.2 remains in force unchanged.

## 6. Open item

A separate, older StitchReaper logo batch (May 2025, gritty cyberpunk skull mascot, magenta/gunmetal palette) was found in a Drive folder tied to a likely-personal account during this session's search. It matches neither this direction nor the pre-existing flat rule. Treated as superseded/historical pending explicit confirmation — not used as reference here.
