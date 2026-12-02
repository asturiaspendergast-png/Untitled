#!/usr/bin/env bash
# Bootstrap a Debian 13.8 amd64 host for the StitchReaperOS live-build ISO.
#
# This installs only the ISO build prerequisites and the repository drivers
# needed by `make iso-gnome`. QEMU/OVMF are test prerequisites for `make smoke`
# and are intentionally not part of this ISO build set.
set -Eeuo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
LINUX_DIR="$(cd -- "${SCRIPT_DIR}/.." && pwd)"

ISO_PACKAGES=(
  live-build
  debootstrap
  debian-archive-keyring
  squashfs-tools
  xorriso
  grub-common
  grub-pc-bin
  grub-efi-amd64-bin
  mtools
)
DRIVER_PACKAGES=(
  make
  python3
)
PACKAGES=("${ISO_PACKAGES[@]}" "${DRIVER_PACKAGES[@]}")
COMMANDS=(lb debootstrap mksquashfs xorriso grub-mkrescue mcopy)
GRUB_BIOS_DIR=/usr/lib/grub/i386-pc
GRUB_UEFI_DIR=/usr/lib/grub/x86_64-efi

fail() {
  printf 'bootstrap: %s\n' "$*" >&2
  exit 1
}

if [[ "${EUID}" -ne 0 ]]; then
  fail "run as root: sudo ${BASH_SOURCE[0]}"
fi
if [[ ! -r /etc/os-release ]]; then
  fail "cannot read /etc/os-release; this script requires Debian 13.8"
fi

# shellcheck disable=SC1091
. /etc/os-release
[[ "${ID:-}" == "debian" ]] || fail "requires Debian, found ID=${ID:-unknown}"
case "${VERSION_ID:-}" in
  13) ;;
  *) fail "requires Debian 13, found VERSION_ID=${VERSION_ID:-unknown}" ;;
esac
[[ "${VERSION_CODENAME:-}" == "trixie" ]] || fail "requires Debian 13.8 trixie, found codename=${VERSION_CODENAME:-unknown}"
if [[ ! -r /etc/debian_version ]]; then
  fail "cannot read /etc/debian_version; this script requires Debian 13.8"
fi
POINT_RELEASE="$(cat /etc/debian_version)"
[[ "${POINT_RELEASE}" == "13.8" ]] || fail "requires Debian 13.8 (trixie point pin), found /etc/debian_version=${POINT_RELEASE}"

ARCH="$(dpkg --print-architecture)"
[[ "${ARCH}" == "amd64" ]] || fail "requires amd64 for both GRUB module sets, found ${ARCH}"

printf 'Installing Debian 13.8 ISO build prerequisites:\n'
printf '  %s\n' "${ISO_PACKAGES[@]}"
printf 'Repository drivers:\n'
printf '  %s\n' "${DRIVER_PACKAGES[@]}"

export DEBIAN_FRONTEND=noninteractive
apt-get update
apt-get install -y --no-install-recommends "${PACKAGES[@]}"

for package in "${PACKAGES[@]}"; do
  status="$(dpkg-query -W -f='${Status}' "${package}" 2>/dev/null || true)"
  [[ "${status}" == "install ok installed" ]] || fail "package is not installed: ${package}"
done

for command in "${COMMANDS[@]}"; do
  command -v "${command}" >/dev/null 2>&1 || fail "required command not found: ${command}"
done

[[ -d "${GRUB_BIOS_DIR}" ]] || fail "missing BIOS GRUB module directory: ${GRUB_BIOS_DIR}"
[[ -d "${GRUB_UEFI_DIR}" ]] || fail "missing UEFI GRUB module directory: ${GRUB_UEFI_DIR}"
for module_file in \
  "${GRUB_BIOS_DIR}/normal.mod" \
  "${GRUB_BIOS_DIR}/moddep.lst" \
  "${GRUB_BIOS_DIR}/boot_hybrid.img" \
  "${GRUB_UEFI_DIR}/normal.mod" \
  "${GRUB_UEFI_DIR}/moddep.lst"; do
  [[ -f "${module_file}" ]] || fail "missing required GRUB module artifact: ${module_file}"
done

printf '\nBootstrap complete.\n'
printf '  BIOS modules: %s\n' "${GRUB_BIOS_DIR}"
printf '  UEFI modules: %s\n' "${GRUB_UEFI_DIR}"
printf '  QEMU/OVMF are NOT installed; install qemu-system-x86 and ovmf separately for make smoke.\n'

if [[ -n "${SUDO_USER:-}" ]]; then
  printf '\nFirst valid build command:\n  cd %q && sudo make iso-gnome\n' "${LINUX_DIR}"
else
  printf '\nFirst valid build command:\n  cd %q && make iso-gnome\n' "${LINUX_DIR}"
fi
