# READ FIRST — QAZ GEMSTONE Android Handoff

This is the standalone Android project handoff for Gemini Beta. Source baseline: `0.3.2-preview`, application ID `org.qaz.gemstone`.

## Open these files in order

1. `01_MASTER_PLAN.md` — project identity, architecture, boundaries and roadmap.
2. `06_CURRENT_STATUS_AND_ACCEPTANCE.md` — exactly what is implemented and what remains unverified.
3. `02_COMPLETE_SOURCE_CODE.md` — complete code/config/script listing.
4. `individual_source_markdown/` — separate Markdown copy of each source file.
5. `03_100_UPGRADE_FEATURES.md` — proposed future upgrades (not current functionality).
6. `04_VISUAL_ASSET_AND_ICON_PACKAGE_GUIDE.md` — icon/wallpaper package design and asset inventory.
7. `05_GEMINI_BETA_WORKING_PROMPT.md` — reusable instructions for Gemini.

## Absolute dependency prohibition

QAZ GEMSTONE is a standalone project. **Do not add Termux or tmux bindings, dependencies, APIs, plugins, runtimes, commands, daemons, package repositories, fallback paths or compatibility adapters.** All terminal behavior must be QAZ-owned and use Android platform APIs within the ordinary app sandbox. No root requirement. No guest VM requirement.

## Current truth

The archive contains source code and assets, not a verified APK. The last recorded build attempt failed before Gradle started because the environment could not resolve `services.gradle.org`. Native Android compilation and physical-device PTY behavior remain unverified.

## Contents

- Full source compendium and one file-per-Markdown source exports.
- Project roadmap, 100 feature proposals and asset guide.
- Original project docs and source checksum manifest.
- Original icon/wallpaper/launcher raster resources for visual reference.

When changing source, keep exact file paths, update tests and record which acceptance gates actually passed.
