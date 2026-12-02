# 05 — Decisions

Each decision: date, ruling, reason, reversal condition. A decision without a
reversal condition is dogma.

---

## D-001 — Separate the operating systems, fuse later

**2026-11-17.** Linux, Windows and Android stay separate tracks with separate builds,
tests and tags. Fusion is a later packaging decision, not a shared image now.

**Reason:** a hybrid image makes every failure ambiguous. Linux is the only track
that can be built, booted and installed end to end with free tools on a Debian host.

**Reversal:** when two tracks reach E4 and the shared contract tests pass on both.
See [`V01.05`](volumes/V01_OPERATING_SYSTEMS/V01.05_FUSION_LATER.md).

---

## D-002 — Linux is the first OS track

**2026-11-17.** Linux gets P0 status. No other track starts until Linux reaches E4.

**Reason:** it is the only track with a complete free toolchain (live-build,
Calamares, QEMU/OVMF) and a testable install path in this environment.

**Reversal:** if the build host cannot be obtained for 90 days, re-evaluate Android
as the first track. Record the attempt log first.

---

## D-003 — Debian 13.7 “trixie” is the base

**2026-11-17.** Keep Debian 13.7, with GNOME 48, Plasma 6.3 and Hyprland from
`trixie-backports`. Do not rebase to testing, Ubuntu or Fedora.

**Reason:** current stable; Debian’s own live images use Calamares; `live-build` is
Debian’s tool; GNOME and Plasma are supported; Hyprland is in official backports;
support runs to 2028-08-09 with LTS to 2030-06-30. Sources and alternatives are in
[`V01.01`](volumes/V01_OPERATING_SYSTEMS/V01.01_DISTRO_RECOMMENDATION.md).

**Reversal:** Debian 14 freezes and its Calamares/live-build path is proven in a
test build; or Debian 13 loses a required desktop package; or the payload needs a
newer runtime than trixie provides.

---

## D-004 — Three editions, never one combined image

**2026-11-17.** Ship `gnome`, `plasma` and `hyprland` as separate images from one base.

**Reason:** each session stays testable and small; a combined image carries three
desktop stacks and triples the failure surface.

**Reversal:** none expected. A user can install extra sessions after install.

---

## D-005 — No custom kernel, init, compositor or package manager

**2026-11-17.** StitchReaperOS is a branded, reduced Debian desktop with original
applications. It does not fork Debian’s core.

**Reason:** maintenance cost and security updates. The identity comes from
selection, naming, defaults and integration ([`V01.03`](volumes/V01_OPERATING_SYSTEMS/V01.03_TOOLS_AND_PACKAGES.md)).

**Reversal:** only with a written security and maintenance plan, and only after E5.

---

## D-006 — Original tools, upstream base

**2026-11-17.** The original surface is StitchRIP, Gem, QAZ Academy, Vera, the local
host, the boot frames and the launcher/status commands. GNOME, Plasma, Hyprland,
Nautilus, Dolphin, Kate and Chromium are used as upstream packages, not forked.

**Reason:** a copied file manager is a maintenance liability with no identity gain.
Naming and defaults carry the personality.

**Reversal:** never for the desktop; a specific upstream app may be replaced only if
it blocks an accessibility or offline requirement, with a decision entry.

---

## D-007 — The Python session is the only terminal authority

**2026-11-17.** `stitchreaperos/session/` owns the PTY, windows, frames, input and
state. Godot and UE5 are clients of that wire protocol. Neither implements a second
shell.

**Reason:** three implementations would drift; the Python service is tested and used.

**Reversal:** only if a client cannot meet the protocol on a supported host, and the
protocol itself is revised first.

---

## D-008 — UE5 is an additive front-end migration

**2026-11-17.** UE5 replaces the 3D front end only. The Python/QAZ/PTY backend stays.
The Godot shell stays as reference, regression evidence and fallback until UE5 passes
its own gates.

**Reason:** the backend is proven; the front end is the experiment. Approval does not
transfer between engines.

**Reversal:** if the vertical slice misses its frame budget or asset gate, UE5 remains
experimental and Godot remains the shell.

---

## D-009 — No cloth, no VR claim, no final-art claim

**2026-11-17.** The shipping rigs have no cloth simulation and limited fingers. Do not
describe them as final, VR-ready or cloth-capable.

**Reason:** `skirt_bones=0` on the 60-joint hero; one bone per finger on Vera; no
headset test.

**Reversal:** a new rig with cloth bones and a measured simulation pass.

---

## D-010 — Frozen snapshots are never edited

**2026-11-17.** `v0.4.0/` and `v5.2.0/` stay byte-identical. Fixes go to the working
tree and a future release folder.

**Reason:** a regression must be traceable to the version that introduced it.

**Reversal:** none.

---

## D-011 — This folder is the planning source

**2026-11-17.** `documentation/` supersedes the sequencing role of
`MASTER_ROADMAP.md`, `docs/000_START_HERE.md`, `applications/unstarted/README.md`
and `docs/stitchreaperos/05_ROADMAP.md`. Those remain evidence.

**Reason:** five layers disagreed; readers could not tell what was current (D1).

**Reversal:** if the set is not maintained, it becomes another stale layer. The
checker and the change log are the maintenance mechanism.

---

## D-012 — Research is required before external facts

**2026-11-17.** Any item touching a version, licence, protocol, standard, hardware or
security mechanism starts with [`03_RESEARCH_PROTOCOL`](03_RESEARCH_PROTOCOL.md).

**Reason:** plans from memory rot; undated claims caused D10.

**Reversal:** none.

---

## D-013 — Applications are approved, not shipped

**2026-11-17.** “Approved” means the app’s own gate passed. “Shipped” means it runs
from an installed OS image. The register tracks both.

**Reason:** seven approved apps and zero installed systems was being read as progress
(D4).

**Reversal:** none; the states are factual.

---

## D-014 — Calamares sequence is not forked

**2026-11-17.** Use Debian’s `calamares-settings-debian` sequence and override branding
plus a narrow offline bootloader helper. Do not maintain a custom module sequence.

**Reason:** a forked sequence drifts from Debian and breaks on point releases.

**Reversal:** if Debian’s sequence cannot support offline BIOS/UEFI install, propose
the smallest patch upstream first.

---

## D-015 — One browser, Chromium

**2026-11-17.** Chromium is the only browser and the runtime for the local shell.

**Reason:** one engine to test; no Snap; no duplicate stack.

**Reversal:** an accessibility or hardware requirement Chromium cannot meet, with a
measured comparison.

---

## D-016 — No Snap, no Flatpak store, no preinstalled marketplace

**2026-11-17.** The base image has no store. Extra software is a documented apt path.

**Reason:** reduced surface and offline-first behaviour.

**Reversal:** a signed, offline-capable channel with its own gate.

---

## D-017 — State stays in the app that owns it

**2026-11-17.** The OS adds no fourth memory store. QAZ learner state, Vera’s codex and
browser progress keep their existing locations.

**Reason:** duplicate stores create contradictory truth.

**Reversal:** an explicit export/forget design that names one owner per record.

---

## D-018 — Windows is deferred, not cancelled

**2026-11-17.** No Windows image, installer or package work until Linux is released.
StitchRIP’s Windows pipe fallback stays documented.

**Reason:** a second OS before the first is proven doubles the unproven surface.

**Reversal:** the Linux 0.1.0 release, or a concrete user requirement with a host to
test on.

---

## D-019 — Android stays read-only until A02/A07 is decided

**2026-11-17.** The Android host serves one parameterised storage root, read-only. No
writes, no shared-storage access.

**Reason:** the mount decision belongs to the owner; read-only works either way.

**Reversal:** a recorded A02/A07 decision.

---

## D-020 — Version claims name their file

**2026-11-17.** Every version in a plan or report names the file or command that
produced it. “Latest” is banned.

**Reason:** QAZ catalog 5.2.0 vs package 5.4.93 vs Vera 5.2.22/5.2.54 caused real
confusion (D8).

**Reversal:** none.

---

## D-021 — Scope freeze until Linux E4

**2026-11-17.** No new content track, application or engine before the Linux boot and
install gate passes. Exceptions: security, data loss, and Linux payload blockers.

**Reason:** D9, scope expanded while the armor was unproven.

**Reversal:** a written decision here with the reason and the new date.

---

## D-022 — The point pin advances to Debian 13.8

**2026-11-26.** Debian 13 remains the base. The point pin advances from 13.7 to
**13.8**, released 2026-11-21. No rebase, no new edition, no change to the support
window (full support to 2028-08-09, LTS to 2030-06-30).

**Reason:** 13.8 is the current stable point release and carries security and
installer corrections. Calamares in trixie remains 3.3.14-1 and live-build remains
1:20250505+deb13u1, so the installer path and schema risk are unchanged.

**Reversal:** if 13.8 fails `make iso-check` or a blank-disk BIOS/UEFI install twice,
pin 13.7 for the next build, record the failure and keep the evidence. A new point
release is not a reason to rebase to testing or another distribution.
