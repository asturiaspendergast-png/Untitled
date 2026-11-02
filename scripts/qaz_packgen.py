"""Generate complete QAZ-standard lesson packs.

The 31 hand-authored packs remain untouched. This module fills the rest of the
catalog so every lesson has the same 13-section teaching shape: identity, what,
why, how, a worked example, terminology, laboratory, assignment, acceptance,
troubleshooting, mentor log, bibliography and archive.  The generated prose is
grounded in the module laboratory, the lesson specification and the source
registry rather than in generic filler.
"""

from __future__ import annotations

import re
from pathlib import Path
from typing import Any

SECTION_NUMBERS = tuple(range(1, 14))

TRACK_RATIONALE = {
    "languages": (
        "Language is a practised art: the learner has to hear or read a model, "
        "produce a version, compare it with the model, and revise. Knowing the "
        "name of a device is not the same as being able to use it under pressure."
    ),
    "programming": (
        "Programming is an engineering discipline: a claim about behaviour is "
        "only credible when the code runs, the failure is reproduced and the fix "
        "is verified. Reading an example is preparation, not evidence."
    ),
    "mathematics": (
        "Mathematics is a chain of justified inference. A correct answer without "
        "a check is fragile; a method without a reason is memorisation. Every "
        "lesson therefore asks for a representation, a computation and a defence."
    ),
    "science": (
        "Science is a disciplined conversation between a model and the world. "
        "Observations are theory-laden, measurements carry uncertainty and a "
        "single result is not a consensus. The learner records the conditions, "
        "not only the conclusion."
    ),
}

TRACK_ARTIFACT = {
    "languages": "an annotated text, draft, recording or language-art card",
    "programming": "runnable source, a transcript, test output and a short design note",
    "mathematics": "a written solution, diagram or computation with a check",
    "science": "a lab notebook, data table, diagram and a bounded claim",
}

TRACK_TRANSFER = {
    "languages": "The next lesson assumes you can already hear, read or produce the move without a model in front of you.",
    "programming": "The next lesson assumes you can already predict and verify the behaviour without copying a worked example.",
    "mathematics": "The next lesson assumes you can already choose the representation and defend the check without being prompted.",
    "science": "The next lesson assumes you can already record the conditions and separate observation from explanation.",
}

TRACK_METHOD = {
    "languages": "The method is a loop: hear or read a model, annotate the specific feature, imitate it in a short attempt, change one variable, then revise against the effect on a real reader or listener.",
    "programming": "The method is a loop: predict, run, compare, break one assumption, diagnose the first divergence, repair, and rerun from a clean state.",
    "mathematics": "The method is a loop: represent, compute, check by substitution or estimation, then explain why the method is valid in this domain.",
    "science": "The method is a loop: observe, model, measure, compare with prediction, bound the uncertainty, and state what would count as disconfirming evidence.",
}

TRACK_EXTENSION = {
    "languages": "Repeat the task for a different audience or register, and name which choice had to change.",
    "programming": "Repeat the task with one changed input, runtime or failure mode, and keep the test that proves the difference.",
    "mathematics": "Repeat the task with one changed parameter or representation, and show that the check still holds.",
    "science": "Repeat the task with one changed variable or control, and state whether the claim survives.",
}

TRACK_TROUBLE = {
    "languages": [
        ("The response feels vague", "Name the exact word, sentence or delivery choice that carries the effect; replace the adjective with evidence."),
        ("You can recognise the device but cannot produce it", "Imitate a short model sentence, then change one variable. Recognition without production is only M1."),
        ("The revision is only proofreading", "Revise structure first: move, cut or reorder a whole paragraph or section before editing words."),
    ],
    "programming": [
        ("The program does not run", "Read the first error, reproduce it in the smallest file, and check the exact interpreter or compiler version."),
        ("The output is plausible but wrong", "Write the expected state before each step. Find the first divergence rather than guessing at the end."),
        ("It works on your machine only", "Record the runtime, dependency versions and command. Reproduce from a clean temporary directory."),
    ],
    "mathematics": [
        ("The answer looks right but does not check", "Substitute it into the original statement, not the simplified one, and keep the units."),
        ("The method is unclear", "Draw the representation and name the rule before computing; a diagram is often the shortest proof."),
        ("A special case breaks the rule", "State the domain and the excluded values; a formula is a claim with conditions."),
    ],
    "science": [
        ("The result is too neat", "Look for selection, rounding or a missing control. Repeating a measurement is not the same as replication."),
        ("The model explains everything", "State one observation it would forbid. A model that cannot fail is not yet a scientific model."),
        ("The units do not match", "Carry units through every line; convert before calculating and report the uncertainty."),
    ],
}

# Terms used across several tracks. Specific tags not listed here are still
# placed in the terminology table as "define in your own words" prompts.
TERMS: dict[str, str] = {
    "observation": "a record of what was seen, heard, measured or read, separated from the interpretation placed on it",
    "inference": "a conclusion drawn from evidence rather than stated directly",
    "evidence": "a product or observation that can be checked by another person",
    "analysis": "breaking a whole into parts and explaining how the parts produce the effect",
    "argument": "a claim supported by reasons and evidence, with a response to objection",
    "claim": "a statement that can be contested and must be supported",
    "counterclaim": "the strongest opposing case, stated fairly before it is answered",
    "synthesis": "a new claim built from the relationship among sources, not a sequence of summaries",
    "citation": "the information a reader needs to locate the source of a claim",
    "paraphrase": "restating a source's meaning in a new structure and new words",
    "register": "the formality, social distance and stance of a text or utterance",
    "rhetoric": "the study of how language persuades or moves a particular audience",
    "audience": "the reader or listener whose knowledge, expectations and resistance shape the text",
    "purpose": "the change the writer or speaker intends to produce",
    "context": "the situation, history and audience assumptions that make a text intelligible",
    "thesis": "the central contestable claim a text undertakes to support",
    "cohesion": "the links that let a reader follow how sentences and paragraphs relate",
    "transition": "a word or phrase that signals the relationship between ideas",
    "topic-sentence": "a sentence that states the promise a paragraph will keep",
    "syntax": "the arrangement of words and phrases into grammatical structure",
    "semantics": "the study of literal meaning and truth conditions",
    "pragmatics": "the study of meaning in context, including implication and speech acts",
    "phoneme": "the smallest contrastive sound unit in a language",
    "phonetics": "the description of speech sounds as physical events",
    "phonology": "the study of how a language organises sounds into contrastive categories",
    "morphology": "the study of word structure and meaningful parts",
    "prosody": "pace, stress, pitch and phrasing in speech or reading",
    "fluency": "accurate, phrased reading or speaking that leaves attention free for meaning",
    "comprehension": "building a coherent model of a text's meaning",
    "inference-reading": "a conclusion that points back to specific words in a text",
    "revision": "a change to structure, claim or evidence, not only to surface correctness",
    "style": "the cumulative effect of a writer's choices at sentence and paragraph level",
    "voice": "the implied presence and stance of a writer or speaker",
    "translation": "producing a target text that preserves a defensible set of source effects",
    "equivalence": "a justified correspondence between source and target effects, never a word-for-word default",
    "interpretation": "oral translation, usually in real time or after a spoken chunk",
    "annotation": "a note attached to a specific word, line or feature explaining its function",
    "corpus": "a structured collection of texts used for linguistic query and comparison",
    "algorithm": "a finite, ordered procedure that transforms an input into an output",
    "abstraction": "a simplified representation that keeps what matters for a task and hides the rest",
    "decomposition": "breaking a problem into smaller parts with explicit interfaces",
    "pattern": "a repeated structure that can be named and reused",
    "variable": "a named location holding a value that may change",
    "type": "a set of values and the operations permitted on them",
    "function": "a reusable rule mapping inputs to outputs, with a scope and a contract",
    "loop": "a control structure that repeats a block while a condition holds or over a sequence",
    "condition": "a boolean expression that selects between paths",
    "test": "a check that compares actual behaviour with a specified expectation",
    "assertion": "a statement in code or prose that must be true at that point",
    "exception": "a signal that normal control flow cannot continue",
    "debugging": "locating the first divergence between expected and actual state",
    "trace": "a step-by-step record of state during execution",
    "complexity": "how time or space grows with input size",
    "invariant": "a property that must remain true before and after an operation",
    "interface": "a contract describing inputs, outputs, errors and permissions",
    "api": "an interface through which one component requests work from another",
    "protocol": "an agreed format and sequence for communication",
    "authentication": "proving an identity claim",
    "authorization": "deciding what an authenticated principal may do",
    "encryption": "transforming data so that only authorised parties can recover it",
    "hash": "a deterministic digest used for integrity, not by itself for confidentiality",
    "threat-model": "a structured account of assets, actors, trust boundaries and failure modes",
    "validation": "checking that input or output satisfies a stated contract",
    "listening": "the active process of discriminating sounds, holding them in working memory and connecting them to meaning",
    "python": "a programming language and runtime used in this track; record the exact version because behaviour and libraries change",
    "types": "categories of values with a defined set of permitted operations",
    "physics": "the study of matter, motion, energy, fields and their interactions",
    "forces": "interactions that change, or tend to change, an object's motion",
    "chemistry": "the study of substances, their composition, structure and transformations",
    "biology": "the study of living systems, from molecules and cells to populations and ecosystems",
    "earth": "the study of the planet's materials, surface processes, atmosphere and history",
    "astronomy": "the study of celestial objects, radiation and the structure of the universe",
    "energy-physics": "a conserved quantity associated with work, heat and radiation; it has forms but no single substance",
    "waves": "disturbances that transfer energy and momentum without transporting matter as a whole",
    "cells": "the basic structural and functional units of living organisms",
    "genetics": "the study of inheritance, variation and the molecular basis of traits",
    "ecology": "the study of interactions among organisms and their environments",
    "climate": "the long-run distribution of weather, including variability and extremes",
    "atoms": "the smallest units of an element that retain its chemical identity",
    "molecules": "groups of atoms held together by chemical bonds",
    "reactions": "processes that rearrange atoms into new substances while conserving mass and charge",
    "measurement": "assigning a number and unit to a property under stated conditions",
    "estimation": "a reasoned approximation used to check magnitude and reasonableness",
    "graphing": "representing a relationship visually so that pattern, scale and exceptions are visible",
    "diagram": "a labelled visual model that shows the parts and relationships relevant to a claim",
    "hypothesis": "a testable proposed explanation, stated so that evidence could count against it",
    "data": "recorded observations or measurements, including their conditions and units",
    "concurrency": "multiple activities making progress during overlapping time",
    "race-condition": "a result that depends on uncontrolled timing between concurrent operations",
    "transaction": "a group of operations that must succeed or fail as a unit",
    "consistency": "a guarantee about which values a reader may observe after writes",
    "idempotency": "the property that repeating an operation has the same effect as performing it once",
    "observability": "the ability to infer internal state from logs, metrics and traces",
    "deployment": "moving a tested artifact into a running environment",
    "rollback": "returning to a known-good version after a failed change",
    "reproducibility": "the ability to rebuild the same result from recorded inputs and environment",
    "number": "a value with a representation, magnitude and position relative to other values",
    "place-value": "the meaning of a digit determined by its position in a base-ten numeral",
    "operation": "a rule that combines values into a new value",
    "fraction": "a quotient of integers representing part of a whole or a ratio",
    "decimal": "a base-ten fraction written with a decimal point",
    "percent": "a fraction with denominator 100",
    "ratio": "a comparison of two quantities by division",
    "proportion": "an equation stating that two ratios are equal",
    "integer": "a whole number, its negative, or zero",
    "expression": "a combination of numbers, variables and operations without an equality claim",
    "equation": "a statement that two expressions have the same value",
    "inequality": "a statement that one expression is greater or less than another",
    "function-notation": "the notation f(x), meaning the output of f at input x",
    "slope": "the rate of change of a linear relationship",
    "system": "two or more equations or constraints that must hold together",
    "quadratic": "a polynomial equation of degree two",
    "discriminant": "the quantity b² − 4ac, which classifies the real roots of a quadratic",
    "exponent": "a notation for repeated multiplication and its inverse operations",
    "logarithm": "the exponent to which a base must be raised to produce a value",
    "sequence": "an ordered list of terms generated by a rule",
    "series": "the sum of the terms of a sequence",
    "limit": "the value a function or sequence approaches under a specified approach",
    "derivative": "the instantaneous rate of change of a function",
    "integral": "an accumulation of infinitely many infinitesimal contributions",
    "vector": "a quantity with magnitude and direction, or an element of a vector space",
    "matrix": "a rectangular array representing a linear map or a system of coefficients",
    "eigenvalue": "a scalar λ for which A v = λ v has a non-zero vector solution",
    "probability": "a number in [0,1] assigned to an event under a model",
    "expectation": "the probability-weighted average of a random variable",
    "variance": "the expected squared deviation from the mean",
    "sample": "a subset of a population selected for observation",
    "bias": "a systematic distortion in measurement, sampling or inference",
    "correlation": "a statistical association, not by itself a causal claim",
    "proof": "a chain of justified inferences from definitions and assumptions",
    "induction": "a proof method with a base case and a transition from n to n+1",
    "counterexample": "a single case that disproves a universal claim",
    "combinatorics": "the mathematics of counting arrangements and selections",
    "graph": "a set of vertices and edges representing relationships",
    "optimisation": "selecting the best element of a feasible set under an objective",
    "gradient": "the vector of partial derivatives of a scalar function",
    "constraint": "a condition the solution must satisfy",
    "matter": "anything with mass that occupies space",
    "atom": "the smallest unit of an element that retains its chemical identity",
    "molecule": "two or more atoms bonded together",
    "reaction": "a process in which substances change into new substances with conserved atoms",
    "energy": "a conserved quantity associated with the capacity to do work or transfer heat",
    "force": "an interaction that changes or tends to change motion",
    "field": "a quantity defined at every point in space",
    "wave": "a disturbance that transfers energy without transporting matter as a whole",
    "cell": "the basic structural and functional unit of living organisms",
    "gene": "a segment of DNA that contributes to a trait through expression",
    "evolution": "change in the heritable characteristics of populations over generations",
    "ecosystem": "a community of organisms interacting with one another and their physical environment",
    "climate": "the distribution of weather over a long period, not a single day's weather",
    "uncertainty": "the range or probability attached to a measurement or estimate",
    "model": "a simplified representation used to explain, predict or design",
    "control": "a comparison condition that isolates the variable being tested",
    "replication": "repeating a study or measurement independently to test whether a result holds",
    "peer-review": "structured evaluation by knowledgeable readers before publication",
}


def _safe(text: str) -> str:
    return " ".join(str(text).split())


def _prose(text: str) -> str:
    """Normalise prose without destroying paragraph breaks or Markdown tables."""
    blocks: list[str] = []
    for raw in re.split(r"\n\s*\n", str(text or "").strip()):
        lines = [line.rstrip() for line in raw.splitlines() if line.strip()]
        if len(lines) > 1 and any(line.lstrip().startswith("|") for line in lines):
            blocks.append("\n".join(lines))
        elif raw.strip():
            blocks.append(" ".join(raw.split()))
    return "\n\n".join(blocks)


def _article(text: str) -> str:
    return text if text else "the current lesson"


def _next_lesson(track: dict[str, Any], module: dict[str, Any], lesson: dict[str, Any]) -> str:
    """Return the next lesson id in track order, or a capstone label."""
    flat: list[dict[str, Any]] = []
    for current_module in track["modules"]:
        flat.extend(current_module["lessons"])
    for index, item in enumerate(flat):
        if item["id"] == lesson["id"]:
            if index + 1 < len(flat):
                return flat[index + 1]["id"]
            return "the track capstone / archive review"
    return "the track capstone / archive review"


def _prereq_block(module: dict[str, Any], lesson: dict[str, Any], titles: dict[str, str]) -> str:
    if not lesson.get("prereqs"):
        return (
            "This is an entry point for the module. Before starting, confirm that you can "
            f"explain the module's central idea in one sentence: *{_safe(module['big_idea'])}*"
        )
    rows = []
    for prereq in lesson["prereqs"]:
        rows.append(f"- `{prereq}` — {titles.get(prereq, 'prerequisite lesson')}")
    return "Complete and evidence the following before this lesson:\n" + "\n".join(rows)


def _term_table(lesson: dict[str, Any]) -> str:
    authored = lesson.get("terms") or []
    if authored:
        rows = ["| Term | Working definition |", "|---|---|"]
        for term, definition in authored:
            rows.append(f"| **{term}** | {_safe(definition)} |")
        return "\n".join(rows)
    tags = [tag for tag in lesson.get("tags", []) if not tag.startswith("engine:")]
    # Prefer terms with a written definition; unknown tags still appear as
    # prompts for the learner's own glossary.
    chosen = sorted(tags, key=lambda tag: 0 if tag in TERMS else 1)[:5]
    if not chosen:
        chosen = ["evidence", "analysis", "revision"]
    rows = ["| Term | Working definition |", "|---|---|"]
    for tag in chosen:
        definition = TERMS.get(tag)
        if not definition:
            definition = (
                f"Define this term in your own words, then give one example from `{lesson['id']}` "
                "and one non-example."
            )
        rows.append(f"| **{tag.replace('-', ' ')}** | {definition} |")
    return "\n".join(rows)


def _bibliography(module: dict[str, Any], sources: dict[str, dict[str, Any]]) -> str:
    lines = ["Use primary sources first; a video or summary is orientation, not proof.", ""]
    for source_id in module.get("sources", []):
        source = sources.get(source_id, {})
        title = source.get("title", source_id)
        url = source.get("url", "")
        use = source.get("use", "")
        if url:
            lines.append(f"- [{title}]({url}) — {use}")
        else:
            lines.append(f"- {title} — {use}")
    lines.append("")
    lines.append(
        "For this lesson, record the exact section or version you consulted. A source link "
        "is a research lead, not a claim-level citation until you verify the passage."
    )
    return "\n".join(lines)


def render_pack(
    track: dict[str, Any],
    module: dict[str, Any],
    lesson: dict[str, Any],
    sources: dict[str, dict[str, Any]],
    *,
    title_lookup: dict[str, str] | None = None,
) -> str:
    titles = title_lookup or {}
    next_id = _next_lesson(track, module, lesson)
    next_title = titles.get(next_id, next_id)
    terms = _term_table(lesson)
    trouble = TRACK_TROUBLE[track["id"]]
    artifact = TRACK_ARTIFACT[track["id"]]
    prereqs = _prereq_block(module, lesson, titles)
    bibliography = _bibliography(module, sources)

    return f"""# {lesson['id']} — {lesson['title']}

> **Track:** {track['title']} · **Level:** {module['level']} · **Module:** {module['title']} · **Duration:** {lesson['minutes']} minutes
> **Status:** authored candidate · **Standard:** QAZ 13-part lesson pack

## 1. Identity and prerequisite check

| Field | Value |
|---|---|
| Lesson ID | `{lesson['id']}` |
| Module | `{module['id']}` — {module['title']} |
| Track | {track['title']} |
| Level | {module['level']} |
| Prerequisites | {', '.join(f'`{item}`' for item in lesson.get('prereqs', [])) or 'entry point'} |
| Archive path | `archive/{track['id']}/{lesson['id']}/` |

{prereqs}

**QAZ // VERIFY:** state the capability you are about to practise, then name the artifact that will prove it. If you cannot name both, do not start the clock.

## 2. What

**Capability.** {_safe(lesson['focus'])}

**Artifact.** By the end you produce {artifact}. The minimum required evidence is: {_safe(lesson['evidence'])}

**Success looks like.** {_safe(module['assessment'])}

## 3. Why

{_prose(lesson.get('why') or module['big_idea'])}

{TRACK_RATIONALE[track['id']]}

This lesson is one move inside that module, not a separate subject. It prepares `{next_id}` ({next_title}). {TRACK_TRANSFER[track['id']]}

## 4. How

1. **Orient.** Read the task and write, in one sentence, the result you expect before you touch the material.
2. **Do the smallest complete version.** {_safe(lesson['task'])}
3. **Make state visible.** Record the exact input, the command or prompt, and the output or draft. For a language response, keep the original and the revision; for code, keep the command and exit status; for mathematics, keep the line where the method changes.
4. **Compare against the acceptance test.** Do not ask “does it look right?” Ask which criterion below is met and which is not.
5. **Revise once, then archive both versions.** The first attempt is data. The revision is the learning.

{TRACK_METHOD[track['id']]}

**QAZ // NOTE:** the point is not speed. The point is a reproducible path from a stated task to evidence another person can inspect.

## 5. Worked example

**Module-scale demonstration.** {_safe(module['lab'])}

**Lesson-scale run.** {_safe(lesson['task'])}

{_prose(lesson.get('example', ''))}

A complete run leaves four things in the log: (1) the prompt or input, (2) your first attempt, (3) the exact difference between that attempt and the acceptance test, and (4) the revision that closes the difference. If you skip step 3, you have a product but not a lesson.

**QAZ // VERIFY:** another learner should be able to repeat your run from the log without asking you what you meant.

## 6. Terminology and reference sheet

{terms}

**Command or prompt sheet.** Record every command, question, quotation or formula you used, with one line on why it was the right tool. If a term above is new, add it to your personal glossary before the assignment.

## 7. Guided laboratory

Use the module laboratory as the frame:

> {_safe(module['lab'])}

For this lesson, narrow it to the task above and collect the required evidence. Work in `archive/{track['id']}/{lesson['id']}/lab/`. Keep raw notes, not only the polished result. If the task can be done in more than one way, do the simplest version first, then one deliberate variation.

**Safety and scope.** {_safety_note(track['id'])}

## 8. Assignment

Create and submit:

1. `notes/{lesson['id']}-plan.md` — the capability, the predicted result and the acceptance criteria you will use.
2. `artifacts/{lesson['id']}/` — the actual product ({artifact}).
3. `logs/{lesson['id']}.md` — inputs, commands or quotations, first attempt, revision and a short defence.
4. `archive/{track['id']}/{lesson['id']}/manifest.txt` — file names and a SHA-256 hash of each submitted file.

**Extension.** {TRACK_EXTENSION[track['id']]}

## 9. Acceptance test

- [ ] The artifact exists at the stated path and can be read or opened by another person without the author present.
- [ ] The evidence matches: {_safe(lesson['evidence'])}
- [ ] The log shows a first attempt, a diagnosed difference and a revision.
- [ ] The learner can explain the method without reading the steps aloud.
- [ ] The module assessment is addressed: {_safe(module['assessment'])}
- [ ] No claim is stronger than the evidence; uncertainty or limitation is stated.

A pass requires every box. A partial result is a diagnostic, not a mastery claim.

## 10. Troubleshooting

| Symptom | First move |
|---|---|
""" + "\n".join(f"| {symptom} | {move} |" for symptom, move in trouble) + f"""

**If the task itself is unclear:** return to the What and Acceptance sections and underline the observable verb. If two verbs are present, split the task into two runs.

**QAZ // WARNING:** do not “fix” the evidence to match the expected answer. Diagnose the divergence or record the limitation.

## 11. Mentor log

```text
QAZ // MENTOR LOG
Lesson: {lesson['id']} — {lesson['title']}
Artifact: ____________________
Baseline version: _____________
Observed result: ______________
First divergence: _____________
Diagnosis: ____________________
Correction: ___________________
Verification: _________________
Residual limitation: __________
Next escalation: {next_id}
```

**Mentor prompts.** What did the learner predict before starting? Where is the first difference between prediction and result? Can the learner reproduce the fix without the original notes? What would they change if the audience or dataset changed?

## 12. Bibliography

{bibliography}

## 13. Archive and next dependency

Commit the artifact, log and manifest. Do not overwrite the first attempt; tag it `attempt-1` and commit the revision separately.

```bash
git add archive/{track['id']}/{lesson['id']}
git commit -m "QAZ {lesson['id']}: {lesson['title']}"
```

**Next dependency:** `{next_id}` — {next_title}.

**QAZ // ARCHIVE:** a lesson is finished when the evidence can be reopened, the method can be repeated and the limitation is written down. A checked box is not mastery.
"""


def _safety_note(track_id: str) -> str:
    if track_id == "programming":
        return (
            "Run code only in a disposable workspace. Do not use real credentials, production "
            "data or destructive paths. Any file write must use an isolated temporary directory."
        )
    if track_id == "science":
        return (
            "Use safe household materials or a simulation. Never taste, inhale or heat an "
            "unknown substance; record hazards and ask for supervision where required."
        )
    if track_id == "languages":
        return (
            "Use your own words and public-domain or licensed texts. Do not reproduce a "
            "copyrighted passage beyond fair quotation; mark invented examples as invented."
        )
    return (
        "Use exact values and show the check. Do not round before the final step; state units "
        "and the domain of every formula."
    )


def ensure_packs(
    tracks: list[dict[str, Any]],
    sources: dict[str, dict[str, Any]],
    root: Path,
) -> int:
    """Write a pack for every lesson that does not yet have one.

    Returns the number of packs written. Existing hand-authored packs are left
    exactly as they are; their ``deep`` path must already exist.
    """
    titles: dict[str, str] = {}
    for track in tracks:
        for module in track["modules"]:
            for lesson in module["lessons"]:
                titles[lesson["id"]] = lesson["title"]

    written = 0
    for track in tracks:
        for module in track["modules"]:
            for lesson in module["lessons"]:
                if lesson.get("deep"):
                    path = root / lesson["deep"]
                    if not path.exists():
                        raise FileNotFoundError(f"missing hand-authored pack: {lesson['deep']}")
                    continue
                relative = f"qaz_academy/lessons/{track['id']}/{lesson['id']}.md"
                path = root / relative
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_text(
                    render_pack(track, module, lesson, sources, title_lookup=titles),
                    encoding="utf-8",
                )
                lesson["deep"] = relative
                written += 1
    return written
