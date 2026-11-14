"""Deterministic QAZ graph eligibility, pinned to the T01-T12 matrix.

The case bodies come from the Notion pages named in
``catalog/NOTION_ARCHIVE_INDEX.md``:

* ``QAZ Eligibility Rule Test Suite v1``
  (``3d5b95cd-bef8-8113-8d1b-ff0c55629a91``)
* ``QAZ Graph Traversal & Eligibility Specification v1``
  (``3d5b95cd-bef8-8113-bba6-f28e0e3e2db2``)

The suite fixes decisions and precedence, but not a wire schema for every
learner fact. This module uses the narrow explicit fields documented in
``docs/stitchreaperos/03_ARCHITECTURE.md`` and treats an omitted fact as
absent, never as an implicit pass.

Narrowest-reading cases, visibly marked because the source does not define a
wire shape: T06 uses ``mastered`` + ``retention_failed``; T07 uses
``application_demonstrated`` + ``transfer_demonstrated``; T08 compares
``planning.projected_load`` with ``planning.capacity``; T09 accepts a non-empty
``equivalents`` entry as approved equivalent evidence; T10 checks hard cycles
reachable from the target; T11 checks target-incident edges for missing nodes;
and T12 represents routes as direct and conservative candidates. These are
input encodings, not additional eligibility rules.
"""
from __future__ import annotations

from typing import Any

RULE_VERSION = "qaz-eligibility-v1"

DECISION_ELIGIBLE = "ELIGIBLE"
DECISION_CONDITIONAL = "CONDITIONAL"
DECISION_BLOCKED = "BLOCKED"
DECISION_UNCERTAIN = "UNCERTAIN"
DECISION_RETAIN = "RETAIN"
DECISION_TRANSFER = "TRANSFER"
DECISION_REPLAN = "REPLAN"
DECISION_INTEGRITY_FAILURE = "INTEGRITY_FAILURE"

_UNSUPPORTED = {"unsupported", "rejected", "unsupported/rejected", "deprecated"}


def evaluate_target(
    target: str,
    learner: dict[str, Any] | None = None,
    graph: dict[str, Any] | None = None,
    planning: dict[str, Any] | None = None,
) -> dict[str, Any]:
    """Evaluate one target against the T01-T12 eligibility rules.

    The function is deterministic and side-effect free. It does not award
    mastery, mutate the learner ledger, or repair the graph.
    """
    if learner is not None and not isinstance(learner, dict):
        raise ValueError("learner must be an object")
    if graph is not None and not isinstance(graph, dict):
        raise ValueError("graph must be an object")
    if planning is not None and not isinstance(planning, dict):
        raise ValueError("planning must be an object")

    learner = learner or {}
    graph = graph or {}
    planning = planning or {}
    target = str(target or "").strip()
    nodes = _string_list(graph.get("nodes", []))
    edges = [edge for edge in graph.get("edges", []) if isinstance(edge, dict)]
    node_set = set(nodes)
    result = _result(target)

    if not target or target not in node_set:
        result.update(
            decision=DECISION_INTEGRITY_FAILURE,
            reasons=[_reason("missing_node", "the target node is not present in the graph")],
            next_action="repair the graph before evaluating this target",
        )
        return result

    integrity = _integrity_reasons(target, edges, node_set)
    if integrity:
        result.update(
            decision=DECISION_INTEGRITY_FAILURE,
            reasons=integrity,
            next_action="repair the graph before evaluating this target",
        )
        return result

    hard_cycle = _hard_cycle(target, edges)
    if hard_cycle:
        result.update(
            decision=DECISION_INTEGRITY_FAILURE,
            reasons=[_reason(
                "hard_prerequisite_cycle",
                "a hard-prerequisite cycle makes the target impossible to satisfy",
                cycle=hard_cycle,
            )],
            next_action="remove the hard-prerequisite cycle before publishing the route",
        )
        return result

    incoming = [
        edge for edge in edges
        if str(edge.get("to", "")).strip() == target
    ]
    active: list[dict[str, Any]] = []
    ignored: list[dict[str, Any]] = []
    for edge in incoming:
        if _is_unsupported(edge):
            ignored.append(_edge(edge))
        else:
            active.append(edge)

    demonstrated = set(_string_list(learner.get("demonstrated", [])))
    mastered = set(_string_list(learner.get("mastered", [])))
    equivalents = _equivalents(learner.get("equivalents", {}))
    blockers: list[dict[str, Any]] = []
    advisories: list[dict[str, Any]] = []
    uncertain: list[dict[str, Any]] = []
    equivalents_used: dict[str, list[str]] = {}

    for edge in active:
        source = str(edge.get("from", "")).strip()
        if _is_uncertain(edge):
            uncertain.append(_edge(edge))
            continue
        if _is_soft(edge):
            if not _satisfied(source, demonstrated, mastered, equivalents):
                advisories.append(_edge(edge))
            continue
        if _satisfied(source, demonstrated, mastered, equivalents):
            if source not in demonstrated and source not in mastered:
                equivalents_used[source] = list(equivalents.get(source, []))
            continue
        blockers.append(_edge(edge))

    result["blocking_dependencies"] = blockers
    result["advisory_dependencies"] = advisories
    result["uncertain_dependencies"] = uncertain
    result["ignored_dependencies"] = ignored
    result["equivalents_used"] = equivalents_used
    result["route_candidates"] = _route_candidates(target, advisories)

    if bool(learner.get("safety_blocked")) or bool(learner.get("accessibility_blocked")):
        return result | {
            "decision": DECISION_BLOCKED,
            "reasons": [_reason(
                "safety_or_accessibility_block",
                "an unresolved safety or accessibility condition blocks progression",
            )],
            "next_action": "resolve the safety or accessibility condition",
        }
    if blockers:
        missing = [item["from"] for item in blockers]
        return result | {
            "decision": DECISION_BLOCKED,
            "reasons": [_reason(
                "hard_dependency_missing",
                "one or more hard prerequisites lack demonstrated or equivalent evidence",
                missing=missing,
            )],
            "next_action": f"complete the smallest sufficient prerequisite: {missing[0]}",
        }
    if uncertain:
        return result | {
            "decision": DECISION_UNCERTAIN,
            "reasons": [_reason(
                "uncertain_dependency",
                "an uncertain dependency must remain explicit and enter research",
                dependencies=[item["from"] for item in uncertain],
            )],
            "next_action": "collect bounded evidence for the uncertain dependency",
        }
    if target in mastered and bool(learner.get("retention_failed")):
        return result | {
            "decision": DECISION_RETAIN,
            "reasons": [_reason(
                "retention_required",
                "prior mastery is preserved, but current retention evidence is insufficient",
            )],
            "next_action": "schedule retention practice before new learning",
        }
    if bool(learner.get("application_demonstrated")) and not bool(
        learner.get("transfer_demonstrated")
    ):
        return result | {
            "decision": DECISION_TRANSFER,
            "reasons": [_reason(
                "transfer_required",
                "application is demonstrated, but changed-context transfer is not",
            )],
            "next_action": "collect transfer evidence in a changed context",
        }
    projected_load, capacity = _load(planning)
    if projected_load is not None and capacity is not None and projected_load > capacity:
        return result | {
            "decision": DECISION_REPLAN,
            "reasons": [_reason(
                "workload_exceeds_capacity",
                "structural eligibility does not override sustainable capacity",
                projected_load=projected_load,
                capacity=capacity,
            )],
            "next_action": "reduce projected load or reschedule the route",
        }
    if advisories:
        return result | {
            "decision": DECISION_CONDITIONAL,
            "admitted": True,
            "reasons": [_reason(
                "soft_dependency_missing",
                "a soft dependency is missing; the direct route is permitted with an advisory",
                dependencies=[item["from"] for item in advisories],
            )],
            "next_action": "compare the direct route with the conservative prerequisite-first route",
        }

    reasons: list[dict[str, Any]] = []
    if ignored:
        reasons.append(_reason(
            "unsupported_dependency_ignored",
            "unsupported, rejected or deprecated dependencies do not block eligibility",
        ))
    if equivalents_used:
        reasons.append(_reason(
            "equivalent_evidence",
            "approved equivalent evidence satisfies the hard dependency",
        ))
    return result | {
        "decision": DECISION_ELIGIBLE,
        "admitted": True,
        "reasons": reasons,
        "next_action": "target is eligible to enter the learning route",
    }


def _result(target: str) -> dict[str, Any]:
    return {
        "decision": DECISION_ELIGIBLE,
        "admitted": False,
        "target": target,
        "reasons": [],
        "blocking_dependencies": [],
        "advisory_dependencies": [],
        "uncertain_dependencies": [],
        "ignored_dependencies": [],
        "equivalents_used": {},
        "route_candidates": [],
        "next_action": "",
        "rule_version": RULE_VERSION,
    }


def _reason(code: str, message: str, **details: Any) -> dict[str, Any]:
    reason: dict[str, Any] = {"code": code, "message": message}
    reason.update(details)
    return reason


def _edge(edge: dict[str, Any]) -> dict[str, str]:
    return {
        "from": str(edge.get("from", "")).strip(),
        "to": str(edge.get("to", "")).strip(),
        "strength": _strength(edge),
        "evidence_status": str(edge.get("evidence_status", "supported")).strip().lower(),
    }


def _strength(edge: dict[str, Any]) -> str:
    value = str(edge.get("strength", "hard")).strip().lower()
    return value or "hard"


def _is_soft(edge: dict[str, Any]) -> bool:
    return _strength(edge) == "soft"


def _is_uncertain(edge: dict[str, Any]) -> bool:
    return (
        _strength(edge) == "uncertain"
        or str(edge.get("evidence_status", "")).strip().lower() == "uncertain"
    )


def _is_unsupported(edge: dict[str, Any]) -> bool:
    status = str(edge.get("evidence_status", "")).strip().lower()
    return status in _UNSUPPORTED


def _satisfied(
    node: str,
    demonstrated: set[str],
    mastered: set[str],
    equivalents: dict[str, list[str]],
) -> bool:
    if node in demonstrated or node in mastered:
        return True
    return bool([item for item in equivalents.get(node, []) if item])


def _equivalents(value: Any) -> dict[str, list[str]]:
    if not isinstance(value, dict):
        return {}
    return {
        str(key): _string_list(items)
        for key, items in value.items()
        if str(key).strip()
    }


def _strings(value: Any) -> list[str]:
    if not isinstance(value, (list, tuple, set)):
        return []
    return [str(item).strip() for item in value if str(item).strip()]


def _string_list(value: Any) -> list[str]:
    return _strings(value)


def _integrity_reasons(
    target: str,
    edges: list[dict[str, Any]],
    nodes: set[str],
) -> list[dict[str, Any]]:
    reasons: list[dict[str, Any]] = []
    for edge in edges:
        source = str(edge.get("from", "")).strip()
        destination = str(edge.get("to", "")).strip()
        if target not in {source, destination}:
            continue
        if not source or not destination or source not in nodes or destination not in nodes:
            reasons.append(_reason(
                "missing_node",
                "an edge incident to the target references a node that is not in the graph",
                edge={"from": source, "to": destination},
            ))
    return reasons


def _hard_cycle(target: str, edges: list[dict[str, Any]]) -> list[str]:
    adjacency: dict[str, list[str]] = {}
    for edge in edges:
        if _is_unsupported(edge) or _is_uncertain(edge) or _is_soft(edge):
            continue
        source = str(edge.get("from", "")).strip()
        destination = str(edge.get("to", "")).strip()
        if source and destination:
            adjacency.setdefault(destination, []).append(source)

    visited: set[str] = set()
    in_stack: set[str] = set()
    stack: list[str] = []

    def visit(node: str) -> list[str]:
        if node in in_stack:
            return stack[stack.index(node):] + [node]
        if node in visited:
            return []
        visited.add(node)
        in_stack.add(node)
        stack.append(node)
        for parent in adjacency.get(node, []):
            cycle = visit(parent)
            if cycle:
                return cycle
        stack.pop()
        in_stack.remove(node)
        return []

    return visit(target)


def _route_candidates(
    target: str,
    advisories: list[dict[str, str]],
) -> list[dict[str, Any]]:
    if not advisories:
        return []
    direct = {
        "id": "direct",
        "nodes": [target],
        "reason": "hard prerequisites satisfied; soft advisory remains",
    }
    conservative_nodes = [item["from"] for item in advisories]
    conservative_nodes.append(target)
    conservative = {
        "id": "conservative",
        "nodes": conservative_nodes,
        "reason": "strengthen the missing soft dependency first",
    }
    return [direct, conservative]


def _load(planning: dict[str, Any]) -> tuple[float | None, float | None]:
    try:
        projected = float(planning["projected_load"])
        capacity = float(planning["capacity"])
    except (KeyError, TypeError, ValueError):
        return None, None
    return projected, capacity


__all__ = [
    "DECISION_BLOCKED",
    "DECISION_CONDITIONAL",
    "DECISION_ELIGIBLE",
    "DECISION_INTEGRITY_FAILURE",
    "DECISION_REPLAN",
    "DECISION_RETAIN",
    "DECISION_TRANSFER",
    "DECISION_UNCERTAIN",
    "RULE_VERSION",
    "evaluate_target",
]
