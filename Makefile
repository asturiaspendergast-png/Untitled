# The gates, named once. Volume 2 registers this gap as G13.
#
# Every command below already existed; what was missing was a single entry
# point, so running them was a habit and a habit is not a gate. `make check`
# is what a push must pass.

PY ?= $(shell command -v python3 >/dev/null 2>&1 && echo python3 || echo python)
# Prefer the pinned local copy. workflows-check installs it when neither that
# file nor a PATH actionlint exists.
ACTIONLINT ?= $(shell test -x build/ci/actionlint && echo build/ci/actionlint || command -v actionlint)
WORKFLOW_FILES := $(wildcard .github/workflows/*.yml .github/workflows/*.yaml)

.PHONY: help test test-vera test-stitch test-qaz docs-test release-gate validate probes dupes pack deliver drive push status build export docs docs-check docs-check-strict intake check plan-check estate-check session boot-frames desktop desktop-test linux-test package package-check workflows-check terminal-ownership

help:
	@echo "make test        every Python suite (Vera, Stitch, QAZ, docs)"
	@echo "make test-vera   one suite, the way a CI job runs it"
	@echo "make terminal-ownership  fail if PTY allocation appears outside stitchreaperos/"
	@echo "make docs-test   the count checker's focused tests"
	@echo "make release-gate  the clean-checkout gate: ownership, Vera, Stitch, QAZ, desktop, Linux, docs and workflows"
	@echo "make validate    the academy catalog: prerequisites and lesson specifications"
	@echo "make probes      corpus, mirror and recovery checks (needs local state)"
	@echo "make dupes       fail on a duplicate function shape not in the baseline"
	@echo "make pack        verify dictionary_pack against its recorded hashes"
	@echo "make deliver     verify the promoted delivery records, and the images' absence"
	@echo "make drive       verify the promoted drive-organization records"
	@echo "make push        push every repository with the key it needs (never forced)"
	@echo "                 flags go through PUSH_FLAGS=--dry-run or PUSH_FLAGS=--only\ X"
	@echo "make status      one table: worktree, branch, head, remote, ahead"
	@echo "make build       the offline academy explorer and catalog docs"
	@echo "make export      the catalog as JSON in build/"
	@echo "make docs        regenerate the generated volumes"
	@echo "make docs-check  verify volumes/counts from the working tree; writes nothing"
	@echo "make docs-check-strict  require a clean Git index (release-gate form)"
	@echo "make plan-check  verify documentation/ index, item counts and links"
	@echo "make estate-check  plan-check + docs-check + link/anchor, volume and supersession audit"
	@echo "make intake      extract a pull into intake/ and refresh the census"
	@echo "make check       the release gate plus probes, duplicates, pack, delivery and drive checks"
	@echo "make workflows-check  bootstrap/lint workflows and run workflow/bootstrap tests"
	@echo "make session     generate boot frames, start the Python service, launch Godot"
	@echo "make boot-frames regenerate the shell's boot PNGs"
	@echo "make desktop     serve the reference desktop on 127.0.0.1:8788"
	@echo "make desktop-test test the reference desktop host"
	@echo "make package     build the Linux tarball, portable zip and .deb"
	@echo "make package-check report which install targets this machine can build"

test: test-vera test-stitch test-qaz apps-test docs-test

test-vera:
	$(PY) -m unittest discover -s vera_bishop/tests -t .

test-stitch:
	$(PY) -m unittest discover -s stitchreaperos/tests -t .

test-qaz:
	$(PY) -m unittest discover -s qaz_academy/tests -t .

apps-test:
	$(PY) -m unittest discover -s apps/tests -t .

terminal-ownership:
	$(PY) scripts/check_terminal_ownership.py

docs-test:
	$(PY) -m unittest discover -s docs/tests -t .

release-gate: terminal-ownership test apps-test validate desktop-test linux-test docs-check-strict workflows-check

validate:
	$(PY) -m qaz_academy validate

probes:
	$(PY) -m vera_bishop.tools.corpus --check
	$(PY) -m vera_bishop.tools.corpus --retention
	$(PY) -m vera_bishop.tools.mirror_check
	$(PY) -m vera_bishop.tools.recovery_smoke --check

build:
	$(PY) -m qaz_academy build

export:
	@mkdir -p build
	$(PY) -m qaz_academy export --format json build/catalog.json

docs:
	$(PY) docs/build_all.py --working-tree

docs-check:
	$(PY) docs/build_all.py --check
	$(PY) docs/check_counts.py

docs-check-strict:
	$(PY) docs/build_all.py --check --strict
	$(PY) docs/check_counts.py

plan-check:
	$(PY) documentation/tools/check_plan.py

estate-check: plan-check docs-check
	$(PY) documentation/tools/check_estate.py

intake:
	$(PY) scripts/intake_import.py $(INTAKE_ARGS)

dupes:
	$(PY) -m vera_bishop.harness redundancy --check

pack:
	$(PY) dictionary_pack/check.py

deliver:
	$(PY) deliverables/check.py

drive:
	$(PY) drive_organization/check.py

push:
	$(PY) scripts/push_all.py $(PUSH_FLAGS)

status:
	$(PY) scripts/push_all.py --status

check: release-gate probes dupes pack deliver drive

session: boot-frames
	$(PY) -m stitchreaperos.session --launch-godot

boot-frames:
	$(PY) -m stitchreaperos.boot --out vera_bishop/limbs/godot_project/os/assets/boot --frames 16 --width 1280 --height 720

desktop:
	$(PY) desktop/host.py --port 8788

desktop-test:
	$(PY) -m unittest discover -s desktop/tests

linux-test:
	$(MAKE) -C linux check

package:
	$(PY) scripts/package.py all

package-check:
	$(PY) scripts/package.py check

workflows-check:
	@if [ -z "$(ACTIONLINT)" ]; then \
		$(PY) scripts/install_actionlint.py; \
	fi
	@if [ -z "$(WORKFLOW_FILES)" ]; then \
		echo "workflows-check: no workflow files found" >&2; \
		exit 1; \
	fi
	$(if $(ACTIONLINT),$(ACTIONLINT),build/ci/actionlint) -shellcheck= $(WORKFLOW_FILES)
	$(PY) -m unittest discover -s .github/tests -p "test_workflows.py" -v
	$(PY) -m unittest discover -s .github/tests -p "test_install_actionlint.py" -v
