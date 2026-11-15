PY ?= python3

.PHONY: help check test browser-test stage stage-gnome stage-plasma stage-hyprland iso-check iso-gnome iso-plasma iso-hyprland smoke-plan smoke clean verify

help:
	@echo "make check          recipe, staging, and optional browser tests (no root)"
	@echo "make test           same as check"
	@echo "make browser-test   headless QAZ route/tab check (Playwright + Chromium)"
	@echo "make stage           stage all editions under build/"
	@echo "make stage-gnome     stage the GNOME edition only"
	@echo "make stage-plasma    stage the Plasma edition only"
	@echo "make stage-hyprland  stage the Hyprland edition only"
	@echo "make iso-check       report missing live-build prerequisites (exit 2 when blocked)"
	@echo "make iso-gnome       build the GNOME live/install ISO (root + live-build)"
	@echo "make iso-plasma      build the Plasma live/install ISO (root + live-build)"
	@echo "make iso-hyprland    build the Hyprland live/install ISO (root + live-build)"
	@echo "make smoke-plan     print the ISO smoke matrix without booting"
	@echo "make smoke          run BIOS/UEFI boot -> offline install -> first boot"
	@echo "make verify         verify a built ISO and its .sha256 sidecar"
	@echo "make clean          remove build/ and dist/"

check test:
	$(PY) -m unittest discover -s tests -t . -v

browser-test:
	@$(PY) -c 'import playwright' >/dev/null 2>&1 || { \
		echo "browser-test needs Playwright and Chromium:" >&2; \
		echo "  $(PY) -m pip install -r requirements-browser.txt" >&2; \
		echo "  $(PY) -m playwright install chromium" >&2; \
		echo "  # headless host: install Chromium's NSS/X11/font dependencies" >&2; \
		exit 2; \
	}
	QAZ_BROWSER_REQUIRED=1 $(PY) -m unittest discover -s tests -p "test_qaz_academy_browser.py" -v

stage:
	$(PY) scripts/stage.py --edition all

stage-gnome:
	$(PY) scripts/stage.py --edition gnome

stage-plasma:
	$(PY) scripts/stage.py --edition plasma

stage-hyprland:
	$(PY) scripts/stage.py --edition hyprland

iso-check:
	$(PY) scripts/build.py check

iso-gnome:
	$(PY) scripts/build.py iso --edition gnome

iso-plasma:
	$(PY) scripts/build.py iso --edition plasma

iso-hyprland:
	$(PY) scripts/build.py iso --edition hyprland

smoke-plan:
	$(PY) scripts/smoke_iso.py --plan

smoke:
	$(PY) scripts/smoke_iso.py

verify:
	$(PY) scripts/build.py verify --edition gnome
	$(PY) scripts/build.py verify --edition plasma
	$(PY) scripts/build.py verify --edition hyprland

clean:
	rm -rf build dist
