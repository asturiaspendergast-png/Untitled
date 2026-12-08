"""Newline-delimited JSON for the loopback session bridge.

The wire is deliberately small: one JSON object per line, UTF-8, a hard line
limit and a handshake that cannot be skipped. A line that is too long is
rejected before it is parsed, so a hostile or broken client cannot make the
service allocate without bound.
"""
from __future__ import annotations

import hmac
import json
from typing import Any

PROTOCOL_VERSION = 1

#: Hard ceiling for one JSON line, matching ``06_CONTRACTS_AND_RISKS``.
MAX_LINE = 256 * 1024

#: Longest accepted client name and request id, in characters.
MAX_CLIENT_NAME = 64
MAX_REQUEST_ID = 64


class ProtocolError(ValueError):
    """A message that cannot be accepted without guessing."""


def encode_message(message: dict[str, Any]) -> bytes:
    if not isinstance(message, dict):
        raise ProtocolError("message must be an object")
    return (json.dumps(message, ensure_ascii=False, separators=(",", ":")) + "\n").encode("utf-8")


def decode_message(line: str | bytes, *, max_bytes: int = MAX_LINE) -> dict[str, Any]:
    if isinstance(line, bytes):
        raw = line
        try:
            text = line.decode("utf-8")
        except UnicodeDecodeError as exc:
            raise ProtocolError("message is not utf-8") from exc
    else:
        text = line
        raw = None
    size = len(raw) if raw is not None else len(text.encode("utf-8"))
    if size > max_bytes:
        raise ProtocolError("message too large")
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


def _valid_name(value: Any) -> bool:
    return (
        isinstance(value, str)
        and 0 < len(value) <= MAX_CLIENT_NAME
        and all(char.isprintable() for char in value)
    )


def validate_hello(message: dict[str, Any], token: str) -> str:
    """Validate the handshake; return the client's name ("" when omitted)."""
    if message.get("type") != "hello":
        raise ProtocolError("expected hello")
    version = message.get("protocol")
    if isinstance(version, bool) or not isinstance(version, int):
        raise ProtocolError("unsupported protocol")
    if version != PROTOCOL_VERSION:
        raise ProtocolError("unsupported protocol")
    supplied = message.get("token", "")
    if not isinstance(supplied, str) or not hmac.compare_digest(supplied, token):
        raise ProtocolError("invalid hello")
    client = message.get("client", "")
    if client and not _valid_name(client):
        raise ProtocolError("invalid client name")
    return str(client)


def valid_request_id(value: Any) -> bool:
    return (
        isinstance(value, str)
        and 0 < len(value) <= MAX_REQUEST_ID
        and all(char.isprintable() for char in value)
    )
