# 08 — Project checklists

One checklist per registered project. A checkbox is a **gate**, not a task inventory:
the named roadmap owns the full item list, exit tests and evidence. Do not tick a box
because a document exists; tick it when the named artifact exists.

Use this file after [`00_MASTER_PLAN.md`](00_MASTER_PLAN.md) §0 and before
[`07_NEXT_STEPS.md`](07_NEXT_STEPS.md). Linux leads and is the only OS project that
may start now. macOS, BSD and embedded/RTOS are non-blocking siblings: they start
only after Linux E5 and never gate the Linux release.

---

## OS-LINUX — P0

Roadmap: [`V01.02`](volumes/V01_OPERATING_SYSTEMS/V01.02_LINUX_ROADMAP.md) ·
Build host: [`V01.08`](volumes/V01_OPERATING_SYSTEMS/V01.08_BUILD_HOST_RUNBOOK.md) ·
Distro: [`V01.01`](volumes/V01_OPERATING_SYSTEMS/V01.01_DISTRO_RECOMMENDATION.md) ·
New ideas: [`V01.10`](volumes/V01_OPERATING_SYSTEMS/V01.10_OS_BACKLOG_II.md)

- [x] **G-L1 — three ISOs.** Debian **13.8** amd64 root host; `make iso-check` exits 0; three ISOs, three `.sha256`, dated build notes — met 2026-12-04 (GNOME/Plasma [`2026-12-02`](../linux/docs/builds/2026-12-02.md), Hyprland [`2026-12-04`](../linux/docs/builds/2026-12-04.md)).
- [ ] **G-L2 — six live boots.** GNOME, Plasma and Hyprland × BIOS/UEFI; each cell has a screenshot and a serial log.
- [ ] **G-L3 — six offline installs.** Blank disk, networking off; each installed disk boots without the ISO and has no live autologin.
- [ ] **G-L4 — session and payload.** Nine launchers open on one installed desktop; QAZ, Gem, StitchRIP and Vera work with networking disabled. Smallest run: [`V01.08`](volumes/V01_OPERATING_SYSTEMS/V01.08_BUILD_HOST_RUNBOOK.md) §10; bundle gate: [`V01.15`](volumes/V01_OPERATING_SYSTEMS/V01.15_SESSION_EVIDENCE_CONTRACT.md).
- [ ] **G-L5 — maintainability.** Payload `.deb` installs, updates, rolls back and uninstalls cleanly; one recovery path is exercised.
- [ ] **G-L6 — release 0.1.0.** Signed checksums, release notes, named hardware matrix, two-build reproducibility record.

## OS-ANDROID — P3

Roadmap: [`V01.09`](volumes/V01_OPERATING_SYSTEMS/V01.09_OS_ANDROID_ROADMAP.md)

- [ ] Decide A02/A07: one storage root or two; record the owner’s choice.
- [ ] **G-A1.** Build the APK on a toolchain host; `apksigner verify` exits 0.
- [ ] **G-A2.** `android_probe --device` passes on one named handset.
- [ ] Prove the read-only storage contract and the share-sheet path.

## OS-WINDOWS — P3

Roadmap: [`V01.04`](volumes/V01_OPERATING_SYSTEMS/V01.04_OS_WINDOWS_ROADMAP.md)

- [ ] **G-W1.** Write the decision, skeleton and one documented ConPTY behaviour test.
- [ ] Build a ConPTY probe with the Python client on Windows 11.
- [ ] Decide MSIX versus unpackaged distribution; name the signing path.
- [ ] Record one VM proof before claiming any Windows support.

## OS-FUSION — P4

Roadmap: [`V01.05`](volumes/V01_OPERATING_SYSTEMS/V01.05_FUSION_LATER.md)

- [ ] Linux is E4/E5 and one other track is E3.
- [ ] Write the platform-difference table; every difference has a reason.
- [ ] Freeze the shared app and version manifests; both tracks validate.
- [ ] Pass payload, state-path and `status --json` contract tests on both tracks.
- [ ] Prove cross-track export/restore and a rollback path.
- [ ] Obtain owner sign-off; publish or reject fusion.

## OS-MACOS — P4 sibling

Roadmap: [`V01.11`](volumes/V01_OPERATING_SYSTEMS/V01.11_OS_MACOS_ROADMAP.md)

- [ ] **G-M1.** Decision, native `.app` skeleton, Python runtime and one PTY test.
- [ ] **G-M2.** Signed, notarized bundle opens the terminal and offline apps on a named Apple Silicon Mac.
- [ ] **G-M3.** Same bundle result on one named Intel Mac; limits recorded honestly.
- [ ] Clean uninstall and export/restore proof; no Homebrew or Xcode runtime dependency.

## OS-BSD — P4 sibling

Roadmap: [`V01.12`](volumes/V01_OPERATING_SYSTEMS/V01.12_OS_BSD_ROADMAP.md)

- [ ] **G-U1.** Decision, FreeBSD `pkg`, `rc.d` service and one PTY test.
- [ ] **G-U2.** Native headless payload and offline apps on a named FreeBSD host.
- [ ] **G-U3.** Jail storage isolation and ZFS boot-environment rollback proof.
- [ ] OpenBSD portability report; no Linux compatibility layer in the runtime.

## OS-EMBEDDED — P4 feasibility

Roadmap: [`V01.13`](volumes/V01_OPERATING_SYSTEMS/V01.13_OS_EMBEDDED_ROADMAP.md)

- [ ] **G-E1.** Scope, target and RTOS decision; hello-world image builds reproducibly.
- [ ] **G-E2.** Headless bridge passes the protocol subset and refuses traversal.
- [ ] **G-E3.** Power-cut recovery, signed update rollback and one named board run.
- [ ] Publish a result memo or reject the layer with evidence; no desktop parity claim.

## SH-TERMINAL — P1 support

Roadmap: [`V02.03`](volumes/V02_SHELL_SESSION_FRONTEND/V02.03_SH_TERMINAL_ROADMAP.md)

- [x] Each formerly claimed gap is fixed with a test or listed as a limit: mouse, insert mode, tab stops and long-line redraw are now covered by tests, and a foreign over-long prompt is the documented bound.
- [x] Run the full terminal suite and record the count: 679 tests, OK, on 2026-12-08.
- [x] One PTY authority: `terminal/session.py` is the only production owner; `make terminal-ownership` and `test_terminal_ownership` reject PTY allocation outside `stitchreaperos/`.
- [ ] Pass the shared protocol fixture without client-only fields.

## SH-SESSION — P1 support

Roadmap: [`V02.04`](volumes/V02_SHELL_SESSION_FRONTEND/V02.04_SH_SESSION_ROADMAP.md)

- [x] Freeze the protocol version and document every message type: `docs/SESSION_PROTOCOL.md` version 1.
- [ ] Both clients pass the same conformance test: the Python suite is green; Godot and UE5 have not been run on this host.
- [x] Prove token, socket-permission and oversized-line refusals: `test_session_conformance` and the endpoint/doctor tests.
- [x] Prove attach, detach and restart behaviour: last-client logout, per-client frame snapshots, and window restoration after restart.

## FE-DESKTOP — P2

Roadmap: [`V02.05`](volumes/V02_SHELL_SESSION_FRONTEND/V02.05_FE_DESKTOP_ROADMAP.md)

- [ ] Decide O01: reference shell or upstream session as the default.
- [ ] Run the browser pass and record the result.
- [ ] Prove the offline error and help paths.

## FE-GODOT — frozen fallback

Roadmap: [`V02.06`](volumes/V02_SHELL_SESSION_FRONTEND/V02.06_FE_GODOT_ROADMAP.md)

- [ ] Freeze banner present; no feature work merged.
- [ ] All headless smokes pass.
- [ ] One documented fallback command starts the shell.

## FE-UE5 — P2

Roadmap: [`V02.07`](volumes/V02_SHELL_SESSION_FRONTEND/V02.07_FE_UE5_ROADMAP.md)

- [ ] **G-U1.** The engine compiles the module and opens the project.
- [ ] **G-U2.** The hero imports with no missing bones or materials; one frame renders.
- [ ] **G-U3.** A real Python terminal renders and accepts input through Slate.
- [ ] **G-U4.** Frame time is measured on named hardware at a named resolution.

## VERA — P2

Roadmap: [`V03.00`](volumes/V03_VERA_BISHOP/V03.00_ROADMAP.md)

- [ ] **G-V1.** Export and restore of local state verified; forget produces a receipt.
- [ ] Keep the unwired-engine list current; no capability claim for an unwired engine.
- [ ] Prove local-only behaviour: no model download, no account, no external socket.

## QAZ-ACADEMY — P2

Roadmap: [`V04.00`](volumes/V04_QAZ_ACADEMY/V04.00_ROADMAP.md)

- [ ] **G-Q1.** A named specialist signs off one track or lists defects.
- [ ] **G-Q2.** One learner pilot runs with recorded evidence.
- [ ] Triage the 103 open domain gaps; no coverage claim until they are classified.
- [ ] **G-Q3.** Publish the D00–D15 ↔ D01–D21 mapping and keep `domains.json` live; no catalog migration without a dated decision (QA-046, QA-061).

## QAZ-PERSONA — P2

Roadmap: [`V05.03`](volumes/V05_PERSONA_MATH_GEM/V05.03_QAZ_PERSONA_ROADMAP.md)

- [ ] Release from its own repository; no split-checkout dependency.
- [ ] Run the evaluation set and red-team set; record scores.
- [ ] Prove the no-Vera-memory boundary.
- [ ] Adopt the QAZ 4.0 charter: boundaries and the seven epistemic categories enforced by tests, not only documented (QP-009–011).

## MATH — P2

Roadmap: [`V05.04`](volumes/V05_PERSONA_MATH_GEM/V05.04_MATH_ROADMAP.md)

- [ ] Keep the 11 bridge tests green.
- [ ] Package the engine for the OS payload.
- [ ] Prove one generated workbook end to end.

## GEM — P2

Roadmap: [`V05.05`](volumes/V05_PERSONA_MATH_GEM/V05.05_GEM_ROADMAP.md)

- [ ] Prove `7+8=15` offline in an installed OS session.
- [ ] Record startup time and interaction latency.
- [ ] Pass the keyboard and screen-reader checks.

## ART — P3

Roadmap: [`V06.00`](volumes/V06_ART_AND_ASSETS/V06.00_ROADMAP.md)

- [ ] Resolve the 49-bone asset: produce it or record the explicit gap.
- [ ] Run rig, weight and joint-limit audits.
- [ ] Record a UE5 import log with material and bone counts.
- [ ] State cloth and VR limits on the public page.

## CORPUS — P3

Roadmap: [`V07.00`](volumes/V07_CORPUS_AND_DATA/V07.00_ROADMAP.md)

- [ ] Complete the dictionary pilot and record its licence.
- [ ] Read the Notion pages currently marked unread, or list them as unknown.
- [ ] Verify the catalogue hash manifest.
- [ ] Keep the corpus outside the OS payload.

## INFRA — P1 support

Roadmap: [`V08.03`](volumes/V08_INFRA_RELEASE_DOCS/V08.03_INFRA_ROADMAP.md)

- [ ] **G-I1.** A clean clone passes `make release-gate` in CI, observed.
- [ ] Record CI run URLs, not adjectives.
- [ ] Emit an SBOM and scan for secrets before a release.
- [ ] Exercise one rollback and one restore.

## DOCS — P1 support

Roadmap: [`V08.04`](volumes/V08_INFRA_RELEASE_DOCS/V08.04_DOCS_ROADMAP.md)

- [ ] **G-D1.** `python3 documentation/tools/check_plan.py` exits 0; every count matches.
- [ ] Every volume has a dated “last verified” line.
- [ ] The link checker reports zero broken relative links.
- [ ] Recheck the Debian point release before each build; record the access date.

---

**Rule:** if a checkbox cannot name its artifact, it is not ready to be ticked. Move it
back to the roadmap and write the exit test first.
