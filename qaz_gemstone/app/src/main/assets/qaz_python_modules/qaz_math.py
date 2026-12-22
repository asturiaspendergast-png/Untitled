"""QAZ Methodology `math` module — precision numeric & signal math."""

import math

PI = 3.141592653589793
E = 2.718281828459045


def sqrt(x):
    return math.sqrt(x)


def gcd(a, b):
    x, y = abs(int(a)), abs(int(b))
    while y != 0:
        x, y = y, x % y
    return x


def factorial(n):
    k = int(n)
    if k < 0 or k > 20:
        raise ValueError("factorial domain bounded to 0..20")
    acc = 1
    for i in range(2, k + 1):
        acc *= i
    return acc


def clamp(v, lo, hi):
    return max(lo, min(hi, v))


def lerp(a, b, t):
    return a + (b - a) * t


def hypot(dx, dy):
    return math.sqrt(dx * dx + dy * dy)
