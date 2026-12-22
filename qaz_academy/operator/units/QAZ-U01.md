# QAZ-U01 — Shell Foundations & System Hardening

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
  printf 'usage: %s <report|check> <path>\n' "${0##*/}" >&2
}

[[ $# -eq 2 ]] || { usage; exit 64; }
mode=$1
path=$2
[[ -e "$path" ]] || { printf 'missing path: %s\n' "$path" >&2; exit 66; }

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
