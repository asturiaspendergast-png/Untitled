"""QAZ Methodology `base64` module — UTF-8 & URL-safe codec."""

import base64


def encode(text):
    return base64.b64encode(str(text))


def decode(token):
    return base64.b64decode(str(token))


def urlsafe_encode(text):
    return base64.urlsafe_b64encode(str(text))


def urlsafe_decode(token):
    return base64.urlsafe_b64decode(str(token))
