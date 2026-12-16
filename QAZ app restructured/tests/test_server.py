"""HTTP host tests: static shell, API endpoints, input limits."""
from __future__ import annotations

import json
import shutil
import threading
import unittest
import urllib.error
import urllib.request

from support import RuntimeCase

from qaz_app.server import make_server


class ServerTests(RuntimeCase):
    seed = 5

    def setUp(self) -> None:
        super().setUp()
        self.server = make_server(self.runtime, "127.0.0.1", 0)
        self.host, self.port = self.server.server_address[:2]
        self.thread = threading.Thread(target=self.server.serve_forever, kwargs={"poll_interval": 0.01}, daemon=True)
        self.thread.start()

    def tearDown(self) -> None:
        self.server.shutdown()
        self.server.server_close()
        self.thread.join(timeout=5)
        super().tearDown()

    def request(self, method: str, path: str, body=None, raw: bytes | None = None, headers: dict | None = None):
        url = f"http://{self.host}:{self.port}{path}"
        data = raw
        request_headers = dict(headers or {})
        if body is not None:
            data = json.dumps(body).encode("utf-8")
            request_headers.setdefault("Content-Type", "application/json")
        request = urllib.request.Request(url, data=data, method=method, headers=request_headers)
        try:
            with urllib.request.urlopen(request, timeout=30) as response:
                return response.status, dict(response.headers), response.read()
        except urllib.error.HTTPError as error:
            return error.code, dict(error.headers), error.read()

    def get_json(self, path: str):
        status, headers, payload = self.request("GET", path)
        return status, json.loads(payload.decode("utf-8"))

    def post_json(self, path: str, body):
        status, headers, payload = self.request("POST", path, body=body)
        return status, json.loads(payload.decode("utf-8"))

    # ---- static shell ---------------------------------------------------------

    def test_index_html_is_served(self) -> None:
        status, headers, payload = self.request("GET", "/")
        self.assertEqual(status, 200)
        self.assertIn("text/html", headers["Content-Type"])
        html = payload.decode("utf-8")
        for marker in ('id="qaz-rail"', 'id="qaz-window"', 'id="qaz-home"', 'id="layout-select"', "/static/app.js"):
            self.assertIn(marker, html)

    def test_static_assets_and_security_headers(self) -> None:
        status, headers, css = self.request("GET", "/static/app.css")
        self.assertEqual(status, 200)
        self.assertIn("text/css", headers["Content-Type"])
        self.assertIn(b'body[data-layout="mobile"]', css)
        self.assertEqual(headers.get("X-Content-Type-Options"), "nosniff")
        status, headers, js = self.request("GET", "/static/app.js")
        self.assertEqual(status, 200)
        self.assertIn("text/javascript", headers["Content-Type"])
        self.assertIn(b"function renderWindow", js)

    def test_static_blocks_traversal(self) -> None:
        for path in ("/static/../server.py", "/static/%2e%2e/server.py", "/static/..%2fserver.py", "/static/", "/static/nope.js", "/static/.hidden"):
            with self.subTest(path=path):
                status, headers, payload = self.request("GET", path)
                self.assertEqual(status, 404)
                self.assertNotIn(b"def main", payload)

    def test_head_and_missing(self) -> None:
        status, headers, payload = self.request("HEAD", "/")
        self.assertEqual(status, 200)
        self.assertEqual(payload, b"")
        status, payload = self.get_json("/api/missing")
        self.assertEqual(status, 404)
        self.assertFalse(payload["ok"])

    # ---- read APIs ------------------------------------------------------------

    def test_health_and_state(self) -> None:
        status, payload = self.get_json("/api/health")
        self.assertEqual(status, 200)
        self.assertEqual(payload["version"], "1.00")
        status, snap = self.get_json("/api/state")
        self.assertEqual(status, 200)
        self.assertEqual(snap["version"], "1.00")
        self.assertEqual(len(snap["store"]["apps"]), 7)
        self.assertEqual(snap["academy"]["stats"]["tracks"], 4)
        self.assertEqual(snap["academy"]["stats"]["lessons"], self.runtime.academy.summary()["stats"]["lessons"])
        self.assertGreaterEqual(snap["academy"]["stats"]["lessons"], 300)
        self.assertEqual(snap["math"]["summary"]["subject_count"], 33)
        self.assertEqual(snap["rpg"]["game"], "Rootless Sword")
        self.assertEqual(len(snap["terminal_commands"]), 17)
        self.assertEqual(snap["personas"]["scopes"]["qaz"], "qaz-persona")
        self.assertEqual(snap["personas"]["scopes"]["vera"], "vera-bishop")
        status, payload = self.get_json("/api/rpg/state")
        self.assertEqual(status, 200)
        self.assertTrue(payload["ok"])
        self.assertEqual(payload["state"]["version"], "1.00")

    # ---- terminal + calc --------------------------------------------------------

    def test_terminal_endpoint(self) -> None:
        status, payload = self.post_json("/api/terminal", {"command": "help"})
        self.assertEqual(status, 200)
        self.assertTrue(payload["ok"])
        self.assertIn("rpg", payload["output"])
        status, payload = self.post_json("/api/terminal", {"command": "open rpg"})
        self.assertEqual(status, 200)
        self.assertEqual(payload["open_app"], "rpg")
        status, payload = self.post_json("/api/terminal", {"command": "clear"})
        self.assertTrue(payload["clear"])
        status, payload = self.post_json("/api/terminal", {"command": "nonsense"})
        self.assertEqual(status, 200)
        self.assertFalse(payload["ok"])
        self.assertIn("unknown command", payload["output"])
        status, payload = self.post_json("/api/terminal", {"command": 12})
        self.assertEqual(status, 400)
        status, payload = self.post_json("/api/terminal", {"command": "calc 6 * 7"})
        self.assertIn("= 42", payload["output"])

    def test_calc_endpoint(self) -> None:
        status, payload = self.post_json("/api/calc", {"expression": "sqrt(81) + 1"})
        self.assertEqual(status, 200)
        self.assertTrue(payload["ok"])
        self.assertEqual(payload["data"]["value"], 10)
        self.assertIn("= 10", payload["output"])
        status, payload = self.post_json("/api/calc", {"expression": "__import__('os')"})
        self.assertEqual(status, 400)
        self.assertFalse(payload["ok"])
        status, payload = self.post_json("/api/calc", {"expression": ""})
        self.assertEqual(status, 400)

    def test_bad_bodies(self) -> None:
        status, headers, payload = self.request("POST", "/api/terminal", raw=b"{not json", headers={"Content-Type": "application/json"})
        self.assertEqual(status, 400)
        self.assertFalse(json.loads(payload)["ok"])
        status, headers, payload = self.request("POST", "/api/terminal", raw=b"[]", headers={"Content-Type": "application/json"})
        self.assertEqual(status, 400)
        status, headers, payload = self.request("POST", "/api/terminal", raw=b"{}")
        self.assertEqual(status, 400)
        big = b'{"command":"' + b"a" * (64 * 1024 + 10) + b'"}'
        status, headers, payload = self.request("POST", "/api/terminal", raw=big, headers={"Content-Type": "application/json"})
        self.assertEqual(status, 400)
        self.assertIn("too large", json.loads(payload)["error"])

    # ---- RPG endpoints ----------------------------------------------------------

    def test_rpg_flow(self) -> None:
        status, payload = self.post_json("/api/rpg/new", {"name": "NetTester", "seed": 3})
        self.assertEqual(status, 200)
        self.assertEqual(payload["state"]["player"]["name"], "NetTester")
        status, payload = self.post_json("/api/rpg/travel", {"zone": "glass-orchard"})
        self.assertEqual(status, 400)
        self.assertIn("locked", payload["error"])
        status, payload = self.post_json("/api/rpg/explore", {})
        self.assertEqual(status, 200)
        battle = payload["state"]["battle"]
        self.assertIsNotNone(battle)
        self.assertGreater(battle["enemy_hp"], 0)
        status, payload = self.post_json("/api/rpg/action", {"action": "attack"})
        self.assertEqual(status, 200)
        self.assertTrue(payload["ok"])
        self.assertIn("lines", payload)
        status, payload = self.post_json("/api/rpg/action", {"action": "flee"})
        self.assertEqual(status, 200)
        status, payload = self.post_json("/api/rpg/action", {"action": "dance"})
        self.assertEqual(status, 400)
        status, payload = self.post_json("/api/rpg/save", {"slot": 2})
        self.assertEqual(status, 200)
        self.assertTrue(payload["ok"])
        self.assertNotIn("path", payload)
        self.assertEqual(payload["slot"], 2)
        status, payload = self.post_json("/api/rpg/load", {"slot": 2})
        self.assertEqual(status, 200)
        self.assertTrue(payload["ok"])
        self.assertEqual(payload["state"]["game"], "Rootless Sword")
        status, payload = self.post_json("/api/rpg/load", {"slot": 4})
        self.assertEqual(status, 400)
        status, payload = self.post_json("/api/rpg/save", {"slot": 9})
        self.assertEqual(status, 400)
        status, payload = self.post_json("/api/rpg/boss", {})
        self.assertEqual(status, 200)
        self.assertTrue(payload["state"]["battle"]["boss"])

    # ---- inside apps ----------------------------------------------------------

    def test_academy_endpoints(self) -> None:
        status, payload = self.post_json("/api/academy/search", {"query": "place value", "top": 3})
        self.assertEqual(status, 200)
        self.assertTrue(payload["results"])
        lesson_id = payload["results"][0]["id"]
        status, payload = self.post_json("/api/academy/lesson", {"lesson_id": lesson_id})
        self.assertEqual(status, 200)
        self.assertEqual(payload["lesson"]["id"], lesson_id)
        self.assertTrue(payload["lesson"]["deep_markdown"])
        status, payload = self.post_json("/api/academy/search", {"query": " "})
        self.assertEqual(status, 400)
        status, payload = self.post_json("/api/academy/lesson", {"lesson_id": "NOPE-0"})
        self.assertEqual(status, 400)

    def test_math_endpoint(self) -> None:
        if shutil.which("node") is None:
            self.skipTest("node is not installed")
        subject = self.runtime.math.subjects()[0]
        status, payload = self.post_json("/api/math/generate", {"subject": subject, "difficulty": "medium", "count": 2, "seed": 11})
        self.assertEqual(status, 200)
        self.assertTrue(payload["ok"])
        self.assertEqual(len(payload["problems"]), 2)
        self.assertEqual(payload["requested"]["seed"], 11)
        status, first = self.post_json("/api/math/generate", {"subject": subject, "difficulty": "medium", "count": 2, "seed": 11})
        self.assertEqual(payload["problems"], first["problems"])
        status, payload = self.post_json("/api/math/generate", {"subject": "Nope", "difficulty": "easy", "count": 1})
        self.assertEqual(status, 400)

    # ---- personas ---------------------------------------------------------------

    def test_persona_endpoints(self) -> None:
        status, payload = self.post_json("/api/personas/ask", {"persona": "qaz", "message": "Hello QAZ"})
        self.assertEqual(status, 200)
        self.assertEqual(payload["persona"], "qaz")
        self.assertTrue(payload["text"])
        self.assertIn("move", payload["data"])
        self.assertEqual(payload["data"]["scope"], "qaz-persona")
        status, payload = self.post_json("/api/personas/ask", {"persona": "vera", "message": "12 km/h to m/s"})
        self.assertEqual(status, 200)
        self.assertEqual(payload["persona"], "vera")
        self.assertTrue(payload["text"])
        self.assertIn("route", payload["data"])
        self.assertEqual(payload["data"]["scope"], "vera-bishop")
        status, payload = self.post_json("/api/personas/ask", {"persona": "qaz", "message": "   "})
        self.assertEqual(status, 400)
        status, payload = self.post_json("/api/personas/ask", {"persona": "nobody", "message": "hi"})
        self.assertEqual(status, 400)
        status, payload = self.post_json("/api/vera/tick", {"ticks": 1})
        self.assertEqual(status, 200)
        self.assertEqual(len(payload["result"]["reports"]), 1)
        self.assertEqual(payload["result"]["scope"], "vera-bishop")
        # The two memory files stay separate after HTTP traffic.
        memory = self.state_dir / "personas"
        self.assertTrue((memory / "qaz-persona_memory.jsonl").is_file())
        self.assertTrue((memory / "vera-bishop_memory.jsonl").is_file())


if __name__ == "__main__":
    unittest.main()
