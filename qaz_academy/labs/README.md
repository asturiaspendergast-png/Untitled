# The nine CI-02 labs

Carried over from `QAZ_v2_3_CI02_Programming_Complete_Lesson_Pack` v2.3 in the
2026-10-29 Drive pull. The pack is superseded as curriculum — see
[`catalog/CI02_SALVAGE_DECISION.md`](../../catalog/CI02_SALVAGE_DECISION.md) — but
its labs are standalone, and the academy had no `labs/` at all.

| Lab | Skill |
|---|---|
| `qaz_ci02_problem_contract_lab` | explicit contract, problem decomposition |
| `qaz_ci02_types_lab` | parsing, type boundaries, decimal precision |
| `qaz_ci02_state_lab` | finite-state workflow, illegal transitions |
| `qaz_ci02_functions_lab` | pure function core, injected formatting |
| `qaz_ci02_data_model_lab` | normalising a synthetic dataset |
| `qaz_ci02_errors_lab` | specific failures, boundary validation |
| `qaz_ci02_testing_lab` | deterministic unit tests |
| `qaz_ci02_release_manifest_lab` | deterministic manifest with SHA-256 |
| `qaz_ci02_message_queue_lab` | queue signalling, deterministic shutdown |

They are **byte-identical to the archive**; `PROVENANCE.json` pins each digest and
`qaz_academy/tests/test_labs.py` checks both the behaviour and those digests.

```bash
python -m qaz_academy.labs.qaz_ci02_state_lab   # each lab has a __main__ demo
python -m unittest qaz_academy.tests.test_labs  # the suite, also under make test-qaz
```

Stdlib only: `json`, `hashlib`, `decimal`, `queue`, `threading`, `unittest`. No
network, no file writes outside a temporary directory, no configuration.

**Status: candidate.** The pack's own gap register lists 12 review gates,
including independent review of its non-Python comparisons. Passing assertions is
not review, and these labs carry the pack's status.

`Module.lab` in the catalog remains what it already was — a prompt string, not a
script reference. These labs are run alongside a module, not called by one.
