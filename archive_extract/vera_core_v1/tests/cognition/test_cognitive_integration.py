"""
Vera Bishop — tests/cognition/test_cognitive_integration.py
============================================================

Module: 099
Version: 0.1.0
Status: Cognitive Core Integration / Verification

Purpose
-------
Verify that the cognitive foundation modules can operate together
through their public interfaces.

This module is intentionally an integration test layer.

It does NOT:
    * implement cognition
    * replace unit tests
    * silently repair broken modules
    * assume unavailable interfaces
    * provide autonomous behavior
    * execute external actions

The objective is to expose integration failures clearly.

Expected cognitive pathway
---------------------------

    observation
        ↓
    attention
        ↓
    working memory
        ↓
    concepts
        ↓
    hypotheses
        ↓
    causal reasoning
        ↓
    prediction
        ↓
    planning
        ↓
    metacognition
        ↓
    cognitive trace

Design principle
---------------
The integration layer should fail loudly when an expected contract
is unavailable.

This is preferable to creating compatibility behavior that hides
architectural problems.

Repository hierarchy
--------------------

    068  core/cognition/__init__.py
    069  core/cognition/attention.py
    070  core/cognition/causal.py
    071  core/cognition/cellular_memory.py
    072  core/cognition/concepts.py
    073  core/cognition/hypotheses.py
    074  core/cognition/metacognition.py
    075  core/cognition/planning.py
    076  core/cognition/prediction.py
    077  core/cognition/reasoning.py
    078  core/cognition/thought_lattice_adapter.py
    079  core/cognition/working_memory.py

    ...

    099  tests/cognition/test_cognitive_integration.py

Important
---------
This test suite is designed around public APIs.

Where a module's final public API is not yet known, the test records
that contract as pending rather than inventing an implementation.
"""

from __future__ import annotations

from dataclasses import dataclass
import importlib
import math
from typing import Any


# ============================================================================
# SECTION 1 — MODULE CONTRACT
# ============================================================================

COGNITIVE_MODULES = (
    "core.cognition.attention",
    "core.cognition.causal",
    "core.cognition.cellular_memory",
    "core.cognition.concepts",
    "core.cognition.hypotheses",
    "core.cognition.metacognition",
    "core.cognition.planning",
    "core.cognition.prediction",
    "core.cognition.reasoning",
    "core.cognition.thought_lattice_adapter",
    "core.cognition.working_memory",
)


# ============================================================================
# SECTION 2 — RESULT TYPES
# ============================================================================

@dataclass(frozen=True)
class IntegrationResult:
    """
    Result of one integration check.
    """

    name: str
    passed: bool
    detail: str = ""

    def to_dict(self) -> dict[str, Any]:
        return {
            "name": self.name,
            "passed": self.passed,
            "detail": self.detail,
        }


# ============================================================================
# SECTION 3 — TEST RUNNER
# ============================================================================

class CognitiveIntegrationSuite:
    """
    Dependency-light integration test runner.

    The runner intentionally does not depend on pytest so the cognitive
    foundation can be smoke-tested directly with:

        python tests/cognition/test_cognitive_integration.py
    """

    def __init__(self) -> None:
        self.results: list[IntegrationResult] = []

    def record(
        self,
        name: str,
        passed: bool,
        detail: str = "",
    ) -> None:
        self.results.append(
            IntegrationResult(
                name=name,
                passed=bool(passed),
                detail=str(detail),
            )
        )

    def run(self) -> list[IntegrationResult]:
        """
        Execute the complete integration suite.
        """
        self.results.clear()

        self._test_module_imports()
        self._test_causal_contract()
        self._test_causal_round_trip()
        self._test_directionality()
        self._test_bounded_values()
        self._test_temporal_ordering()
        self._test_cross_module_importability()

        return list(self.results)

    # ------------------------------------------------------------------------
    # Module availability
    # ------------------------------------------------------------------------

    def _test_module_imports(self) -> None:
        """
        Confirm that the expected cognitive modules can be imported.

        A missing module is a structural failure, not an optional feature.
        """
        for module_name in COGNITIVE_MODULES:
            try:
                importlib.import_module(module_name)

            except Exception as exc:
                self.record(
                    f"import:{module_name}",
                    False,
                    f"{type(exc).__name__}: {exc}",
                )

            else:
                self.record(
                    f"import:{module_name}",
                    True,
                )

    # ------------------------------------------------------------------------
    # Causal subsystem
    # ------------------------------------------------------------------------

    def _test_causal_contract(self) -> None:
        """
        Verify the known public causal API.

        causal.py is the one module whose complete public contract is
        explicitly established in the project material available to this
        integration suite.
        """
        try:
            module = importlib.import_module(
                "core.cognition.causal"
            )

            required = (
                "CausalEvidence",
                "CausalRelationship",
                "CausalModel",
                "CausalGraph",
                "CausalStatus",
                "TemporalRelation",
                "EvidencePolarity",
            )

            missing = [
                name
                for name in required
                if not hasattr(module, name)
            ]

            if missing:
                self.record(
                    "causal:public_contract",
                    False,
                    "Missing: " + ", ".join(missing),
                )
                return

            model = module.CausalModel()

            relationship = model.relate(
                "rain",
                "wet_ground",
                strength=0.8,
                confidence=0.5,
                temporal_relation=(
                    module.TemporalRelation.BEFORE
                ),
            )

            if relationship.cause != "rain":
                raise AssertionError(
                    "relationship cause was not preserved"
                )

            if relationship.effect != "wet_ground":
                raise AssertionError(
                    "relationship effect was not preserved"
                )

            self.record(
                "causal:public_contract",
                True,
            )

        except Exception as exc:
            self.record(
                "causal:public_contract",
                False,
                f"{type(exc).__name__}: {exc}",
            )

    def _test_causal_round_trip(self) -> None:
        """
        Verify causal serialization and restoration.
        """
        try:
            module = importlib.import_module(
                "core.cognition.causal"
            )

            model = module.CausalModel(
                max_relationships=8,
                max_evidence_per_relationship=4,
            )

            model.observe(
                "rain",
                "wet_ground",
                polarity=(
                    module.EvidencePolarity.SUPPORTS
                ),
                confidence=0.9,
                source="integration_test",
            )

            restored = module.CausalModel.from_dict(
                model.to_dict()
            )

            relationship = restored.get(
                "rain",
                "wet_ground",
            )

            if relationship is None:
                raise AssertionError(
                    "relationship disappeared during round trip"
                )

            if relationship.observations != 1:
                raise AssertionError(
                    "observation count was not restored"
                )

            self.record(
                "causal:serialization_round_trip",
                True,
            )

        except Exception as exc:
            self.record(
                "causal:serialization_round_trip",
                False,
                f"{type(exc).__name__}: {exc}",
            )

    def _test_directionality(self) -> None:
        """
        Verify that causal relationships remain directional.
        """
        try:
            module = importlib.import_module(
                "core.cognition.causal"
            )

            model = module.CausalModel()

            model.relate(
                "rain",
                "wet_ground",
                strength=0.8,
            )

            forward = model.get(
                "rain",
                "wet_ground",
            )

            reverse = model.get(
                "wet_ground",
                "rain",
            )

            if forward is None:
                raise AssertionError(
                    "forward relationship was not created"
                )

            if reverse is not None:
                raise AssertionError(
                    "causal model incorrectly created reverse edge"
                )

            self.record(
                "causal:directionality",
                True,
            )

        except Exception as exc:
            self.record(
                "causal:directionality",
                False,
                f"{type(exc).__name__}: {exc}",
            )

    def _test_bounded_values(self) -> None:
        """
        Verify confidence and strength remain within their contracts.
        """
        try:
            module = importlib.import_module(
                "core.cognition.causal"
            )

            model = module.CausalModel()

            relationship = model.relate(
                "cause",
                "effect",
                strength=999.0,
                confidence=999.0,
            )

            if not (
                -1.0
                <= relationship.strength
                <= 1.0
            ):
                raise AssertionError(
                    "strength escaped [-1.0, 1.0]"
                )

            if not (
                0.0
                <= relationship.confidence
                <= 1.0
            ):
                raise AssertionError(
                    "confidence escaped [0.0, 1.0]"
                )

            self.record(
                "causal:bounded_values",
                True,
            )

        except Exception as exc:
            self.record(
                "causal:bounded_values",
                False,
                f"{type(exc).__name__}: {exc}",
            )

    def _test_temporal_ordering(self) -> None:
        """
        Verify temporal ordering without interpreting it as causation.
        """
        try:
            module = importlib.import_module(
                "core.cognition.causal"
            )

            before = (
                module.CausalModel.infer_temporal_relation(
                    1.0,
                    2.0,
                )
            )

            simultaneous = (
                module.CausalModel.infer_temporal_relation(
                    1.0,
                    1.0005,
                    tolerance_seconds=0.001,
                )
            )

            after = (
                module.CausalModel.infer_temporal_relation(
                    3.0,
                    2.0,
                )
            )

            if before != module.TemporalRelation.BEFORE:
                raise AssertionError(
                    "BEFORE relation failed"
                )

            if (
                simultaneous
                != module.TemporalRelation.SIMULTANEOUS
            ):
                raise AssertionError(
                    "SIMULTANEOUS relation failed"
                )

            if after != module.TemporalRelation.AFTER:
                raise AssertionError(
                    "AFTER relation failed"
                )

            self.record(
                "causal:temporal_ordering",
                True,
            )

        except Exception as exc:
            self.record(
                "causal:temporal_ordering",
                False,
                f"{type(exc).__name__}: {exc}",
            )

    # ------------------------------------------------------------------------
    # Cross-module structural validation
    # ------------------------------------------------------------------------

    def _test_cross_module_importability(self) -> None:
        """
        Confirm that the cognitive modules can coexist at import time.

        This is intentionally weaker than behavioral integration.

        Behavioral integration tests for modules whose exact public APIs
        have not been recovered are deferred rather than guessed.
        """
        imported: list[str] = []
        failed: list[str] = []

        for module_name in COGNITIVE_MODULES:
            try:
                importlib.import_module(module_name)
                imported.append(module_name)

            except Exception:
                failed.append(module_name)

        if failed:
            self.record(
                "cognition:cross_module_importability",
                False,
                "Failed: " + ", ".join(failed),
            )
            return

        self.record(
            "cognition:cross_module_importability",
            True,
            f"{len(imported)} cognitive modules import successfully",
        )


# ============================================================================
# SECTION 4 — RESULT REPORTING
# ============================================================================

def run_integration_tests() -> dict[str, Any]:
    """
    Run the suite and return a machine-readable summary.
    """
    suite = CognitiveIntegrationSuite()
    results = suite.run()

    passed = sum(
        1
        for result in results
        if result.passed
    )

    failed = len(results) - passed

    return {
        "total": len(results),
        "passed": passed,
        "failed": failed,
        "success": failed == 0,
        "results": [
            result.to_dict()
            for result in results
        ],
    }


def print_report(summary: dict[str, Any]) -> None:
    """
    Print a deterministic human-readable test report.
    """
    print("=" * 72)
    print("VERA BISHOP — COGNITIVE INTEGRATION TEST REPORT")
    print("=" * 72)

    print(
        f"Total : {summary['total']}"
    )
    print(
        f"Passed: {summary['passed']}"
    )
    print(
        f"Failed: {summary['failed']}"
    )

    print("-" * 72)

    for result in summary["results"]:
        status = "PASS" if result["passed"] else "FAIL"

        print(
            f"[{status}] {result['name']}"
        )

        if result["detail"]:
            print(
                f"       {result['detail']}"
            )

    print("=" * 72)

    if summary["success"]:
        print("Cognitive integration smoke tests passed.")
    else:
        print(
            "Cognitive integration smoke tests contain failures."
        )


# ============================================================================
# SECTION 5 — OPTIONAL NUMERIC SANITY CHECK
# ============================================================================

def _numeric_sanity_check() -> bool:
    """
    Basic runtime sanity check for this test module itself.

    Kept deliberately independent from Vera's cognitive implementation.
    """
    values = (
        0.0,
        0.5,
        1.0,
    )

    return all(
        math.isfinite(value)
        for value in values
    )


# ============================================================================
# SECTION 6 — SELF-TEST
# ============================================================================

def self_test() -> dict[str, bool]:
    """
    Dependency-light validation of the integration runner.
    """
    results: dict[str, bool] = {}

    results["numeric_sanity"] = (
        _numeric_sanity_check()
    )

    suite = CognitiveIntegrationSuite()

    suite.record(
        "test",
        True,
        "synthetic result",
    )

    results["result_recording"] = (
        len(suite.results) == 1
        and suite.results[0].passed
    )

    serialized = suite.results[0].to_dict()

    results["result_serialization"] = (
        serialized["name"] == "test"
        and serialized["passed"] is True
    )

    return results


# ============================================================================
# SECTION 7 — EXECUTION
# ============================================================================

if __name__ == "__main__":
    internal = self_test()

    internal_failures = [
        name
        for name, passed in internal.items()
        if not passed
    ]

    if internal_failures:
        raise SystemExit(
            "099 internal self-test failed: "
            + ", ".join(internal_failures)
        )

    summary = run_integration_tests()

    print_report(summary)

    if not summary["success"]:
        raise SystemExit(1)
