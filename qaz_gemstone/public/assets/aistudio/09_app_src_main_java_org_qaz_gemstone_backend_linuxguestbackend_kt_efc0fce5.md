# Source file 09: `app/src/main/java/org/qaz/gemstone/backend/LinuxGuestBackend.kt`

- **Project version:** 0.3.2-preview
- **Original relative path:** `app/src/main/java/org/qaz/gemstone/backend/LinuxGuestBackend.kt`
- **Source type:** `kotlin`
- **Integrity note:** Code below is copied from the supplied v0.3.2-preview project archive without functional edits.

## Complete file contents

```kotlin
package org.qaz.gemstone.backend

/**
 * Platform boundary for an optional Linux guest.
 *
 * The Android host must never pretend that its app sandbox is a Linux guest or
 * that it has unrestricted access to the Android host. A real backend will be
 * supplied only after its runtime, isolation, lifecycle, and device support are
 * verified on target hardware.
 */
interface LinuxGuestBackend {
    val displayName: String
    fun status(): GuestBackendStatus
    fun start(): GuestOperationResult
    fun stop(): GuestOperationResult
}

data class GuestBackendStatus(
    val available: Boolean,
    val running: Boolean,
    val detail: String,
)

data class GuestOperationResult(
    val accepted: Boolean,
    val message: String,
)

/** Explicit fail-closed backend used by the Android preview until a real guest exists. */
class UnconfiguredLinuxGuestBackend : LinuxGuestBackend {
    override val displayName: String = "Linux guest adapter (not configured)"

    override fun status(): GuestBackendStatus = GuestBackendStatus(
        available = false,
        running = false,
        detail = "No Android Linux guest runtime is installed in this build. The QAZ host UI works independently.",
    )

    override fun start(): GuestOperationResult = GuestOperationResult(
        accepted = false,
        message = "Guest start is unavailable in this preview. No VM or host shell was launched.",
    )

    override fun stop(): GuestOperationResult = GuestOperationResult(
        accepted = false,
        message = "No guest process is managed by this preview.",
    )
}
```

---

**End of source file.** Preserve the original path when restoring this file into the Android project.
