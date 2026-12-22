# Source file 14: `app/src/main/java/org/qaz/gemstone/terminal/QazTerminalHome.kt`

- **Project version:** 0.3.2-preview
- **Original relative path:** `app/src/main/java/org/qaz/gemstone/terminal/QazTerminalHome.kt`
- **Source type:** `kotlin`
- **Integrity note:** Code below is copied from the supplied v0.3.2-preview project archive without functional edits.

## Complete file contents

```kotlin
package org.qaz.gemstone.terminal

import android.content.Context
import java.io.File

/**
 * Prepares the private, app-owned GEMSTONE home directory.
 * This is separate from Android shared storage and requires no broad storage permission.
 */
object QazTerminalHome {
    fun prepare(context: Context): File {
        val home = File(context.filesDir, "qaz-home")
        val directories = listOf("projects", "downloads", "workspace", "tmp", "logs")
        check(home.exists() || home.mkdirs()) { "Unable to create QAZ terminal home." }
        directories.forEach { name ->
            val directory = File(home, name)
            check(directory.exists() || directory.mkdirs()) { "Unable to create QAZ home/$name." }
        }

        val rcFile = File(home, ".qazrc")
        if (!rcFile.exists()) {
            rcFile.writeText(DEFAULT_RC)
            rcFile.setReadable(true, true)
            rcFile.setWritable(true, true)
        }
        return home
    }

    private const val DEFAULT_RC = """
# QAZ GEMSTONE Android shell startup file.
# Runs inside Android's app sandbox as the QAZ app UID. No root is requested.
export QAZ_HOME="${'$'}HOME"
export QAZ_PLATFORM="android"
export PATH="/system/bin"
export TERM="dumb"
export TMPDIR="${'$'}QAZ_HOME/tmp"
export PS1="qaz${'$'} "

qaz_help() {
    cat <<'QAZ_HELP'
QAZ GEMSTONE — Android Local Shell

This is QAZ's own terminal app and PTY session. It uses Android's built-in
/system/bin/sh as the command interpreter; it does not use Termux.

Useful commands:
  qaz-help       Show this guide
  qaz-info       Show shell and app-sandbox details
  qaz-home       Print the private QAZ home directory
  qaz-projects   List/create app-private project folders
  qaz-storage    Show the filesystem containing QAZ home
  pwd            Show the current directory
  ls -la         List the current directory
  cd DIRECTORY  Change directory

The default working directory is the private QAZ home directory.
Android permissions and SELinux continue to restrict this app's access.
QAZ does not request root or unrestricted shared-storage access.
QAZ_HELP
}

qaz_info() {
    printf 'QAZ GEMSTONE Android shell\n'
    printf 'Interpreter: /system/bin/sh\n'
    printf 'Terminal: QAZ native PTY + Kotlin UI\n'
    printf 'Identity: app sandbox (no root)\n'
    printf 'Home: %s\n' "${'$'}QAZ_HOME"
}

qaz_home() {
    printf '%s\n' "${'$'}QAZ_HOME"
}

qaz_projects() {
    if [ "${'$'}#" -eq 0 ]; then
        ls -la "${'$'}QAZ_HOME/projects"
        return
    fi
    case "${'$'}1" in
        *..*|*[!a-zA-Z0-9._-]*) printf 'Rejected project name. Use letters, digits, dot, underscore, or hyphen.\n' >&2; return 2 ;;
    esac
    mkdir -p "${'$'}QAZ_HOME/projects/${'$'}1" && printf 'Project folder ready: %s\n' "${'$'}QAZ_HOME/projects/${'$'}1"
}

qaz_storage() {
    df -h "${'$'}QAZ_HOME" 2>/dev/null || df "${'$'}QAZ_HOME"
}

alias qaz-help='qaz_help'
alias qaz-info='qaz_info'
alias qaz-home='qaz_home'
alias qaz-projects='qaz_projects'
alias qaz-storage='qaz_storage'
printf 'QAZ GEMSTONE Android shell ready. Type qaz-help for commands.\n'
""".trimIndent() + "\n"
}

// End of file — complete app-private terminal home initializer and QAZ shell startup commands.
```

---

**End of source file.** Preserve the original path when restoring this file into the Android project.
