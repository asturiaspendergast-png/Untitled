from __future__ import annotations

import sys
import unittest
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
SCRIPTS = LINUX / "scripts"
sys.path.insert(0, str(SCRIPTS))

import known_issues  # noqa: E402


class KnownIssuesTests(unittest.TestCase):
    def setUp(self) -> None:
        self.text = known_issues.ROADMAP.read_text(encoding="utf-8")
        self.rows = known_issues.rows(self.text)

    def test_every_item_is_classified_once(self) -> None:
        self.assertEqual(len(self.rows), 86)
        self.assertEqual(len({item for _state, item, _gate in self.rows}), 86)

    def test_generated_page_has_every_open_item(self) -> None:
        page = known_issues.render(self.text)
        for state, item, _gate in self.rows:
            if state in {"BLOCKED", "PARTIAL"}:
                self.assertIn(f"| {item} |", page)
            else:
                self.assertNotIn(f"| {item} |", page)

    def test_no_p0_item_is_hidden(self) -> None:
        page = known_issues.render(self.text)
        p0 = [item for _s, item, _g in self.rows if int(item.rsplit("-", 1)[1]) <= 46]
        for item in p0:
            if any(state == "BLOCKED" and id_ == item for state, id_, _g in self.rows):
                self.assertIn(item, page)
        self.assertIn("OS-L-004", page)
        self.assertIn("OS-L-055", page)


if __name__ == "__main__":
    unittest.main()
