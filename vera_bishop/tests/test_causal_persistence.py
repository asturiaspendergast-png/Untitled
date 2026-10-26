"""The causal lesson survives a restart, and so does its clock.

The demotion channel is only worth having if a lesson outlives the process that
learned it. These tests hold the line between "written to disk" and "still
steering":

* the link, its evidence and its strength come back byte for byte;
* the decay clock is not reset — a link saved at tick 10 is still young at 10
  and still expired at 35 after a reopen;
* a loop rebuilt on the same home demotes the harmful candidate on the very
  tick a twin home with the causal file removed touches and burns again;
* a file from a future format is refused rather than misread;
* ``reset`` forgets the lessons *and* keeps writing to the same place, so a
  restart cannot resurrect what was deliberately dropped.

No wall clock is used anywhere in the model: timestamps are tick numbers, which
is what makes "same state after a restart" a meaningful claim.
"""
from __future__ import annotations

import json
import shutil
import tempfile
import unittest
from pathlib import Path
from types import SimpleNamespace

from vera_bishop import build
from vera_bishop.bark.contracts import ActionType
from vera_bishop.branches.cognition.causal import SAVE_NAME, CausalModel
from vera_bishop.branches.cognition.scaffold import ScaffoldCognition
from vera_bishop.sandbox.world import Thing, World


def hot_room() -> World:
    """One solid object in arm's reach, hot enough to hurt."""
    world = World(ambient_light=0.5, humidity=0.5, temperature=0.5)
    world.add_thing(Thing("hearth_stone", 1.1, 1.0, brightness=0.5, contrast=0.5,
                          saturation=0.3, solid=True, heat=0.9))
    return world


def touch_intent(subject: str = "kettle") -> SimpleNamespace:
    return SimpleNamespace(target=subject, action=SimpleNamespace(value="touch"))


class PersistenceTestCase(unittest.TestCase):
    def setUp(self) -> None:
        self.homes: list[Path] = []

    def tearDown(self) -> None:
        for home in self.homes:
            shutil.rmtree(home, ignore_errors=True)

    def _home(self) -> Path:
        home = Path(tempfile.mkdtemp(prefix="vera-causal-"))
        self.homes.append(home)
        return home


class TestCausalModelRoundTrip(PersistenceTestCase):
    def test_a_model_comes_back_with_its_evidence_intact(self):
        home = self._home()
        model = CausalModel.open(home)
        self.assertEqual(model.relationships(), [])
        self.assertEqual(model.path, str(home / SAVE_NAME),
                         "a fresh store should know where it will be written")

        model.observe("touch:kettle", "harm", confidence=0.73, timestamp=10.0,
                      source="tick:harm", note="harm=18.0 burn")
        model.observe("kettle", "burn", confidence=0.5, timestamp=10.0, source="tick")
        model.save()
        self.assertTrue((home / SAVE_NAME).is_file())

        restored = CausalModel.open(home)
        self.assertEqual(restored.to_dict(), model.to_dict(),
                         "the restored model differs from the one that was saved")
        link = restored.get("touch:kettle", "harm")
        self.assertEqual(link.observations, 1)
        self.assertEqual(link.last_timestamp, 10.0)
        self.assertEqual(link.evidence[0].source, "tick:harm")
        self.assertEqual(link.evidence[0].note, "harm=18.0 burn")
        self.assertEqual(restored.path, str(home / SAVE_NAME))

    def test_saving_what_was_loaded_is_byte_identical(self):
        home = self._home()
        model = CausalModel.open(home)
        model.observe("touch:kettle", "harm", confidence=0.73, timestamp=10.0,
                      source="tick:harm")
        first = model.save().read_bytes()

        reopened = CausalModel.open(home)
        second = reopened.save().read_bytes()

        self.assertEqual(first, second,
                         "a save/load/save cycle changed the file; the model is "
                         "not deterministic")
        self.assertFalse((home / (SAVE_NAME + ".tmp")).exists(),
                         "an interrupted write would leave a stray temporary file")
        self.assertEqual(json.loads(first)["version"], 1)

    def test_an_unsupported_version_is_refused(self):
        home = self._home()
        (home / SAVE_NAME).write_text(json.dumps({"version": 99, "relationships": []}),
                                      encoding="utf-8")
        with self.assertRaises(ValueError):
            CausalModel.open(home)


class TestTheDecayClockSurvives(PersistenceTestCase):
    def test_a_reopened_link_decays_from_where_it_was(self):
        home = self._home()
        engine = ScaffoldCognition.open(home)
        engine.observe(10, ["kettle"], outcome="burn", harm=18.0,
                       intent=touch_intent())
        engine.save()

        reopened = ScaffoldCognition.open(home)
        self.assertTrue(reopened.suppressions(10, ["kettle"]))
        self.assertTrue(reopened.suppressions(34, ["kettle"]),
                        "the restored link expired 24 ticks early")
        self.assertEqual(reopened.suppressions(35, ["kettle"]), {},
                         "the window was restarted by the reopen")

    def test_reset_forgets_the_lesson_and_keeps_the_store_address(self):
        home = self._home()
        engine = ScaffoldCognition.open(home)
        engine.observe(10, ["kettle"], outcome="burn", harm=18.0,
                       intent=touch_intent())
        engine.save()

        engine.reset()
        self.assertEqual(engine.causal.relationships(), [])
        self.assertEqual(engine.causal.path, str(home / SAVE_NAME),
                         "a reset engine would silently stop writing its lessons")
        engine.save()

        reopened = ScaffoldCognition.open(home)
        self.assertEqual(reopened.causal.relationships(), [],
                         "a forgotten lesson came back after a restart")


class TestTheLoopStillDemotesAfterARestart(PersistenceTestCase):
    """The end-to-end claim: the restart changes what she does, on the tick."""

    def _burn_once(self, vera):
        for _ in range(8):
            report = vera.tick()
            if report.intent.action is ActionType.TOUCH and report.result.harm > 0:
                return report
        self.fail("no harmful contact within eight ticks")

    def test_a_reopened_home_demotes_where_a_fresh_one_touches_again(self):
        home = self._home()
        first = build(str(home), world=hot_room())
        burned = self._burn_once(first)
        self.assertEqual(burned.intent.target, "hearth_stone")
        self.assertTrue((home / SAVE_NAME).is_file(),
                        "the loop never wrote its causal lessons")
        lesson = first.scaffold.causal.get("touch:hearth_stone", "harm")
        self.assertIsNotNone(lesson)
        strength, timestamp = lesson.strength, lesson.last_timestamp

        # Two identical homes, so everything except the causal file matches:
        # same codex, same lifecycle tick, same reinforcement, same association.
        keep = Path(str(home) + "-keep")
        drop = Path(str(home) + "-drop")
        self.homes += [keep, drop]
        shutil.copytree(home, keep)
        shutil.copytree(home, drop)
        (drop / SAVE_NAME).unlink()

        learned = build(str(keep), world=hot_room())
        control = build(str(drop), world=hot_room())

        # The lesson came back unchanged, and the loop knows it is persisted.
        restored = learned.scaffold.causal.get("touch:hearth_stone", "harm")
        self.assertEqual((restored.strength, restored.last_timestamp),
                         (strength, timestamp))
        self.assertEqual(learned.tick_count, first.tick_count)
        self.assertEqual(learned.scaffold.status(learned.tick_count)["causal_store"],
                         str(keep / SAVE_NAME))
        self.assertEqual(learned.scaffold.causal.relationships()[0].cause,
                         "hearth_stone")  # the subject link, not only the demotion
        self.assertEqual(control.scaffold.causal.relationships(), [],
                         "the control home somehow kept the lesson")
        # Before any new tick, state() already reports the restored demotion.
        active = learned.state()["scaffold"]["suppression"]["active"]
        self.assertEqual([item["subject"] for item in active], ["hearth_stone"])
        self.assertEqual(control.state()["scaffold"]["suppression"]["active"], [])

        for vera in (learned, control):
            # Isolate the channel: the one-contact habit and the association
            # warning are separate mechanisms with their own tests, and a first
            # burn puts reinforcement's estimate below the executive's contact
            # gate. The two branches are treated identically.
            vera.executive._touched.clear()
            vera.association.links.clear()
            vera.reinforcement.reliability["touch@hearth_stone"] = 0.5

        learned_stream, control_stream = [], []
        for _ in range(10):
            a = learned.tick()
            b = control.tick()
            frame = a.mobius["scaffold"]["suppression"] or {}
            demoted = frame.get("demoted", [])
            if a.intent.action is not b.intent.action:
                break
            learned_stream.append((a.intent.action, a.intent.target))
            control_stream.append((b.intent.action, b.intent.target))
        else:
            self.fail("the two homes never diverged")

        self.assertEqual(learned_stream, control_stream,
                         "the homes differed before the demotion fired")
        self.assertEqual(b.intent.action, ActionType.TOUCH)
        self.assertEqual(b.intent.target, "hearth_stone")
        self.assertGreater(b.result.harm, 0.0, "the control did not burn itself")

        self.assertNotEqual(a.intent.action, ActionType.TOUCH)
        self.assertEqual(len(demoted), 1, f"no demotion was published: {frame}")
        self.assertEqual(demoted[0]["signal"], "suppress")
        self.assertEqual(demoted[0]["subject"], "hearth_stone")
        self.assertIn("followed by harm", demoted[0]["reason"])
        self.assertEqual(a.result.harm, 0.0)
        self.assertFalse(learned.scaffold.suppressions(
            learned.tick_count + 1_000, ["hearth_stone"]),
            "the restored lesson became a permanent veto")


if __name__ == "__main__":
    unittest.main()
