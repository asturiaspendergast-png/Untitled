# QAZ-U02 — Reconnaissance, Scanning & Enumeration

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
