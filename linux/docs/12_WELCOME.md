# First-run welcome (`OS-T-007`)

**Status: source-side.** The welcome page, one-time wrapper and login autostart
are installed and checked. No graphical session was opened, no click was
simulated and no display-manager behaviour was measured.

## What the user gets

On first login, `/etc/xdg/autostart/stitchreaperos-welcome.desktop` runs
`stitchreaperos-welcome`. The wrapper opens
`/usr/share/stitchreaperos/help/welcome.html` in Chromium app mode and writes
`$XDG_CONFIG_HOME/stitchreaperos/welcome-shown` only after that launch exits
successfully. If the browser or `xdg-open` fails, no marker is written and the
next login retries. Later successful launches see the marker and do nothing.

The page is deliberately local:

- **Gem** links to `gem.html`.
- **QAZ Academy** links to `qaz-academy.html`.
- **Vera Bishop** links to `vera.html`.
- **Dismiss** hides the page and closes the app window.
- The page has inline CSS and one inline script; it loads no font, image,
  stylesheet or script from the network.

The three linked pages are the offline Help pages generated from the app
contracts, so the welcome remains useful without a host process.

## Validation

`make welcome-page` runs `scripts/welcome.py --check`. It requires all three
local guide links, the `welcome-dismiss` control and `window.close`, and rejects
any `http://`, `https://`, protocol-relative URL, `www.` reference, external
script or remote stylesheet.

The regression tests cover an external link, a missing Vera link and a missing
dismiss control, plus a one-time wrapper test: a fake browser records the
arguments, the wrapper is run twice, and only one `--app=file://…` launch is
allowed. Two failed-launch tests use a fake browser and a fake `xdg-open`: the
first invocation exits non-zero, the marker is absent, and the next invocation
succeeds and writes it. That proves the marker path and retry behavior without a
display.

## What remains unmeasured

The actual window, keyboard focus and button click were not run. Chromium app
mode and `window.close()` are not visually verified; if the window manager
blocks the close, the page hides itself but the window remains until the user
closes it. The autostart entry was not exercised through a display manager.
