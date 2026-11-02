# The gates, named once. Volume 2 registers this gap as G13.
#
# Every command below already existed; what was missing was a single entry
# point, so running them was a habit and a habit is not a gate. `make check`
# is what a push must pass.

PY ?= $(shell command -v python3 >/dev/null 2>&1 && echo python3 || echo python)

.PHONY: help test test-vera test-stitch test-qaz ci validate probes dupes pack deliver drive push status build export docs docs-check intake check session boot-frames

help:
	@echo "make test        every package suite (vera_bishop, stitchreaperos, qaz_academy)"
	@echo "make test-vera   one suite, the way a CI job runs it"
	@echo "make ci          what CI runs: every suite and the catalog validation"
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
	@echo "make docs-check  verify the volumes match the tree (writes nothing)"
	@echo "make intake      extract a pull into intake/ and refresh the census"
	@echo "make check       everything a push must pass: test, probes, docs-check"
	@echo "make session     generate boot frames, start the Python service, launch Godot"
	@echo "make boot-frames regenerate the shell's boot PNGs"

test: test-vera test-stitch test-qaz

test-vera:
	$(PY) -m unittest discover -s vera_bishop/tests -t .

test-stitch:
	$(PY) -m unittest discover -s stitchreaperos/tests -t .

test-qaz:
	$(PY) -m unittest discover -s qaz_academy/tests -t .

ci: test validate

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
	$(PY) docs/build_all.py

docs-check:
	$(PY) docs/build_all.py --check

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

check: test validate probes docs-check dupes pack deliver drive

session: boot-frames
	$(PY) -m stitchreaperos.session --launch-godot

boot-frames:
	$(PY) -m stitchreaperos.boot --out vera_bishop/limbs/godot_project/os/assets/boot --frames 16 --width 1280 --height 720
