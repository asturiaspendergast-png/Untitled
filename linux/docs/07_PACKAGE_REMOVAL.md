# Package removal

A removal is a change to the image recipe, not a local uninstall. It is complete
only when the package-list line and the package-ledger row are gone **together**
and the ledger gate still passes. A one-sided edit is the common failure: the
ledger then reports a stale row or an unrecorded package, and the next stage or
release carries a package nobody recorded.

`config/package-removal.json` names the packages the image cannot lose. Every
other package may be removed with this procedure. The record is a decision, not
a suggestion: a protected package is refused by the tool and by review.

## Protected capabilities

| Package | Capability | In-repo evidence |
|---|---|---|
| `python3` | payload runtime for the wrapper, status, doctor, help and hardware report | `overlay/usr/local/bin/stitchreaperos` |
| `chromium` | the single web runtime behind the shell, Gem, QAZ Academy and Vera surfaces | `overlay/usr/share/applications/stitchreaperos-browser.desktop` |
| `xdg-utils` | `xdg-open` serves the offline help pages and local surfaces | `overlay/usr/local/bin/stitchreaperos-help` |
| `systemd` | user and system units supervise the local host and the smoke service | `overlay/usr/lib/systemd/user/stitchreaperos-host.service` |
| `locales` | generates the `en_US.UTF-8` locale the defaults and session require | `overlay/etc/locale.gen` |
| `calamares` | the installer engine; StitchReaper branding is overlaid on it | `branding/calamares/branding/stitchreaperos/branding.desc` |
| `calamares-settings-debian` | owns the install sequence; the hook fails without its `settings.conf` | `config/common/hooks/20-calamares.hook.chroot` |
| `grub-pc-bin` | offline BIOS install; the bootloader helper requires the `i386-pc` module set | `overlay/usr/share/calamares/helpers/calamares-bootloader-config` |
| `grub-efi-amd64-bin` | offline UEFI install; the helper requires the `x86_64-efi` module set | `overlay/usr/share/calamares/helpers/calamares-bootloader-config` |

Adding a protected row requires a file or hook in this tree that fails without
the package. “It feels important” is not evidence.

## Procedure

1. **Name the user task the removal serves**, in one sentence. A removal with no
   user-visible reason is churn.
2. **Check the record.** `python3 scripts/package_removal.py --package NAME`
   prints the list files and ledger group, or refuses with the protected
   capability. Do not edit a refused package; change the record only with new
   evidence.
3. **Check the edition cost.** A package used by one edition must be removed from
   that edition's list, not the shared base.
4. **Remove both halves together.**
   ```bash
   cd linux
   python3 scripts/package_removal.py --package NAME --apply
   ```
   `--apply` edits every list line and the ledger row, then re-validates the
   ledger. If validation fails, it restores both files and exits non-zero. By
   hand is allowed; the two edits must land in the same change.
5. **Re-run the same gates a normal change needs.**
   ```bash
   make package-ledger     # the removal is recorded on both sides
   make package-removal    # every remaining package is protected or removable
   make payload-deps       # the payload .deb does not depend on the removed package
   make stage-gnome        # staging, payload budget and locale defaults still pass
   make check              # the full unprivileged suite
   ```
6. **Rebuild and boot before claiming the image still works.** Removing a
   package can remove a library, a session helper or a font. Only an ISO boot
   and an install prove otherwise; the source gates do not.
7. **Record the removal** in the change description: package, reason, edition,
   and the gate output.

## What `make package-removal` proves

It iterates every package-list entry:

- a protected package must be present in a list and the ledger, and its evidence
  file must exist;
- every other package is removed from a disposable copy of `config/` — list line
  and ledger row — and the ledger gate is re-validated on that copy;
- a ledger package with no list line fails the check.

The real tree is never edited by the check. It reports the package count, the
protected count and the removable simulations that passed.

## What it does not prove

- No `apt`, `dpkg` or installed-system removal is run. The package is removed
  from the recipe, not from a machine.
- No ISO is rebuilt and no session is booted, so a removed library or helper
  that only shows up at runtime is not detected here.
- The ledger gate is necessary, not sufficient: it proves the record is
  consistent, not that the desktop still starts.
- It does not resolve reverse dependencies inside Debian's archive. A package
  another installed package needs at runtime is caught by the rebuild and boot,
  not by this check.

## Rollback

`--apply` restores both files when the ledger gate fails. If the change was
already committed and a later gate fails, restore the list line and the ledger
row from the previous revision together; do not restore one without the other.
