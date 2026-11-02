"""Newline-delimited JSON for the loopback session bridge."""
from __future__ import annotations

import hmac
import json
from typing import Any

PROTOCOL_VERSION = 1


class ProtocolError(ValueError):
    """A message that cannot be accepted without guessing."""


def encode_message(message: dict[str, Any]) -> bytes:
    if not isinstance(message, dict):
        raise ProtocolError("message must be an object")
    return (json.dumps(message, ensure_ascii=False, separators=(",", ":")) + "\n").encode("utf-8")


def decode_message(line: str | bytes) -> dict[str, Any]:
    if isinstance(line, bytes):
        try:
            text = line.decode("utf-8")
        except UnicodeDecodeError as exc:
            raise ProtocolError("message is not utf-8") from exc
    else:
        text = line
    text = text.strip()
    if not text:
        raise ProtocolError("empty message")
    try:
        value = json.loads(text)
    except json.JSONDecodeError as exc:
        raise ProtocolError("invalid json") from exc
    if not isinstance(value, dict):
        raise ProtocolError("message must be an object")
    return value


def validate_hello(message: dict[str, Any], token: str) -> None:
    if message.get("type") != "hello":
        raise ProtocolError("expected hello")
    if message.get("protocol") != PROTOCOL_VERSION:
        raise ProtocolError("unsupported protocol")
    supplied = message.get("token", "")
    if not isinstance(supplied, str) or not hmac.compare_digest(supplied, token):
        raise ProtocolError("invalid hello")
