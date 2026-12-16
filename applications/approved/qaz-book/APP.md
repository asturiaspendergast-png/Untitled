# QAZ Book — approved for later migration

**Status:** approved (reader) · **Canonical:** [`split_repos/qaz-persona/juniper_breeze/`](../../../split_repos/qaz-persona/juniper_breeze) · **Version:** 0.1.0 · **Audited:** 2026-12-09

## Approved surface

The ordered index of the 27 drafted chapters across three volumes, read and
search over the Juniper's Breeze rebuild, and the series bible, spines and
educational design as extra documents. The manuscript stays in the persona
checkout; this app reads it in place.

## Evidence

- `python3 -m unittest discover -s apps/tests -t .` — catalog, book index, read,
  search, refusal and CLI tests pass.
- `python3 -m apps.qaz_book list` — 27 chapters: Volume One 10, Volume Two 13,
  Volume Three 4.

## Limits

- Volume Three has four drafted chapters; Chapters Five to Twelve are outline
  only.
- The rebuild is story development, not deployed product canon. The old PG-13
  catalog entry belongs to an earlier draft.
- No editor, pagination, export, audio or annotation.
- Chapter order is declared in `apps/qaz_book.py`; it is not inferred from
  filenames.

## Migration slot

This folder is a **slot, not a copy**. The manuscript and its bible stay in
`split_repos/qaz-persona/`. When migration is authorized, copy the reader and
allow-list the manuscript files; do not fork the text.
