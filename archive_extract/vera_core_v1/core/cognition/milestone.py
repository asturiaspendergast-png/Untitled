"""
Vera Bishop — core/cognition/milestone.py
=========================================

Module: 100
Version: 1.0.0
Status: Cognitive Core v1 Milestone

Purpose
-------
Define the formal Cognitive Core v1 milestone.

Module 099 verifies the integration layer.

Module 100 establishes the release boundary:

    068–079  Cognitive foundation
    080–098  Cognitive integration infrastructure
    099      Integration verification
    100      Cognitive Core v1 milestone

This module is intentionally a milestone/validation layer rather than
another cognitive subsystem.

It provides:

    * architecture manifest
    * required-module verification
    * integration-test discovery
    * release readiness evaluation
    * deterministic milestone reporting
    * machine-readable status
    * human-readable reporting

It does NOT:

    * implement cognition
    * modify cognitive state
    * automatically repair failures
    * bypass failed tests
    * execute external actions
    * declare a system ready when required components are missing

Release principle
-----------------

A milestone is not considered complete merely because the roadmap says
the module exists.

Cognitive Core v1 requires:

    1. Required modules exist.
    2. Required modules can be imported.
    3. The integration test layer exists.
    4. Integration tests pass.
    5. No critical verification failure is suppressed.

This makes Module 100 a release gate.

Important
---------

The module deliberately uses dynamic imports so the architecture remains
dependency-light.

It can be executed directly:

    python core/cognition/milestone.py

or imported by a future project-level verification runner.
"""

from __future__ import annotations

from dataclasses import dataclass, field
from enum import Enum
import importlib
import time
from typing import Any


# ============================================================================
# SECTION 1 — CONSTANTS
# ============================================================================

COGNITIVE_CORE_VERSION = "1.0.0"
COGNITIVE_CORE_MODULE_RANGE = "068-100"

INTEGRATION_TEST_MODULE = (
    "tests.cognition.test_cognitive_integration"
)

REQUIRED_COGNITIVE_MODULES = (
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

REQUIRED_MILESTONE_REQUIREMENTS = (
    "required_modules",
    "module_imports",
    "integration_test_layer",
    "integration_tests",
)


# ============================================================================
# SECTION 2 — ENUMERATIONS
# ============================================================================

class MilestoneStatus(str, Enum):
    """
    Overall Cognitive Core milestone status.
    """

    READY = "ready"
    NOT_READY = "not_ready"
    BLOCKED = "blocked"
    UNKNOWN = "unknown"


class RequirementStatus(str, Enum):
    """
    State of an individual release requirement.
    """

    PASS = "pass"
    FAIL = "fail"
    BLOCKED = "blocked"
    UNKNOWN = "unknown"


# ============================================================================
# SECTION 3 — DATA STRUCTURES
# ============================================================================

@dataclass(frozen=True)
class MilestoneRequirement:
    """
    One verifiable Cognitive Core release requirement.
    """

    name: str
    status: RequirementStatus
    detail: str = ""

    @property
    def passed(self) -> bool:
        return self.status == RequirementStatus.PASS

    def to_dict(self) -> dict[str, Any]:
        return {
            "name": self.name,
            "status": self.status.value,
            "passed": self.passed,
            "detail": self.detail,
        }


@dataclass
class MilestoneReport:
    """
    Complete Cognitive Core v1 verification report.
    """

    version: str
    module_range: str
    status: MilestoneStatus
    generated_at: float

    requirements: list[MilestoneRequirement] = field(
        default_factory=list
    )

    integration_summary: dict[str, Any] | None = None

    @property
    def passed(self) -> bool:
        return self.status == MilestoneStatus.READY

    @property
    def failed_requirements(self) -> list[MilestoneRequirement]:
        return [
            requirement
            for requirement in self.requirements
            if not requirement.passed
        ]

    def to_dict(self) -> dict[str, Any]:
        return {
            "version": self.version,
            "module_range": self.module_range,
            "status": self.status.value,
            "passed": self.passed,
            "generated_at": self.generated_at,
            "requirements": [
                requirement.to_dict()
                for requirement in self.requirements
            ],
            "integration_summary": self.integration_summary,
        }


# ============================================================================
# SECTION 4 — MILESTONE VERIFIER
# ============================================================================

class CognitiveCoreMilestone:
    """
    Verifies readiness for Cognitive Core v1.

    This class is deliberately read-oriented.

    Verification should never mutate the cognitive architecture.
    """

    def __init__(
        self,
        required_modules: tuple[str, ...] = (
            REQUIRED_COGNITIVE_MODULES
        ),
        integration_test_module: str = (
            INTEGRATION_TEST_MODULE
        ),
    ) -> None:
        self.required_modules = tuple(required_modules)
        self.integration_test_module = (
            integration_test_module
        )

    # ------------------------------------------------------------------------
    # Public verification API
    # ------------------------------------------------------------------------

    def verify(self) -> MilestoneReport:
        """
        Perform the complete milestone verification.
        """
        requirements: list[MilestoneRequirement] = []

        module_requirement = self._verify_required_modules()

        requirements.append(module_requirement)

        import_requirement = self._verify_module_imports()

        requirements.append(import_requirement)

        integration_layer_requirement = (
            self._verify_integration_test_layer()
        )

        requirements.append(
            integration_layer_requirement
        )

        integration_summary = (
            self._run_integration_tests()
        )

        integration_requirement = (
            self._evaluate_integration_result(
                integration_summary
            )
        )

        requirements.append(
            integration_requirement
        )

        status = self._determine_status(
            requirements
        )

        return MilestoneReport(
            version=COGNITIVE_CORE_VERSION,
            module_range=COGNITIVE_CORE_MODULE_RANGE,
            status=status,
            generated_at=time.time(),
            requirements=requirements,
            integration_summary=integration_summary,
        )

    # ------------------------------------------------------------------------
    # Required module verification
    # ------------------------------------------------------------------------

    def _verify_required_modules(
        self,
    ) -> MilestoneRequirement:
        """
        Verify that all required module names are defined.

        This primarily protects the architecture manifest itself.
        """
        if not self.required_modules:
            return MilestoneRequirement(
                name="required_modules",
                status=RequirementStatus.FAIL,
                detail="No cognitive modules are registered.",
            )

        return MilestoneRequirement(
            name="required_modules",
            status=RequirementStatus.PASS,
            detail=(
                f"{len(self.required_modules)} cognitive modules "
                "registered."
            ),
        )

    # ------------------------------------------------------------------------
    # Import verification
    # ------------------------------------------------------------------------

    def _verify_module_imports(
        self,
    ) -> MilestoneRequirement:
        """
        Attempt to import every required cognitive module.
        """
        missing: list[str] = []
        failed: list[str] = []

        for module_name in self.required_modules:
            try:
                importlib.import_module(module_name)

            except ModuleNotFoundError:
                missing.append(module_name)

            except Exception as exc:
                failed.append(
                    f"{module_name}: "
                    f"{type(exc).__name__}: {exc}"
                )

        if missing:
            return MilestoneRequirement(
                name="module_imports",
                status=RequirementStatus.FAIL,
                detail=(
                    "Missing modules: "
                    + ", ".join(missing)
                ),
            )

        if failed:
            return MilestoneRequirement(
                name="module_imports",
                status=RequirementStatus.FAIL,
                detail=(
                    "Import failures: "
                    + " | ".join(failed)
                ),
            )

        return MilestoneRequirement(
            name="module_imports",
            status=RequirementStatus.PASS,
            detail=(
                f"All {len(self.required_modules)} "
                "cognitive modules imported successfully."
            ),
        )

    # ------------------------------------------------------------------------
    # Integration test layer
    # ------------------------------------------------------------------------

    def _verify_integration_test_layer(
        self,
    ) -> MilestoneRequirement:
        """
        Verify that the Module 099 integration test layer exists.
        """
        try:
            module = importlib.import_module(
                self.integration_test_module
            )

        except ModuleNotFoundError as exc:
            return MilestoneRequirement(
                name="integration_test_layer",
                status=RequirementStatus.FAIL,
                detail=(
                    "Integration test module unavailable: "
                    f"{exc}"
                ),
            )

        except Exception as exc:
            return MilestoneRequirement(
                name="integration_test_layer",
                status=RequirementStatus.FAIL,
                detail=(
                    "Integration test module failed to import: "
                    f"{type(exc).__name__}: {exc}"
                ),
            )

        required_functions = (
            "run_integration_tests",
            "print_report",
        )

        missing = [
            name
            for name in required_functions
            if not hasattr(module, name)
        ]

        if missing:
            return MilestoneRequirement(
                name="integration_test_layer",
                status=RequirementStatus.FAIL,
                detail=(
                    "Integration test layer missing: "
                    + ", ".join(missing)
                ),
            )

        return MilestoneRequirement(
            name="integration_test_layer",
            status=RequirementStatus.PASS,
            detail=(
                "Module 099 integration test layer "
                "is available."
            ),
        )

    # ------------------------------------------------------------------------
    # Integration execution
    # ------------------------------------------------------------------------

    def _run_integration_tests(
        self,
    ) -> dict[str, Any]:
        """
        Execute Module 099 integration tests.

        Exceptions are converted into a structured failure instead of
        being hidden.
        """
        try:
            module = importlib.import_module(
                self.integration_test_module
            )

            runner = getattr(
                module,
                "run_integration_tests",
                None,
            )

            if runner is None:
                return {
                    "success": False,
                    "error": (
                        "run_integration_tests() "
                        "is unavailable."
                    ),
                }

            result = runner()

            if not isinstance(result, dict):
                return {
                    "success": False,
                    "error": (
                        "Integration runner returned "
                        "a non-dictionary result."
                    ),
                }

            return result

        except Exception as exc:
            return {
                "success": False,
                "error": (
                    f"{type(exc).__name__}: {exc}"
                ),
            }

    # ------------------------------------------------------------------------
    # Integration result evaluation
    # ------------------------------------------------------------------------

    @staticmethod
    def _evaluate_integration_result(
        summary: dict[str, Any],
    ) -> MilestoneRequirement:
        """
        Convert integration-test output into a release requirement.
        """
        if summary.get("success") is True:
            return MilestoneRequirement(
                name="integration_tests",
                status=RequirementStatus.PASS,
                detail=(
                    f"{summary.get('passed', 0)} passed / "
                    f"{summary.get('total', 0)} total."
                ),
            )

        if summary.get("error"):
            return MilestoneRequirement(
                name="integration_tests",
                status=RequirementStatus.FAIL,
                detail=str(summary["error"]),
            )

        return MilestoneRequirement(
            name="integration_tests",
            status=RequirementStatus.FAIL,
            detail=(
                f"{summary.get('failed', 0)} integration "
                "test(s) failed."
            ),
        )

    # ------------------------------------------------------------------------
    # Overall status
    # ------------------------------------------------------------------------

    @staticmethod
    def _determine_status(
        requirements: list[MilestoneRequirement],
    ) -> MilestoneStatus:
        """
        Determine whether Cognitive Core v1 is releasable.
        """
        if not requirements:
            return MilestoneStatus.UNKNOWN

        if all(
            requirement.status == RequirementStatus.PASS
            for requirement in requirements
        ):
            return MilestoneStatus.READY

        if any(
            requirement.status == RequirementStatus.BLOCKED
            for requirement in requirements
        ):
            return MilestoneStatus.BLOCKED

        if any(
            requirement.status == RequirementStatus.FAIL
            for requirement in requirements
        ):
            return MilestoneStatus.NOT_READY

        return MilestoneStatus.UNKNOWN


# ============================================================================
# SECTION 5 — REPORTING
# ============================================================================

def print_milestone_report(
    report: MilestoneReport,
) -> None:
    """
    Print a deterministic human-readable release report.
    """
    print("=" * 76)
    print("VERA BISHOP — COGNITIVE CORE v1 MILESTONE")
    print("=" * 76)

    print(f"Version      : {report.version}")
    print(f"Module Range : {report.module_range}")
    print(f"Status       : {report.status.value}")
    print()

    print("Requirements")
    print("-" * 76)

    for requirement in report.requirements:
        status = (
            "PASS"
            if requirement.passed
            else requirement.status.value.upper()
        )

        print(
            f"[{status}] {requirement.name}"
        )

        if requirement.detail:
            print(
                f"       {requirement.detail}"
            )

    print("-" * 76)

    if report.integration_summary is not None:
        summary = report.integration_summary

        print("Integration Tests")

        if "total" in summary:
            print(
                f"       Total : {summary.get('total', 0)}"
            )
            print(
                f"       Passed: {summary.get('passed', 0)}"
            )
            print(
                f"       Failed: {summary.get('failed', 0)}"
            )

        if summary.get("error"):
            print(
                f"       Error : {summary['error']}"
            )

    print("=" * 76)

    if report.passed:
        print(
            "COGNITIVE CORE v1 READY"
        )
    else:
        print(
            "COGNITIVE CORE v1 NOT READY"
        )


# ============================================================================
# SECTION 6 — RELEASE ASSERTION
# ============================================================================

def assert_ready(
    report: MilestoneReport,
) -> None:
    """
    Raise an exception if the Cognitive Core milestone is not ready.

    This is intended for CI/release pipelines.
    """
    if report.passed:
        return

    failed = [
        requirement.name
        for requirement in report.failed_requirements
    ]

    raise RuntimeError(
        "Cognitive Core v1 milestone failed: "
        + ", ".join(failed)
    )


# ============================================================================
# SECTION 7 — SERIALIZATION
# ============================================================================

def report_to_dict(
    report: MilestoneReport,
) -> dict[str, Any]:
    """
    Public serialization helper.
    """
    return report.to_dict()


# ============================================================================
# SECTION 8 — SELF-TEST
# ============================================================================

def self_test() -> dict[str, bool]:
    """
    Dependency-light tests for the milestone infrastructure itself.

    These tests do not claim that the Cognitive Core is ready.
    They only verify that the milestone machinery behaves correctly.
    """
    results: dict[str, bool] = {}

    requirement = MilestoneRequirement(
        name="test",
        status=RequirementStatus.PASS,
        detail="synthetic requirement",
    )

    results["requirement_pass"] = (
        requirement.passed is True
    )

    report = MilestoneReport(
        version=COGNITIVE_CORE_VERSION,
        module_range=COGNITIVE_CORE_MODULE_RANGE,
        status=MilestoneStatus.READY,
        generated_at=time.time(),
        requirements=[requirement],
    )

    results["report_pass"] = (
        report.passed is True
    )

    serialized = report.to_dict()

    results["serialization"] = (
        serialized["version"]
        == COGNITIVE_CORE_VERSION
        and serialized["status"]
        == MilestoneStatus.READY.value
    )

    blocked = MilestoneReport(
        version=COGNITIVE_CORE_VERSION,
        module_range=COGNITIVE_CORE_MODULE_RANGE,
        status=MilestoneStatus.NOT_READY,
        generated_at=time.time(),
        requirements=[
            MilestoneRequirement(
                name="failed_test",
                status=RequirementStatus.FAIL,
            )
        ],
    )

    results["failure_detection"] = (
        blocked.passed is False
        and len(blocked.failed_requirements) == 1
    )

    verifier = CognitiveCoreMilestone(
        required_modules=(
            "core.cognition.causal",
        ),
    )

    results["verifier_configuration"] = (
        verifier.required_modules
        == ("core.cognition.causal",)
    )

    return results


# ============================================================================
# SECTION 9 — EXECUTION
# ============================================================================

if __name__ == "__main__":
    internal_results = self_test()

    internal_failures = [
        name
        for name, passed in internal_results.items()
        if not passed
    ]

    if internal_failures:
        raise SystemExit(
            "Module 100 self-test failed: "
            + ", ".join(internal_failures)
        )

    verifier = CognitiveCoreMilestone()
    report = verifier.verify()

    print_milestone_report(report)

    # A failed milestone is intentionally a non-zero process exit.
    if not report.passed:
        raise SystemExit(1)
