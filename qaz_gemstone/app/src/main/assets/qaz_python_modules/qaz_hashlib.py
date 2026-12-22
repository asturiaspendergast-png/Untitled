"""QAZ Methodology `hashlib` module — integrity digests & constant-time checks."""

import hashlib


def sha256(text):
    return hashlib.sha256(str(text))


def sha512(text):
    return hashlib.sha512(str(text))


def fingerprint(text):
    return hashlib.sha256(str(text))[:16]


def compare_digest(a, b):
    sa, sb = str(a), str(b)
    if len(sa) != len(sb):
        return False
    diff = 0
    for i in range(len(sa)):
        diff |= ord(sa[i]) ^ ord(sb[i])
    return diff == 0
