# 07 — Next steps

The queue is ordered by dependency. Do not start a later step because it is easier.
Each step names its evidence; a step is done only when that evidence exists.

**Repository state (2026-12-04):** consolidation commit `9597678`, planning tip
`6d338cb`. The 2026-12-04 series commits the planning corrections, including
this page, the master-plan split and the build notes under `linux/docs/builds/`.
`make docs-check-strict` was then run in a fresh worktree of the committed tip
and exits 0, so the strict step is no longer provisional. The probe bundle
`applications/evidence/2026-12-03-headless-vnc-probe/` is tracked with this set
and indexed in [`applications/evidence/README.md`](../applications/evidence/README.md);
the stray `qemu.pid` was removed. The 2026-12-05 commit records the OVMF re-run,
the Plasma artifact blocker and the tracked probe bundle. `plan-check` reads no Git
state, so the planning checks in Step 0 are unaffected.

---

## Step 0 — Accept this plan (10 minutes)

```bash
make estate-check
```

**Evidence:** exit 0, with `PASS` lines for links, volumes, counts, superseded layers
and the Linux-first order. **If it fails:** fix the index, link or count, not the checker. **Then:** read [`00_MASTER_PLAN.md`](00_MASTER_PLAN.md) §0–§3, open your
project in [`08_PROJECT_CHECKLISTS.md`](08_PROJECT_CHECKLISTS.md), and confirm the
freeze (D-021). No code changes in this step.

---

## Step 1 — Prepare the Linux build host (30–60 minutes, needs root)

The exact package set, commands, expected outputs and G-L1/G-L2/G-L3 evidence are
consolidated in [`V01.08`](volumes/V01_OPERATING_SYSTEMS/V01.08_BUILD_HOST_RUNBOOK.md).
Run it on a **Debian 13.8 amd64** machine, VM or privileged container:

```bash
cd linux
sudo ./scripts/bootstrap-build-host.sh
make iso-check          # must exit 0, not 2
```

**Evidence:** bootstrap prints both GRUB module directories; `iso-check` exits 0.
**Stop if:** the host is not Debian 13.8 amd64 — `/etc/debian_version` must read
exactly `13.8`, so any earlier point release is refused. Do not build trixie
images on another distro — live-build expects matching bootloader tools.

---

## Step 2 — Build one edition first (30–90 minutes)

Build GNOME only. Do not build all three until one succeeds.

```bash
make stage-gnome
make iso-gnome
ls -l dist/stitchreaperos-linux-gnome-0.1.0-amd64.iso*
sha256sum dist/*.iso
```

**Evidence:** ISO + `.sha256` exist; `make verify` passes — image, sidecar, SHA-256
and the edition's volume label, with `xorriso` installed. **Record** host OS, tool
versions, command, size and hash in `linux/docs/builds/YYYY-MM-DD.md`.

**Stop if:** `lb build` fails. Read the first error, not the last. Common causes:
missing `live-build`, backports enabled on the wrong edition, package name changed.

---

## Step 3 — Boot that ISO once (30 minutes, needs QEMU/OVMF)

```bash
sudo apt-get install -y --no-install-recommends qemu-system-x86 ovmf
make smoke-plan
python3 scripts/smoke_iso.py --edition gnome --firmware bios --no-kvm
```

**Evidence:** `build/smoke/gnome/bios/live/live.png` and a serial log that reaches the
desktop. **This is E3 for one cell, not E4.** Do not generalise to Plasma or UEFI.

**Stop if:** no desktop. Triage with the serial log first, QEMU log second. A GRUB
prompt means the image is not hybrid-bootable; a black screen after Plymouth means
the display manager.

---

## Step 4 — Complete the boot matrix (2–4 hours)

Run all six live-boot cells: 3 editions × BIOS/UEFI.

```bash
make iso-plasma
make iso-hyprland
make smoke            # or per-cell commands
cat build/smoke/smoke.json
```

**Evidence:** 6/6 `live` phases `ok`. **Gate G-L2.**
**Stop if:** Hyprland does not resolve from backports — pin or defer that edition;
do not silently switch the session.

---

## Step 5 — Prove the offline install (2–4 hours)

The runner already drives Calamares with networking disabled.

```bash
python3 scripts/smoke_iso.py --edition gnome --firmware uefi
```

**Evidence:** `install-ok` and `firstboot-ok` markers; installed disk boots without
the ISO; no live `stitch` autologin on the installed system. **Gate G-L3.**

**Stop if:** Calamares starts but cannot install GRUB. Capture
`/var/log/stitchreaperos-smoke.log` from the guest disk before changing anything.

---

## Step 6 — Prove the session and the payload (half a day)

On the installed system, with networking physically disabled:

1. Log in as the created user.
2. Open all nine launchers: shell, StitchRIP, Gem, QAZ Academy, Vera, Files, Notes,
   Settings, Browser.
3. Record: does each open, does QAZ search work, does Gem compute `7+8=15`, does
   StitchRIP run `ver`, does Vera answer once and exit cleanly.
4. Capture `journalctl -b` for the session.

**Evidence:** a dated build note with screenshots and the journal excerpt.
**Gate G-L4.** **This is the first moment “StitchReaperOS works” may be said — for
that edition, that firmware, that hardware.**

The smallest defensible E4 — one GNOME/UEFI cell, with exact commands, artifacts,
pass/fail gates and stop conditions — is
[`V01.08`](volumes/V01_OPERATING_SYSTEMS/V01.08_BUILD_HOST_RUNBOOK.md) §10. Steps 3–5
alone are E3 for one cell; do not claim E4 from them.

Prove the session bundle before writing the claim:

```bash
make -C linux session-evidence SESSION_BUNDLE=../applications/evidence/<date>-gnome-uefi-e4
```

The bundle contract and its limits are
[`V01.15`](volumes/V01_OPERATING_SYSTEMS/V01.15_SESSION_EVIDENCE_CONTRACT.md). The
checker gates the presence and shape of the evidence; it cannot verify what a
screenshot shows.

---

## Step 7 — Make it maintainable (1–2 days)

```bash
make package-check
make package            # desktop tar, zip, deb where the host supports it
make -C linux payload-deb   # OS payload .deb; no root
make -C linux payload-deps  # audit .deb dependencies against the shared base
make -C linux status-json   # schema-1 JSON status with a tool inventory
make -C linux doctor        # diagnose the staged payload with one fix per fault
make -C linux launcher-contract  # stable launcher ids, nine primary surfaces
make -C linux menu-policy       # additive launchers; upstream app names stay visible
make -C linux preview-cache     # every preview response is no-store/no-cache
make -C linux loopback-only     # the preview host refuses non-loopback binds
make -C linux payload-budget    # the stage fails above the payload size budget
make -C linux locale-defaults   # locale, timezone and keyboard defaults agree
make -C linux package-removal   # every package is protected or fully removable
```

The status command itself is already proved on the staged payload:

```bash
make -C linux status          # status: healthy, six checks
```

Then, on a clean installed system:

```bash
sudo apt install ./stitchreaperos-linux_*.deb
stitchreaperos status
sudo apt remove stitchreaperos-linux
systemctl --user status stitchreaperos-host.service
```

**Evidence:** install, status, uninstall, no stale unit. **Gate G-L5.**

---

## Step 8 — Release 0.1.0 (1 day)

- Freeze package versions; record the snapshot date.
- Rebuild the payload twice; compare hashes.
- Write release notes and a known-issues page generated from the roadmap.
- Tag the Linux track only.
- State the Secure Boot and hardware limits explicitly.

**Evidence:** tag, checksums, two-build diff, notes. **Gate G-L6 / E5.**

---

## Step 9 — Only now choose one sibling OS track

Linux first. Then pick **one** sibling: Android, Windows, macOS or BSD. Embedded/RTOS
is a separate feasibility lane, not a desktop sibling. Siblings do not block Linux
and are not started in parallel.

- Android: build the APK on a toolchain host, then `android_probe --device` on a named
  handset. Gate G-A1/G-A2.
- Windows: write the decision, skeleton and one behaviour test first. Gate G-W1.
- macOS: native bundle, PTY, signing and a clean Mac proof. Gate G-M1/G-M2.
- BSD: FreeBSD `pkg`, `rc.d`, jail and boot-environment proof. Gate G-U1/G-U2.
- Embedded/RTOS: decide scope and build the headless bridge; rejection with evidence
  is a valid outcome. Gate G-E1/G-E2.

**Do not start a hybrid image.** Fusion is Phase 8 and needs Linux E4/E5 plus one sibling E3. macOS,
BSD and embedded/RTOS are V01 siblings with their own done definitions; Linux does
not wait for them.

---

## Parallel queue (allowed during waits, never ahead of Steps 1–6)

| Item | Why it is safe | Limit |
|---|---|---|
| Run `make release-gate` on a clean clone and observe one CI run | support work | no new features |
| Write the Slate terminal widget source + tests | source-only, no engine needed | cannot be called working |
| Sample QAZ lessons for specialist review | content quality | no catalog changes |
| Draft Vera export/forget design | P2 design | no deletion code |
| Documentation checker and index upkeep | keeps this set alive | no roadmap expansion |
| Publish the QAZ D00–D15 ↔ D01–D21 mapping (QA-046) | documentation only; the live catalog is untouched | no schema or catalog change |

---

## If you have one hour

1. Run `check_plan.py`.
2. Run `make release-gate` and record the result.
3. Open `linux/TODO.md` and pick the first unchecked P0 item.
4. If you have a Debian host, run Step 1.

## If you have one day

Steps 1–3 on GNOME/BIOS. Record the build note and the smoke evidence. Do not start
Plasma.

## If you have one week

Steps 1–6. One edition proved end to end is worth more than three half-built images.

---

## Stop conditions

Stop and report, do not improvise, when:

- the host is not Debian 13.8 amd64 (`/etc/debian_version` exactly `13.8`; any earlier
  point release is refused);
- a package cannot be resolved and pinning would change the edition;
- an install fails and the guest log cannot be retrieved;
- a step would require deleting a snapshot, the Godot shell, or evidence;
- a claim would exceed the evidence level in [`04_GATES.md`](04_GATES.md).

---

## Handoff checklist

- [ ] `check_plan.py` exits 0.
- [ ] `make release-gate` result recorded with date.
- [ ] Build note written for every artifact produced.
- [ ] Every failure and skip stated in the note.
- [ ] Next gate named.
- [ ] No secret, token or credential written into a document.
