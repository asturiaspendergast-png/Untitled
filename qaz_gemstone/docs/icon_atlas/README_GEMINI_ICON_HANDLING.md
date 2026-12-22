# QAZ GEMSTONE — 4K Ultra-wide Icon Atlas Pack

**Pack:** QAZ GEMSTONE / Nebula Glass / Neon District / Retro-Fantasy Gearpunk
**Canvas:** 3840 × 1600 pixels per atlas (2.4:1 ultra-wide)
**Atlases:** 7 PNG files
**Icon concepts:** 190 labeled entries

## Pack contents

| File | Contents | Count |
|---|---|---:|
| `01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45.png` | 20 existing QAZ icons consolidated from the prior QAZ asset inventory + 25 expanded cross-platform app-role icons | 45 |
| `02_QAZ_CLASSIC_RETRO_FANTASY_GEARPUNK_25.png` | Classic app medallions and retro/fantasy/gearpunk theme variants | 25 |
| `03_QAZ_MODERN_NEON_GLASS_30.png` | Modern QAZ app symbols and neon-outline system controls | 30 |
| `04_QAZ_MASCOT_EXPRESSIONS_25.png` | QAZ mascot emotion and mood concepts | 25 |
| `05_QAZ_MASCOT_STYLE_VARIANTS_25.png` | Selectable mascot outfit/style variants, including pixel, hologram, battle and gaming looks | 25 |
| `06_QAZ_BUBBLE_SHIP_TRANSFORMATIONS_20.png` | QAZ orb-to-ship form concepts and ship variants | 20 |
| `07_QAZ_LASER_BLAST_IMPACT_EFFECTS_20.png` | Lasers, projectiles, explosions, impact, shield, energy and bounce-feedback effects | 20 |

## Crop and naming rules

1. **Red rim = maximum bubble crop boundary.** Keep the full red circle and a small 4–6% safety margin when creating an individual crop. The rim is a guide and does not have to appear in the shipped icon.
2. **Text labels are not part of the icon.** The name is typeset below the red boundary. Do not include it in the cropped bitmap. Use the exact names in `ICON_ATLAS_MANIFEST.json` and `ICON_LABEL_AND_CROP_INDEX.csv`.
3. Each atlas manifest entry gives a stable `asset_id`, `display_name`, row/column, `cell_rect_px`, `icon_center_px`, `icon_max_diameter_px` and `crop_rect_px`. Prefer the manifest over visual guessing.
4. **No APK or package badges attached to bubbles.** The icon itself should not have an APK tile, file-type sticker, install badge or package marker attached to its top edge. Package IDs and file types belong in separate metadata or file-manager status UI.
5. Keep the same logical app/action mapping across Android, Windows and Linux. Do not use an image label as an application ID. Store `asset_id`, `application_id`, `action_id`, `platform_targets` and optional `animation_id` separately.
6. Keep app icons, mascot expressions, mascot style choices, bubble ships and combat effects as separate asset families. **Mood is a runtime state; mascot style is a user-selected appearance.** A mood change must not change the selected style.
7. All seven atlases are **static PNG reference sheets**. They are not animated files. Create animation from separate PNG frames, sprite sheets, WebP/GIF, vector/Lottie assets or platform-native animation state machines. Never animate the complete atlas as one image.

## Required QAZ interaction behavior

- Application launch: play one short bubble entrance/material gloss sweep; then settle to a still state.
- Idle: no continuous movement, pulsing or shimmer unless the user explicitly enables an ambient effect.
- Single tap: brief confirmation/sheen.
- Double tap: separate activation/open animation.
- Drag: follow touch input; input control must override inertia.
- QAZ Companion Orb: implement damped motion, immediate user recapture, boundary bounce, restrained spark/sparkler accents and a settled state.
- Shuttle Mode: four deliberate taps may activate the isolated Hidden GEMS workspace; do not move or damage the real desktop icons.
- Mood HUD: use actual drawn/emblem expressions, not text emoticons such as `^•^` or `;)`. HP/SP values are game-state UI, not app-icon labels.
- Combat FX: only display inside Hidden GEMS gameplay. Include reduced motion, flash intensity limit, mute and haptic controls.

## Cross-platform design rules

- Android: use the same stable app-role identity and a suitable adaptive-icon foreground/background export.
- Windows: map the same app identity to an ICO/PNG asset set and Windows application action.
- Linux: map the same app identity to PNG/SVG and a desktop-entry action.
- Browser/ChromeOS: use web/PWA icon sizes and browser-safe actions. Do not assume the browser has permission to access arbitrary local files.
- Keep each target's installation/package icon separate from the application's identity bubble.

## Source fidelity and resolution note

The final atlas canvases are **3840×1600 pixels**. The original QAZ asset inventory came from an 880×1100 contact sheet, the dedicated clean cross-platform icon sheet came from a 1942×809 generated image, and some mascot/ship/effect art came from 1672×941 generated reference boards. The crops were aligned, sharpened, resized, named and arranged consistently, but upscaling does not create source detail that was not present. Treat these sheets as high-resolution atlases for design review and Gemini reference. Before shipping icons in the application, regenerate priority individual assets as native 512×512 or 1024×1024 PNG/WebP/SVG originals.

## Originality / IP handling

The visual direction uses broad ideas such as glossy medallions, collectible pin badges, retro-futurism, cyberpunk, fantasy and gearpunk. Do not copy recognizable third-party game pins, character designs, branded operating-system logos, proprietary application icons or trademarked UI artwork. Keep QAZ names, symbols, mascot designs and sound effects original. Historical product/game names may be used internally only to explain a visual reference; do not include them as QAZ user-facing branding.

## Gemini implementation disclaimer

This pack is **visual guidance and suggested asset design only**. Gemini must inspect the existing QAZ source, asset registry, resource structure and platform architecture before implementation. It may use, adapt or decline individual suggestions as appropriate. It must not delete or overwrite existing working assets or app mappings without an explicit migration plan and tests. The atlas must not be treated as proof that animation, platform support or production assets are already implemented.
