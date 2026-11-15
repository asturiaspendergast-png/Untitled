"""Headless browser check for the staged QAZ Academy route.

This is a browser-host test, not an ISO boot and not a Linux desktop-session
launch. It stages a disposable GNOME payload, starts its host on loopback, and
drives Chromium against ``/qaz-academy``.
"""

from __future__ import annotations

import json
import os
import socket
import subprocess
import sys
import tempfile
import time
import unittest
import urllib.error
import urllib.request
from contextlib import contextmanager
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
SCRIPTS = LINUX / "scripts"
sys.path.insert(0, str(SCRIPTS))

import stage as stager  # noqa: E402

try:
    from playwright.sync_api import sync_playwright
except ImportError:  # pragma: no cover - optional test dependency
    sync_playwright = None

TABS = (
    ("curriculum", "panel-curriculum"),
    ("studio", "panel-studio"),
    ("sources", "panel-sources"),
    ("about", "panel-about"),
)
SEARCH_QUERY = "Hear the First Sound"
ART_EXPORT_FILENAME = "qaz-language-art.json"
MISSING_PLAYWRIGHT = (
    "the QAZ browser test needs Playwright, Chromium, and Chromium's system "
    "dependencies: run `python3 -m pip install -r requirements-browser.txt`, "
    "then `python3 -m playwright install chromium`; on a headless host install "
    "the system dependencies (for example with "
    "`python3 -m playwright install --with-deps chromium`)"
)


def free_port() -> int:
    sock = socket.socket()
    sock.bind(("127.0.0.1", 0))
    port = sock.getsockname()[1]
    sock.close()
    return port


def wait_for_host(process: subprocess.Popen[str], base: str) -> None:
    deadline = time.monotonic() + 15
    while time.monotonic() < deadline:
        if process.poll() is not None:
            output = process.stdout.read() if process.stdout else ""
            raise AssertionError(f"staged host exited early:\n{output}")
        try:
            with urllib.request.urlopen(f"{base}/api/state", timeout=0.5) as response:
                if response.status == 200:
                    return
        except (OSError, urllib.error.URLError):
            time.sleep(0.1)
    raise AssertionError("staged host did not become ready")


class QazAcademyBrowserTests(unittest.TestCase):
    def _fail_or_skip(self, message: str) -> None:
        if os.environ.get("QAZ_BROWSER_REQUIRED") == "1":
            self.fail(message)
        self.skipTest(message)

    @contextmanager
    def _staged_host(self):
        with tempfile.TemporaryDirectory(prefix="stitchreaperos-qaz-browser-") as temp:
            target = stager.stage("gnome", build_root=Path(temp))
            payload = target / "config" / "includes.chroot" / "opt" / "stitchreaperos"
            port = free_port()
            env = os.environ.copy()
            env["PYTHONPATH"] = str(payload)
            process = subprocess.Popen(
                [sys.executable, "desktop/host.py", "--host", "127.0.0.1", "--port", str(port)],
                cwd=payload,
                env=env,
                stdout=subprocess.PIPE,
                stderr=subprocess.STDOUT,
                text=True,
            )
            base = f"http://127.0.0.1:{port}"
            try:
                wait_for_host(process, base)
                yield base
            finally:
                process.terminate()
                try:
                    process.communicate(timeout=5)
                except subprocess.TimeoutExpired:
                    process.kill()
                    process.communicate(timeout=5)

    @contextmanager
    def _qaz_page(self, base: str):
        with sync_playwright() as playwright:
            try:
                browser = playwright.chromium.launch(headless=True)
            except Exception as error:  # noqa: BLE001 - report the dependency, not a false pass
                self._fail_or_skip(f"Chromium could not start: {error}\n{MISSING_PLAYWRIGHT}")

            try:
                page = browser.new_page()
                response = page.goto(f"{base}/qaz-academy", wait_until="load", timeout=60_000)
                self.assertIsNotNone(response)
                self.assertEqual(response.status, 200)
                yield page
            finally:
                browser.close()

    def test_staged_host_qaz_route_and_four_tabs_render_headlessly(self) -> None:
        """Drive /qaz-academy against a staged host, not a Linux session."""
        if sync_playwright is None:
            self._fail_or_skip(MISSING_PLAYWRIGHT)

        with self._staged_host() as base, self._qaz_page(base) as page:
            self.assertTrue(page.locator("#panel-curriculum").is_visible())

            buttons = page.locator("nav.tabs button")
            self.assertEqual(buttons.count(), len(TABS))
            for tab, panel in TABS:
                with self.subTest(tab=tab):
                    button = page.locator(f'button[data-tab="{tab}"]')
                    button.click()
                    self.assertEqual(button.get_attribute("aria-selected"), "true")
                    self.assertTrue(page.locator(f"#{panel}").is_visible())
                    self.assertEqual(page.locator("section.panel.active").count(), 1)
                    self.assertEqual(
                        page.locator("section.panel.active").get_attribute("id"),
                        panel,
                    )

    def test_staged_host_qaz_search_dialog_progress_and_art_export(self) -> None:
        """Exercise search, lesson detail, persisted progress, and art export."""
        if sync_playwright is None:
            self._fail_or_skip(MISSING_PLAYWRIGHT)

        with self._staged_host() as base, self._qaz_page(base) as page:
            self.assertTrue(page.locator("#panel-curriculum").is_visible())
            self._check_search(page)
            self._check_lesson_dialog(page)
            self._check_progress_persistence(page)
            self._check_art_export(page)

    def _check_search(self, page) -> None:
        initial_rows = page.locator(".lesson-row").count()
        self.assertGreater(initial_rows, 1)

        page.locator("#searchInput").fill(SEARCH_QUERY)
        rows = page.locator(".lesson-row")
        self.assertEqual(rows.count(), 1)
        self.assertLess(rows.count(), initial_rows)
        self.assertEqual(page.locator("#resultCount").inner_text(), "1 lesson")
        self.assertIn(SEARCH_QUERY, rows.first.locator(".lesson-open").inner_text())

    def _check_lesson_dialog(self, page) -> None:
        page.locator(".lesson-row .lesson-open").first.click()
        dialog = page.locator("#lessonDialog")
        self.assertTrue(dialog.is_visible())
        self.assertEqual(page.locator("#dialogTitle").inner_text(), SEARCH_QUERY)
        self.assertGreater(len(page.locator("#dialogBody").inner_text()), 100)

        dialog.locator(".dialog-close").click()
        self.assertFalse(dialog.is_visible())

    def _check_progress_persistence(self, page) -> None:
        progress = page.locator("#progressStat")
        total = progress.inner_text().split("/", 1)[1]
        expected = f"1/{total}"
        checkbox = page.locator(".lesson-row input[type=checkbox]").first
        self.assertFalse(checkbox.is_checked())

        checkbox.check()
        self.assertTrue(checkbox.is_checked())
        self.assertEqual(progress.inner_text(), expected)
        stored = json.loads(page.evaluate("localStorage.getItem('qaz.progress.v5')"))
        self.assertEqual(list(stored.values()), [True])

        page.reload(wait_until="load")
        page.locator("#searchInput").fill(SEARCH_QUERY)
        checkbox = page.locator(".lesson-row input[type=checkbox]").first
        self.assertTrue(checkbox.is_checked())
        self.assertEqual(progress.inner_text(), expected)

    def _check_art_export(self, page) -> None:
        page.locator('button[data-tab="studio"]').click()
        self.assertTrue(page.locator("#panel-studio").is_visible())
        cards = page.locator("#studioGrid .art-card")
        self.assertGreater(cards.count(), 0)

        card = cards.first
        card_id = card.get_attribute("data-card")
        self.assertIsNotNone(card_id)
        definition = "browser export marker"
        card.locator('[contenteditable][data-field="definition"]').fill(definition)
        card.locator(".btn.primary").click()
        self.assertEqual(card.locator(".btn.primary").inner_text(), "Saved")

        with page.expect_download() as download_info:
            page.locator("button", has_text="Export all cards").click()
        download = download_info.value
        self.assertEqual(download.suggested_filename, ART_EXPORT_FILENAME)
        download_path = download.path()
        self.assertIsNotNone(download_path)
        exported = json.loads(Path(download_path).read_text(encoding="utf-8"))
        self.assertIn(card_id, exported["cards"])
        self.assertEqual(exported["cards"][card_id]["definition"], definition)


if __name__ == "__main__":
    unittest.main()
