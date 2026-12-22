# QAZ GEMSTONE — Safe Freebuff / Codebuff Contribution Workflow

## Purpose

This guide covers optional code suggestions or scripts obtained from Freebuff/Codebuff or other coding agents. These tools are assistants, not trusted authorities or replacement architects. Their output must fit QAZ's existing architecture, license obligations and tests.

## Safe contribution procedure

1. Keep a protected, known-good Git branch/tag before trying external code.
2. Create a separate feature branch or Git worktree for each isolated suggestion.
3. Remove signing keystores, passwords, API keys, private model files, personal documents and production credentials from the working tree before giving a repository to any cloud agent.
4. Check the exact agent mode and data-handling settings. Local/desktop and hosted/cloud modes may have different data exposure.
5. Give the agent one bounded task and the relevant source files, tests and architecture rule. Do not ask it to rewrite all of QAZ at once.
6. Require a plan before edits: files to change, interfaces, risk, tests and rollback.
7. Ask the agent to preserve applicationId, namespace, signer, Room data, version monotonicity and no-Termux/no-tmux rules.
8. Inspect all diffs, generated dependencies, network calls, permissions and executable/native artifacts.
9. Check licenses and source provenance before accepting copied or adapted code.
10. Run formatting, tests, lint, preflight, platform build and security tests relevant to the change.
11. Run the device/OS acceptance step when the feature touches native/platform behavior.
12. Merge only after review; otherwise discard the worktree/branch.

## Never allow an agent to do these without explicit review

- reset Android versionCode downward
- replace or regenerate signing keys
- rewrite all Gradle configuration
- perform destructive Room/database migrations
- delete `docs/old_version_records/`
- bulk rename package names or applicationId
- add root, Magisk, Termux or tmux requirements
- download arbitrary models or native binaries from unpinned URLs
- load arbitrary DEX/JAR/SO plugins
- add analytics, cloud AI, telemetry uploads or microphone capture without explicit approval
- claim Windows/Linux/Web support from Android-only source
- mark tests passed when they were skipped or never run

## Suggested agent prompt template

```text
Inspect only the named QAZ subsystem and its tests.
Do not modify unrelated modules.
First report current implementation, dependencies, security boundaries and missing behavior.
Propose the smallest reversible patch.
Preserve application ID, namespace, signing identity, Room data, monotonic Android versionCode,
rootless/offline-first behavior and the no-Termux/no-tmux rule.
Do not add network services, permissions, dependencies or executable plugin loading without approval.
After implementation, run the listed tests and report exact commands, exit codes, changed files,
known limitations and rollback instructions. Never claim unexecuted tests passed.
All generated code is a suggestion until reviewed and accepted by the project owner.
```

## Freebuff/Codebuff-specific notes

The Freebuff/Codebuff product surface, agent behavior, privacy terms and CLI instructions can change. Verify its official documentation immediately before use. Treat hosted agents as having access to whatever source/configuration you share with them. Use a private branch and remove secrets before granting repository access. If the tool offers parallel agents/worktrees, assign separate modules and have one reviewer reconcile conflicts; do not let multiple agents edit the same central ViewModel/Gradle/version files simultaneously.

## Local helper scripts

If an external agent provides a script, add it under a purpose-specific folder (`scripts/audit`, `scripts/build`, `scripts/release`, `scripts/docs`, `scripts/assets`) only after review. Each script must document inputs, outputs, side effects, required permissions, network access, exit codes and tests. Prefer dry-run and explicit output paths. Never hide errors with catch-all `pass`, empty shell handlers or `|| true` in release gates.
