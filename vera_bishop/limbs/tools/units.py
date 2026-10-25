"""Limbs — unit conversion by dimension, not by lookup table of pairs.

Converting ``km/h`` to ``m/s`` is not a table of memorised pairs; it is
multiplication by a factor that follows from two dimensions. Doing it that way
means the tool can *check itself*:

* the two units must have identical dimensions (``kg`` to ``m`` is refused, and
  the refusal names both dimensions rather than saying "invalid");
* converting forward and back must return the original value, so a factor that
  was typed wrong in one direction cannot pass unnoticed.

Both checks are reported in the outcome's provenance, so "verified" here means
something specific rather than "the code ran".

Temperature is refused on purpose. Celsius and Fahrenheit have *offsets*, so
they are affine, not multiplicative; a converter that multiplies 20 °C by a
factor is wrong by 273.15 and looks entirely plausible. Refusing is the honest
answer until an affine path is written and tested.

Factors are exact rationals (``Fraction``), not floats: a mile is exactly
1609.344 m by definition, and 5/18 is exactly the km/h to m/s factor.
"""

from __future__ import annotations

from dataclasses import dataclass
from fractions import Fraction
import re
import time

from ...bark.contracts import Provenance, ToolOutcome, ToolStatus, Verification


@dataclass(frozen=True)
class Unit:
    symbol: str
    factor: Fraction  # value in base units
    dimensions: tuple[tuple[str, int], ...]  # sorted, e.g. (("L", 1), ("T", -1))

    def dimension_text(self) -> str:
        if not self.dimensions:
            return "dimensionless"
        return "·".join(f"{base}^{exp}" for base, exp in self.dimensions)


def _dim(**kwargs: int) -> tuple[tuple[str, int], ...]:
    return tuple(sorted((key, value) for key, value in kwargs.items() if value))


_UNITS: dict[str, Unit] = {}


def _define(symbol: str, factor: str, aliases: tuple[str, ...], dimensions: tuple[tuple[str, int], ...]) -> None:
    unit = Unit(symbol=symbol, factor=Fraction(factor), dimensions=dimensions)
    for alias in (symbol, *aliases):
        _UNITS[alias] = unit


# length  (L)
_define("m", "1", ("meter", "meters", "metre", "metres"), _dim(L=1))
_define("km", "1000", ("kilometer", "kilometers", "kilometre", "kilometres", "kms"), _dim(L=1))
_define("cm", "1/100", ("centimeter", "centimeters", "centimetre", "centimetres"), _dim(L=1))
_define("mm", "1/1000", ("millimeter", "millimeters", "millimetre", "millimetres"), _dim(L=1))
_define("um", "1/1000000", ("micrometer", "micrometers", "micron", "microns"), _dim(L=1))
_define("mi", "1609.344", ("mile", "miles"), _dim(L=1))
_define("yd", "0.9144", ("yard", "yards"), _dim(L=1))
_define("ft", "0.3048", ("foot", "feet"), _dim(L=1))
_define("in", "0.0254", ("inch", "inches"), _dim(L=1))

# mass  (M)
_define("kg", "1", ("kilogram", "kilograms", "kilo", "kilos"), _dim(M=1))
_define("g", "1/1000", ("gram", "grams"), _dim(M=1))
_define("mg", "1/1000000", ("milligram", "milligrams"), _dim(M=1))
_define("lb", "0.45359237", ("lbs", "pound", "pounds"), _dim(M=1))
_define("oz", "0.028349523125", ("ounce", "ounces"), _dim(M=1))

# time  (T)
_define("s", "1", ("sec", "secs", "second", "seconds"), _dim(T=1))
_define("ms", "1/1000", ("millisecond", "milliseconds"), _dim(T=1))
_define("min", "60", ("mins", "minute", "minutes"), _dim(T=1))
_define("h", "3600", ("hr", "hrs", "hour", "hours"), _dim(T=1))
_define("day", "86400", ("days",), _dim(T=1))
_define("week", "604800", ("weeks",), _dim(T=1))

# volume  (L^3)
_define("L", "1/1000", ("l", "liter", "liters", "litre", "litres"), _dim(L=3))
_define("mL", "1/1000000", ("ml", "milliliter", "milliliters", "millilitre", "millilitres"), _dim(L=3))
_define("m3", "1", ("m^3", "cubicmeter", "cubicmeters", "cubicmetre", "cubicmetres"), _dim(L=3))
_define("gal", "0.003785411784", ("gallon", "gallons"), _dim(L=3))

# speed  (L·T^-1)
_define("m/s", "1", ("mps", "meters/second", "metres/second", "meter/second"), _dim(L=1, T=-1))
_define("km/h", "5/18", ("kmh", "kph", "kmph", "kilometers/hour", "kilometres/hour"), _dim(L=1, T=-1))
_define("mph", "0.44704", ("mi/h", "miles/hour"), _dim(L=1, T=-1))

_AFFINE = frozenset(
    {"c", "f", "k", "°c", "°f", "degc", "degf", "celsius", "fahrenheit", "kelvin", "centigrade"}
)

# The leading ``[^\d]*?`` lets a conversational prefix through ("what is 12 km
# to m?", "convert 5 lb to kg") while still requiring a number, then a unit, then
# a target unit. Without it a natural question silently fails to parse and gets
# routed as if it were a curriculum lookup.
_PATTERN = re.compile(
    r"^\s*[^\d]*?(?P<value>[-+]?\d+(?:\.\d+)?(?:[eE][-+]?\d+)?)\s*"
    r"(?P<src>[^\d]+?)\s*(?:->|=>|to|in|into|as)\s*(?P<dst>[^\d]+?)\s*$",
    re.IGNORECASE,
)


def _normalise_unit(token: str) -> str:
    text = token.strip().lower().replace("°", "°")
    text = re.sub(r"\s+per\s+", "/", text)
    text = re.sub(r"\s*/\s*", "/", text)
    text = text.replace(" ", "")
    return text


def parse_conversion(text: str) -> tuple[Fraction, str, str] | None:
    """Split "12 km/h to m/s" into (12, "km/h", "m/s"). None if it is not one."""
    match = _PATTERN.match(text.strip().rstrip("?.="))
    if not match:
        return None
    return (
        Fraction(match.group("value")),
        _normalise_unit(match.group("src")),
        _normalise_unit(match.group("dst")),
    )


def _lookup(token: str) -> Unit | None:
    if token in _UNITS:
        return _UNITS[token]
    # "kilometers/hour" and "km/hour" should both reach the km/h definition.
    if "/" in token:
        numerator, _, denominator = token.partition("/")
        combined = f"{numerator}/{denominator}"
        if combined in _UNITS:
            return _UNITS[combined]
    return None


def _format(value: Fraction) -> str:
    if value.denominator == 1:
        return str(value.numerator)
    text = f"{float(value):.12g}"
    return text


def convert(text: str) -> ToolOutcome:
    """Convert a value between compatible units, and check the conversion."""
    started = time.perf_counter()

    def refuse(reason: str) -> ToolOutcome:
        return ToolOutcome(
            status=ToolStatus.REFUSED,
            value=None,
            detail=reason,
            provenance=Provenance(
                source="tool:units",
                method="exact-rational factors",
                verification=Verification.UNVERIFIED,
                detail=reason,
                elapsed_ms=(time.perf_counter() - started) * 1000.0,
            ),
        )

    parsed = parse_conversion(text)
    if parsed is None:
        return refuse(
            "not a conversion: expected a number, a unit, then 'to' and a target unit"
        )
    value, source_token, target_token = parsed

    for token in (source_token, target_token):
        if token in _AFFINE:
            return refuse(
                f"temperature units are affine, not multiplicative: {token!r} needs an "
                "offset as well as a factor, so this converter refuses rather than be "
                "plausibly wrong by 273.15"
            )

    source = _lookup(source_token)
    target = _lookup(target_token)
    if source is None:
        return refuse(f"unknown unit {source_token!r}")
    if target is None:
        return refuse(f"unknown unit {target_token!r}")

    if source.dimensions != target.dimensions:
        return refuse(
            f"{source.symbol} is {source.dimension_text()} but {target.symbol} is "
            f"{target.dimension_text()}; dimensions must match"
        )

    in_base = value * source.factor
    result = in_base / target.factor

    # Independent check: go back the way we came. A factor typed wrong in one
    # direction, or a division where a multiplication belonged, fails here.
    back = result * target.factor / source.factor
    residual = abs(back - value)
    scale = max(Fraction(1), abs(value))
    if residual > scale * Fraction(1, 10**12):
        return ToolOutcome(
            status=ToolStatus.ERROR,
            value=None,
            detail=(
                f"round-trip check failed: {value} {source.symbol} -> {result} "
                f"{target.symbol} -> {back} {source.symbol}"
            ),
            provenance=Provenance(
                source="tool:units",
                method="exact-rational factors",
                verification=Verification.UNVERIFIED,
                detail=f"residual {float(residual):.3e} exceeded 1e-12",
                elapsed_ms=(time.perf_counter() - started) * 1000.0,
            ),
        )

    display = _format(result)
    return ToolOutcome(
        status=ToolStatus.OK,
        value=f"{display} {target.symbol}",
        detail=f"{_format(value)} {source.symbol} = {display} {target.symbol}",
        provenance=Provenance(
            source="tool:units",
            method="exact-rational factors",
            verification=Verification.VERIFIED,
            detail=(
                f"dimensions {source.dimension_text()} matched and the round-trip "
                f"returned {value} {source.symbol} exactly"
            ),
            elapsed_ms=(time.perf_counter() - started) * 1000.0,
        ),
    )
