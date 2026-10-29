"""CI-02 lab: explicit parsing, type boundaries, and decimal precision."""
from decimal import Decimal

def parse_nonnegative_int(text):
    if not isinstance(text, str):
        raise TypeError("expected text input")
    value = int(text)
    if value < 0:
        raise ValueError("value must be non-negative")
    return value

if __name__ == "__main__":
    for sample in ("12", "0"):
        print(sample, parse_nonnegative_int(sample))
    print("float:", 0.1 + 0.2)
    print("decimal:", Decimal("0.1") + Decimal("0.2"))
