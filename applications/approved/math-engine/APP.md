# QAZ mathematics engine — approved for later migration

**Status:** approved (generator/library) · **Canonical:** [`math_engine/`](../../../math_engine) · **Version:** 3.0.0 · **Audited:** 2026-11-17

## Approved surface

The v1/v2/v3 workbook generators, the four audit harnesses, the machine-readable workbook catalog, and the QAZ Academy mathematics bridge. It is a generator/library plus a static workbook page, not a server.

## Evidence

- `cd math_engine && npm test` — **passes**: all four audits and the 11-test QAZ math bridge.
- `node audit_v3.js` — 33 subjects, 218 templates, 65,400 runs, 2,100 arithmetic checks, no structural defects.
- `node audit_v3_semantics.js` — 15,750 semantic checks passed.
- The bridge test is also part of QAZ Academy’s 200-test suite.

## Limits

- No standalone server; it is served as a static page through the reference desktop host.
- Visual workbook layout and print output were not reviewed in a browser in this audit.
- The generator is only as current as its source templates; it is not a curriculum authority.

## Migration slot

This folder is a **slot, not a copy**. The canonical implementation stays at `math_engine/`.

When migration is authorized:

1. Copy the generators, audit harnesses and static workbook page by allow-list.
2. Keep the bridge JSON with the QAZ package so both sides of the contract move together.
3. Do not add a network dependency; the workbook is offline.

No source was moved during this audit.
