# QAZ GEMSTONE Remaster v2.0 — User-Facing Compatibility Table & Known Issues

## Platform Compatibility Matrix (Honest Status)
| Target Lane | Architecture | Package Format | Current Status | Remaining Gate for `RELEASE VERIFIED` |
|---|---|---|---|---|
| Android 8.0–16 (Samsung Galaxy A53 5G) | `arm64-v8a` | `.aab` / `.apk` | `BUILD & UNIT TESTED` | Signed release AAB + physical Galaxy A53 5G install/upgrade acceptance |
| Android Emulator / ChromeOS | `x86_64` | `.apk` | `BUILD & UNIT TESTED` | Signed multi-ABI release verification |
| Windows 11 Desktop Native | `x86_64` | `.msi` / `.exe` | `BUILD & UNIT TESTED` | Windows 11 CI build, ConPTY live test & Authenticode signed MSI install |
| Windows 11 ARM64 (Snapdragon) | `aarch64` | `.msi` | `NOT BUILT` | Windows ARM64 native CI build & hardware acceptance |
| Linux Desktop Native (Debian/Ubuntu) | `x86_64` | `.deb` / AppImage | `BUILD & UNIT TESTED` | Signed `.deb` packaging & desktop install/uninstall verification |
| Linux Desktop ARM64 | `aarch64` | `.deb` | `NOT BUILT` | Linux ARM64 build & acceptance |

## Disclosed Known Issues & Mitigations
1. **`KI-001` (INFO · All Platforms) — External 3D Avatar Assets Pending Recovery:** The external Godot project and `.glb` avatar files referenced in the original persona archive are not present in this repository. The 39-bone `AvatarRigContract v1.0.0` and live Pixel Companion fallback operate across all platforms without fabricating 3D renders.
2. **`KI-002` (INFO · All Platforms) — External Vera Bishop Upstream Archive Pending Drop-In:** `scripts/rehydrate_vera_bishop.py` and the versioned JSON bridge `v1.0.0` are tested and ready to rehydrate the hashed `.py` files once supplied.
3. **`KI-003` (INFO · Android NDK / Desktop) — Native PTY & `llama.cpp` Binaries Require Dedicated Native CI:** Android runs an honestly labelled `[PIPE SHELL]` fallback when `libqazpty.so` is absent, and CMake SHA pins guard native `llama.cpp` builds.
4. **`KI-004` (RELEASE-GATE · All Hardware Targets) — Physical Install Sign-Off Pending:** Per Spec §15 Phase 11 & §18 Rule 19, zero targets claim `RELEASE VERIFIED` until actual signed installation and acceptance testing complete on physical devices and OS CI runners.
