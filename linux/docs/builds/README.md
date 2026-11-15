# Build records

No Linux ISO has been built yet. The first real build note must be named `YYYY-MM-DD.md` and include:

- Debian point release and snapshot date
- live-build version
- host CPU/architecture and whether KVM was used
- exact `make` command
- ISO filename, size, SHA-256, and volume label
- BIOS and UEFI boot result
- Calamares install result and installed-disk boot result
- screenshots or log excerpts for each failed check

The repeatable QEMU smoke runner writes its evidence to `linux/build/smoke/` and a summary to `smoke.json`; if it is run, include the relevant screenshot/log paths and hashes in the dated record. A dry run or a `make check` pass is not a boot/install result.

Do not replace this file with a claim of success. Add a dated record beside it.
