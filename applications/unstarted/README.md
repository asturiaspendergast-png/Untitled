# Design-goal backlog

> **Historical backlog ordering.** Superseded by the priority stack in [documentation/00_MASTER_PLAN.md](../../documentation/00_MASTER_PLAN.md) §3. Kept as design-goal context.

This is work that is **not started**, not merely incomplete. The table ranks design goals from [`docs/stitchreaperos/01_VISION.md`](../../docs/stitchreaperos/01_VISION.md); it is not the execution order. Only OS-LINUX is in scope now (see [documentation/00_MASTER_PLAN.md](../../documentation/00_MASTER_PLAN.md) §3).

No empty application folders are created here. A folder appears only when a real surface exists and has an owner, an entry point and an exit test.

| Design priority (historical) | Work | Design goal / success condition | Current state | First honest step |
|---|---|---|---|---|
| **P0** | Clean-machine boot and installer | 1. One command starts the system on a clean Linux machine | `linux-os` has recipes and staging tests, but no ISO boot | Build the Debian 13.8 live image, boot it under QEMU, reach the desktop and run the installer once |
| **P0** | Godot session visual and motion pass | 2–4. Boot → login → desktop → terminal → logout; Vera visible and switchable | Python session tests pass; the Godot shell has no current runtime proof | Install Godot 4.3, run the existing headless smokes, then record a 1280×720 boot-to-logout pass with drag, resize and focus |
| **P1** | State export, restore and forget | 7. The operator can leave, return and own the thread | No implementation | Define the export bundle, restore verification and forget receipt over the existing session/Vera/QAZ stores; do not create a fourth memory |
| **P1** | QAZ specialist review and learner pilots | 6. “What next?” is traceable to evidence | Catalog and pathway checks pass; 103 subtopics remain gaps | Review the highest-risk lessons, run the assessment designs with real learners, and record the evidence |
| **P2** | Lich status/recall façade | Covenant and explainability | Architecture only; no code | Build a read-only status/recall interface over the existing stores with provenance and a consent ledger; no action authority |
| **P2** | 20-layer control scaffold | G1 integration target | Absent from the repository | Add one README per layer with purpose and status; do not create empty placeholder sprawl |
| **P2** | Workspace live tree and GROK log | G2/G10 continuity | Only extracts exist | Import the live tree by allow-list and start dated session entries; keep archives out of the runtime payload |
| **P2** | Art and UI-token integration | 2 and 4 visual consistency | Art references exist; token integration remains | Turn the locked palette/type rules into tokens used by the reference shell and Godot chrome |
| **P3** | Android mount and device proof | Crown/Android seam | Host contract and APK source exist; no device proof | Decide A02/A07, build the APK on a toolchain host, run the wire checks on a real handset |
| **P3** | Dictionary completion and review | Curriculum source quality | Five-headword pilot; provenance mismatch | Recover canonical bytes first, then expand the headword set and complete native-speaker review |
| **P3** | Windows packaging | Cross-platform track | Deferred | Keep it behind the Linux/Godot armor; do not let a packaging branch fork behavior |

## Ordering rule

Do not start a lower-priority item by copying a snapshot into the active tree. The design goals put the armor on in order: a clean boot, a visually proven shell, then the memory covenant. A new surface needs one README, one entry point, one owner and one exit test before it needs code volume.
