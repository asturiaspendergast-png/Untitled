# Recovery design (`stitchreaperos recover`)

**Status: design only.** No `stitchreaperos recover` command is shipped, no
backup or restore UI exists, and no recovery has been run. This document is the
OS-T-016 exit artifact: it names what recovery would restore and what it would
not, so a later implementation cannot quietly widen its scope.

`make recovery-design` validates [`config/recovery-policy.json`](../config/recovery-policy.json).
The policy is the machine-readable source for this page; the validator rejects a
missing exclusion, a network input, a URL or non-string input, a non-local
source, a missing rollback step or a design that claims a shipped command. The
input policy is enforced by `tests/test_recovery_design.py`:
`test_url_or_non_string_input_is_rejected` fails if `inputs.required` or
`inputs.optional` accepts a URL or non-string value.

## What recovery would restore

| Restored group | Source | Verification | Method |
|---|---|---|---|
| Payload files | Local payload `.deb` | SHA-256 in the local recovery manifest | Install the package after stopping the user service |
| User state | Optional local state archive | SHA-256 in the local recovery manifest | Restore only named QAZ Academy progress, Gem workbooks and Vera state directories |
| Unit and launchers | Local payload `.deb` | The package file list | The package owns the user unit, wrappers and application entries |

Recovery is deliberately narrow. It is a payload-and-state repair, not a
reinstallation, a partition tool or a backup service.

## What recovery would not restore

- **Operating-system packages, kernel and firmware.** Those belong to the
  installed Debian base and its package manager.
- **Bootloader, partition table and filesystem.** A broken boot path needs the
  live image or installer, not this command.
- **Disk-encryption keys and passwords.** Recovery never asks for or stores them.
- **User accounts, groups and login sessions.** Account repair is outside the
  payload contract.
- **Network configuration and external services.** Recovery does not restore them.
- **Deleted or never-backed-up data.** No tool can restore what was not saved.

## Inputs and trust boundary

Required inputs are a local payload `.deb` and a local recovery manifest.
A local state archive is optional. The manifest records a SHA-256 for every
input; the command must verify every hash before it stops a service or writes a
file. `inputs.network` is `false`: recovery never downloads a package, a key or a
manifest. A bundle from another machine is accepted only if it is copied locally
and its hashes match.

## Ordered flow

1. Read the local recovery manifest and verify every SHA-256 before changing
   anything.
2. Refuse a missing, corrupt or version-incompatible bundle.
3. Stop `stitchreaperos-host.service` and record the current package version.
4. Copy the current payload and selected state to a local rollback directory.
5. Install the verified payload package from the local `.deb`.
6. Restore only the selected state directories.
7. Run `stitchreaperos status` and `stitchreaperos doctor`; on failure restore
   the rollback copy.

Steps 3–7 are the point of no return. A failure before step 3 leaves the system
untouched; a failure after it must end in the rollback copy, not a half-restored
payload.

## Failure cases

- The bundle or a checksum is missing or corrupt.
- The package version is incompatible with the running system.
- The user service will not stop.
- The rollback copy cannot be written.
- `status` or `doctor` fails after the restore.

The design does not define a repair for these cases beyond refusing the bundle or
restoring the rollback copy. A future implementation must add a transcript and a
tested rollback, not just a success path.

## What this milestone proves

- A named command, `stitchreaperos recover`, has a written scope.
- The restore set is limited to payload, selected user state, and the unit and
  launchers.
- OS packages, boot structures, encryption keys, accounts, network and deleted
  data are explicitly excluded.
- The six exclusions, seven flow steps, five failure cases and four
  unimplemented items are checked by `make recovery-design`.
- URL and non-string values in `inputs.required` or `inputs.optional` are
  rejected; `test_url_or_non_string_input_is_rejected` fails if that guard is
  removed.

## What remains unmeasured

The command, backup/restore UI, installed-system recovery, rollback transcript
and hardware test do not exist. The policy is a design gate, not evidence that a
recovery works. The live image remains the supported rollback path until a
source-side command and an installed-system test exist.
