"""Command-line interface for the QAZ Academy catalog."""

from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path
from typing import Any

from .catalog import CATALOG_PATH, format_stats, issues, load_catalog
from .assessments import (
    AssessmentError,
    format_assessments,
    load_assessments,
)
from .catalogs import CatalogError, format_catalogs, load_catalogs
from .domains import DomainMapError, format_domain_map, load_domains
from .docsgen import build_docs
from .knowledge import (
    KnowledgeError,
    build_knowledge_architecture,
    format_knowledge_domains,
    format_knowledge_summary,
    validate_architecture,
)
from .lesson_resources import LessonResources, load_lesson_resources
from .methods import MethodError, format_methods, load_methods
from .model import Academy, CurriculumError
from .operator import (
    OperatorError,
    format_operator,
    format_operator_unit,
    load_operator,
    operator_graph,
)
from .resume import ResumeError, build_resume, format_resume_markdown
from .sitegen import build as build_site
from .syllabus import format_syllabus, load_syllabus


def _academy(args: argparse.Namespace) -> Academy:
    return load_catalog(args.catalog)


def _resources(syllabus: Any) -> LessonResources | None:
    """The committed lesson map, or None when it has not been generated here."""
    try:
        return load_lesson_resources(syllabus)
    except FileNotFoundError:
        return None


def cmd_stats(args: argparse.Namespace) -> int:
    academy = _academy(args)
    print(format_stats(academy))
    return 0


def cmd_validate(args: argparse.Namespace) -> int:
    academy = _academy(args)
    found = issues(academy)
    errors = [issue for issue in found if issue.severity == "error"]
    warnings = [issue for issue in found if issue.severity == "warning"]
    for issue in found:
        print(issue)
    print(f"\n{len(errors)} error(s), {len(warnings)} warning(s)")
    return 1 if errors else 0


def cmd_catalogs(args: argparse.Namespace) -> int:
    catalogs = load_catalogs(_academy(args))
    if args.json:
        print(json.dumps(catalogs.to_dict(), indent=2, ensure_ascii=False))
        return 0
    print(format_catalogs(catalogs))
    return 0


def cmd_domains(args: argparse.Namespace) -> int:
    academy = _academy(args)
    domain_map = load_domains(academy)
    stats = domain_map.stats()
    if args.check:
        print(
            f"domain map OK — {stats['domains']} domains, "
            f"{stats['subtopics']} subtopics, {stats['mapped']} mapped "
            f"({stats['coverage']['full']} full, {stats['coverage']['partial']} partial), "
            f"{stats['unmapped']} none, 0 error(s)"
        )
        return 0
    if args.json:
        print(json.dumps(domain_map.to_dict(), indent=2, ensure_ascii=False))
        return 0
    print(format_domain_map(domain_map, subtopics=args.subtopics))
    return 0


def cmd_methods(args: argparse.Namespace) -> int:
    academy = _academy(args)
    catalog = load_methods(academy)
    stats = catalog.stats()
    if args.check:
        print(
            f"method catalog OK — {stats['records']} records, "
            f"{stats['mapped']} mapped, {stats['unmapped']} unmapped, "
            f"{stats['lessons_used']} lesson(s) cited, 0 error(s)"
        )
        return 0
    if args.json:
        print(json.dumps(catalog.to_dict(), indent=2, ensure_ascii=False))
        return 0
    print(format_methods(catalog))
    return 0


def cmd_assessments(args: argparse.Namespace) -> int:
    academy = _academy(args)
    domain_map = load_domains(academy)
    catalog = load_assessments(academy, domain_map)
    stats = catalog.stats()
    if args.check:
        print(
            f"assessment design catalog OK — {stats['records']} records, "
            f"{stats['mapped']} mapped, {stats['unmapped']} unmapped, "
            f"{stats['lesson_links']} lesson link(s), "
            f"{stats['domain_links']} domain link(s); "
            "learner results not stored; 0 error(s)"
        )
        return 0
    if args.json:
        print(json.dumps(catalog.to_dict(), indent=2, ensure_ascii=False))
        return 0
    print(format_assessments(catalog))
    return 0


def cmd_search(args: argparse.Namespace) -> int:
    academy = _academy(args)
    results = academy.search(args.query, track=args.track, level=args.level)
    if not results:
        print("no matches")
        return 1
    for result in results[: args.limit]:
        print(f"{result['id']}  [{result['level']}]  {result['title']}")
        print(f"    {result['track_title']} · {result['module_title']}")
        print(f"    {result['focus']}")
    if len(results) > args.limit:
        print(f"\n... {len(results) - args.limit} more; raise --limit to see them")
    return 0


def cmd_show(args: argparse.Namespace) -> int:
    academy = _academy(args)
    try:
        lesson = academy.lesson_map()[args.lesson]
        module = academy.module_for(args.lesson)
        track = academy.track_for(args.lesson)
    except KeyError:
        print(f"unknown lesson: {args.lesson}", file=sys.stderr)
        return 2
    print(f"{lesson.id} — {lesson.title}")
    print(f"{track.title} · {module.level} · {module.title} · {lesson.minutes} minutes · {lesson.status}")
    print()
    print(f"WHAT   {lesson.focus}")
    print(f"DO     {lesson.task}")
    print(f"PROVE  {lesson.evidence}")
    print()
    print("PREREQUISITES")
    if lesson.prereqs:
        for prereq in lesson.prereqs:
            parent = academy.lesson_map().get(prereq)
            print(f"  {prereq}  {parent.title if parent else '(missing)'}")
    else:
        print("  entry point")
    print()
    print("MODULE LAB")
    print(f"  {module.lab}")
    print("ACCEPTANCE")
    print(f"  {module.assessment}")
    if lesson.code:
        print("\nCODE\n" + lesson.code)
    if lesson.deep_markdown and args.full:
        print("\nFULL PACK\n")
        print(lesson.deep_markdown)
    elif lesson.deep_markdown:
        print(f"\nFull pack available at: {lesson.deep} (use --full)")
    return 0


def cmd_syllabus(args: argparse.Namespace) -> int:
    syllabus = load_syllabus()
    resources = _resources(syllabus)
    if args.unit:
        try:
            unit = next(item for item in syllabus.units if item.id == args.unit)
        except StopIteration:
            print(f"unknown unit: {args.unit}", file=sys.stderr)
            return 2
        print(f"{unit.id} — {unit.title}")
        print(f"{unit.track_title} · {unit.level} · {len(unit.lessons)} lessons")
        print(f"\nBIG IDEA\n  {unit.big_idea}")
        print("\nOBJECTIVES")
        for objective in unit.objectives:
            print(f"  - {objective}")
        print("\nPACKAGE SURFACES")
        for target in unit.package_targets:
            print(f"  - {target}")
        print("\nLESSONS")
        for lesson in unit.lessons:
            row = resources.for_lesson(lesson.id) if resources else None
            citation = resources.emitted_citation(lesson) if resources else lesson.citation
            print(f"  {lesson.id}  {lesson.title}  ({lesson.minutes} min)")
            print(f"      objective  {lesson.objective}")
            print(f"      package    {lesson.package}")
            print(f"      citation   {citation}")
            if resources:
                if row is not None and row.resource:
                    print(f"      pack       {lesson.citation}")
                    detail = f" ({', '.join(row.matched)})" if row.matched else ""
                    print(f"      basis      {row.basis}{detail}")
                else:
                    print(f"      basis      unmapped")
                    if row is not None and row.reason:
                        print(f"                 {row.reason}")
        return 0
    if args.json:
        print(json.dumps(syllabus.to_dict(), indent=2, ensure_ascii=False))
        return 0
    print(format_syllabus(syllabus))
    if resources is not None:
        print()
        print(resources.describe())
    return 0


def cmd_build(args: argparse.Namespace) -> int:
    academy = _academy(args)
    site = build_site(academy, args.site)
    docs = build_docs(academy, args.docs)
    print(f"site: {site}")
    print(f"docs: {len(docs)} files in {Path(args.docs) if args.docs else 'default'}")
    return 0


def cmd_operator(args: argparse.Namespace) -> int:
    curriculum = load_operator()
    if args.check:
        graph = operator_graph(curriculum)
        full = sum(1 for unit in curriculum.units if unit.status == "full")
        print(
            f"operator curriculum OK — {len(curriculum.units)} units, {full} full 13-part, "
            f"{len(curriculum.units) - full} scaffolds, {len(graph['edges'])} typed edges, 0 error(s)"
        )
        return 0
    if args.unit:
        print(format_operator_unit(curriculum, args.unit, full=args.full))
        return 0
    if args.json:
        payload = curriculum.to_dict()
        payload["graph"] = operator_graph(curriculum)
        print(json.dumps(payload, indent=2, ensure_ascii=False))
        return 0
    print(format_operator(curriculum))
    return 0


def cmd_knowledge(args: argparse.Namespace) -> int:
    academy = _academy(args)
    domain_map = load_domains(academy)
    payload = build_knowledge_architecture(academy, domain_map)
    errors = validate_architecture(payload)
    if args.check:
        if errors:
            for problem in errors:
                print(f"[error] {problem}")
        print(format_knowledge_summary(payload))
        print(f"\n{len(errors)} error(s)")
        return 1 if errors else 0
    if args.json:
        print(json.dumps(payload, indent=2, ensure_ascii=False))
        return 0
    if args.domains:
        print(format_knowledge_domains(payload))
        return 0
    print(format_knowledge_summary(payload))
    return 0


def cmd_resume(args: argparse.Namespace) -> int:
    academy = _academy(args)
    state_path = Path(args.state)
    try:
        state = json.loads(state_path.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as exc:
        raise ResumeError(f"cannot read learner state: {exc}") from exc
    resume = build_resume(academy, state)
    if args.format == "json":
        text = json.dumps(resume, indent=2, ensure_ascii=False) + "\n"
    else:
        text = format_resume_markdown(resume)
    if args.output:
        destination = Path(args.output)
        destination.parent.mkdir(parents=True, exist_ok=True)
        destination.write_text(text, encoding="utf-8")
        print(destination)
    else:
        print(text, end="")
    return 0


def cmd_export(args: argparse.Namespace) -> int:
    academy = _academy(args)
    destination = Path(args.output)
    destination.parent.mkdir(parents=True, exist_ok=True)
    if args.format == "json":
        destination.write_text(
            json.dumps(academy.to_dict(), indent=2, ensure_ascii=False) + "\n", encoding="utf-8"
        )
    else:
        lines = [f"# {academy.title} {academy.version}", "", academy.description, ""]
        for track in academy.tracks:
            lines += [f"## {track.title}", "", track.description, ""]
            for module in track.modules:
                lines += [f"### {module.id} — {module.title}", "", module.big_idea, ""]
                for lesson in module.lessons:
                    lines += [f"- **{lesson.id} — {lesson.title}** ({lesson.minutes} min)", f"  - {lesson.focus}"]
        destination.write_text("\n".join(lines).rstrip() + "\n", encoding="utf-8")
    print(destination)
    return 0


def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(
        prog="qaz-academy",
        description="QAZ Academy v5 catalog: validate, search, inspect, export and build.",
    )
    parser.add_argument("--catalog", type=Path, default=CATALOG_PATH, help="alternate academy.json")
    sub = parser.add_subparsers(dest="command", required=True)

    stats = sub.add_parser("stats", help="show release totals")
    stats.set_defaults(func=cmd_stats)

    validate = sub.add_parser("validate", help="validate prerequisite graph and lesson specifications")
    validate.set_defaults(func=cmd_validate)

    catalogs = sub.add_parser(
        "catalogs", help="emit the four ID-joined catalogs and their typed edges"
    )
    catalogs.add_argument("--json", action="store_true", help="print the whole projection as JSON")
    catalogs.set_defaults(func=cmd_catalogs)

    domains = sub.add_parser(
        "domains", help="show the 21-domain/224-subtopic map and its coverage"
    )
    domains.add_argument("--json", action="store_true", help="print the whole map as JSON")
    domains.add_argument(
        "--subtopics", action="store_true", help="print every subtopic and its lesson links"
    )
    domains.add_argument("--check", action="store_true", help="validate the map and print a summary")
    domains.set_defaults(func=cmd_domains)

    methods = sub.add_parser(
        "methods", help="show the method records and their evidence status"
    )
    methods.add_argument("--json", action="store_true", help="print the records as JSON")
    methods.add_argument("--check", action="store_true", help="validate the records and print a summary")
    methods.set_defaults(func=cmd_methods)

    assessments = sub.add_parser(
        "assessments", help="show assessment designs and their mapping coverage"
    )
    assessments.add_argument("--json", action="store_true", help="print the records as JSON")
    assessments.add_argument("--check", action="store_true", help="validate the records and print a summary")
    assessments.set_defaults(func=cmd_assessments)

    search = sub.add_parser("search", help="search titles, focus, tasks and engine tags")
    search.add_argument("query")
    search.add_argument("--track", choices=["languages", "programming", "mathematics", "science"])
    search.add_argument("--level", choices=["L0", "L1", "L2", "L3", "L4", "L5"])
    search.add_argument("--limit", type=int, default=12)
    search.set_defaults(func=cmd_search)

    show = sub.add_parser("show", help="show one lesson specification and its prerequisites")
    show.add_argument("lesson")
    show.add_argument("--full", action="store_true", help="print the embedded full QAZ lesson pack")
    show.set_defaults(func=cmd_show)

    syllabus = sub.add_parser(
        "syllabus", help="show the teaching syllabus built on the catalog"
    )
    syllabus.add_argument("--unit", help="show one unit with its lessons and citations")
    syllabus.add_argument("--json", action="store_true", help="print the whole syllabus as JSON")
    syllabus.set_defaults(func=cmd_syllabus)

    build = sub.add_parser("build", help="generate the offline explorer and catalog docs")
    build.add_argument("--site", type=Path, default=None)
    build.add_argument("--docs", type=Path, default=None)
    build.set_defaults(func=cmd_build)

    export = sub.add_parser("export", help="export the catalog as JSON or Markdown")
    export.add_argument("output")
    export.add_argument("--format", choices=["json", "markdown"], default="json")
    export.set_defaults(func=cmd_export)

    operator = sub.add_parser(
        "operator", help="show the 26-unit QAZ operator curriculum QAZ-U00 to QAZ-U25"
    )
    operator.add_argument("--json", action="store_true", help="print units and graph as JSON")
    operator.add_argument("--check", action="store_true", help="validate units and graph")
    operator.add_argument("--unit", help="show one unit, for example QAZ-U02")
    operator.add_argument("--full", action="store_true", help="with --unit, include the full page")
    operator.set_defaults(func=cmd_operator)

    knowledge = sub.add_parser(
        "knowledge", help="project the ten-catalog QAZ 4.0 knowledge architecture"
    )
    knowledge.add_argument("--json", action="store_true", help="print the architecture as JSON")
    knowledge.add_argument("--domains", action="store_true", help="print D00-D15 coverage")
    knowledge.add_argument("--check", action="store_true", help="validate and print a summary")
    knowledge.set_defaults(func=cmd_knowledge)

    resume = sub.add_parser(
        "resume", help="export an evidence-backed learning resume from learner state JSON"
    )
    resume.add_argument("state", help="path to learner state JSON with completed and mastery lists")
    resume.add_argument("--format", choices=["json", "markdown"], default="markdown")
    resume.add_argument("--output", help="write the resume to this path")
    resume.set_defaults(func=cmd_resume)
    return parser


def main(argv: list[str] | None = None) -> int:
    parser = build_parser()
    args = parser.parse_args(argv)
    try:
        return int(args.func(args))
    except (
        AssessmentError,
        CatalogError,
        CurriculumError,
        DomainMapError,
        KnowledgeError,
        MethodError,
        OperatorError,
        ResumeError,
    ) as exc:
        print(f"qaz-academy: {exc}", file=sys.stderr)
        issues = getattr(exc, "issues", None)
        if issues:
            for problem in issues[:20]:
                print(f"  - {problem}", file=sys.stderr)
        return 2


if __name__ == "__main__":
    raise SystemExit(main())
