"""QAZ Methodology `re` module — pattern matching & diagnostic redaction."""

import re


def search(pattern, text):
    return re.search(pattern, text)


def findall(pattern, text):
    return re.findall(pattern, text)


def sub(pattern, repl, text):
    return re.sub(pattern, repl, text)


def split(pattern, text):
    return re.split(pattern, text)


def redact_secrets(text):
    step1 = re.sub("Bearer [A-Za-z0-9._-]+", "Bearer [REDACTED]", str(text))
    return re.sub("AIza[0-9A-Za-z_-]{16,}", "[REDACTED_KEY]", step1)
