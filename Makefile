# The gates, named once. Volume 2 registers this gap as G13.
#
# Every command below already existed; what was missing was a single entry
# point, so running them was a habit and a habit is not a gate. `make check`
# is what a push must pass.

PY ?= $(shell command -v python3 >/dev/null 2>&1 && echo python3 || echo python)

.PHONY: help test validate probes build export docs docs-check check

help:
	@echo "make test        every package suite (vera_bishop, stitchreaperos, qaz_academy)"
	@echo "make validate    the academy catalog: prerequisites and lesson specifications"
	@echo "make probes      corpus, mirror and recovery checks"
	@echo "make build       the offline academy explorer and catalog docs"
	@echo "make export      the catalog as JSON in build/"
	@echo "make docs        regenerate the generated volumes"
	@echo "make docs-check  verify the volumes match the tree (writes nothing)"
	@echo "make check       everything a push must pass: test, probes, docs-check"

test:
	$(PY) -m unittest discover -s vera_bishop/tests -t .
	$(PY) -m unittest discover -s stitchreaperos/tests -t .
	$(PY) -m unittest discover -s qaz_academy/tests -t .

validate:
	$(PY) -m qaz_academy validate

probes:
	$(PY) -m vera_bishop.tools.corpus --check
	$(PY) -m vera_bishop.tools.mirror_check
	$(PY) -m vera_bishop.tools.recovery_smoke --check

build:
	$(PY) -m qaz_academy build

export:
	@mkdir -p build
	$(PY) -m qaz_academy export --format json build/catalog.json

docs:
	$(PY) docs/build_volumes.py
	$(PY) docs/build_appendices.py

docs-check:
	$(PY) docs/build_volumes.py --check
	$(PY) docs/build_appendices.py --check

check: test probes docs-check
