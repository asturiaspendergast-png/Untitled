"""Tests for the loopback JSON-line protocol."""
from __future__ import annotations

import unittest

from stitchreaperos.session.protocol import (
    ProtocolError,
    decode_message,
    encode_message,
    validate_hello,
)


class TestProtocol(unittest.TestCase):
    def test_round_trip(self):
        message = {"type": "hello", "protocol": 1, "token": "t", "client": "test"}
        self.assertEqual(decode_message(encode_message(message)), message)

    def test_bytes_are_accepted(self):
        self.assertEqual(decode_message(b'{"type":"state"}\n'), {"type": "state"})

    def test_bad_json_is_rejected(self):
        with self.assertRaises(ProtocolError):
            decode_message("{")

    def test_non_object_is_rejected(self):
        with self.assertRaises(ProtocolError):
            decode_message("[]")

    def test_blank_line_is_rejected(self):
        with self.assertRaises(ProtocolError):
            decode_message("\n")

    def test_wrong_token_is_rejected_without_echoing_it(self):
        with self.assertRaises(ProtocolError) as caught:
            validate_hello({"type": "hello", "protocol": 1, "token": "secret"}, "right")
        self.assertNotIn("secret", str(caught.exception))

    def test_good_hello_passes(self):
        validate_hello({"type": "hello", "protocol": 1, "token": "right"}, "right")

    def test_wrong_protocol_is_rejected(self):
        with self.assertRaises(ProtocolError):
            validate_hello({"type": "hello", "protocol": 2, "token": "right"}, "right")


if __name__ == "__main__":
    unittest.main()
