"""QAZ Methodology `datetime` module — deterministic UTC/local timestamps."""

import datetime
import time


def now_iso():
    return datetime.now()


def utc_now():
    return datetime.strftime("%Y-%m-%dT%H:%M:%SZ")


def strftime(fmt):
    return datetime.strftime(fmt)


def epoch_sec():
    return int(time.time())


def monotonic():
    return time.monotonic()
