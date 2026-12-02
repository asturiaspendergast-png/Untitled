<!-- FIXTURE: synthetic bundle for session-evidence tests. This is not a host run. -->
# E4 session evidence — fixture (synthetic)

- bundle: e4-session-complete
- host: fixture (synthetic; not a host run)
- commit: 0123456789abcdef0123456789abcdef01234567
- date: 2026-12-02
- edition: gnome
- firmware: uefi
- qemu: qemu-system-x86_64 -name fixture -machine q35 -drive if=pflash,format=raw,readonly=on,file=/usr/share/OVMF/OVMF_CODE.fd -drive file=build/smoke/gnome/uefi/disk.raw,format=raw,if=virtio,cache=unsafe -nic none -display gtk

## Items

- OS-L-037: pass | fixture desktop visible after login
- OS-L-038: pass | fixture reference shell opened
- OS-L-039: pass | fixture Gem computed 7+8=15
- OS-L-040: pass | fixture QAZ search 374 returned 1 and a lesson opened
- OS-L-041: pass | fixture StitchRIP ran ver, ls and a pipeline
- OS-L-042: pass | fixture Vera answered one prompt and exited
- OS-L-043: pass | fixture Files, Notes, Settings and Browser opened
- OS-L-044: pass | fixture four apps repeated with no NIC
- OS-L-045: pass | fixture journal listed no unexplained error
- OS-L-046: pass | fixture ss showed 127.0.0.1:8788 only
