# Headless VNC boot probe — 2026-12-03

This is the measured half of [`V01.08` §10.5](../../../documentation/volumes/V01_OPERATING_SYSTEMS/V01.08_BUILD_HOST_RUNBOOK.md):
QEMU's host-loopback VNC server with no display server and no guest NIC. It is
**not** an ISO boot, a Calamares install, a GNOME desktop session or an E4 claim,
and it records no `OS-L-037`–`046` row.

## Host and toolchain

- Ubuntu 24.04.5 LTS, uid 1471175902 (non-root), `/dev/kvm` readable and usable
  (KVM API version 12).
- QEMU **8.2.2** (`Debian 1:8.2.2+ds-0ubuntu1`), unpacked unprivileged into
  `.tools/qemu` from 85 Ubuntu `noble` packages plus `seabios` and
  `qemu-system-data`, and run with `LD_LIBRARY_PATH` pointing at those prefixes.
  Nothing was installed system-wide.
- No `/usr/share/OVMF`, no `build/smoke/gnome/uefi/disk.raw`, and no Debian 13.8
  host, so the installed-disk session of rows 037–046 was not reachable.

## Image

- `vmlinuz-lts`, 10,961,920 bytes, Alpine 6.6.134
  (`https://dl-cdn.alpinelinux.org/alpine/v3.20/releases/x86_64/netboot/vmlinuz-lts`).
- `probe-initramfs.cpio.gz`, 1,107,024 bytes, built from Ubuntu `busybox-static`
  (`1:1.36.1-6ubuntu3`) as a newc cpio holding `bin/busybox` and this `/init`,
  which echoes the probe to `/dev/tty0` (the VNC framebuffer) and to the serial
  console, then powers off:

  ```sh
  #!/bin/busybox sh
  /bin/busybox mount -t proc none /proc
  /bin/busybox mount -t sysfs none /sys
  /bin/busybox mount -t devtmpfs none /dev 2>/dev/null
  probe() {
  echo PROBE-BEGIN
  /bin/busybox uname -a
  /bin/busybox ip link
  /bin/busybox ip -o addr
  /bin/busybox cat /proc/net/dev
  /bin/busybox ls /sys/class/net
  /bin/busybox cat /proc/net/route
  echo PROBE-END
  }
  probe > /dev/tty0 2>&1
  probe
  /bin/busybox sleep 25
  /bin/busybox poweroff -f
  ```

## Command

```bash
.tools/qemu/usr/bin/qemu-system-x86_64 -name stitchreaperos-vnc-probe \
  -m 512 -smp 1 -machine q35 -accel kvm -cpu host \
  -kernel vmlinuz-lts -initrd probe-initramfs.cpio.gz \
  -append "console=ttyS0,115200 rdinit=/init panic=-1" \
  -vga std -display none -vnc 127.0.0.1:1 -nic none \
  -serial file:serial.log -qmp unix:qmp.sock,server=on,wait=off
```

## Result

- `ss -ltnp`:
  `LISTEN 0 1 127.0.0.1:5901 0.0.0.0:* users:(("qemu-system-x86",pid=4334,fd=15))`
  — loopback only, owned by QEMU. The only other listener was this chat harness on
  `0.0.0.0:22022`, unrelated to the boot.
- The RFB handshake over that socket completed: `RFB 003.008`, security type
  `None` (1), `SecurityResult` 0, ServerInit `720x400`, desktop name
  `QEMU (stitchreaperos-vnc-probe)`. [`vnc-framebuffer.png`](vnc-framebuffer.png)
  was read from the same socket (720×400, 6,887 bytes) and shows the guest console.
- Guest: `1: lo: <LOOPBACK>` is the only link, `/proc/net/dev` lists only `lo`,
  `/sys/class/net` holds only `lo`, `/proc/net/route` is empty, and the kernel log
  names no NIC driver (`e1000`, `virtio_net`, `eth0`, `enp0s` are absent).
- QMP: `query-status` running, `info network` and `info usernet` empty, and
  `info pci` lists only the host bridge, VGA, ISA bridge, SATA and SMBus.
- QEMU exited `0` after the scripted client quit.

Raw files: [`serial.log`](serial.log) (kernel log plus the probe, 23,501 bytes),
[`guest-probe.txt`](guest-probe.txt) (the probe block only),
[`host-result.json`](host-result.json) (listener, handshake, QMP and probe parse).

## Limits

- The probe image has no installer, no GNOME desktop and no OVMF, so this does not
  touch `OS-L-037`–`046` and is not E4.
- The VNC connection was exercised by a scripted RFB client, not a packaged viewer:
  there was no login, no desktop interaction and none of the ten-row screenshots.
- `-display none` is the headless condition. The guest had no NIC because
  `-nic none` was passed from the start, not because one was removed later.
