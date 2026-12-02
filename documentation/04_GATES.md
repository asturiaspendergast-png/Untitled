# 04 — Gates and evidence

A gate is a question with a yes/no answer and an artifact that proves it. This file
defines the vocabulary. Volumes define their own gates using it.

---

## 1. The evidence ladder

| Level | Name | Proves | Artifact |
|---|---|---|---|
| **E0** | Described | a plan or folder exists | the document itself |
| **E1** | Scaffolded | sources exist, parse, and unit tests pass | test log, `compileall`, `bash -n` |
| **E2** | Built | a toolchain produced an artifact | ISO, APK, binary, `.uasset`, package |
| **E3** | Ran | the artifact executed on a named host or device | serial log, screenshot, transcript |
| **E4** | Proved | the acceptance test for the surface passed and was recorded | dated build note + logs + screenshots |
| **E5** | Released | signed, versioned, documented, reproducible | tag, checksums, release notes, rebuild record |

**Rules**

- Never skip a level. An ISO that was built but not booted is E2, not E4.
- A passing unit test is E1. It is not proof that a screen renders or an installer
  installs.
- “Runs on my machine” is E3 only if the machine, OS, version and command are named.
- A screenshot without a log is weaker than a log with a screenshot. Keep both.

---

## 2. Gate types

| Gate | Question | Minimum evidence |
|---|---|---|
| **Source gate** | Does it parse and pass its own tests? | command + exit 0 + count |
| **Build gate** | Did the toolchain produce the artifact? | file + size + checksum |
| **Boot gate** | Did it start on named firmware/hardware? | serial log + screenshot |
| **Install gate** | Did it install to a blank target? | installer log + target inspection |
| **Session gate** | Did the desktop and apps open? | journal excerpt + screenshots |
| **Content gate** | Does the content validate and cite? | validator output + sample review |
| **Security gate** | Does the control hold under test? | attack/failure test result |
| **Recovery gate** | Can the system return to a prior state? | restore transcript |
| **Release gate** | Is it signed and reproducible? | checksums + rebuild diff |

---

## 3. Per-project gates

| Project | Next gate | Definition |
|---|---|---|
| OS-LINUX | **G-L1** | `make iso-check` exits 0 on a Debian 13.8 amd64 root host; three ISOs and checksums exist |
| OS-LINUX | **G-L2** | `smoke.json` shows 6/6 live boots (3 editions × BIOS/UEFI) |
| OS-LINUX | **G-L3** | 6/6 offline Calamares installs and 6/6 installed first boots |
| OS-LINUX | **G-L4** | All 9 launchers open from an installed desktop; QAZ, Gem, StitchRIP and Vera work with networking disabled |
| OS-LINUX | **G-L5** | Payload `.deb` installs, uninstalls cleanly, and one restore path is exercised |
| OS-LINUX | **G-L6** | Release 0.1.0 signed, reproducible payload, named hardware matrix |
| OS-ANDROID | **G-A1** | APK built on a toolchain host and `apksigner verify` exits 0 |
| OS-ANDROID | **G-A2** | `android_probe --device` passes on a named handset |
| OS-WINDOWS | **G-W1** | Written decision, skeleton and one documented behaviour test |
| OS-MACOS | **G-M1** | Decision, native bundle skeleton and one PTY behaviour test |
| OS-MACOS | **G-M2** | Signed and notarized bundle runs offline on a named Apple Silicon Mac |
| OS-MACOS | **G-M3** | Same payload result on a named Intel Mac |
| OS-BSD | **G-U1** | Decision, FreeBSD `pkg`, `rc.d` service and one PTY test |
| OS-BSD | **G-U2** | Native payload and offline apps on a named FreeBSD host |
| OS-BSD | **G-U3** | Jail storage isolation and ZFS rollback proof |
| OS-EMBEDDED | **G-E1** | Scope/target/RTOS decision and reproducible hello-world image |
| OS-EMBEDDED | **G-E2** | Headless bridge passes the protocol subset and traversal refusal |
| OS-EMBEDDED | **G-E3** | Power-cut recovery, signed update rollback and one named board run |
| SH-TERMINAL | **G-T1** | Each claimed gap is either fixed with a test or listed as a limit |
| SH-SESSION | **G-S1** | Protocol version documented and both clients pass the same conformance test |
| FE-UE5 | **G-U1** | Engine compiles the module and opens the project |
| FE-UE5 | **G-U2** | Hero imports with no missing bones/materials; one frame rendered |
| FE-UE5 | **G-U3** | Real Python terminal renders and accepts input through Slate |
| FE-UE5 | **G-U4** | Measured frame time on named hardware at named resolution |
| VERA | **G-V1** | Export and restore of local state verified; forget produces a receipt |
| QAZ-ACADEMY | **G-Q1** | Named specialist signs off one track, or lists defects |
| QAZ-ACADEMY | **G-Q2** | One learner pilot with recorded evidence |
| INFRA | **G-I1** | Clean clone passes `make release-gate` in CI, observed |
| DOCS | **G-D1** | `check_plan.py` passes and every count matches its table |

---

## 4. Anti-claims

These sentences may not appear in any document, commit message or reply unless the
named artifact exists:

| Forbidden claim | Required artifact |
|---|---|
| “Compiles” | compiler output with exit 0 |
| “Builds in UE5” | editor/UBT log and a `.uasset` |
| “Boots” | serial log and screenshot from the named firmware |
| “Installer works” | install log on a blank disk |
| “Works on hardware” | named machine, kernel, driver, result |
| “Tests pass” | command, count, exit status, date |
| “CI is green” | a run URL or log from the CI system |
| “Secure” | the threat model and the test that failed to break it |
| “Accessible” | the assistive-technology test and its result |
| “Offline” | the run with networking physically disabled |
| “Production ready” | E5 artifacts |

If a claim is close but not proven, write the level: “E2 built, not booted.”

---

## 5. Evidence naming

```text
linux/docs/builds/YYYY-MM-DD.md          # ISO hashes, host, tool versions
linux/build/smoke/<edition>/<firmware>/  # logs and screenshots
applications/evidence/<date>-<surface>/  # browser and interaction results
ue5/build/<date>/                        # import logs, renders, timings
```

A build note carries: date, host OS and version, toolchain versions, exact command,
artifact path, SHA-256, what was observed, what was **not** observed.

---

## 6. Review checklist

Before marking any item done:

1. The exit test was run after the last change.
2. The command and exit status are recorded.
3. The artifact exists at the named path.
4. Any failure or skip is stated, not hidden.
5. The claim’s evidence level is named.
6. No forbidden claim was used.
7. The next gate is named.

A green suite proves internal consistency. It does not prove the content is correct,
the design is good, or the hardware works. Say which one you measured.
