"""Derive the four QAZ catalogs from the canonical academy document.

The repository's ``academy.json`` is a single nested tree. This module exposes
the same data as four ID-joined collections:

* **knowledge** — the focus statement for each lesson, with its citation;
* **skills** — the lesson capability, task, evidence and prerequisites;
* **methods** — each module's laboratory and assessment practice;
* **roadmaps** — each track's ordered modules and skills.

The projection is generated, not a second source of truth. It deliberately
preserves every lesson exactly once and adds no educational content. Edges are
typed as ``requires`` (a skill's prerequisites), ``applies`` (a skill applies
its knowledge statement, and a method applies its module's skills), or
``recommends`` (reserved for explicit soft links; the current catalog supplies
none). Only the first two are inferred from existing fields.

``validate_catalogs`` is the integrity gate: IDs are unique, every reference
resolves, all lessons/modules/tracks are covered exactly once, the typed edge
set matches the fields it was derived from, and the hard prerequisite graph is
acyclic.
"""
from __future__ import annotations

from dataclasses import dataclass
from pathlib import Path
from typing import Any, Iterable

from .model import Academy, Issue

SCHEMA_VERSION = 1
MODEL_VERSION = "qaz-catalogs-v1"
SOURCE = "file:qaz_academy/data/academy.json"
CATALOG_NAMES = ("knowledge", "skills", "methods", "roadmaps")
NODE_KINDS = {
    "knowledge": "knowledge",
    "skills": "skill",
    "methods": "method",
    "roadmaps": "roadmap",
}
EDGE_TYPES = ("requires", "recommends", "applies")


class CatalogError(ValueError):
    """A catalog projection that does not pass its integrity gate."""

    def __init__(self, message: str, issues: Iterable[Issue] | None = None) -> None:
        super().__init__(message)
        self.issues = list(issues or [])


@dataclass
class CatalogSet:
    """Four ID-joined collections and their typed edges."""

    schema: int
    model_version: str
    source_version: str
    source: str
    knowledge: list[dict[str, Any]]
    skills: list[dict[str, Any]]
    methods: list[dict[str, Any]]
    roadmaps: list[dict[str, Any]]
    edges: list[dict[str, str]]

    def catalog(self, name: str) -> list[dict[str, Any]]:
        if name not in CATALOG_NAMES:
            raise KeyError(name)
        return getattr(self, name)

    def nodes(self) -> Iterable[dict[str, Any]]:
        for name in CATALOG_NAMES:
            yield from self.catalog(name)

    def stats(self) -> dict[str, Any]:
        edge_types = {kind: 0 for kind in EDGE_TYPES}
        for edge in self.edges:
            kind = str(edge.get("kind", ""))
            if kind in edge_types:
                edge_types[kind] += 1
        return {
            "schema": self.schema,
            "model_version": self.model_version,
            "source_version": self.source_version,
            "knowledge": len(self.knowledge),
            "skills": len(self.skills),
            "methods": len(self.methods),
            "roadmaps": len(self.roadmaps),
            "nodes": sum(len(self.catalog(name)) for name in CATALOG_NAMES),
            "edges": len(self.edges),
            "edge_types": edge_types,
        }

    def to_dict(self) -> dict[str, Any]:
        return {
            "schema": self.schema,
            "model_version": self.model_version,
            "source_version": self.source_version,
            "source": self.source,
            "knowledge": self.knowledge,
            "skills": self.skills,
            "methods": self.methods,
            "roadmaps": self.roadmaps,
            "edges": self.edges,
            "stats": self.stats(),
        }


def knowledge_id(lesson_id: str) -> str:
    return f"K-{lesson_id}"


def method_id(module_id: str) -> str:
    return f"M-{module_id}"


def roadmap_id(track_id: str) -> str:
    return f"R-{track_id}"


def build_catalogs(academy: Academy) -> CatalogSet:
    """Project one validated academy into the four-catalog model.

    The function is deterministic and side-effect free. It raises ``CatalogError``
    rather than returning a projection that fails referential integrity.
    """
    knowledge: list[dict[str, Any]] = []
    skills: list[dict[str, Any]] = []
    methods: list[dict[str, Any]] = []
    roadmaps: list[dict[str, Any]] = []
    edges: list[dict[str, str]] = []

    for track in academy.tracks:
        track_skills: list[str] = []
        track_modules: list[str] = []
        for module in track.modules:
            module_skills: list[str] = []
            for lesson in module.lessons:
                node_id = knowledge_id(lesson.id)
                citation = f"file:{lesson.deep}" if lesson.deep else ""
                knowledge.append(
                    {
                        "id": node_id,
                        "kind": "knowledge",
                        "title": lesson.title,
                        "statement": lesson.focus,
                        "lesson": lesson.id,
                        "track": track.id,
                        "module": module.id,
                        "level": module.level,
                        "citation": citation,
                        "status": lesson.status,
                    }
                )
                skills.append(
                    {
                        "id": lesson.id,
                        "kind": "skill",
                        "title": lesson.title,
                        "task": lesson.task,
                        "evidence": lesson.evidence,
                        "minutes": lesson.minutes,
                        "track": track.id,
                        "module": module.id,
                        "level": module.level,
                        "status": lesson.status,
                        "knowledge": node_id,
                        "prerequisites": list(lesson.prereqs),
                        "citation": citation,
                    }
                )
                edges.append({"from": lesson.id, "to": node_id, "kind": "applies"})
                for prerequisite in lesson.prereqs:
                    edges.append(
                        {"from": prerequisite, "to": lesson.id, "kind": "requires"}
                    )
                module_skills.append(lesson.id)
                track_skills.append(lesson.id)

            methods.append(
                {
                    "id": method_id(module.id),
                    "kind": "method",
                    "title": module.title,
                    "module": module.id,
                    "track": track.id,
                    "level": module.level,
                    "practice": module.lab,
                    "assessment": module.assessment,
                    "skills": list(module_skills),
                    "status": module.status,
                }
            )
            for lesson_id in module_skills:
                edges.append(
                    {"from": method_id(module.id), "to": lesson_id, "kind": "applies"}
                )
            track_modules.append(module.id)

        roadmaps.append(
            {
                "id": roadmap_id(track.id),
                "kind": "roadmap",
                "title": track.title,
                "subtitle": track.subtitle,
                "progression": list(track.progression),
                "modules": list(track_modules),
                "skills": list(track_skills),
                "status": track.status,
            }
        )

    edges.sort(key=lambda edge: (edge["kind"], edge["from"], edge["to"]))
    catalogs = CatalogSet(
        schema=SCHEMA_VERSION,
        model_version=MODEL_VERSION,
        source_version=academy.version,
        source=SOURCE,
        knowledge=knowledge,
        skills=skills,
        methods=methods,
        roadmaps=roadmaps,
        edges=edges,
    )
    issues = validate_catalogs(catalogs)
    if issues:
        raise CatalogError(
            f"catalog projection has {len(issues)} integrity error(s): "
            + "; ".join(str(issue) for issue in issues[:5]),
            issues,
        )
    return catalogs


def load_catalogs(
    academy: Academy | None = None,
    *,
    path: str | Path | None = None,
) -> CatalogSet:
    """Load the bundled academy (or *path*) and return its four catalogs."""
    if academy is None:
        from .catalog import load_catalog

        academy = load_catalog(path)
    return build_catalogs(academy)


def validate_catalogs(catalogs: CatalogSet) -> list[Issue]:
    """Return every structural or referential-integrity error in *catalogs*."""
    issues: list[Issue] = []

    def error(code: str, location: str, message: str) -> None:
        issues.append(Issue("error", code, location, message))

    if catalogs.schema != SCHEMA_VERSION:
        error("catalog.schema", "catalogs", f"unsupported schema {catalogs.schema!r}")
    if not catalogs.model_version:
        error("catalog.model_version", "catalogs", "model version is required")
    if not catalogs.source_version:
        error("catalog.source_version", "catalogs", "source version is required")

    all_ids: dict[str, str] = {}
    for name in CATALOG_NAMES:
        nodes = catalogs.catalog(name)
        if not nodes:
            error("catalog.empty", name, "catalog has no nodes")
        for node in nodes:
            if not isinstance(node, dict):
                error("catalog.node_shape", name, "node is not an object")
                continue
            node_id = str(node.get("id", "")).strip()
            if not node_id:
                error("catalog.node_id", name, "node has no id")
                continue
            if node.get("kind") != NODE_KINDS[name]:
                error("catalog.node_kind", node_id, f"expected kind {NODE_KINDS[name]!r}")
            if node_id in all_ids:
                error(
                    "catalog.duplicate_id",
                    node_id,
                    f"already used by {all_ids[node_id]}",
                )
            else:
                all_ids[node_id] = name

    skill_ids = _ids(catalogs.skills)
    knowledge_ids = _ids(catalogs.knowledge)
    # Knowledge: one statement per skill lesson, with a real citation.
    knowledge_by_lesson: dict[str, str] = {}
    for node in catalogs.knowledge:
        if not isinstance(node, dict):
            continue
        node_id = str(node.get("id", "")).strip()
        lesson = str(node.get("lesson", "")).strip()
        if not lesson:
            error("catalog.knowledge_lesson", node_id or "knowledge", "missing lesson")
            continue
        if lesson in knowledge_by_lesson:
            error(
                "catalog.knowledge_duplicate_lesson",
                node_id or "knowledge",
                f"lesson {lesson} already has a knowledge node",
            )
        knowledge_by_lesson[lesson] = node_id
        for field in ("title", "statement", "citation"):
            if not str(node.get(field, "")).strip():
                error(
                    "catalog.knowledge_field",
                    node_id or "knowledge",
                    f"missing {field}",
                )
        _citation_error(node, node_id or "knowledge", error)
    if set(knowledge_by_lesson) != skill_ids:
        missing = sorted(skill_ids - set(knowledge_by_lesson))
        extra = sorted(set(knowledge_by_lesson) - skill_ids)
        if missing:
            error(
                "catalog.knowledge_coverage",
                "knowledge",
                f"skills with no knowledge statement: {missing[:5]}",
            )
        if extra:
            error(
                "catalog.knowledge_coverage",
                "knowledge",
                f"knowledge statements with no skill: {extra[:5]}",
            )

    # Skills: references, prerequisites, and exact one-to-one knowledge join.
    for node in catalogs.skills:
        if not isinstance(node, dict):
            continue
        node_id = str(node.get("id", "")).strip()
        for field in ("title", "task", "evidence", "track", "module", "citation"):
            if not str(node.get(field, "")).strip():
                error("catalog.skill_field", node_id or "skill", f"missing {field}")
        _citation_error(node, node_id or "skill", error)
        knowledge = str(node.get("knowledge", "")).strip()
        if knowledge not in knowledge_ids:
            error(
                "catalog.skill_knowledge",
                node_id or "skill",
                f"unknown knowledge reference: {knowledge!r}",
            )
        else:
            knowledge_lesson = str(
                next(
                    item.get("lesson", "")
                    for item in catalogs.knowledge
                    if item.get("id") == knowledge
                )
            ).strip()
            if knowledge_lesson != node_id:
                error(
                    "catalog.skill_knowledge",
                    node_id or "skill",
                    "knowledge reference points at another lesson",
                )
        prerequisites = node.get("prerequisites", [])
        if not isinstance(prerequisites, (list, tuple)):
            error("catalog.skill_prerequisites", node_id or "skill", "not a list")
            prerequisites = []
        for prerequisite in prerequisites:
            parent = str(prerequisite).strip()
            if parent not in skill_ids:
                error(
                    "catalog.skill_prerequisite",
                    node_id or "skill",
                    f"unknown prerequisite: {parent!r}",
                )
            if parent == node_id:
                error(
                    "catalog.skill_prerequisite",
                    node_id or "skill",
                    "skill depends on itself",
                )

    # Methods: every method owns its module's skills, and no skill is orphaned.
    module_ids: dict[str, str] = {}
    method_skill_owner: dict[str, str] = {}
    for node in catalogs.methods:
        if not isinstance(node, dict):
            continue
        node_id = str(node.get("id", "")).strip()
        module = str(node.get("module", "")).strip()
        if not module:
            error("catalog.method_module", node_id or "method", "missing module")
        elif module in module_ids:
            error(
                "catalog.method_duplicate_module",
                node_id or "method",
                f"module {module} already has method {module_ids[module]}",
            )
        else:
            module_ids[module] = node_id
        for field in ("title", "practice", "assessment", "status"):
            if not str(node.get(field, "")).strip():
                error("catalog.method_field", node_id or "method", f"missing {field}")
        skills = node.get("skills", [])
        if not isinstance(skills, (list, tuple)) or not skills:
            error("catalog.method_skills", node_id or "method", "no skills")
            continue
        for lesson_id in skills:
            lesson = str(lesson_id).strip()
            if lesson not in skill_ids:
                error(
                    "catalog.method_skill",
                    node_id or "method",
                    f"unknown skill: {lesson!r}",
                )
                continue
            if lesson in method_skill_owner:
                error(
                    "catalog.method_skill",
                    node_id or "method",
                    f"skill {lesson} already owned by {method_skill_owner[lesson]}",
                )
            else:
                method_skill_owner[lesson] = node_id
    if set(method_skill_owner) != skill_ids:
        missing = sorted(skill_ids - set(method_skill_owner))
        if missing:
            error(
                "catalog.method_coverage",
                "methods",
                f"skills with no method: {missing[:5]}",
            )

    # Roadmaps: every module and every skill appears in exactly one roadmap.
    roadmap_module_owner: dict[str, str] = {}
    roadmap_skill_owner: dict[str, str] = {}
    for node in catalogs.roadmaps:
        if not isinstance(node, dict):
            continue
        node_id = str(node.get("id", "")).strip()
        for field in ("title", "status"):
            if not str(node.get(field, "")).strip():
                error("catalog.roadmap_field", node_id or "roadmap", f"missing {field}")
        modules = node.get("modules", [])
        skills = node.get("skills", [])
        if not isinstance(modules, (list, tuple)) or not modules:
            error("catalog.roadmap_modules", node_id or "roadmap", "no modules")
            modules = []
        if not isinstance(skills, (list, tuple)) or not skills:
            error("catalog.roadmap_skills", node_id or "roadmap", "no skills")
            skills = []
        for module in modules:
            module_name = str(module).strip()
            if module_name not in module_ids:
                error(
                    "catalog.roadmap_module",
                    node_id or "roadmap",
                    f"unknown module: {module_name!r}",
                )
            elif module_name in roadmap_module_owner:
                error(
                    "catalog.roadmap_module",
                    node_id or "roadmap",
                    f"module {module_name} already in {roadmap_module_owner[module_name]}",
                )
            else:
                roadmap_module_owner[module_name] = node_id
        for lesson in skills:
            lesson_id = str(lesson).strip()
            if lesson_id not in skill_ids:
                error(
                    "catalog.roadmap_skill",
                    node_id or "roadmap",
                    f"unknown skill: {lesson_id!r}",
                )
            elif lesson_id in roadmap_skill_owner:
                error(
                    "catalog.roadmap_skill",
                    node_id or "roadmap",
                    f"skill {lesson_id} already in {roadmap_skill_owner[lesson_id]}",
                )
            else:
                roadmap_skill_owner[lesson_id] = node_id
    if set(roadmap_module_owner) != set(module_ids):
        missing = sorted(set(module_ids) - set(roadmap_module_owner))
        if missing:
            error(
                "catalog.roadmap_coverage",
                "roadmaps",
                f"modules with no roadmap: {missing[:5]}",
            )
    if set(roadmap_skill_owner) != skill_ids:
        missing = sorted(skill_ids - set(roadmap_skill_owner))
        if missing:
            error(
                "catalog.roadmap_coverage",
                "roadmaps",
                f"skills with no roadmap: {missing[:5]}",
            )

    # Edges: typed, resolvable, unique, and exactly matching the fields above.
    edge_keys: set[tuple[str, str, str]] = set()
    actual_requires: set[tuple[str, str]] = set()
    actual_applies: set[tuple[str, str]] = set()
    for edge in catalogs.edges:
        if not isinstance(edge, dict):
            error("catalog.edge_shape", "edges", "edge is not an object")
            continue
        kind = str(edge.get("kind", "")).strip()
        source = str(edge.get("from", "")).strip()
        target = str(edge.get("to", "")).strip()
        if kind not in EDGE_TYPES:
            error("catalog.edge_type", f"{source}->{target}", f"unknown type: {kind!r}")
        if not source or not target or source not in all_ids or target not in all_ids:
            error(
                "catalog.edge_endpoint",
                f"{source}->{target}",
                "edge references an unknown node",
            )
            continue
        if source == target:
            error("catalog.edge_self", source, "edge points at itself")
        key = (kind, source, target)
        if key in edge_keys:
            error("catalog.edge_duplicate", f"{source}->{target}", f"duplicate {kind} edge")
            continue
        edge_keys.add(key)
        if kind == "requires":
            actual_requires.add((source, target))
        elif kind == "applies":
            actual_applies.add((source, target))

    expected_requires = {
        (str(prerequisite), str(node.get("id", "")))
        for node in catalogs.skills
        if isinstance(node, dict)
        for prerequisite in node.get("prerequisites", [])
    }
    expected_applies = {
        (str(node.get("id", "")), str(node.get("knowledge", "")))
        for node in catalogs.skills
        if isinstance(node, dict)
    }
    expected_applies |= {
        (str(method.get("id", "")), str(lesson))
        for method in catalogs.methods
        if isinstance(method, dict)
        for lesson in method.get("skills", [])
    }
    missing_edges = expected_requires - actual_requires
    if missing_edges:
        error(
            "catalog.edge_missing",
            "edges",
            f"missing requires edges: {sorted(missing_edges)[:5]}",
        )
    extra_edges = actual_requires - expected_requires
    if extra_edges:
        error(
            "catalog.edge_extra",
            "edges",
            f"requires edges not present in skill fields: {sorted(extra_edges)[:5]}",
        )
    missing_applies = expected_applies - actual_applies
    if missing_applies:
        error(
            "catalog.edge_missing",
            "edges",
            f"missing applies edges: {sorted(missing_applies)[:5]}",
        )
    extra_applies = actual_applies - expected_applies
    if extra_applies:
        error(
            "catalog.edge_extra",
            "edges",
            f"applies edges not present in fields: {sorted(extra_applies)[:5]}",
        )

    cycle = _requires_cycle(catalogs.skills, actual_requires)
    if cycle:
        error(
            "catalog.edge_cycle",
            "edges",
            "requires cycle: " + " -> ".join(cycle),
        )

    return issues


def format_catalogs(catalogs: CatalogSet) -> str:
    stats = catalogs.stats()
    edge_types = stats["edge_types"]
    issues = validate_catalogs(catalogs)
    return "\n".join(
        [
            f"QAZ Academy catalogs {catalogs.source_version}",
            f"{stats['knowledge']} knowledge · {stats['skills']} skills · "
            f"{stats['methods']} methods · {stats['roadmaps']} roadmaps",
            f"{stats['edges']} typed edges "
            f"(requires={edge_types['requires']}, recommends={edge_types['recommends']}, "
            f"applies={edge_types['applies']})",
            f"integrity: {len(issues)} error(s)",
        ]
    )


def _ids(nodes: Iterable[dict[str, Any]]) -> set[str]:
    return {
        str(node.get("id", "")).strip()
        for node in nodes
        if isinstance(node, dict) and str(node.get("id", "")).strip()
    }


def _citation_error(
    node: dict[str, Any],
    node_id: str,
    error: Any,
) -> None:
    citation = str(node.get("citation", "")).strip()
    if not citation.startswith("file:qaz_academy/lessons/"):
        error(
            "catalog.citation",
            node_id,
            f"citation is not a lesson pack: {citation!r}",
        )


def _requires_cycle(
    skills: Iterable[dict[str, Any]],
    requires: set[tuple[str, str]],
) -> list[str]:
    adjacency: dict[str, list[str]] = {}
    for source, target in requires:
        adjacency.setdefault(target, []).append(source)
    visiting: set[str] = set()
    done: set[str] = set()
    stack: list[str] = []

    def visit(node: str) -> list[str]:
        if node in done:
            return []
        if node in visiting:
            return stack[stack.index(node) :] + [node]
        visiting.add(node)
        stack.append(node)
        for parent in adjacency.get(node, []):
            cycle = visit(parent)
            if cycle:
                return cycle
        stack.pop()
        visiting.remove(node)
        done.add(node)
        return []

    nodes = [str(node.get("id", "")).strip() for node in skills if isinstance(node, dict)]
    for node in nodes:
        cycle = visit(node)
        if cycle:
            return cycle
    return []
