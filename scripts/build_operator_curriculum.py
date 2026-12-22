#!/usr/bin/env python3
"""Build the QAZ operator curriculum data and pages (QAZ-U00 to QAZ-U25).

Units 00-02 are authored to the 13-part standard from the v2.3 source-derived
unit pack. Units 03-25 are scaffolds carrying scope, topics, graph edges and
safety boundaries only. The script is idempotent and refuses to mark a scaffold
as a full lesson pack.
"""
from __future__ import annotations

import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1] / "qaz_academy" / "operator"
UNITS_DIR = ROOT / "units"

UNITS = [
    ("QAZ-U00", "Barebones Linux Build & Terminal Literacy", "Build a minimal Linux system from the terminal and prove you understand every layer you assembled.", "Linux installation, boot chain, filesystems, package verification, audit configuration, hash-chained evidence, tested recovery.", "full", [], [], "Authorized local virtual machine or dedicated lab machine; UEFI Secure Boot must stay on where the workflow supports it."),
    ("QAZ-U01", "Shell Foundations & System Hardening", "Use the shell as a language and harden a small Linux host without breaking your own access.", "Paths and pipelines, permissions and ACLs, users and groups, package trust, firewall and SSH, integrity monitoring, automation, shell scripting.", "full", ["QAZ-U00"], [], "Disposable VM only for permission, user, firewall and SSH experiments; never experiment on system binaries or a remote host you do not own."),
    ("QAZ-U02", "Reconnaissance, Scanning & Enumeration", "Profile a system you are authorized to test, passive first and active second, and report meaning rather than port lists.", "Public records and DNS, certificate transparency, authorized host discovery, service and version detection, fingerprinting, CVE research, written findings.", "full", ["QAZ-U01"], [], "Written authorization only. Active work is limited to lab VMs on a host-only network or explicitly consented public practice hosts; no exploit weaponization."),
    ("QAZ-U03", "Python Systems & Security Engineering", "Write, test and package Python tools that inspect files, parse data and speak over local sockets.", "Python data model, files and safe temporary workspaces, argparse CLIs, structured parsing, unit tests, packaging, socket clients and server contracts.", "scaffold", ["QAZ-U01"], ["QAZ-U02"], "Local lab only; network code targets loopback or lab networks."),
    ("QAZ-U04", "C, C++, Memory & Low-Level Systems", "Build and debug native programs while making memory ownership and undefined behavior visible.", "Compilation and linking, types and layout, pointers and lifetime, arrays and bounds, stack and heap, build flags, sanitizers, debugger workflows.", "scaffold", ["QAZ-U03"], [], "Authorized local lab; defect demonstrations stay bounded and defensive."),
    ("QAZ-U05", "Shell Scripting Across Platforms", "Write portable POSIX shell and compare it honestly with PowerShell semantics.", "Quoting, parameter expansion, exit codes, traps, pipes, process substitution, portability traps, PowerShell objects and pipelines, cross-platform test harnesses.", "scaffold", ["QAZ-U01"], [], "Disposable test directories only."),
    ("QAZ-U06", "Networking, Protocols & Packet Analysis", "Explain what actually crosses the wire and verify it with a deliberate capture.", "Layered models, Ethernet/IP/TCP/UDP, DNS, HTTP, TLS handshake boundaries, capture filters, flow reconstruction, latency and retransmission evidence.", "scaffold", ["QAZ-U03", "QAZ-U05"], [], "Capture only on your own lab network or with explicit written consent."),
    ("QAZ-U07", "Web, API & Application Security", "Build a small API, find one flaw with a documented method, fix it and prove the fix.", "HTTP trust boundaries, authentication versus authorization, input validation, output encoding, session handling, OWASP testing methodology, threat-driven reporting.", "scaffold", ["QAZ-U03", "QAZ-U06"], [], "Test only applications you own or have explicit written permission to test."),
    ("QAZ-U08", "Reverse Engineering & Binary Analysis", "Read a binary you built or are authorized to inspect and explain its behavior from evidence.", "ELF/PE structure, symbols and disassembly, static versus dynamic analysis, debugger tracing, controlled input observation, licensing and authorization boundaries.", "scaffold", ["QAZ-U04"], [], "Only binaries you built, public crackmes, or targets with explicit written permission."),
    ("QAZ-U09", "Cryptography & Trust Systems", "Use vetted cryptographic libraries correctly and reason about trust, keys and protocol failure.", "Hashing, MACs, authenticated encryption, asymmetric keys, signatures, certificates, TLS, key storage, password hashing, never inventing cryptographic primitives.", "scaffold", ["QAZ-U03"], [], "Authorized lab only; no credential cracking against other people's data."),
    ("QAZ-U10", "Windows Internals & PowerShell", "Inspect Windows processes, services, registry and event logs using defensive administration.", "Process and service model, registry structure, event logs, PowerShell pipelines, least privilege, Active Directory concepts, hardening baselines.", "scaffold", ["QAZ-U01", "QAZ-U05"], [], "Your own Windows VM; no changes to shared or production systems."),
    ("QAZ-U11", "Android, Termux & AOSP Foundations", "Explain the Android app sandbox and build a rootless local application without claiming desktop parity.", "Android process and storage model, app lifecycle, intents, scoped storage, Termux boundaries, AOSP layers, rootless constraints, debugging with adb.", "scaffold", ["QAZ-U03", "QAZ-U06"], [], "Your own device or emulator; rootless operations only."),
    ("QAZ-U12", "Linux Kernel & OS Internals", "Connect user-space calls to kernel mechanisms and measure their behavior safely.", "Syscalls, scheduling, virtual memory, filesystems, modules, boot chain, namespaces and cgroups, tracing tools, controlled fault injection.", "scaffold", ["QAZ-U04", "QAZ-U05"], [], "Virtual machine with snapshots only; no kernel experiments on a host you cannot restore."),
    ("QAZ-U13", "Embedded, IoT, RF & Hardware Security", "Understand firmware and constrained-device interfaces through supervised, low-voltage labs.", "Microcontroller basics, firmware images, UART/JTAG, CAN, wireless basics, secure boot, hardware trust boundaries, lab instrumentation.", "scaffold", ["QAZ-U04", "QAZ-U06"], [], "Supervised low-voltage hardware lab; no interference with public radio spectrum or third-party devices."),
    ("QAZ-U14", "Cloud, Containers & DevSecOps", "Build a reproducible pipeline locally and explain the isolation boundary of each component.", "Container images, least-privilege identities, secrets handling, infrastructure as code, CI gates, software supply chain, SBOMs, rollback.", "scaffold", ["QAZ-U03", "QAZ-U06"], [], "Local containers or your own sandbox account; no production credentials."),
    ("QAZ-U15", "Digital Forensics & Incident Response", "Preserve evidence, build a timeline and write findings that separate observation from inference.", "Chain of custody, disk and memory acquisition, log timelines, triage, artefact hashing, reporting, recovery, containment.", "scaffold", ["QAZ-U01", "QAZ-U06"], [], "Practice images and your own systems only."),
    ("QAZ-U16", "Detection Engineering & SIEM", "Turn telemetry into tested detections and measure their false positives.", "Telemetry schemas, log pipelines, detection logic, Sigma-style rules, alert triage, tuning, threat hunting hypotheses, coverage maps.", "scaffold", ["QAZ-U06", "QAZ-U15"], [], "Lab telemetry and synthetic events clearly labelled as test data."),
    ("QAZ-U17", "Threat Modeling & Secure Architecture", "Find trust boundaries and abuse cases before implementation.", "STRIDE, attack trees, data-flow diagrams, trust boundaries, abuse cases, secure design review, risk decisions, architecture records.", "scaffold", ["QAZ-U07", "QAZ-U12"], [], "Design review only; no unauthorized testing."),
    ("QAZ-U18", "Malware Analysis & Safe Sandboxing", "Analyze suspicious behaviour in an isolated environment and document indicators defensively.", "Static indicators, sandbox isolation, behavioural monitoring, artefact capture, safe handling, indicator quality, defensive reporting.", "scaffold", ["QAZ-U04", "QAZ-U08", "QAZ-U15"], [], "Dedicated isolated network and disposable VM; never execute samples on a shared host."),
    ("QAZ-U19", "AI, Machine Learning & AI Security", "Evaluate models and datasets honestly and treat agents and tools as permission systems.", "ML fundamentals, baselines and metrics, dataset provenance, evaluation leakage, adversarial robustness, prompt injection, tool permissions, human escalation.", "scaffold", ["QAZ-U03", "QAZ-U09"], [], "Local models and approved datasets; no unauthorized scraping or private data."),
    ("QAZ-U20", "Game Engines & Real-Time Systems", "Build a small loop with fixed timestep, asset pipeline and measured frame budget.", "Engine loop, rendering pipeline basics, physics stepping, scripting, input, networking models, profiling, frame-time budgets.", "scaffold", ["QAZ-U03", "QAZ-U04"], [], "Local projects only."),
    ("QAZ-U21", "RPG Systems, Simulation & Game AI", "Implement deterministic game state with saves, quests and explainable NPC decisions.", "Dialogue and state machines, behaviour trees, inventories, quests, save formats, deterministic simulation, testable NPC AI.", "scaffold", ["QAZ-U03", "QAZ-U20"], [], "Label simulations as simulations; do not present fixtures as live capabilities."),
    ("QAZ-U22", "Compilers, Programming Languages & DSL Design", "Build a lexer, parser and interpreter and explain each contract between stages.", "Lexing, parsing, ASTs, evaluation, type checking basics, bytecode versus tree-walk interpreters, ABI, DSL design, protocol schemas.", "scaffold", ["QAZ-U03", "QAZ-U04"], [], "Local projects only."),
    ("QAZ-U23", "Mathematics & Formal Reasoning", "Use proof, discrete structures, calculus, linear algebra, probability and numerical methods as engineering tools.", "Logic and proof, sets and relations, combinatorics, graphs, calculus, linear algebra, probability and statistics, numerical error, optimisation.", "scaffold", ["QAZ-U01"], [], "No physical safety boundary; use reproducible calculations and state assumptions."),
    ("QAZ-U24", "Physics, Chemistry, Biology & Botany for Engineers", "Apply physical and life-science models to computation, hardware, simulation and research.", "Mechanics and energy, electricity and signals, chemistry and materials, molecular biology, botany and ecology, measurement uncertainty, model limits.", "scaffold", ["QAZ-U04", "QAZ-U06", "QAZ-U23"], [], "No unsupervised wet-lab or hazardous work; use validated datasets and simulation where appropriate, labelled as such."),
    ("QAZ-U25", "Legacy Capstone & Research Apprenticeship", "Integrate systems, teaching, documentation and review into one reproducible capstone.", "Requirements, architecture, implementation, verification, security review, documentation, teaching artefact, archival release, handover.", "scaffold", ["QAZ-U07", "QAZ-U22", "QAZ-U23", "QAZ-U24"], [], "All prior unit safety boundaries remain in force."),
]

U00 = """# QAZ-U00 — Barebones Linux Build & Terminal Literacy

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
sha256sum ~/qaz_archive/QAZ-U00/logs/environment.txt \\
  ~/qaz_archive/QAZ-U00/logs/build-session.log \\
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
"""

U01 = """# QAZ-U01 — Shell Foundations & System Hardening

> **Track:** Operator curriculum · **Unit:** 01 · **Status:** authored to the 13-part standard · **Prerequisites:** `QAZ-U00`
> **Source basis:** QAZ Academy v2.3 source-derived Unit 01 and QAZ 3.0 charter; rebuilt as an authored candidate.

## 1. Identity and prerequisite check

| Field | Value |
|---|---|
| Unit ID | `QAZ-U01` |
| Capability | Use the shell as a language and harden a small Linux host without breaking access |
| Duration | 30–36 hours across 8 sessions |
| Prerequisites | `QAZ-U00` or equivalent build and terminal evidence |
| Archive path | `archive/operator/QAZ-U01/` |

Work only in a disposable VM. Permission, user, firewall and SSH changes can lock you out of a host you care about. Keep a console or snapshot recovery path open.

## 2. What

Seven linked sections produce seven artifacts and one reusable defensive CLI toolkit:

1. Terminal and filesystem navigation: paths, links, mounts, globs, pipes, redirection and a transcript.
2. Permissions and ownership: `rwx`, octal, `umask`, ACLs, setuid/setgid/sticky, all in a practice tree.
3. Users and groups: two non-root lab identities, least-privilege delegation and an access matrix.
4. Package management: repository trust, signatures, version manifests, update and rollback.
5. Firewall and SSH hardening: listening sockets, key authentication, configuration validation and lockout recovery.
6. Integrity and scheduled automation: file integrity monitoring, audit rules, timers and log rotation.
7. Shell as a language: quoting, arrays, functions, conditionals, loops, traps, exit codes and argument parsing.

## 3. Why

The shell is the operator's control plane. Hardening is not a list of commands copied from a blog; it is a set of changes whose effect on access, evidence and recovery you can explain. A lockout you can recover from is a controlled experiment. A lockout you cannot recover from is an outage.

## 4. How

1. **Build the archive tree.** Create `~/qaz_archive/QAZ-U01/` with subdirectories for each section. Keep every transcript and artifact there.
2. **Exercise path semantics.** Create files with spaces, symlinks, a bind mount if available, and a small directory tree. Answer defined questions with `find` and record the commands.
3. **Run permission experiments in a scratch directory.** Convert between symbolic and octal modes, set and clear ACL entries, and test setgid on a directory. Print the effective permissions after each change.
4. **Create two lab identities.** Give each a different role, configure `sudoers.d` least privilege, and write a matrix of who may do what.
5. **Audit packages.** List installed packages and versions, verify a package signature or repository key state, and record what an update would change before applying it.
6. **Harden SSH in the VM.** Generate a key pair, test key login, validate the configuration, then deliberately break one setting and recover through the console.
7. **Add integrity and scheduling.** Watch a harmless test file with your integrity tool or `auditd`, run a timer that records a snapshot, and confirm both produce evidence.
8. **Write the toolkit.** Build `qaz-toolkit.sh` with a `usage` function, strict argument checks, one reporting command, one validation command and a test run. Run `shellcheck` if available.

## 5. Worked example

```bash
#!/usr/bin/env bash
set -euo pipefail

usage() {
  printf 'usage: %s <report|check> <path>\\n' "${0##*/}" >&2
}

[[ $# -eq 2 ]] || { usage; exit 64; }
mode=$1
path=$2
[[ -e "$path" ]] || { printf 'missing path: %s\\n' "$path" >&2; exit 66; }

case "$mode" in
  report)
    stat -c '%A %a %U:%G %n' -- "$path"
    ;;
  check)
    find "$path" -xdev -type f -perm /022 -print
    ;;
  *)
    usage
    exit 64
    ;;
esac
```

The toolkit reports permissions without changing them. A defensive helper should be safe to run on a path before you decide what to change.

## 6. Terminology and reference sheet

| Term | Working definition |
|---|---|
| `umask` | The mask subtracted from default permissions for newly created files and directories. |
| ACL | An access-control list granting permissions to named users or groups beyond the owner/group/other bits. |
| Sticky bit | On a directory, restricts deletion to the file owner, directory owner or privileged user. |
| `sudoers.d` | A directory of drop-in policy files for delegated privilege. |
| Exit code | The integer status returned by a process; zero means success by convention. |
| `trap` | A shell handler that runs when a signal or exit condition occurs. |
| Integrity baseline | A recorded set of file hashes used to detect later change. |
| Lockout recovery | A tested path back into a host after an access-control mistake. |

## 7. Guided laboratory

**Objective.** Harden SSH on a VM with key-only login for one lab user and prove both success and lockout recovery.

1. Snapshot the VM.
2. Create a second admin path or verify console access.
3. Generate a test key pair in your workspace; install the public key for the lab user.
4. Set `PermitRootLogin no`, `PasswordAuthentication no`, and `PubkeyAuthentication yes` in a drop-in configuration file. Run `sshd -t` before reloading.
5. Verify a new key-based login works in a second terminal, then close the first session only after confirming the second works.
6. In a snapshot, introduce a deliberate syntax or key-path error, reload the service and recover via console. Record the exact error and repair.
7. Save the configuration diff, `ss -lntup` evidence and recovery notes.

**Constraints.** Do not expose the VM's SSH port to the public internet. Do not apply these settings to the host you are connecting from.

## 8. Assignment

Archive: seven section artifacts, the `qaz-toolkit.sh` script with a transcript showing a valid run and a rejected invalid argument, the permission/access matrix, package version manifest, SSH recovery log and an integrity event for a modified test file.

## 9. Acceptance test

| Check | Pass condition |
|---|---|
| Quoting | The toolkit handles a path containing a space without word splitting. |
| Permissions | You explain the difference between `umask` and an ACL using your own observed output. |
| Least privilege | The two lab identities have distinct, documented permissions. |
| SSH | Key login succeeds and password login is refused; recovery from a broken config is recorded. |
| Detection | Changing a harmless test file triggers the recorded integrity or audit event. |
| Failure path | An invalid argument returns a non-zero exit code and prints usage to stderr. |

## 10. Troubleshooting

| Symptom | First move |
|---|---|
| `Permission denied` despite `chmod` | Check ownership, ACL entries and parent-directory execute permission. |
| SSH refuses the key | Check file ownership and modes on `.ssh`, `authorized_keys` and the home directory, then read the server log. |
| Script behaves differently with spaces | Quote expansions and use arrays instead of unquoted command substitution. |
| Integrity check floods with changes | Narrow the watched path and record a fresh baseline after reviewing expected changes. |
| Locked out of sudo | Use the console or recovery snapshot; inspect the sudoers drop-in syntax with `visudo -c`. |

## 11. Mentor log

Record the section, artifact, observed result, first failure, diagnosis, correction, verification and residual limitation. Finish with: "I can restore access to this VM by ______."

## 12. Bibliography

- [GNU Bash Manual](https://www.gnu.org/software/bash/manual/) — shell language and expansion rules.
- [GNU Coreutils Manual](https://www.gnu.org/software/coreutils/manual/) — utility behavior.
- [OpenSSH Manuals](https://www.openssh.com/manual.html) — server and client configuration.
- [ShellCheck](https://www.shellcheck.net/) — static analysis for shell scripts.

Record exact versions and page sections in the archive.

## 13. Archive and next dependency

Archive path: `archive/operator/QAZ-U01/`. Commit all artifacts in a signed commit. **Next dependency:** `QAZ-U02` — Reconnaissance, Scanning & Enumeration, which uses the shell and lab VM skills from this unit.
"""

U02 = """# QAZ-U02 — Reconnaissance, Scanning & Enumeration

> **Track:** Operator curriculum · **Unit:** 02 · **Status:** authored to the 13-part standard · **Prerequisites:** `QAZ-U01`
> **Source basis:** QAZ Academy v2.3 source-derived Unit 02 and QAZ 3.0 charter; rebuilt with the authorization gate made explicit.

## 1. Identity and prerequisite check

| Field | Value |
|---|---|
| Unit ID | `QAZ-U02` |
| Capability | Profile an authorized system, passive first and active second, and report what the evidence means |
| Duration | 20–24 hours across 6 sessions |
| Prerequisites | `QAZ-U01`; a lab VM on a host-only network you control |
| Archive path | `archive/operator/QAZ-U02/` |

**Authorization gate.** Before any active step, write the target, the network boundary, the owner or authorizer, the permitted techniques, the time window and the stop condition in `scope.md`. Active work is permitted only against your own lab VM or an explicitly consented practice host. If you cannot name who authorized the test, stop at passive public-record review.

## 2. What

You build a one-page passive profile from public records, run a scoped active scan against your own lab, enumerate services and versions, research findings against public vulnerability records, and write a report that prioritizes meaning and remediation over a raw list of open ports. This unit does not teach exploit development or weaponization.

## 3. Why

A port scan answers "what is listening?" It does not answer "what is safe?" Reporting is the product: scope, method, findings, evidence, risk and recommended order of repair. Separating passive collection from active traffic also protects third parties and makes your own evidence easier to reason about.

## 4. How

1. **Write `scope.md`.** Name the target, authorization, allowed techniques and stop time. Keep it in the archive.
2. **Passive collection.** For a domain you control or a public practice domain, collect registration data, DNS records (`A`, `AAAA`, `MX`, `TXT`, `NS`), and certificate-transparency entries. Send no packets to the target host.
3. **Baseline the lab.** Record the lab VM's own interface and service inventory from inside the VM. This gives ground truth for the scan.
4. **Active host discovery and scan.** On the host-only lab network, run host discovery and a bounded port scan, then service/version detection. Capture the exact command and output.
5. **Enumerate.** Compare open ports with the services configured inside the VM. Grab a banner only from the lab service and compare it with the process actually running.
6. **Map findings.** For each service and version, write what it is, what exposure it represents, and whether a public vulnerability record is relevant. A CVE lookup is a research lead, not proof of exploitability.
7. **Write the report.** Use the structure in section 8. End with the fix order and a re-test plan.

## 5. Worked example

```bash
# scope.md exists and names the lab VM address before this runs.
target="192.0.2.10"   # documentation placeholder; replace with your lab address

# Passive record: public DNS answers, no packets to the host.
dig +short A example.org > passive-dns-A.txt
dig +short MX example.org > passive-dns-MX.txt

# Active lab work: host discovery and top-port scan on the host-only network.
nmap -sn "$target" -oN active-discovery.txt
nmap -sV --top-ports 100 "$target" -oN active-service-scan.txt

# Authorized lab banner check for a port you observed.
nc -nv -w 3 "$target" 22 < /dev/null | head -n 3 > banner-22.txt || true
```

Replace `example.org` with a domain you control or a documented public practice domain, and replace the lab address after writing `scope.md`.

## 6. Terminology and reference sheet

| Term | Working definition |
|---|---|
| Passive reconnaissance | Collection from existing public records without contacting the target host. |
| Active scanning | Sending packets to the target to observe its responses. |
| Host discovery | Determining whether a host is reachable on the network. |
| Service detection | Matching response behavior to a service and, when possible, a version. |
| Banner | A string a service sends when a client connects; it can be inaccurate. |
| Scope of authorization | The written boundary that defines what may be tested and when. |
| Finding | A statement that links evidence to impact and a recommended action. |

## 7. Guided laboratory

**Objective.** Produce a defensible recon report for one lab VM and one domain you control.

1. Build a host-only network with one target VM and one analyst VM, broken out from the normal network.
2. Inside the target VM, list what should be exposed and why (for example SSH only).
3. From the analyst VM, verify the target address and write `scope.md` with a time window.
4. Run passive DNS checks on your own domain first, then active discovery and a bounded scan on the target VM.
5. Choose one open service. Compare its banner to the actual process and configuration inside the target VM.
6. Write one finding as: observation, evidence, meaning, risk, recommended fix, re-test command.
7. Stop at the end of the time window and add a cleanup note.

**Constraints.** Host-only network only. No scans of public addresses other than a service that explicitly consents. No exploit code, credential attempts or denial-of-service traffic.

## 8. Assignment

Archive:

1. `scope.md` with authorization and time window.
2. Passive profile for your own domain: DNS records and certificate-transparency findings.
3. Raw active scan output with exact commands.
4. Service enumeration notes with at least one banner-versus-process comparison.
5. A one-page report: scope, method, findings, likely risk, fix order and re-test plan.
6. A short paragraph separating observation from inference.

## 9. Acceptance test

| Check | Pass condition |
|---|---|
| Authorization | `scope.md` names the target, authorizer, techniques and window before any active step. |
| Passive first | Passive artifacts show no packets were sent to the target host. |
| Evidence | Every reported finding cites a raw artifact and says what it supports. |
| Meaning | The report explains what each open port is and whether it is expected, not just that it is open. |
| Failure path | The report names at least one uncertainty or unverified version string and how to resolve it. |
| Safety | No exploit payload, credential attack or out-of-scope host appears in the archive. |

## 10. Troubleshooting

| Symptom | First move |
|---|---|
| Scan shows no ports | Confirm the target is up, the host-only network is attached, and the guest firewall allows the lab source. |
| Version looks wrong | Compare banner, service behavior and the installed package version inside the VM. |
| Results include the analyst host | Narrow the target list and document the network layout. |
| Report reads like a port list | Rewrite each line as observation → meaning → risk → action. |

## 11. Mentor log

Record scope, target, evidence, first uncertain finding, how you resolved it, and what you would refuse to do without new written authorization.

## 12. Bibliography

- [Nmap Reference Guide](https://nmap.org/book/man.html) — scan options and output interpretation.
- [OWASP Web Security Testing Guide](https://owasp.org/www-project-web-security-testing-guide/) — authorized testing methodology, not permission.
- [NIST Cybersecurity Framework](https://www.nist.gov/cyberframework) — risk and governance framing.
- [MITRE ATT&CK](https://attack.mitre.org/) — vocabulary for techniques.

## 13. Archive and next dependency

Archive path: `archive/operator/QAZ-U02/`. Commit scope, raw outputs, report and mentor log. **Next dependency:** `QAZ-U03` — Python Systems & Security Engineering, which turns manual evidence collection into tested tools.
"""

FULL_PAGES = {"QAZ-U00": U00, "QAZ-U01": U01, "QAZ-U02": U02}


def main() -> None:
    UNITS_DIR.mkdir(parents=True, exist_ok=True)
    meta = []
    for uid, title, scope, topics, status, hard, soft, boundary in UNITS:
        order = int(uid[-2:])
        meta.append({
            "id": uid, "order": order, "title": title, "scope": scope,
            "topics": topics, "status": status, "hard_prereqs": hard,
            "soft_prereqs": soft, "safety_boundary": boundary,
            "standard": "13-part" if status == "full" else "scaffold",
            "source": "QAZ 3.0 Master Plan 26-unit computing map in the QAZ charter archive; Units 00-02 rebuilt from the QAZ Academy v2.3 source-derived unit pack.",
        })
        if status == "full":
            (UNITS_DIR / f"{uid}.md").write_text(FULL_PAGES[uid], encoding="utf-8")
            continue
        prereqs = ", ".join(f"`{p}`" for p in hard) or "entry point"
        soft = ", ".join(f"`{p}`" for p in soft) or "none"
        topic_lines = "\n".join(f"- {item.strip()}" for item in topics.split(","))
        body = f"""# {uid} — {title}

> **Track:** Operator curriculum · **Unit:** {order:02d} · **Status:** scaffold, not yet a full 13-part pack · **Prerequisites:** {prereqs}

## 1. Identity and scope

| Field | Value |
|---|---|
| Unit ID | `{uid}` |
| Order | {order:02d} of 25 |
| Scope | {scope} |
| Status | Scaffold. The unit exists in the prerequisite graph and names its scope, topics and safety boundary; full lessons, laboratories and acceptance tasks are not authored yet. |

**Soft prerequisites:** {soft}

## 2. Topics to author

{topic_lines}

## 3. Safety boundary

{boundary}

## 4. Prerequisite audit

Hard prerequisites: {prereqs}. This unit may not be attempted until every hard prerequisite has evidence. Soft prerequisites inform route order only.

## 5. Related academy material

Existing QAZ Academy track lessons may be used as provisional reading and practice while this unit awaits authoring. Map a lesson to this unit only after checking that its task and evidence match the scope above. A related lesson is not completion of this unit.

## 6. Authoring checklist

- [ ] Write sections 1–13 to the QAZ 13-part standard.
- [ ] Build a bounded laboratory with an observable artifact.
- [ ] Add an acceptance test that includes a failure path.
- [ ] Record primary sources with exact sections and access dates.
- [ ] Set the mastery target and evidence requirements.
- [ ] Obtain subject review before changing status from scaffold to authored or reviewed.

## 7. Source basis

QAZ 3.0 Master Plan 26-unit computing map, carried in the QAZ charter archive. Full lessons await authoring and review.

## 8. Next dependency

Open units in numeric order unless a prerequisite audit places the learner elsewhere. This scaffold is complete when its metadata, graph edges and safety boundary validate; it is not a claim that the subject is taught.
"""
        (UNITS_DIR / f"{uid}.md").write_text(body, encoding="utf-8")

    payload = {
        "schema": 1,
        "source": "QAZ 3.0 Master Plan (26-unit computing charter) and QAZ Academy v2.3 source-derived Units 00-16 pack",
        "note": "Units 00-02 are authored to the 13-part standard as candidates. Units 03-25 are scaffolds with scope, topics, prerequisite edges and safety boundaries; they are not full lesson packs.",
        "units": meta,
    }
    (ROOT.parent / "data" / "operator_units.json").write_text(
        json.dumps(payload, indent=2, ensure_ascii=False) + "\n", encoding="utf-8"
    )
    rows = "\n".join(
        f"| [{u['id']}](units/{u['id']}.md) | {u['title']} | {u['status']} | {', '.join(u['hard_prereqs']) or '—'} |"
        for u in meta
    )
    readme = f"""# QAZ Operator Curriculum — QAZ-U00 to QAZ-U25

**Status:** Units 00–02 authored to the 13-part standard as candidates; Units 03–25 are scaffolds.
**Source:** QAZ 3.0 Master Plan 26-unit computing map, carried in the QAZ charter archive, plus the v2.3 source-derived Units 00–16 teaching pack.

| Unit | Title | Status | Hard prerequisites |
|---|---|---|---|
{rows}

## Rules

- A scaffold is not a lesson. Only units marked `full` claim the 13-part standard.
- Hard prerequisites block progression until evidence exists. Soft prerequisites only inform routing.
- Units 02, 07, 08, 09, 11, 12, 13, 15, 16, 17 and 18 carry explicit authorization or lab-isolation boundaries. Those boundaries are part of the unit, not optional advice.
- The operator curriculum does not replace the four academy tracks. It is a sequencing overlay across computing, systems and security.
- No mastery is awarded from reading a page or passing a multiple-choice quiz.
"""
    (ROOT / "README.md").write_text(readme, encoding="utf-8")
    print(f"wrote {len(meta)} units")


if __name__ == "__main__":
    main()
