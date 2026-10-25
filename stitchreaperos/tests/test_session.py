"""The session: a real child, a real terminal (or an honest pipe)."""
from __future__ import annotations

import sys
import time
import unittest

from stitchreaperos.terminal.session import IS_WINDOWS, open_session


def collect(session, timeout: float = 5.0) -> bytes:
    deadline = time.time() + timeout
    chunks = bytearray()
    while time.time() < deadline:
        chunks.extend(session.drain())
        if session.poll() is not None:
            time.sleep(0.05)
            chunks.extend(session.drain())
            break
        time.sleep(0.01)
    return bytes(chunks)


@unittest.skipIf(IS_WINDOWS, "the PTY path is POSIX-only; the pipe path is covered by CI on Windows")
class TestPtySession(unittest.TestCase):
    def test_child_sees_a_terminal(self):
        session = open_session([sys.executable, "-c",
                                "import sys; print(sys.stdout.isatty())"])
        try:
            output = collect(session)
        finally:
            session.close()
        self.assertEqual(output.strip(), b"True")

    def test_output_and_exit_code(self):
        session = open_session([sys.executable, "-c",
                                "print('hello'); raise SystemExit(3)"])
        try:
            output = collect(session)
            code = session.poll()
        finally:
            session.close()
        self.assertIn(b"hello", output)
        self.assertEqual(code, 3)

    def test_input_reaches_the_child(self):
        session = open_session([sys.executable, "-c",
                                "print(input().upper())"])
        try:
            time.sleep(0.2)
            session.write(b"stitch\n")
            output = collect(session)
        finally:
            session.close()
        self.assertIn(b"STITCH", output)

    def test_resize_does_not_kill_the_session(self):
        session = open_session([sys.executable, "-c", "import time; time.sleep(0.4)"],
                               rows=24, cols=80)
        try:
            session.resize(30, 100)
            self.assertEqual((session.rows, session.cols), (30, 100))
        finally:
            session.close()

    def test_writing_after_exit_is_safe(self):
        session = open_session([sys.executable, "-c", "pass"])
        collect(session)
        session.write(b"ignored\n")  # must not raise
        session.close()


if __name__ == "__main__":
    unittest.main()
