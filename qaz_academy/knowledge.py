"""QAZ knowledge architecture projection: ten catalogs, matrix, competency ledger.

This module implements the first executable adoption of the QAZ 4.0 Knowledge
and Mastery Matrix without rewriting the live 21-domain catalog. It reads the
existing academy, domain map, method and assessment records and projects them
into ten named catalogs, a D00-D15 planning view with reconciled 224-subtopic
counts, typed relationships, XC-01-XC-12 links, legacy pilot node records and a
C0-C5 capability ledger.

Nothing in this module awards learner mastery or claims model capability. Every
capability ledger entry starts at C0 (not evaluated); seed records are targets
and mappings, not results.
"""
from __future__ import annotations

from typing import Any

SCHEMA = "qaz-knowledge-architecture-v1"
MATRIX_VERSION = "1.0"

CATALOG_NAMES = (
    "knowledge",
    "skill",
    "procedure",
    "strategy",
    "competency",
    "method",
    "assessment",
    "resource",
    "roadmap",
    "event_history",
)

RELATIONSHIP_TYPES = (
    "PREREQUISITE", "ENABLES", "SUPPORTS_TRANSFER", "ALTERNATIVE_TO", "PART_OF",
    "DECOMPOSES_INTO", "ASSESSED_BY", "PRACTICED_BY", "TAUGHT_BY", "EVIDENCE_FOR",
    "CITES", "CONTRADICTS", "QUALIFIES", "REPLACES", "SUPERSEDES",
)
EDGE_STRENGTHS = ("hard", "soft", "uncertain", "unsupported_rejected")

EVIDENCE_CLASSES = (
    "Evidence-backed",
    "Promising",
    "Domain-specific",
    "Traditional/cultural",
    "Unsupported / misrepresented",
)

NODE_LIFECYCLE = (
    "DRAFT", "REVIEW", "PILOT", "ACTIVE", "MONITORED", "REVISED",
    "DEPRECATED", "RESTORED", "RETIRED", "UNRESOLVED", "RESEARCH", "EVIDENCE_UPDATE",
)
LIFECYCLE_TRANSITIONS: dict[str, tuple[str, ...]] = {
    "DRAFT": ("REVIEW",),
    "REVIEW": ("PILOT", "REVISED", "DEPRECATED"),
    "PILOT": ("ACTIVE", "REVISED", "DEPRECATED"),
    "ACTIVE": ("MONITORED", "REVISED", "DEPRECATED"),
    "MONITORED": ("ACTIVE", "REVISED", "DEPRECATED"),
    "REVISED": ("REVIEW", "PILOT", "ACTIVE", "DEPRECATED"),
    "DEPRECATED": ("RESTORED", "RETIRED"),
    "RESTORED": ("ACTIVE", "DEPRECATED"),
    "RETIRED": (),
    "UNRESOLVED": ("RESEARCH", "RETIRED"),
    "RESEARCH": ("EVIDENCE_UPDATE", "RETIRED"),
    "EVIDENCE_UPDATE": ("ACTIVE", "REVISED", "RETIRED"),
}

MATRIX_DOMAINS: dict[str, tuple[str, str]] = {
    "D00": ("Foundational and general capabilities", "Literacy, numeracy, information and digital literacy, learning to learn and reasoning basics."),
    "D01": ("Mathematics, statistics, formal reasoning", "Arithmetic through analysis, proof, uncertainty, modelling and optimisation."),
    "D02": ("Natural and Earth sciences", "Physical, chemical, biological, planetary and environmental science."),
    "D03": ("Computing, information and AI", "Computation, software, systems, networks, data, AI and security."),
    "D04": ("Engineering, design and physical technology", "Requirements, materials, prototypes, systems and safety."),
    "D05": ("Health, medicine and human biology", "Structure, function, disease, public health and care knowledge."),
    "D06": ("Humanities, philosophy and history", "Records, meaning, ethics, interpretation and cultural production."),
    "D07": ("Social, behavioural and political sciences", "Individuals, groups, institutions, economies, law and policy."),
    "D08": ("Languages, linguistics and communication", "Language structure, acquisition, translation, rhetoric and technical writing."),
    "D09": ("Arts, media and creative practice", "Expression, design traditions, media, performance, aesthetics and UX."),
    "D10": ("Business, economics and organisational practice", "Production, exchange, accounting, finance, management and logistics."),
    "D11": ("Civics, law and public institutions", "Legal systems, rights, governance, regulation and civic process."),
    "D12": ("Agriculture, environment, trades and vocational knowledge", "Applied practice, land stewardship, repair and fabrication."),
    "D13": ("Global, cultural and interdisciplinary knowledge", "Comparative systems, regions, heritage and knowledge integration."),
    "D14": ("Research, discovery and knowledge engineering", "Finding, evaluating, creating, preserving and revising knowledge."),
    "D15": ("Learning science and educational systems", "Development, memory, teaching, assessment, curriculum and educational infrastructure."),
}

# Matrix domain -> nearest live catalog domains, as published in the Matrix section 10.
MATRIX_TO_CATALOG: dict[str, tuple[str, ...]] = {
    "D00": ("D04",),
    "D01": ("D06", "D15-03"),
    "D02": ("D07",),
    "D03": ("D09",),
    "D04": ("D10",),
    "D05": ("D12",),
    "D06": ("D08",),
    "D07": ("D08", "D13"),
    "D08": ("D05",),
    "D09": ("D11",),
    "D10": ("D14",),
    "D11": ("D13",),
    "D12": ("D16",),
    "D13": ("D17", "D13"),
    "D14": ("D15", "D21"),
    "D15": ("D01", "D02", "D03", "D19", "D20"),
}

# Rules that partition the 224 live subtopics across D00-D15 without double counting.
_SINGLE_CATALOG_TO_MATRIX = {
    "D01": "D15", "D02": "D15", "D03": "D15", "D04": "D00", "D05": "D08",
    "D06": "D01", "D07": "D02", "D09": "D03", "D10": "D04", "D11": "D09",
    "D12": "D05", "D14": "D10", "D15": "D14", "D16": "D12", "D17": "D13",
    "D18": "D00", "D19": "D15", "D20": "D15", "D21": "D14",
}
_SOCIAL_NAMES = ("political science", "economics", "sociology", "psychology", "anthropology")

XC_COMPETENCIES: tuple[dict[str, str], ...] = (
    {"id": "XC-01", "family": "Information literacy", "behaviour": "Find, evaluate, attribute and corroborate.", "lesson": "LANG-L3-01-02", "basis": "Source Evaluation lesson explicitly assesses source selection and attribution."},
    {"id": "XC-02", "family": "Critical reasoning", "behaviour": "Test assumptions, arguments and counterexamples.", "lesson": "LANG-L2-02-03", "basis": "Counterclaim and Rebuttal lesson explicitly assesses argument testing."},
    {"id": "XC-03", "family": "Quantitative reasoning", "behaviour": "Estimate, calculate, model and express uncertainty.", "lesson": "MATH-L4-03-01", "basis": "Probability Rules lesson addresses quantitative uncertainty; partial coverage pending review."},
    {"id": "XC-04", "family": "Scientific reasoning", "behaviour": "Form testable questions, measure and limit conclusions.", "lesson": "SCI-L4-05-02", "basis": "Controls, Bias and Experimental Design lesson explicitly assesses experimental reasoning."},
    {"id": "XC-05", "family": "Systems thinking", "behaviour": "Explain components, interfaces, dependencies and feedback.", "lesson": "SCI-L5-03-03", "basis": "Systems Biology and Evidence lesson addresses system-level feedback and evidence."},
    {"id": "XC-06", "family": "Technical production", "behaviour": "Design, build, test, debug and maintain.", "lesson": "PROG-L1-04-02", "basis": "Debugging from a Failure lesson assesses building, testing and diagnosing a defect; coverage is partial."},
    {"id": "XC-07", "family": "Research practice", "behaviour": "Question, method, evidence and limitations.", "lesson": "SCI-L5-04-03", "basis": "Research Design and Peer Review lesson explicitly assesses research design."},
    {"id": "XC-08", "family": "Communication", "behaviour": "Explain accurately to a named audience.", "lesson": "SCI-L5-06-03", "basis": "Reproducibility and Science Communication lesson addresses audience-facing explanation."},
    {"id": "XC-09", "family": "Creative production", "behaviour": "Generate and iterate against constraints.", "lesson": None, "gap": "No current academy lesson assesses an original creative artefact with a design rationale and iteration record. This is an explicit curriculum gap."},
    {"id": "XC-10", "family": "Ethical judgement", "behaviour": "Identify affected parties, rights and risks.", "lesson": "LANG-L5-03-03", "basis": "Interpreting Ethics lesson explicitly assesses ethical interpretation; coverage is partial."},
    {"id": "XC-11", "family": "Cultural competence", "behaviour": "Describe context without flattening difference.", "lesson": "LANG-L3-02-01", "basis": "Close Reading Across Cultures lesson explicitly addresses cross-cultural reading."},
    {"id": "XC-12", "family": "Self-regulated learning", "behaviour": "Plan, practise, retrieve, reflect and revise.", "lesson": "SCI-L4-06-06", "basis": "Formative Assessment and the Feedback Loop lesson explicitly addresses self-regulation and feedback."},
)

# Named in the archive or the pilot assessment/method records. Unknown IDs stay opaque.
LEGACY_NAMES: dict[str, str] = {
    "QAZ-001": "Number Sense",
    "QAZ-002": "Arithmetic",
    "QAZ-003": "Fractions",
    "QAZ-005": "Algebra",
    "QAZ-006": "Digital Literacy",
    "QAZ-008": "Programming Foundations",
    "QAZ-009": "Variables",
    "QAZ-010": "Control Flow",
    "QAZ-011": "Functions",
    "QAZ-012": "Phonological Awareness",
    "QAZ-014": "Vocabulary",
    "QAZ-016": "Reading Comprehension",
}
SIX_PILOT_IDS = ("QAZ-001", "QAZ-006", "QAZ-012", "QAZ-017", "QAZ-018", "QAZ-019")

CAPABILITY_LEVELS: dict[str, str] = {
    "C0": "Not evaluated",
    "C1": "Retrieval-supported",
    "C2": "Explanation-tested",
    "C3": "Application-tested",
    "C4": "Transfer-tested",
    "C5": "Research-capable in scope",
}


class KnowledgeError(ValueError):
    """Raised when a knowledge architecture projection cannot be built or validated."""


def validate_transition(source: str, destination: str) -> bool:
    """Return True when a node lifecycle transition is legal."""
    if source not in LIFECYCLE_TRANSITIONS:
        raise KnowledgeError(f"unknown lifecycle state: {source}")
    if destination not in NODE_LIFECYCLE:
        raise KnowledgeError(f"unknown lifecycle state: {destination}")
    return destination in LIFECYCLE_TRANSITIONS[source]


def validate_relationship(edge: dict[str, Any]) -> list[str]:
    errors: list[str] = []
    for key in ("from", "to", "type", "strength", "reason"):
        if not str(edge.get(key, "")).strip():
            errors.append(f"relationship missing required field: {key}")
    if edge.get("type") not in RELATIONSHIP_TYPES:
        errors.append(f"unknown relationship type: {edge.get('type')!r}")
    if edge.get("strength") not in EDGE_STRENGTHS:
        errors.append(f"unknown edge strength: {edge.get('strength')!r}")
    if edge.get("strength") == "hard" and len(str(edge.get("reason", "")).strip()) < 8:
        errors.append("hard edge requires a substantive reason")
    return errors


def matrix_domain_for_subtopic(catalog_domain_id: str, subtopic: dict[str, Any]) -> str:
    """Assign one live subtopic to exactly one matrix domain (total partition)."""
    name = str(subtopic.get("name", "")).lower()
    if catalog_domain_id == "D15" and subtopic.get("id") == "D15-03":
        return "D01"
    if catalog_domain_id == "D08":
        if "linguist" in name:
            return "D08"
        if any(term in name for term in _SOCIAL_NAMES):
            return "D07"
        return "D06"
    if catalog_domain_id == "D13":
        return "D13" if name == "global systems" else "D11"
    if catalog_domain_id in _SINGLE_CATALOG_TO_MATRIX:
        return _SINGLE_CATALOG_TO_MATRIX[catalog_domain_id]
    raise KnowledgeError(f"no matrix mapping for catalog domain {catalog_domain_id}")


def _track_to_matrix(track_id: str) -> str:
    return {"languages": "D08", "programming": "D03", "mathematics": "D01", "science": "D02"}[track_id]


def _lifecycle_for(status: str) -> str:
    return {"authored": "REVIEW", "reviewed": "ACTIVE", "revised": "ACTIVE", "candidate": "REVIEW"}.get(status, "DRAFT")


def _evidence_class_for_method(record: dict[str, Any]) -> str:
    text = f"{record.get('evidence', '')} {record.get('type', '')}".lower()
    if "traditional" in text or "cultural" in text:
        return "Traditional/cultural"
    if "evidence-informed" in text:
        return "Promising"
    return "Domain-specific"


def _xp_map(academy: Any, domain_map: Any) -> dict[str, dict[str, Any]]:
    lessons = list(academy.lessons())
    rows: dict[str, dict[str, Any]] = {}
    for item in XC_COMPETENCIES:
        lesson_id = item["lesson"]
        linked = lesson_id is not None
        if linked and lesson_id not in {lesson.id for lesson in lessons}:
            raise KnowledgeError(f"{item['id']} links to unknown lesson {lesson_id}")
        rows[item["id"]] = {
            "id": item["id"],
            "catalog": "competency",
            "family": item["family"],
            "behaviour": item["behaviour"],
            "lesson": lesson_id,
            "mapping_status": "linked" if linked else "gap",
            "basis": item.get("basis", ""),
            "gap_reason": item.get("gap", ""),
        }
    return rows


def build_knowledge_architecture(
    academy: Any,
    domain_map: Any,
    *,
    methods: Any | None = None,
    assessments: Any | None = None,
) -> dict[str, Any]:
    """Project the live academy into the QAZ ten-catalog planning architecture."""
    if methods is None:
        from .methods import load_methods
        methods = load_methods(academy)
    if assessments is None:
        from .assessments import load_assessments
        assessments = load_assessments(academy, domain_map)

    catalog_domains = {domain.id: domain for domain in domain_map.domains}
    all_lessons = list(academy.lessons())
    lesson_ids = {lesson.id for lesson in all_lessons}
    lesson_titles = {lesson.id: lesson.title for lesson in all_lessons}
    matrix_of_catalog = {domain_id: [] for domain_id in sorted(catalog_domains)}

    # 1. Coverage: partition all live subtopics across the 16 planning domains.
    coverage = {mid: {"full": 0, "partial": 0, "none": 0, "total": 0, "subtopics": []} for mid in sorted(MATRIX_DOMAINS)}
    for domain in domain_map.domains:
        for subtopic in domain.subtopics:
            mid = matrix_domain_for_subtopic(domain.id, subtopic.to_dict())
            if mid not in matrix_of_catalog.setdefault(domain.id, []):
                matrix_of_catalog[domain.id].append(mid)
            bucket = coverage[mid]
            bucket["total"] += 1
            bucket["subtopics"].append(subtopic.id)
            verdict = subtopic.coverage if subtopic.coverage in ("full", "partial", "none") else "none"
            bucket[verdict] += 1

    domain_records = []
    for mid, (name, scope) in MATRIX_DOMAINS.items():
        bucket = coverage[mid]
        mapped = bucket["full"] + bucket["partial"]
        domain_records.append({
            "id": mid,
            "name": name,
            "scope": scope,
            "status": "proposed-planning-taxonomy",
            "mapped_catalog_domains": list(MATRIX_TO_CATALOG[mid]),
            "assigned_catalog_domains": sorted(
                cid for cid, mids in matrix_of_catalog.items() if mid in mids
            ),
            "coverage": {k: bucket[k] for k in ("full", "partial", "none", "total")},
            "mapped_subtopics": mapped,
            "unmapped_subtopics": bucket["none"],
            "unmapped_subtopic_ids": sorted(
                subtopic.id
                for domain in domain_map.domains
                for subtopic in domain.subtopics
                if matrix_domain_for_subtopic(domain.id, subtopic.to_dict()) == mid and not subtopic.lessons
            ),
        })

    # 2. Knowledge and skill records: one node and one skill per lesson.
    knowledge_records: list[dict[str, Any]] = []
    skill_records: list[dict[str, Any]] = []
    for track in academy.tracks:
        matrix_id = _track_to_matrix(track.id)
        for module in track.modules:
            for lesson in module.lessons:
                citation = f"file:{lesson.deep}" if lesson.deep else ""
                knowledge_records.append({
                    "node_id": f"K-{lesson.id}",
                    "version": "1.0.0",
                    "title": lesson.title,
                    "node_type": "knowledge",
                    "domain_id": matrix_id,
                    "primary_catalog_domain": track.id,
                    "category": track.title,
                    "topic": module.title,
                    "definition": lesson.focus,
                    "lifecycle": _lifecycle_for(lesson.status),
                    "evidence_class": "Domain-specific",
                    "lesson": lesson.id,
                    "level": module.level,
                    "citation": citation,
                    "limitations": ["Authored candidate; not specialist-reviewed. A validator pass is not a review."],
                })
                skill_records.append({
                    "node_id": f"S-{lesson.id}",
                    "version": "1.0.0",
                    "title": lesson.title,
                    "node_type": "skill",
                    "domain_id": matrix_id,
                    "primary_catalog_domain": track.id,
                    "lesson": lesson.id,
                    "task": lesson.task,
                    "evidence": lesson.evidence,
                    "minutes": lesson.minutes,
                    "knowledge_node": f"K-{lesson.id}",
                    "mastery_targets": [
                        {"level": "M0", "criterion": "Locate the lesson and name the capability."},
                        {"level": "M1", "criterion": "Recognise the concept among distractors."},
                        {"level": "M2", "criterion": "Recall the definition or procedure without notes."},
                        {"level": "M3", "criterion": "Explain the mechanism, trade-off and failure."},
                        {"level": "M4", "criterion": f"Produce the named evidence: {lesson.evidence}"},
                    ],
                    "limitations": ["Targets, not awards. M4+ requires product, verification test, defence and mentor decision."],
                })

    # 3. Procedures: module labs and acceptance tasks, kept separate from knowledge.
    procedure_records = []
    for track in academy.tracks:
        for module in track.modules:
            procedure_records.append({
                "node_id": f"P-{module.id}",
                "version": "1.0.0",
                "title": f"{module.title} laboratory",
                "node_type": "procedure",
                "domain_id": _track_to_matrix(track.id),
                "category": track.title,
                "topic": module.title,
                "lab": module.lab,
                "acceptance": module.assessment,
                "status": "candidate",
                "lessons": [lesson.id for lesson in module.lessons],
                "limitations": ["Laboratory candidate; not specialist-reviewed."],
            })

    # 4. Competencies XC-01..XC-12.
    competencies = list(_xp_map(academy, domain_map).values())

    # 5. Methods and assessments retain their pilot records and provenance.
    method_records = []
    for raw in methods.to_dict()["records"]:
        record = dict(raw)
        record["catalog"] = "method"
        record["evidence_class"] = _evidence_class_for_method(record)
        method_records.append(record)
    assessment_records = []
    for raw in assessments.to_dict()["records"]:
        record = dict(raw)
        record["catalog"] = "assessment"
        record["evidence_class"] = "Domain-specific"
        assessment_records.append(record)

    # 6. Resources: every declared source with provenance and licence note.
    sources = academy.to_dict().get("sources", {})
    resource_records = []
    if isinstance(sources, dict):
        source_items = sources.items()
    else:
        source_items = ((str(item.get("id", index)), item) for index, item in enumerate(sources))
    for source_id, raw in source_items:
        record = dict(raw)
        resource_records.append({
            "source_id": source_id,
            "catalog": "resource",
            "title": record.get("title", source_id),
            "url": record.get("url", ""),
            "licence": record.get("licence", "not recorded"),
            "use": record.get("use", ""),
            "status": "accepted-for-curriculum-provenance",
        })

    # 7. Roadmaps: operator overlay plus one progression per academy track.
    operator_units = None
    try:
        from .operator import load_operator
        operator_units = load_operator()
    except Exception:  # pragma: no cover - optional during isolated unit fixtures
        operator_units = None
    roadmap_records = []
    if operator_units is not None:
        roadmap_records.append({
            "node_id": "ROADMAP-OPERATOR-26",
            "title": "QAZ 26-unit operator overlay",
            "type": "sequencing-overlay",
            "units": [unit.id for unit in operator_units.units],
            "hard_edges": sum(len(unit.hard_prereqs) for unit in operator_units.units),
            "soft_edges": sum(len(unit.soft_prereqs) for unit in operator_units.units),
            "status": "00-02 full; 03-25 scaffold",
        })
    for track in academy.tracks:
        roadmap_records.append({
            "node_id": f"ROADMAP-TRACK-{track.id.upper()}",
            "title": f"{track.title} track progression",
            "type": "track-progression",
            "modules": [module.id for module in track.modules],
            "lessons": [lesson.id for lesson in track.lessons()],
            "status": track.status,
        })

    # 8. Typed relationships. Prerequisite edges keep the catalog prerequisite reason.
    relationships: list[dict[str, Any]] = []
    for lesson in all_lessons:
        relationships.append({
            "from": f"K-{lesson.id}", "to": f"S-{lesson.id}", "type": "ENABLES",
            "strength": "soft", "reason": "knowledge element supports practice of the linked skill",
        })
        for prereq in lesson.prereqs:
            relationships.append({
                "from": prereq, "to": lesson.id, "type": "PREREQUISITE",
                "strength": "hard", "reason": "catalog prerequisite: the lesson requires this earlier lesson",
            })

    # 9. Legacy pilot nodes. Unknown identifiers stay opaque with no invented title.
    legacy_nodes = []
    for index in range(1, 20):
        node_id = f"QAZ-{index:03d}"
        title = LEGACY_NAMES.get(node_id)
        legacy_nodes.append({
            "node_id": node_id,
            "title": title,
            "status": "named-in-archive" if title else "opaque-unresolved",
            "spec_required": node_id in SIX_PILOT_IDS,
            "spec_status": (
                "named-spec-candidate" if title and node_id in SIX_PILOT_IDS
                else "unresolved-source-identifier" if node_id in SIX_PILOT_IDS
                else "historical-pilot-id"
            ),
            "note": (
                "Named pilot node; a versioned spec is still required."
                if title and node_id in SIX_PILOT_IDS
                else "Opaque identifier: no source title found. No title was invented."
                if not title
                else "Named in the Notion method/assessment pilot records."
            ),
        })

    # 10. Capability ledger: honest C0 baseline for each Matrix domain.
    capability_ledger = [
        {
            "domain_id": mid,
            "domain": name,
            "status": "C0",
            "label": CAPABILITY_LEVELS["C0"],
            "supported_tasks": [],
            "unsupported_tasks": ["all tasks in this domain: no evaluation recorded"],
            "model_version": "not-evaluated",
            "tool_access": "none recorded",
            "sources": [],
            "failure_modes": ["No evaluation exists; capability is unverified."],
            "confidence": None,
            "last_review": None,
            "next_verification": "Define a bounded task set and record results before assigning C1 or above.",
        }
        for mid, (name, _) in MATRIX_DOMAINS.items()
    ]

    catalogs = {
        "knowledge": {"count": len(knowledge_records), "records": knowledge_records},
        "skill": {"count": len(skill_records), "records": skill_records},
        "procedure": {"count": len(procedure_records), "records": procedure_records},
        "strategy": {
            "count": 0,
            "records": [],
            "note": "No standalone strategy nodes are authored or reviewed. This projection does not manufacture them.",
        },
        "competency": {"count": len(competencies), "records": competencies},
        "method": {"count": len(method_records), "records": method_records},
        "assessment": {"count": len(assessment_records), "records": assessment_records},
        "resource": {"count": len(resource_records), "records": resource_records},
        "roadmap": {"count": len(roadmap_records), "records": roadmap_records},
        "event_history": {
            "count": 0,
            "records": [],
            "note": "Append-only learner events live in the learner store (qaz/learner-events.jsonl, qaz/mastery-events.jsonl). No learner data is committed here.",
            "schema": {"event_types": ["lesson.completed", "lesson.mastered"], "append_only": True},
        },
    }

    payload = {
        "schema": SCHEMA,
        "matrix_version": MATRIX_VERSION,
        "catalog_version": academy.version,
        "note": "Executable projection of the QAZ 4.0 Knowledge and Mastery Matrix over the live academy. It adds a planning view; it does not replace the live D01-D21 catalog.",
        "catalogs": catalogs,
        "domains": domain_records,
        "relationships": relationships,
        "competencies": competencies,
        "legacy_nodes": legacy_nodes,
        "capability_ledger": capability_ledger,
        "mastery_policy": {
            "ladder": ["M0 Exposure", "M1 Recognition", "M2 Recall", "M3 Understanding", "M4 Application",
                       "M5 Transfer", "M6 Analysis", "M7 Synthesis", "M8 Creation", "M9 Research",
                       "M10 Teaching", "M11 Innovation"],
            "gate": "Clear task, prerequisites, observable criteria, rubric, evidence record, assessor, date, confidence, limitations and retention check where relevant.",
            "rule": "No multiple-choice score certifies integrated competence. A mastery claim needs a product, verification test, defence and mentor decision.",
            "learner_records_committed": 0,
        },
        "mappings": {
            "matrix_to_catalog": {mid: list(cids) for mid, cids in MATRIX_TO_CATALOG.items()},
            "catalog_to_matrix": {cid: sorted(mids) for cid, mids in matrix_of_catalog.items()},
            "extension": "D18 University & Advanced Specialization is assigned to D00 because the Matrix section 10 table omits it; documented rather than dropped.",
            "subtopic_partition": "Each live subtopic is assigned to exactly one Matrix domain; counts add to 224.",
        },
    }
    return payload


def validate_architecture(payload: dict[str, Any]) -> list[str]:
    errors: list[str] = []
    if payload.get("schema") != SCHEMA:
        errors.append(f"schema must be {SCHEMA!r}")
    catalogs = payload.get("catalogs", {})
    if tuple(catalogs.keys()) != CATALOG_NAMES:
        errors.append("catalogs must be exactly the ten named catalogs in order")
    for name in CATALOG_NAMES:
        entry = catalogs.get(name)
        if not isinstance(entry, dict):
            errors.append(f"catalog {name} is missing")
            continue
        records = entry.get("records", [])
        if entry.get("count") != len(records):
            errors.append(f"catalog {name}: count {entry.get('count')} != {len(records)} records")
    total = sum(int(domain.get("coverage", {}).get("total", 0)) for domain in payload.get("domains", []))
    if total != 224:
        errors.append(f"matrix domain coverage totals {total}, expected 224")
    if len(payload.get("domains", [])) != 16:
        errors.append("expected 16 matrix domains D00-D15")
    for edge in payload.get("relationships", []):
        for problem in validate_relationship(edge):
            errors.append(f"relationship {edge.get('from')}->{edge.get('to')}: {problem}")
    for comp in payload.get("competencies", []):
        if comp.get("mapping_status") not in ("linked", "gap"):
            errors.append(f"{comp.get('id')}: competency must be linked or an explicit gap")
        if comp["mapping_status"] == "linked" and not comp.get("lesson"):
            errors.append(f"{comp.get('id')}: linked competency has no lesson")
        if comp["mapping_status"] == "gap" and not comp.get("gap_reason"):
            errors.append(f"{comp.get('id')}: gap competency has no gap reason")
    for method in catalogs.get("method", {}).get("records", []):
        if method.get("evidence_class") not in EVIDENCE_CLASSES:
            errors.append(f"{method.get('id')}: evidence_class must be one of the five Bishop labels")
    ledger = payload.get("capability_ledger", [])
    if len(ledger) != 16:
        errors.append("capability ledger must have one record per Matrix domain")
    for record in ledger:
        if record.get("status") not in CAPABILITY_LEVELS:
            errors.append(f"{record.get('domain_id')}: capability status must be C0-C5")
        if record.get("status") not in ("C0", "C1") and record.get("label") in ("", None):
            errors.append(f"{record.get('domain_id')}: capability record needs a label")
    return errors


def format_knowledge_summary(payload: dict[str, Any]) -> str:
    catalogs = payload["catalogs"]
    domains = payload["domains"]
    mapped = sum(domain["mapped_subtopics"] for domain in domains)
    unmapped = sum(domain["unmapped_subtopics"] for domain in domains)
    competency_linked = sum(1 for item in payload["competencies"] if item["mapping_status"] == "linked")
    gap = sum(1 for item in payload["competencies"] if item["mapping_status"] == "gap")
    lines = [
        f"QAZ knowledge architecture — schema {payload['schema']} · matrix {payload['matrix_version']} · catalog {payload['catalog_version']}",
        "",
        "Ten catalogs:",
    ]
    for name in CATALOG_NAMES:
        lines.append(f"  {name:<13} {catalogs[name]['count']}")
    lines += [
        "",
        f"Matrix domains: {len(domains)} (D00-D15)",
        f"Live subtopic coverage across Matrix view: {mapped} mapped, {unmapped} none, {mapped + unmapped} total",
        f"XC competencies: {competency_linked} linked, {gap} explicit gap",
        f"Typed relationships: {len(payload['relationships'])} · legacy pilot IDs: {len(payload['legacy_nodes'])}",
        f"Capability ledger: {len(payload['capability_ledger'])} domains at C0 (not evaluated)",
        f"Learner mastery records committed: {payload['mastery_policy']['learner_records_committed']}",
    ]
    return "\n".join(lines)


def format_knowledge_domains(payload: dict[str, Any]) -> str:
    lines = ["Matrix domain coverage over the live 224-subtopic catalog:"]
    for domain in payload["domains"]:
        c = domain["coverage"]
        lines.append(
            f"{domain['id']}  {domain['name']} — {c['full']} full, {c['partial']} partial, "
            f"{c['none']} none, {c['total']} total · catalog links: {', '.join(domain['mapped_catalog_domains'])}"
        )
    return "\n".join(lines)


__all__ = [
    "CAPABILITY_LEVELS", "CATALOG_NAMES", "EDGE_STRENGTHS", "EVIDENCE_CLASSES",
    "KnowledgeError", "LIFECYCLE_TRANSITIONS", "MATRIX_DOMAINS", "MATRIX_TO_CATALOG",
    "NODE_LIFECYCLE", "RELATIONSHIP_TYPES", "SCHEMA", "XC_COMPETENCIES",
    "build_knowledge_architecture", "format_knowledge_domains", "format_knowledge_summary",
    "matrix_domain_for_subtopic", "validate_architecture", "validate_relationship",
    "validate_transition",
]
