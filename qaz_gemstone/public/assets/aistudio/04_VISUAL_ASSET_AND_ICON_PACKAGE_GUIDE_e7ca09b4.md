# QAZ GEMSTONE — Visual Asset and Icon Package Guide

**Baseline:** Android app resources from v0.3.2-preview. This document describes assets actually present in the source archive and provides rules for future packs.

## 1. Visual identity

The design language is a cyberdeck/RPG launcher built around circular “bubble button” icons: each tile resembles a polished glass-and-metal medallion with a luminous outer ring, inner bevel, centered white pictogram, dark colored core, subtle specular highlights and small gem-like light points. The icon is designed to remain legible as a small launcher tile, not as a detailed illustration. The 20 semantic pictograms share a common silhouette and dimensional language while differing in accent hue.

The overall interface uses a deep navy background (`#08091B`), a translucent blue-violet panel (`#E8151935` ARGB), electric cyan (`#43D9FF`), violet (`#9D75FF`), magenta (`#FF58D8`), near-white (`#F3F3FF`) and muted lavender (`#ADB5D5`). The art direction is retro-futurist/cyberpunk with modern high-resolution rendering, neon city reflections, dark night skies and restrained luminous edges. High contrast and clean pictogram geometry take priority over bloom.

## 2. Existing icon package inventory

![QAZ GEMSTONE icon and wallpaper asset contact sheet](asset_reference/ASSET_PREVIEW_CONTACT_SHEET.jpg)

| Asset | Dimensions | Format | Description and intended use |
|---|---:|---|---|
| `qaz_icon_ai_lab.png` | 256×256 | PNG RGBA | AI Lab — abstract branching/neural-node mark. Violet/lavender rim family; use for local/remote AI workspace entry. It is currently an icon resource, not evidence that inference is implemented. |
| `qaz_icon_app_library.png` | 256×256 | PNG RGBA | App Library — four-quadrant application grid glyph, cool blue/silver treatment. Intended for installed QAZ modules and future app catalogue. |
| `qaz_icon_browser.png` | 256×256 | PNG RGBA | Browser — globe with longitude/latitude lines, cyan/blue treatment. Represents web entry or browser adapter; a complete embedded browser is not included in this baseline. |
| `qaz_icon_developer.png` | 256×256 | PNG RGBA | Developer — code chevrons and slash, green/cyan tint. For code editor, build tools and development workspace. |
| `qaz_icon_devices.png` | 256×256 | PNG RGBA | Devices — desktop display plus mobile device silhouette, cyan/blue treatment. For capability-based hardware/device adapters. |
| `qaz_icon_diagnostics.png` | 256×256 | PNG RGBA | Diagnostics — shield outline with waveform, amber/gold rim. For non-invasive checks, health summaries and test results. |
| `qaz_icon_files.png` | 256×256 | PNG RGBA | Files — simple folder pictogram, blue-cyan metallic bubble. For private and SAF document browsing. |
| `qaz_icon_games.png` | 256×256 | PNG RGBA | Games — controller pictogram, magenta/violet rim. For RPG workspace and game projects. |
| `qaz_icon_help.png` | 256×256 | PNG RGBA | Help — centered question mark in a circular glass bezel, blue/silver. For offline docs and guided help. |
| `qaz_icon_home.png` | 256×256 | PNG RGBA | Home — house outline, cool blue/silver treatment. Primary dashboard navigation. |
| `qaz_icon_learning.png` | 256×256 | PNG RGBA | Learning — open book pictogram, mint/green highlights. For course materials, lessons and technical notebooks. |
| `qaz_icon_media.png` | 256×256 | PNG RGBA | Media — play triangle, magenta/violet bezel. For media playback and project asset previews if implemented later. |
| `qaz_icon_network.png` | 256×256 | PNG RGBA | Network — three connected nodes/triangular topology, teal/cyan rim. Represents connectivity status and explicit network adapters. |
| `qaz_icon_power.png` | 256×256 | PNG RGBA | Power — universal power glyph, pink/red-magenta rim. Represents app power/session controls; must not imply device-level privileged shutdown. |
| `qaz_icon_rescue.png` | 256×256 | PNG RGBA | Rescue — shield with plus mark, amber/gold rim. Android page is informational in this preview; QAZ Linux Rescue is a separate product track. |
| `qaz_icon_settings.png` | 256×256 | PNG RGBA | Settings — gear pictogram, violet/blue rim. For app configuration and preferences. |
| `qaz_icon_storage.png` | 256×256 | PNG RGBA | Storage — stacked database/cylinder glyph, teal/green rim. For capacity and storage locations. |
| `qaz_icon_system.png` | 256×256 | PNG RGBA | System — display with pulse/diagnostic trace, blue/cyan rim. For Android host and runtime overview. |
| `qaz_icon_terminal.png` | 256×256 | PNG RGBA | Terminal — terminal prompt glyph inside a dark glass panel, cyan/blue outer rim. Primary GEMSTONE console action. |
| `qaz_icon_updates.png` | 256×256 | PNG RGBA | Updates — circular two-arrow refresh mark, amber/gold rim. For release/update status; self-updater is not present in current preview. |

### Shared icon construction specification

- **Canvas:** 256×256 pixels, transparent RGBA background, no baked rectangular tile background.
- **Shape:** near-circular medallion centered on canvas; consistent outer diameter, safe margin and optical center across the pack.
- **Rim:** multi-ring metallic/glass bevel with clear separation between outer rim and dark inner lens.
- **Lighting:** consistent top-left/upper-edge highlight direction, small controlled specular glints and restrained lower rim glow.
- **Glyph:** centered white/light pictogram with clean geometric strokes, simple silhouette and no tiny text.
- **Contrast:** glyph must remain readable at 48–64 dp and on a dark dashboard; do not rely only on hue to distinguish functions.
- **Color system:** assign a restrained semantic accent (cyan/blue, violet, teal/green, amber/gold, magenta) but retain shared material and lighting.
- **Export:** keep a lossless transparent source (SVG or layered master where possible) and raster PNG derivatives. Current source icons are 256px PNGs.
- **Accessibility:** every asset must map to a text label and semantic content description; icon meaning is never color-only.

## 3. Launcher icon assets

| Asset | Dimensions | Purpose |
|---|---:|---|
| `qaz_launcher_foreground.png` | 432×432 | Transparent adaptive-launcher foreground artwork; matches the QAZ home bubble motif. |
| `mipmap-mipmap-hdpi/ic_launcher.png` | 72×72 | Standard launcher raster density asset. |
| `mipmap-mipmap-mdpi/ic_launcher.png` | 48×48 | Standard launcher raster density asset. |
| `mipmap-mipmap-xhdpi/ic_launcher.png` | 96×96 | Standard launcher raster density asset. |
| `mipmap-mipmap-xxhdpi/ic_launcher.png` | 144×144 | Standard launcher raster density asset. |
| `mipmap-mipmap-xxxhdpi/ic_launcher.png` | 192×192 | Standard launcher raster density asset. |

Adaptive launcher resources also exist under `mipmap-anydpi-v26/` as `ic_launcher.xml` and `ic_launcher_round.xml`. These select the foreground/background layer for supported Android launchers. Preserve both standard and round launcher variants.

## 4. Existing wallpapers

| Asset | Dimensions | Format | Art description |
|---|---:|---|---|
| `qaz_wallpaper_classic.webp` | 1920×1080 | WebP RGB | Classic Neon District — wide 16:9 nighttime futuristic cityscape, layered high-rise skyline, illuminated structures, vivid cyan/blue and violet neon, reflective waterfront/road surfaces and a cinematic central horizon. Use as the brighter classic home-hero family. |
| `qaz_wallpaper_midnight.webp` | 1920×1080 | WebP RGB | Midnight Signal — wide 16:9 night city skyline with deeper indigo/blue atmosphere, moonlit sky, saturated purple and magenta lights, water reflections and a slightly more dramatic contrast profile. Use as the darker alternate home-hero family. |

### Wallpaper usage and future 4K package

The current files are 1920×1080 (Full HD), not native 4K. A 4K release should be authored as 3840×2160 source art and then include optimized device derivatives; do not relabel an upscaled Full HD file as native 4K. Keep a clear focal/horizon area and reserve darker negative space behind overlay text. Create portrait, 16:10, 16:9, 21:9 and tablet crop previews without stretching or changing the skyline proportions.

Recommended theme package layout:

```text
assets/
  themes/
    qaz-neon-district/
      theme.json
      wallpapers/
        classic-neon-master-4k.webp
        midnight-signal-master-4k.webp
        portrait-crops/
      icons/
        home.png
        terminal.png
        files.png
        ...
      previews/
      LICENSES.md
```

## 5. Proposed icon families and packloader model

1. **Core Glass Gemstone:** current 20-icon base; default and always-installed fallback.
2. **Neon District:** cooler cyan/blue palette with bright violet edge accents; intended for general home/terminal navigation.
3. **Midnight Signal:** deeper indigo core, subdued blue rim and magenta highlights; optimized for dark wallpaper surfaces.
4. **Amber Rescue:** amber/gold accents for status, diagnostics, safety and recovery modules; reserve amber for meaningful warning/recovery semantics.
5. **Emerald Workshop:** green/teal accents for code, learning, storage and system tools.
6. **Flat Glyph Companion:** simplified flat glyphs for dense lists, notifications and small action buttons; use the bubble asset for launcher-scale surfaces.
7. **High-contrast Accessibility:** simplified pictograms, strong edge separation, low glow and optional monochrome mode.

These are design family proposals, not additional packages included in v0.3.2. Each future family should include the full semantic icon set or explicitly inherit base icons. The loader must validate the theme manifest, file types, image dimensions, total uncompressed size and semantic coverage. Missing assets fall back to Core Glass Gemstone.

## 6. Theme manifest concept

```json
{
  "schemaVersion": 1,
  "themeId": "qaz-neon-district",
  "displayName": "QAZ Neon District",
  "themeVersion": "1.0.0",
  "minimumAppVersion": "0.4.0",
  "palette": {
    "background": "#08091B",
    "panel": "#E8151935",
    "cyan": "#43D9FF",
    "violet": "#9D75FF",
    "magenta": "#FF58D8",
    "text": "#F3F3FF",
    "muted": "#ADB5D5"
  },
  "icons": {
    "home": "icons/home.png",
    "terminal": "icons/terminal.png",
    "files": "icons/files.png"
  },
  "wallpapers": {
    "classic": "wallpapers/classic-neon-master-4k.webp",
    "midnight": "wallpapers/midnight-signal-master-4k.webp"
  }
}
```

This is a proposed schema example only; no dynamic icon-pack loader exists in v0.3.2. Production schema must add complete icon semantics, file hashes, license/provenance fields, size limits and validation rules before release.

## 7. Icon pack quality checklist

- Same canvas, optical center, outer diameter, ring thickness and light direction across the pack.
- Glyph occupies a consistent visual proportion and remains recognizable at small display sizes.
- Transparency is real alpha, not a checkerboard baked into the PNG.
- No visible text labels inside glyphs; labels remain native UI text.
- No clipping, inconsistent bezel thickness, asymmetrical shadow or uncontrolled bloom.
- Color-blind and high-contrast review; the glyph shape carries meaning independently.
- Preview on actual dark panel, wallpaper, home grid and small quick-action button.
- Asset dimensions, file size, image decoder cost and package manifest validated before install.
- Attribution/license/provenance recorded for all art assets.

## 8. Asset integrity and ownership

The original resource files are copied into `asset_reference/` in this handoff bundle. Their original relative paths are preserved. The source ZIP also contains `ANDROID_SOURCE_SHA256SUMS`, which should be checked against the original source project before modifications. This guide does not claim copyright ownership or authorship beyond recording the assets included in the supplied QAZ project snapshot.

**End of visual asset guide.**