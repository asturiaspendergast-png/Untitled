# QAZ-U00 — Barebones Linux Build & Terminal Literacy

> **Track:** Operator curriculum · **Unit:** 00 · **Status:** authored to the 13-part standard · **Prerequisites:** entry point
> **Source basis:** QAZ Academy v2.3 source-derived Unit 00 and QAZ 3.0 charter; rebuilt as an authored candidate.

## 1. Identity and prerequisite check

| Field | Value |
|---|---|
| Unit ID | `QAZ-U00` |
| Capability | Build a minimal Linux system from the terminal and prove each layer |
| Level | Entry operator; no prior Linux unit required |
| Duration | 24–30 hours across 8 sessions |
| Prerequisites | Entry point. You need a virtual machine manager or a dedicated disposable machine and permission to reinstall it. |
| Archive path | `archive/operator/QAZ-U00/` |

Confirm the boundary before starting: both the build and the recovery test happen on a VM or a dedicated machine you can erase. If you cannot describe how to restore the machine, do not start the clock.

## 2. What

You assemble a CLI-only Arch Linux system, record what each stage installed and why, configure audit evidence, and prove that you can rebuild the result from your own notes. The deliverable is not an installed desktop. It is a build report, an environment report, source-verification evidence, an audit configuration, one finalized hash-chained evidence archive, a signed Git history, and a recovery procedure you actually ran.

## 3. Why

Prebuilt stacks hide the chain from firmware to kernel to user space. When a package, boot loader or permission decision fails later, an operator who assembled the chain knows which boundary failed. Build discipline also separates evidence from memory: a shell history is a convenience, not a forensic record.

## 4. How

1. **Plan the target.** Write the VM or machine identity, disk layout, boot mode, network requirement and recovery point. Keep Secure Boot on if the workflow supports it; do not disable a security feature out of habit.
2. **Install the base.** Boot the installer or live medium, partition the disk, mount the target, install the base system, generate `fstab`, set the boot loader and create one administrative user. Record the exact commands and mirror.
3. **Verify what you compiled or installed.** For any source-built component, record the source URL, version, retrieved archive hash and signature result. For repository packages, record the mirror and package versions.
4. **Bring up the network and updates.** Configure the network, verify DNS resolution, refresh package metadata and record the package manifest.
5. **Add an audit layer.** Configure `auditd` or an equivalent system audit tool for a small set of meaningful events. Test that one harmless file change is reported.
6. **Finalize the evidence.** Write logs to a staging directory. Close the session, compute hashes, write a manifest, and archive the finished evidence.
7. **Test recovery.** Snapshot or wipe a disposable copy, restore or rebuild from your documentation, and record what your notes omitted.
8. **Commit.** Put the notes, manifest and hashes under version control in a signed commit.

Do not apply immutable attributes to a live log directory or to `/etc/passwd` or `/etc/shadow` while a build is active. Demonstrate an immutable file in a disposable directory only, then remove the attribute.

## 5. Worked example

```bash
# In the VM, create the evidence staging tree.
mkdir -p ~/qaz_archive/QAZ-U00/{logs,hashes,manifest}

# Capture environment facts.
{
  uname -a
  cat /etc/os-release
  lsblk -f
  pacman -Qqe 2>/dev/null || dpkg-query -W 2>/dev/null
} > ~/qaz_archive/QAZ-U00/logs/environment.txt

# Stage a completed evidence file, hash it, and record the hash.
cp /tmp/build-session.log ~/qaz_archive/QAZ-U00/logs/
sha256sum ~/qaz_archive/QAZ-U00/logs/environment.txt \
  ~/qaz_archive/QAZ-U00/logs/build-session.log \
  > ~/qaz_archive/QAZ-U00/hashes/SHA256SUMS

# Verify the recorded hashes before archiving.
(cd ~/qaz_archive/QAZ-U00 && sha256sum -c hashes/SHA256SUMS)
```

The manifest lists each file, its purpose and its hash. Signing or committing the manifest after hashing is what makes later changes visible.

## 6. Terminology and reference sheet

| Term | Working definition |
|---|---|
| Boot chain | The ordered handoff from firmware to boot loader, kernel and user space; each stage trusts the next. |
| Mount point | A directory where a filesystem becomes part of the single directory tree. |
| Package manifest | The recorded set of installed packages and versions used to reproduce an environment. |
| Audit rule | A configured policy that tells the kernel or audit daemon which events to record. |
| Immutable attribute | A filesystem flag that blocks writes, including writes a live logging process needs. |
| Evidence archive | A closed set of files with hashes and provenance, finalized after collection. |
| Recovery test | A real restore or rebuild performed from the written plan. |

## 7. Guided laboratory

**Objective.** Produce a bootable CLI-only Linux VM with an audit rule that detects a harmless file change.

**Materials.** A VM manager, an Arch Linux installer image, a second disposable snapshot, and a local text editor. Debian is an allowed comparison target if you also record which steps are distro-specific.

**Steps.**

1. Create a VM with a 20 GB virtual disk and at least 2 GB RAM. Keep UEFI Secure Boot enabled.
2. Install a minimal base system. Do not install a desktop environment.
3. Boot the installed system, configure networking, and verify `ip`, `ping` to a documented host, and DNS with `getent hosts`.
4. Create a test file in your home directory. Add a watch rule for it in the audit configuration, reload the rule, modify the file and find the resulting event in the audit log.
5. Snapshot the VM, break the boot configuration in the snapshot, and repair it from your notes. Delete the broken snapshot after recording the repair.
6. Run the hashing and manifest steps from section 5.

**Constraints.** Do not change Secure Boot settings unless your documented workflow cannot proceed. Do not run commands from this unit on a machine you do not own.

## 8. Assignment

Produce and archive all seven items:

1. A build report that explains each stage and names one thing that failed or surprised you.
2. An environment report with kernel, architecture, disk layout, boot mode and installed package versions.
3. Source-verification evidence for every source-built component, or a statement that no component was source-built.
4. An audit configuration plus one captured audit event for your test file.
5. A finalized archive containing the reports, hash manifest and verification output.
6. A tested recovery or rebuild method with commands and the measured time to restore.
7. A signed Git commit of the archive.

## 9. Acceptance test

| Check | Pass condition |
|---|---|
| Boot | The installed VM boots to a terminal login without the installer medium. |
| Network | DNS resolution and package metadata refresh succeed. |
| Integrity | `sha256sum -c` reports OK for every archived file. |
| Audit | The harmless file change appears in the audit evidence with a timestamp. |
| Recovery | A second person can follow the recovery notes and restore a working boot. |
| Failure path | You document one deliberate boot or configuration break and its repair. |

A build report without the recovery test is incomplete.

## 10. Troubleshooting

| Symptom | First move |
|---|---|
| Boot loader drops to a prompt | Check the partition UUIDs in `fstab` and the boot-loader configuration against `lsblk -f`. |
| No network after install | Check the interface name with `ip link`, enable it, and verify the DHCP client or static configuration. |
| Audit event missing | Confirm the rule loaded, the watched path exists, and the audit service is running. |
| Hash check fails | Identify the changed file; do not overwrite the manifest. Decide whether the file changed after finalization or the manifest was wrong. |
| Recovery notes fail | Record the missing step and repair the notes before calling the unit complete. |

## 11. Mentor log

```text
QAZ // MENTOR LOG
Unit: QAZ-U00
Build target: ____________________
Artifact: ________________________
Observed result: _________________
First failure: ___________________
Diagnosis: _______________________
Correction: ______________________
Verification: ____________________
Residual limitation: _____________
Next unit: QAZ-U01
```

Mentor prompts: Which stage did you understand least before starting? What did the recovery test reveal? Which evidence would change if the mirror were compromised?

## 12. Bibliography

- [Arch Linux Installation Guide](https://wiki.archlinux.org/title/Installation_guide) — primary operational reference for the installer and boot chain.
- [Arch Wiki — General Recommendations](https://wiki.archlinux.org/title/General_recommendations) — system administration baseline.
- [Linux Kernel Documentation](https://docs.kernel.org/) — primary concepts for boot, filesystems and audit.
- [GNU Coreutils Manual](https://www.gnu.org/software/coreutils/manual/) — exact behavior of hashing and file utilities.

Record the exact page section and access date in your archive. A link is a lead, not a verified citation.

## 13. Archive and next dependency

Archive path: `archive/operator/QAZ-U00/`. Commit the build notes, manifest, hashes and audit evidence in one signed commit. Tag the first attempt `attempt-1`; never rewrite it.

**Next dependency:** `QAZ-U01` — Shell Foundations & System Hardening. Unit 01 assumes you can boot the system, use the package manager and read an audit event.
