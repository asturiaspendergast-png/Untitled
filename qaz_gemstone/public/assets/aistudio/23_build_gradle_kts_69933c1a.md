# Source file 23: `build.gradle.kts`

- **Project version:** 0.3.2-preview
- **Original relative path:** `build.gradle.kts`
- **Source type:** `kotlin`
- **Integrity note:** Code below is copied from the supplied v0.3.2-preview project archive without functional edits.

## Complete file contents

```kotlin
// QAZ Android build configuration.
// AGP 9.3.1 supports API 37; KGP 2.4.21 is within its fully supported AGP range.
plugins {
    id("com.android.application") version "9.3.1" apply false
    id("org.jetbrains.kotlin.android") version "2.4.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false
}
```

---

**End of source file.** Preserve the original path when restoring this file into the Android project.
