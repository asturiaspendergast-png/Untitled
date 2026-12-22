# Source file 10: `app/src/main/java/org/qaz/gemstone/data/WorkspaceStore.kt`

- **Project version:** 0.3.2-preview
- **Original relative path:** `app/src/main/java/org/qaz/gemstone/data/WorkspaceStore.kt`
- **Source type:** `kotlin`
- **Integrity note:** Code below is copied from the supplied v0.3.2-preview project archive without functional edits.

## Complete file contents

```kotlin
package org.qaz.gemstone.data

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile

/** Persists only a user-selected Storage Access Framework tree URI. */
class WorkspaceStore(context: Context) {
    private val preferences = context.getSharedPreferences("qaz_workspace", Context.MODE_PRIVATE)

    fun getTreeUri(): Uri? = preferences.getString(KEY_TREE_URI, null)?.let(Uri::parse)

    fun saveTreeUri(uri: Uri) {
        preferences.edit().putString(KEY_TREE_URI, uri.toString()).apply()
    }

    fun clear() {
        preferences.edit().remove(KEY_TREE_URI).apply()
    }

    fun describe(context: Context): String {
        val uri = getTreeUri() ?: return "No shared workspace selected"
        val tree = DocumentFile.fromTreeUri(context, uri)
        return tree?.name ?: "Selected workspace"
    }

    companion object {
        private const val KEY_TREE_URI = "workspace_tree_uri"
    }
}

/** Read-only directory listing helper. File writes are intentionally not implicit. */
object WorkspaceBrowser {
    fun listTopLevel(context: Context, treeUri: Uri, limit: Int = 40): List<WorkspaceEntry> {
        val tree = DocumentFile.fromTreeUri(context, treeUri) ?: return emptyList()
        return tree.listFiles()
            .take(limit.coerceIn(1, 100))
            .map { file ->
                WorkspaceEntry(
                    name = file.name ?: "Unnamed item",
                    isDirectory = file.isDirectory,
                    sizeBytes = if (file.isFile) file.length() else null,
                )
            }
            .sortedWith(compareByDescending<WorkspaceEntry> { it.isDirectory }.thenBy { it.name.lowercase() })
    }
}

data class WorkspaceEntry(
    val name: String,
    val isDirectory: Boolean,
    val sizeBytes: Long?,
)
```

---

**End of source file.** Preserve the original path when restoring this file into the Android project.
