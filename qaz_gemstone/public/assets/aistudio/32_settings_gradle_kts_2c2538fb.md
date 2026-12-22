# Source file 32: `settings.gradle.kts`

- **Project version:** 0.3.2-preview
- **Original relative path:** `settings.gradle.kts`
- **Source type:** `kotlin`
- **Integrity note:** Code below is copied from the supplied v0.3.2-preview project archive without functional edits.

## Complete file contents

```kotlin
// QAZ Android project settings.
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "QAZ-GEMSTONE-Android"
include(":app")
```

---

**End of source file.** Preserve the original path when restoring this file into the Android project.
