# Known issues

Generated from the blocked and partial rows in
[V01.02](../../documentation/volumes/V01_OPERATING_SYSTEMS/V01.02_LINUX_ROADMAP.md).
Do not edit by hand; run `make known-issues`.

Open items: 62 (blocked or partial); the other 24 are done.

Scope: rows with a State column only. The 50 Phase L10 rows
(OS-L-087–OS-L-136) have none yet, so V01.02 counts them as open/blocked:
24 done, 5 partial and 107 open/blocked of 136 ids.

| State | ID | Phase | Gate / prerequisite |
| --- | --- | --- | --- |
| PARTIAL | OS-L-004 | L0 | Template exists; the first dated build note is gated by G-L1 (ISO build). |
| BLOCKED | OS-L-010 | L1 | G-L1: root host + bootstrap network/toolchain. |
| PARTIAL | OS-L-016 | L1 | Plasma artifact: `stitch` (uid 1000) is the SDDM session user; the `/etc/sddm.conf` autologin is boot-time live-only and no installed GDM/SDDM/LightDM/Calamares autologin ships. GNOME artifact: 978 packages, no `user-setup`; `0030-user-setup` exits, so its live user is not created; not rebuilt per instruction. |
| BLOCKED | OS-L-019 | L2 | G-L2: root/network to install QEMU and OVMF. |
| BLOCKED | OS-L-020 | L2 | G-L2: GNOME ISO + QEMU/BIOS + display/software rendering. |
| BLOCKED | OS-L-021 | L2 | G-L2: GNOME ISO + QEMU/OVMF (UEFI). |
| BLOCKED | OS-L-022 | L2 | G-L2: Plasma ISO + QEMU/BIOS. |
| BLOCKED | OS-L-023 | L2 | Measured 2026-12-05: no Plasma artifact in this workspace (`linux/dist/` absent; `.tools/vm/out/` has Hyprland only) and `make iso-plasma` refuses on `missing prerequisites` (lb, debootstrap, mksquashfs, xorriso, grub-mkrescue, mcopy, Debian 13.8 host, root); no QEMU cell ran. `linux/docs/builds/evidence-2026-12-05/plasma-artifact-blocked.txt`. |
| PARTIAL | OS-L-024 | L2 | Measured 2026-12-04 in QEMU/BIOS: ISO → live system → `graphical.target` → SDDM + serial getty; no session because `/etc/motd.d` is permission denied and `sddm-helper exited with 2` (shipped `/`, `/etc`, `/usr` are 0700). Repair demonstrated, not shipped. |
| PARTIAL | OS-L-025 | L2 | Measured 2026-12-05 in QEMU/OVMF: BdsDxe starts the CD, GRUB's EFI image prints `error: file '/boot/grub/fonts/unicode.pf2' not found` and still reaches an interactive menu with its built-in font; no live system or session under UEFI. Screenshots and transcript in `linux/docs/builds/evidence-2026-12-04/`. |
| BLOCKED | OS-L-026 | L2 | G-L2: all six live boots/artifacts. |
| BLOCKED | OS-L-027 | L3 | G-L3: live GNOME ISO + blank virtual disk + offline Calamares. |
| BLOCKED | OS-L-028 | L3 | G-L3: completed offline install. |
| BLOCKED | OS-L-029 | L3 | G-L3: installed system + password-login proof. |
| BLOCKED | OS-L-030 | L3 | G-L3: GNOME/UEFI install + first boot. |
| BLOCKED | OS-L-031 | L3 | G-L3: Plasma/BIOS install + first boot. |
| BLOCKED | OS-L-032 | L3 | G-L3: Plasma/UEFI install + first boot. |
| BLOCKED | OS-L-033 | L3 | G-L3: Hyprland/BIOS install + first boot. |
| BLOCKED | OS-L-034 | L3 | G-L3: Hyprland/UEFI install + first boot. |
| BLOCKED | OS-L-035 | L3 | G-L3: running installed system guest. |
| BLOCKED | OS-L-036 | L3 | G-L3: all six install cells. |
| BLOCKED | OS-L-037 | L4 | G-L4: installed GNOME system + display session. |
| BLOCKED | OS-L-038 | L4 | G-L4: installed GNOME session. |
| BLOCKED | OS-L-039 | L4 | G-L4: installed GNOME session + Gem. |
| BLOCKED | OS-L-040 | L4 | G-L4: installed session + QAZ browser workflow. |
| BLOCKED | OS-L-041 | L4 | G-L4: installed session + StitchRIP terminal. |
| BLOCKED | OS-L-042 | L4 | G-L4: installed session + Vera prompt. |
| BLOCKED | OS-L-043 | L4 | G-L4: installed session + four app launchers. |
| BLOCKED | OS-L-044 | L4 | G-L4: installed session with networking disabled. |
| BLOCKED | OS-L-045 | L4 | G-L4: installed session journal. |
| BLOCKED | OS-L-046 | L4 | G-L4: installed session + loopback listener. |
| BLOCKED | OS-L-047 | L5 | G-L4: installed GNOME/GDM session + clean profile. |
| BLOCKED | OS-L-048 | L5 | G-L4: installed Plasma/SDDM session + logout. |
| BLOCKED | OS-L-049 | L5 | G-L4: installed Hyprland/SDDM session. |
| BLOCKED | OS-L-050 | L5 | G-L4: installed editions + boot parameter control. |
| BLOCKED | OS-L-051 | L5 | G-L4: installed Plasma session + fresh account. |
| BLOCKED | OS-L-052 | L5 | G-L4: BIOS/UEFI boot media with a GRUB theme. |
| BLOCKED | OS-L-053 | L5 | G-L4: installed session + first-run UI. |
| BLOCKED | OS-L-054 | L5 | G-L4: all three installed sessions. |
| PARTIAL | OS-L-055 | L6 | payload .deb builder/extraction done; apt install/remove needs root + a running installed system (G-L5). |
| BLOCKED | OS-L-056 | L6 | G-L5: root + installed system; dpkg remove and no stale unit/launcher. |
| BLOCKED | OS-L-057 | L6 | G-L5: installed system + all three graphical sessions. |
| BLOCKED | OS-L-061 | L6 | G-L5: running installed system + OS-T-018 update/rollback command; the signed local repository is now proved. |
| BLOCKED | OS-L-062 | L6 | G-L5: installed system/VM snapshot + root; restore transcript. |
| BLOCKED | OS-L-065 | L7 | Named physical hardware + installed session/display. |
| BLOCKED | OS-L-066 | L7 | Named physical hardware + Bluetooth/printer/GPU matrix. |
| BLOCKED | OS-L-067 | L7 | Calamares encrypted install on a blank disk. |
| BLOCKED | OS-L-068 | L7 | Firmware/Secure Boot hardware + signed image. |
| BLOCKED | OS-L-069 | L7 | Live session + accessibility display + Orca. |
| BLOCKED | OS-L-070 | L7 | Live installer UI + keyboard/display. |
| BLOCKED | OS-L-071 | L7 | All three installed sessions + display. |
| BLOCKED | OS-L-073 | L8 | Release build host/network + frozen Debian package snapshot. |
| BLOCKED | OS-L-075 | L8 | Release signing key (gpg absent) + artifacts. |
| BLOCKED | OS-L-076 | L8 | Release artifacts and evidence levels; no release exists. |
| BLOCKED | OS-L-078 | L8 | Owner approval + annotated tag; this instruction forbids commit/tag. |
| BLOCKED | OS-L-079 | L8 | Published artifacts and hashes; no published artifact or download page (four Hyprland ISOs exist locally, none published). |
| BLOCKED | OS-L-080 | L8 | Clean clone + root build host + QEMU/OVMF + release gate. |
| BLOCKED | OS-L-081 | L9 | Future Debian 13 point release + monitoring network. |
| BLOCKED | OS-L-082 | L9 | Future Calamares 3.3.x/3.4.x upstream change. |
| BLOCKED | OS-L-083 | L9 | Debian 14 forky freeze + test build host. |
| BLOCKED | OS-L-084 | L9 | New base + named hardware matrix. |
| BLOCKED | OS-L-085 | L9 | Installed VM + signed artifacts + upgrade test. |
