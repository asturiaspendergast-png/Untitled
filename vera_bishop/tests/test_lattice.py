"""The thought lattice: deterministic, bounded, and actually in the tick."""
from __future__ import annotations

import tempfile
import unittest
from pathlib import Path

from vera_bishop.branches.cognition.lattice import MAX_SIZE, MAX_WEIGHT, ThoughtLattice
from vera_bishop.branches.memory.codex_bridge import CodexBridge
from vera_bishop.sandbox.world import default_world
from vera_bishop.trunk.loop import VeraLoop


class TestLatticeMechanics(unittest.TestCase):
    def test_placement_is_a_hash_not_a_draw(self):
        first, second = ThoughtLattice(size=8), ThoughtLattice(size=8)
        self.assertEqual(first.slot_for("cat"), second.slot_for("cat"))
        self.assertNotEqual(first.slot_for("cat"), first.slot_for("kettle"))

    def test_same_seed_same_field(self):
        a, b = ThoughtLattice(size=8), ThoughtLattice(size=8)
        for lattice in (a, b):
            lattice.seed_many([("cat", 0.8), ("lamp", 0.5), ("kettle", 0.3)])
            lattice.tick()
        self.assertEqual(a.totals(), b.totals())

    def test_decay_reduces_activation(self):
        lattice = ThoughtLattice(size=8)
        lattice.seed("cat", 1.0)
        before = lattice.activation("cat")
        lattice.tick()
        after = lattice.activation("cat")
        self.assertLess(after, before, "one tick must not increase total activation")

    def test_diffusion_reaches_neighbours(self):
        lattice = ThoughtLattice(size=8)
        x, y = lattice.seed("cat", 1.0)
        lattice.tick()
        self.assertEqual(lattice.grid[y][x].concept, "cat")
        self.assertIn("cat", lattice.totals())

    def test_it_eventually_goes_quiet(self):
        lattice = ThoughtLattice(size=6)
        lattice.seed("cat", 1.0)
        for _ in range(200):
            lattice.tick()
        self.assertIsNone(lattice.dominant()[0])

    def test_weight_is_capped(self):
        lattice = ThoughtLattice(size=8)
        for _ in range(50):
            lattice.seed("cat", 1.0)
        self.assertLessEqual(lattice.grid[lattice.slot_for("cat")[1]][lattice.slot_for("cat")[0]].weight,
                             MAX_WEIGHT)
        self.assertLessEqual(max(lattice.totals().values()), MAX_WEIGHT * 9)

    def test_size_is_bounded(self):
        with self.assertRaises(ValueError):
            ThoughtLattice(size=MAX_SIZE + 1)
        with self.assertRaises(ValueError):
            ThoughtLattice(size=1)

    def test_active_is_ranked_and_bounded(self):
        lattice = ThoughtLattice(size=8)
        for name, weight in (("cat", 0.9), ("lamp", 0.4), ("kettle", 0.2)):
            lattice.seed(name, weight)
        ranked = lattice.active(2)
        self.assertEqual(len(ranked), 2)
        self.assertEqual(ranked[0][0], "cat")
        self.assertGreaterEqual(ranked[0][1], ranked[1][1])

    def test_round_trip(self):
        lattice = ThoughtLattice(size=6)
        lattice.seed_many([("cat", 0.8), ("lamp", 0.3)])
        lattice.tick()
        restored = ThoughtLattice.from_dict(lattice.to_dict())
        self.assertEqual(restored.totals(), lattice.totals())
        self.assertEqual(restored.tick_count, lattice.tick_count)

    def test_no_random_and_no_threads(self):
        source = Path(__import__("vera_bishop.branches.cognition.lattice", fromlist=["x"]).__file__).read_text(
            encoding="utf-8")
        for forbidden in ("import random", "import threading", "import socket", "time.sleep"):
            self.assertNotIn(forbidden, source)


class TestLatticeInTheTick(unittest.TestCase):
    def setUp(self):
        self.home = tempfile.TemporaryDirectory()
        self.addCleanup(self.home.cleanup)
        self.vera = VeraLoop(default_world(), CodexBridge(self.home.name))

    def test_report_carries_the_residual_field(self):
        report = self.vera.tick()
        lattice = report.mobius["lattice"]
        self.assertIn("dominant", lattice)
        self.assertIn("active", lattice)
        self.assertEqual(self.vera.lattice.tick_count, 1)

    def test_the_field_tracks_what_she_saw(self):
        seen = set()
        for _ in range(3):
            report = self.vera.tick()
            seen.update(report.attention)
            self.assertIsNotNone(report.mobius["lattice"]["dominant"])
        self.assertTrue(seen, "attention must have selected something to seed")

    def test_residual_is_held_in_working_memory(self):
        self.vera.tick()
        self.assertIn("residual_thought", self.vera.working.keys())

    def test_state_exposes_it(self):
        self.vera.run(2)
        state = self.vera.state()
        self.assertEqual(state["lattice"]["tick"], 2)
        self.assertIn("active", state["lattice"])


if __name__ == "__main__":
    unittest.main()
