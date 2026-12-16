# QAZ Calculator — approved for later migration

**Status:** approved (quick calculator) · **Canonical:** [`apps/qaz_calculator.py`](../../../apps/qaz_calculator.py) · **Version:** 0.1.0 · **Audited:** 2026-12-09

## Approved surface

A safe expression calculator with one-shot input, standard input and a small
REPL. It supports arithmetic, powers, parentheses, `sqrt`, trigonometry (degrees
or radians), logarithms, `abs`, `round`, `floor`, `ceil`, `min`, `max`, `pi`, `e`
and `tau`.

## Evidence

- `python3 -m unittest discover -s apps/tests -t .` — precedence, power,
  functions, degrees, JSON output and refusal tests pass.
- `python3 -m apps.qaz_calculator "sqrt(144) + 2^3"` — prints `20`.

## Limits

- It is not a computer-algebra system. It does not simplify, factor or solve
  symbolically.
- Results are IEEE floats. Very large exponents are refused above 1,000.
- Gem on the reference desktop is the full visual instrument. The Gem parser is
  JavaScript and this parser is Python; they are separate and are not guaranteed
  to agree on every expression.
- No unit conversion, matrices or graphing.

## Migration slot

This folder is a **slot, not a copy**. The implementation stays at
`apps/qaz_calculator.py`. When migration is authorized, stage the module and its
tests; do not fork Gem into a second visual calculator.
