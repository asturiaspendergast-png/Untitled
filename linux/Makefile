PY ?= python3
KEYBOARD_SURFACE_ROOT ?= .
IDENTITY_BOUNDARY_ROOT ?= .
SESSION_BUNDLE ?= ../applications/evidence/$(shell date -u +%Y-%m-%d)-gnome-uefi-e4

.PHONY: help check test browser-test stage stage-gnome stage-plasma stage-hyprland payload-deb payload-deps payload-uninstall payload-manifest apt-repo docs-bundle welcome-page minimal-variant recovery-design package-groups package-ledger package-removal hardware-report known-issues launcher-contract keyboard-surface identity-boundary menu-policy preview-cache loopback-only payload-budget locale-defaults font-coverage licence-audit iso-check iso-gnome iso-plasma iso-hyprland smoke-plan evidence status status-json doctor session-evidence smoke clean verify

help:
	@echo "make check          recipe, staging, and optional browser tests (no root)"
	@echo "make test           same as check"
	@echo "make browser-test   headless QAZ route/tab check (Playwright + Chromium)"
	@echo "make stage           stage all editions under build/"
	@echo "make stage-gnome     stage the GNOME edition only"
	@echo "make stage-plasma    stage the Plasma edition only"
	@echo "make stage-hyprland  stage the Hyprland edition only"
	@echo "make payload-deb    build the staged payload .deb (no root)"
	@echo "make payload-deps   audit .deb dependencies against the shared base"
	@echo "make payload-uninstall prove removing the .deb leaves no unit, launcher or payload"
	@echo "make apt-repo       build a signed local payload repository and public test key"
	@echo "make docs-bundle   prove the staged offline documentation bundle needs no network"
	@echo "make welcome-page  validate the first-run welcome page's local links"
	@echo "make minimal-variant validate the low-RAM proposal against the package policy"
	@echo "make recovery-design validate the recover design's restore boundaries"
	@echo "make payload-manifest prove two payload builds match and write the manifest"
	@echo "make package-groups validate every shared package list is one declared group"
	@echo "make package-ledger validate every package-list entry against the ledger"
	@echo "make package-removal prove every package is protected or fully removable"
	@echo "make hardware-report collect a local hardware/boot report (no root)"
	@echo "make known-issues   regenerate docs/known-issues.md from the roadmap gates"
	@echo "make launcher-contract check staged launchers for stable surface ids"
	@echo "make keyboard-surface prove all three editions bind the shared keyboard surface"
	@echo "make identity-boundary prove the live user and installed-autologin boundary"
	@echo "make menu-policy    check branded launchers never hide upstream apps"
	@echo "make preview-cache  prove every preview response is no-store/no-cache"
	@echo "make loopback-only  prove the host refuses non-loopback binds"
	@echo "make payload-budget fail when the staged payload exceeds its size budget"
	@echo "make locale-defaults prove locale, timezone and keyboard defaults agree"
	@echo "make font-coverage  prove every lesson sample has a shipped font provider"
	@echo "make licence-audit  prove every shipped package has a licence declaration"
	@echo "make iso-check       report missing build-host prerequisites, incl. a non-13.8 host (exit 2 when blocked)"
	@echo "make iso-gnome       build the GNOME live/install ISO (root + live-build)"
	@echo "make iso-plasma      build the Plasma live/install ISO (root + live-build)"
	@echo "make iso-hyprland    build the Hyprland live/install ISO (root + live-build)"
	@echo "make smoke-plan     print the ISO smoke matrix without booting"
	@echo "make evidence       print the current evidence level for every phase"
	@echo "make session-evidence  validate a G-L4 session bundle (SESSION_BUNDLE=<dir>)"
	@echo "make status         check host, catalog, Vera, QAZ, StitchRIP and versions"
	@echo "make status-json    the same report as stable JSON with a tool inventory"
	@echo "make doctor         diagnose a broken payload with one fix per failure"
	@echo "make smoke          run BIOS/UEFI boot -> offline install -> first boot"
	@echo "make verify         verify a built ISO, its .sha256 sidecar and its volume label (needs xorriso)"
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
	$(PY) scripts/package_groups.py
	$(PY) scripts/keyboard_surface.py
	$(PY) scripts/identity_boundary.py
	$(PY) scripts/stage.py --edition all
	$(PY) scripts/payload_budget.py --stage build/gnome/config/includes.chroot
	$(PY) scripts/locale_defaults.py --stage build/gnome/config/includes.chroot
	$(PY) scripts/font_coverage.py --report
	$(PY) scripts/licence_audit.py --report

stage-gnome:
	$(PY) scripts/package_groups.py
	$(PY) scripts/keyboard_surface.py
	$(PY) scripts/identity_boundary.py
	$(PY) scripts/stage.py --edition gnome
	$(PY) scripts/payload_budget.py --stage build/gnome/config/includes.chroot
	$(PY) scripts/locale_defaults.py --stage build/gnome/config/includes.chroot
	$(PY) scripts/font_coverage.py --report
	$(PY) scripts/licence_audit.py --report

stage-plasma:
	$(PY) scripts/package_groups.py
	$(PY) scripts/keyboard_surface.py
	$(PY) scripts/identity_boundary.py
	$(PY) scripts/stage.py --edition plasma

stage-hyprland:
	$(PY) scripts/package_groups.py
	$(PY) scripts/keyboard_surface.py
	$(PY) scripts/identity_boundary.py
	$(PY) scripts/stage.py --edition hyprland

payload-deb:
	$(PY) scripts/payload_deb.py --edition gnome

payload-deps: payload-deb
	$(PY) scripts/dependency_audit.py

payload-uninstall: payload-deb
	$(PY) scripts/payload_deb.py --uninstall-check

apt-repo: payload-deb
	$(PY) scripts/apt_repo.py --output dist/apt-repo

docs-bundle: stage-gnome
	$(PY) scripts/docs_bundle.py --check

welcome-page:
	$(PY) scripts/welcome.py --check

minimal-variant:
	$(PY) scripts/minimal_variant.py --check

recovery-design:
	$(PY) scripts/recovery_design.py --check

payload-manifest: stage-gnome
	$(PY) scripts/build_manifest.py --stage-root build/gnome --output dist/build-manifest.json

package-groups:
	$(PY) scripts/package_groups.py

package-ledger:
	$(PY) scripts/package_ledger.py

package-removal:
	$(PY) scripts/package_removal.py --self-check

hardware-report:
	$(PY) scripts/hardware_report.py --output build/hardware-report.tar.gz

known-issues:
	$(PY) scripts/known_issues.py

launcher-contract: stage-gnome
	$(PY) scripts/launcher_contract.py --applications build/gnome/config/includes.chroot/usr/share/applications

keyboard-surface:
	$(PY) scripts/keyboard_surface.py --linux-root $(KEYBOARD_SURFACE_ROOT)

identity-boundary:
	$(PY) scripts/identity_boundary.py --linux-root $(IDENTITY_BOUNDARY_ROOT)

menu-policy:
	$(PY) scripts/menu_policy.py

preview-cache: stage-gnome
	$(PY) scripts/cache_headers.py --stage build/gnome/config/includes.chroot

loopback-only: stage-gnome
	$(PY) scripts/loopback_only.py --stage build/gnome/config/includes.chroot

payload-budget: stage-gnome
	$(PY) scripts/payload_budget.py --stage build/gnome/config/includes.chroot --report

locale-defaults: stage-gnome
	$(PY) scripts/locale_defaults.py --stage build/gnome/config/includes.chroot --report

font-coverage:
	$(PY) scripts/font_coverage.py --report

licence-audit:
	$(PY) scripts/licence_audit.py --report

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

evidence:
	$(PY) scripts/evidence.py

session-evidence:
	$(PY) scripts/session_evidence.py --bundle "$(SESSION_BUNDLE)"

status: stage-gnome
	$(PY) scripts/status.py --root build/gnome/config/includes.chroot/opt/stitchreaperos

status-json: stage-gnome
	$(PY) scripts/status.py --root build/gnome/config/includes.chroot/opt/stitchreaperos --json

doctor: stage-gnome
	$(PY) scripts/doctor.py --root build/gnome/config/includes.chroot/opt/stitchreaperos

smoke:
	$(PY) scripts/smoke_iso.py

verify:
	$(PY) scripts/build.py verify --edition gnome
	$(PY) scripts/build.py verify --edition plasma
	$(PY) scripts/build.py verify --edition hyprland

clean:
	rm -rf build dist
