# QAZ-U12 — Linux Kernel & OS Internals

> **Track:** Operator curriculum · **Unit:** 12 · **Status:** scaffold, not yet a full 13-part pack · **Prerequisites:** `QAZ-U04`, `QAZ-U05`

## 1. Identity and scope

| Field | Value |
|---|---|
| Unit ID | `QAZ-U12` |
| Order | 12 of 25 |
| Scope | Connect user-space calls to kernel mechanisms and measure their behavior safely. |
| Status | Scaffold. The unit exists in the prerequisite graph and names its scope, topics and safety boundary; full lessons, laboratories and acceptance tasks are not authored yet. |

**Soft prerequisites:** none

## 2. Topics to author

- Syscalls
- scheduling
- virtual memory
- filesystems
- modules
- boot chain
- namespaces and cgroups
- tracing tools
- controlled fault injection.

## 3. Safety boundary

Virtual machine with snapshots only; no kernel experiments on a host you cannot restore.

## 4. Prerequisite audit

Hard prerequisites: `QAZ-U04`, `QAZ-U05`. This unit may not be attempted until every hard prerequisite has evidence. Soft prerequisites inform route order only.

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
