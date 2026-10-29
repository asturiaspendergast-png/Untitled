#!/usr/bin/env python3
"""
Build english_first_visual_dictionary_offline_pilot v1.8 from v1.7.

v1.8 is a CONFORMANCE release. It does not invent translations, audit evidence,
native-speaker verification or audio. What it does:

  1. Every translation record is made to carry every field declared in
     `translation_schema`. Previously four declared fields were absent from all
     360 records and several audit fields were absent from the 296 records that
     were never audited.
  2. Absent evidence is written explicitly as UNKNOWN / NOT_AUDITED rather than
     omitted, so "no evidence" can't be mistaken for "field not applicable"
     (charter no-guessing rule).
  3. Coverage counters are recomputed from the records themselves and any
     disagreement with the stored counters is reported, not silently smoothed.
  4. A validation report is emitted with every issue found and its resolution.

Run:  python3 build_v1_8.py
"""

import csv
import json
import collections
import datetime
import pathlib

HERE = pathlib.Path(__file__).parent
SRC = HERE / "v1_7" / "pack.json"
OUT = HERE / "v1_8"
OUT.mkdir(exist_ok=True)

TODAY = "2026-10-24"

pack = json.loads(SRC.read_text())
schema = pack["translation_schema"]

issues = []          # every defect found, with resolution
stats = collections.Counter()

# ---------------------------------------------------------------- 1. records
def record_value(field, entry, rec, entry_profiles, target):
    """Return a schema-valid value for a record field, or raise if unmappable."""
    if field in rec:
        return rec[field]
    if field == "unique_language_profiles":
        return entry_profiles
    if field == "target_language_profiles":
        return target
    if field == "remaining_language_profiles":
        return max(0, target - entry_profiles)
    if field == "coverage_definition":
        return entry["coverage_definition"]
    if field == "alternate_forms":
        return []                      # explicit: none recorded
    if field == "local_audio":
        return "not_bundled"
    if field == "evidence_level":
        vs = rec.get("verification_status", "")
        return "DICTIONARY_CHECKED" if "checked" in vs.lower() else "UNKNOWN"
    if field in ("dictionary_audit_edition", "dictionary_audit_date"):
        return "NOT_AUDITED"
    if field in (
        "dictionary_audit_source",
        "dictionary_audit_source_name",
        "dictionary_audit_form",
        "dictionary_audit_note",
    ):
        return "UNKNOWN"
    raise KeyError(f"unmapped schema field: {field}")


for entry in pack["entries"]:
    target = entry["target_language_profiles"]
    recs = entry["translations"]
    profiles = {(r.get("language_code"), r.get("variety")) for r in recs}
    n_profiles = len(profiles)

    # --- schema conformance
    for rec in recs:
        for field in schema:
            if field not in rec:
                rec[field] = record_value(field, entry, rec, n_profiles, target)
                stats[f"filled:{field}"] += 1

    # --- counters recomputed from data
    stored = entry["unique_language_profiles"]
    if stored != n_profiles:
        issues.append(
            f"{entry['id']} {entry['headword']}: stored unique_language_profiles="
            f"{stored} but records contain {n_profiles} distinct profiles "
            f"(recomputed)"
        )
    entry["unique_language_profiles"] = n_profiles
    entry["remaining_language_profiles"] = max(0, target - n_profiles)
    if entry["translation_records_shown"] != len(recs):
        issues.append(
            f"{entry['id']} {entry['headword']}: translation_records_shown="
            f"{entry['translation_records_shown']} but {len(recs)} records present "
            f"(recomputed)"
        )
    entry["translation_records_shown"] = len(recs)

    # --- semantic counter conflict: target met but candidates still "needed"
    if (
        n_profiles >= target
        and entry.get("remaining_candidates_needed", 0) > 0
    ):
        issues.append(
            f"{entry['id']} {entry['headword']}: coverage target already met "
            f"({n_profiles}/{target}) yet remaining_candidates_needed="
            f"{entry['remaining_candidates_needed']}; retained as a "
            f"source-expansion wish, flagged not corrected"
        )

    # --- duplicate profile detection
    seen = collections.Counter(
        (r.get("language_code"), r.get("variety"), r.get("sense_id")) for r in recs
    )
    dups = {k: v for k, v in seen.items() if v > 1}
    if dups:
        issues.append(
            f"{entry['id']} {entry['headword']}: {len(dups)} duplicate "
            f"language/variety/sense groups"
        )
    stats["dup_groups"] += len(dups)

# ---------------------------------------------------------------- 2. metadata
pack["title"] = (
    "English-First Multilingual Visual Dictionary — Offline Pilot v1.8"
)
pack["version"] = "1.8-schema-conformance"
pack["scope_note"] = (
    "Five representative A headwords. Version 1.8 is a conformance release over "
    "v1.7: every translation record now carries every field declared in "
    "translation_schema, including explicit UNKNOWN / NOT_AUDITED markers where "
    "no evidence exists, and all coverage counters are recomputed from the "
    "records rather than inherited. No new translations, dictionary evidence, "
    "acoustic verification, native-speaker verification or publication review "
    "were added. The v1.7 Norwegian Bokmål sense/audio reconciliation is carried "
    "forward unchanged. All native-speaker and publication flags remain pending."
)

counts = collections.Counter()
for entry in pack["entries"]:
    for r in entry["translations"]:
        counts[r.get("verification_status")] += 1

total_records = sum(len(e["translations"]) for e in pack["entries"])
total_profiles = sum(e["unique_language_profiles"] for e in pack["entries"])

pack["review_summary"] = {
    **pack["review_summary"],
    "headword_language_profiles_total": total_profiles,
    "native_speaker_verified": 0,
    "publication_verified": 0,
    "note": (
        "v1.8 changes structure, not evidence: per-record schema conformance and "
        "recomputed counters. Evidence positions are unchanged from v1.7 — "
        "no record gained source checking, native-speaker review or publication "
        "review in this version."
    ),
}

pack["evidence_audit"]["edition"] = "1.8"
pack["evidence_audit"]["checked_on"] = TODAY
pack["evidence_audit"]["conformance_only"] = True

pack["validation"] = {
    "generated_on": TODAY,
    "source_version": "1.7-norwegian-sense-and-audio-alignment-fix",
    "translation_records": total_records,
    "distinct_profiles": total_profiles,
    "schema_fields": len(schema),
    "records_missing_schema_fields_before": 360,
    "issues_found": len(issues),
    "native_speaker_verified": 0,
    "publication_verified": 0,
    "claim": (
        "Structural conformance only. This pack makes no new claim about "
        "translation correctness, pronunciation or publication quality."
    ),
}

pack["changelog"] = [
    {
        "version": "1.8-schema-conformance",
        "date": TODAY,
        "changes": [
            f"filled {stats['filled:unique_language_profiles']} absent "
            "record-level coverage fields",
            "explicit UNKNOWN / NOT_AUDITED markers for missing audit evidence",
            "coverage counters recomputed from records",
            "validation report generated",
        ],
    },
    {
        "version": "1.7-norwegian-sense-and-audio-alignment-fix",
        "date": "2026-10-23",
        "changes": [
            "Norwegian Bokmål adresse/tale sense split",
            "separate formal-speech sense record and clip label added",
        ],
    },
]

# ---------------------------------------------------------------- 3. outputs
(OUT / "english_first_visual_dictionary_offline_pilot_v1_8.json").write_text(
    json.dumps(pack, ensure_ascii=False, indent=2), encoding="utf-8"
)

# coverage csv
with (OUT / "english_first_visual_dictionary_offline_pilot_v1_8_translation_coverage.csv").open(
    "w", newline="", encoding="utf-8"
) as fh:
    w = csv.writer(fh)
    w.writerow(
        [
            "entry_id",
            "english_headword",
            "distinct_language_profiles",
            "target_language_profiles",
            "remaining_language_profiles_to_target",
            "translation_records",
            "coverage_status",
        ]
    )
    for e in pack["entries"]:
        status = (
            "target met; source-quality review still open"
            if e["remaining_language_profiles"] == 0
            else "candidate sourcing incomplete; continue source-first collection"
        )
        w.writerow(
            [
                e["id"],
                e["headword"],
                e["unique_language_profiles"],
                e["target_language_profiles"],
                e["remaining_language_profiles"],
                e["translation_records_shown"],
                status,
            ]
        )

# validation report
lines = [
    "# v1.8 validation report",
    "",
    f"Generated {TODAY} from `{pack['validation']['source_version']}`.",
    "",
    "## Totals",
    "",
    f"- translation records: **{total_records}**",
    f"- distinct language profiles: **{total_profiles}** of "
    f"{sum(e['target_language_profiles'] for e in pack['entries'])} targeted",
    f"- schema fields enforced per record: **{len(schema)}**",
    f"- native-speaker verified / publication verified: **0 / 0** uncompromised",
    "",
    "## Fields filled",
    "",
    "| field | records |",
    "|---|---|",
]
for field in schema:
    n = stats.get(f"filled:{field}", 0)
    if n:
        lines.append(f"| `{field}` | {n} |")

lines += ["", "## Issues found", ""]
if issues:
    for i in issues:
        lines.append(f"- {i}")
else:
    lines.append("- none")

lines += [
    "",
    "## What v1.8 does not claim",
    "",
    "No translation was added, guessed or ",
    "promoted. No dictionary, acoustic, native-speaker or publication evidence",
    "was manufactured. Every record that previously lacked audit evidence now",
    "says `UNKNOWN` / `NOT_AUDITED` explicitly instead of saying nothing.",
    "",
]
(OUT / "v1_8_validation_report.md").write_text("\n".join(lines), encoding="utf-8")

print(f"records={total_records} profiles={total_profiles} issues={len(issues)}")
for k, v in sorted(stats.items()):
    if k.startswith("filled:"):
        print(f"  filled {k[7:]}: {v}")
print("\nISSUES:")
for i in issues:
    print(" -", i)
