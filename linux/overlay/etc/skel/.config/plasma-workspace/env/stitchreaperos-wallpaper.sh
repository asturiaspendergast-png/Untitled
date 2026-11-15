#!/bin/sh
# Applied before Plasma starts. If the helper is unavailable, the upstream
# wallpaper remains rather than blocking the session.
if command -v plasma-apply-wallpaperimage >/dev/null 2>&1; then
  plasma-apply-wallpaperimage /usr/share/backgrounds/stitchreaperos/wallpaper.png >/dev/null 2>&1 || true
fi
