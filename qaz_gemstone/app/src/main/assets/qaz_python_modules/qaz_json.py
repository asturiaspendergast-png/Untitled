"""QAZ Methodology `json` module — bounded, offline JSON inspection & formatting."""

import json


def dumps(obj):
    return json.dumps(obj)


def loads(raw):
    return json.loads(raw)


def pretty(raw):
    parsed = json.loads(raw) if isinstance(raw, str) else raw
    return json.dumps(parsed)


def validate(raw):
    try:
        json.loads(raw)
        return True
    except Exception:
        return False


def keys(raw):
    parsed = json.loads(raw) if isinstance(raw, str) else raw
    return list(parsed.keys()) if isinstance(parsed, dict) else []
