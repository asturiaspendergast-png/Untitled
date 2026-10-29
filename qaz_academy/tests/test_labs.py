"""The nine CI-02 labs, lifted from the v2.3 pack and kept runnable.

The pack shipped its own assertions in `labs/test_ci02_labs.py`; they live here so
`make test-qaz` covers the lifted copies, and `labs/PROVENANCE.json` pins the bytes
they came from.
"""

import hashlib
import json
import tempfile
import threading
import unittest
from pathlib import Path
from queue import Queue

from qaz_academy.labs import (
    qaz_ci02_data_model_lab as data_model,
    qaz_ci02_errors_lab as errors,
    qaz_ci02_functions_lab as functions,
    qaz_ci02_message_queue_lab as message_queue,
    qaz_ci02_problem_contract_lab as problem_contract,
    qaz_ci02_release_manifest_lab as release_manifest,
    qaz_ci02_state_lab as state,
    qaz_ci02_testing_lab as testing_lab,
    qaz_ci02_types_lab as types_lab,
)

LABS = Path(__file__).resolve().parents[1] / "labs"


class LabBehaviourTest(unittest.TestCase):
    """The pack's own assertions, restated against the lifted modules."""

    def test_problem_contract(self):
        self.assertEqual(problem_contract.summarize([2, 3])["total"], 5)
        self.assertIsNone(problem_contract.summarize([])["maximum"])
        with self.assertRaises(ValueError):
            problem_contract.normalize_scores([-1])
        with self.assertRaises(TypeError):
            problem_contract.normalize_scores([True])

    def test_types(self):
        self.assertEqual(types_lab.parse_nonnegative_int("0"), 0)
        with self.assertRaises(ValueError):
            types_lab.parse_nonnegative_int("-1")
        with self.assertRaises(ValueError):
            types_lab.parse_nonnegative_int("x")

    def test_state(self):
        self.assertEqual(state.transition("queued", "start"), "running")
        with self.assertRaises(ValueError):
            state.transition("completed", "start")

    def test_functions(self):
        self.assertEqual(functions.subtotal([10, 5], 0.1), 16.5)
        with self.assertRaises(ValueError):
            functions.subtotal([-1], 0)

    def test_data_model(self):
        records = data_model.parse_records('[{"id":"a","score":1}]')
        self.assertEqual(records[0]["id"], "a")
        with self.assertRaises(ValueError):
            data_model.parse_records('[{"id":"a","score":1},{"id":"a","score":2}]')

    def test_errors(self):
        self.assertEqual(errors.parse_port("443"), 443)
        with self.assertRaises(ValueError):
            errors.parse_port("70000")

    def test_testing_lab(self):
        self.assertEqual(testing_lab.clamp(9, 0, 5), 5)
        with self.assertRaises(ValueError):
            testing_lab.clamp(0, 2, 1)

    def test_manifest_is_deterministic(self):
        with tempfile.TemporaryDirectory() as directory:
            (Path(directory) / "a.txt").write_text("x")
            first = release_manifest.build_manifest(directory)
            second = release_manifest.build_manifest(directory)
        self.assertEqual(first, second)
        self.assertEqual(first["files"][0]["size"], 1)

    def test_queue_protocol(self):
        inbox, results = Queue(), Queue()
        worker = threading.Thread(target=message_queue.worker, args=(inbox, results))
        worker.start()
        inbox.put(3)
        inbox.put(message_queue.STOP)
        inbox.join()
        worker.join(timeout=2)
        self.assertFalse(worker.is_alive())
        self.assertEqual(results.get_nowait(), (3, 9))


class LabProvenanceTest(unittest.TestCase):
    def test_provenance_pins_every_file(self):
        record = json.loads((LABS / "PROVENANCE.json").read_text(encoding="utf-8"))
        entries = record["files"]
        self.assertEqual(len(entries), 9)
        for entry in entries:
            data = (LABS / entry["path"]).read_bytes()
            self.assertEqual(len(data), entry["bytes"], entry["path"])
            self.assertEqual(hashlib.sha256(data).hexdigest(), entry["sha256"], entry["path"])

    def test_every_lab_is_importable(self):
        names = sorted(path.stem for path in LABS.glob("qaz_ci02_*_lab.py"))
        self.assertEqual(len(names), 9)
        for name in names:
            with self.subTest(lab=name):
                __import__("qaz_academy.labs", fromlist=[name])


if __name__ == "__main__":
    unittest.main()
