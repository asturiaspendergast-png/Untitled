"""QAZ Methodology `statistics` module — offline benchmark & telemetry math."""

import statistics


def mean(values):
    return statistics.mean(values)


def median(values):
    return statistics.median(values)


def stdev(values):
    return statistics.stdev(values)


def variance(values):
    return statistics.variance(values)


def summary(values):
    return {
        "count": len(values),
        "min": min(values),
        "max": max(values),
        "mean": round(statistics.mean(values), 3),
        "median": round(statistics.median(values), 3),
    }
