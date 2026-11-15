# Gem

- **Source:** `desktop/gem.html`, `desktop/gem.css`, `desktop/gem.js`, `math_engine/`
- **Installed:** `/opt/stitchreaperos/desktop/` and `/opt/stitchreaperos/math_engine/`
- **Launcher:** `stitchreaperos-open gem`
- **Desktop entry:** `stitchreaperos-gem.desktop`

The existing host serves Gem and the real math workbook bridge. Gem is not copied into a separate app; it remains part of the reference payload so the calculator and topology continue to share one implementation.

Acceptance: calculator `7+8=15`; topology swap; pointer, touch, nib, arrows, gamepad, and settings menu work in the reference browser session and, separately, after launch from a Linux session. The current reference-browser checks are not Linux runtime proof. Offline workbook fallback must be visible rather than a blank iframe.
