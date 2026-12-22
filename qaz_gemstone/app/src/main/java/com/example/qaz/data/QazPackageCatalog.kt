package com.example.qaz.data

import com.example.qaz.model.AppCategory
import com.example.qaz.model.DesktopRoute
import com.example.qaz.model.LinuxAppKind
import com.example.qaz.model.X11AppKind

data class QazPackageListing(
    val appId: String,
    val name: String,
    val initialSubtitle: String,
    val category: AppCategory,
    val iconKey: String,
    val launchTarget: String,
    val initialVersion: String,
    val latestVersion: String,
    val initialSizeKb: Int,
    val latestSizeKb: Int,
    val changelog: String,
    val defaultInstalled: Boolean = false,
    val sortOrder: Int,
    val folderId: String = "fld_tools",
    val pageIndex: Int = 1,
)

/**
 * Curated QAZ Desktop package catalog with semantic version update checking.
 * Truth classification (LN-01): Install/update actions update local QAZ catalog metadata rows
 * rather than downloading or unpacking Debian/Linux ELF binaries into a real rootfs.
 */
object QazPackageCatalog {

    const val RUNTIME_TRUTH_BANNER: String =
        "SIMULATED CATALOG · Updates local QAZ metadata state (not real Linux rootfs package installation)."

    val catalog: List<QazPackageListing> = listOf(
        QazPackageListing(
            appId = "pkg_xclock",
            name = "xclock",
            initialSubtitle = "X11 desktop clock",
            category = AppCategory.X11_APP,
            iconKey = "diagnostics",
            launchTarget = X11AppKind.XCLOCK.name,
            initialVersion = "1.1.0",
            latestVersion = "1.3.2",
            initialSizeKb = 84,
            latestSizeKb = 92,
            changelog = "Adds crisp bezel tick interpolation & display scaling.",
            defaultInstalled = true,
            sortOrder = 20,
            folderId = "fld_workbench",
            pageIndex = 0,
        ),
        QazPackageListing(
            appId = "pkg_xsysmon",
            name = "xsysmon",
            initialSubtitle = "X11 live monitor",
            category = AppCategory.X11_APP,
            iconKey = "storage",
            launchTarget = X11AppKind.XSYSMON.name,
            initialVersion = "1.2.4",
            latestVersion = "1.4.0",
            initialSizeKb = 142,
            latestSizeKb = 156,
            changelog = "Adds /sparse VFS I/O gauge & thermal headroom graph.",
            defaultInstalled = false,
            sortOrder = 21,
        ),
        QazPackageListing(
            appId = "pkg_xcalc",
            name = "xcalc",
            initialSubtitle = "X11 calculator",
            category = AppCategory.X11_APP,
            iconKey = "learning",
            launchTarget = X11AppKind.XCALC.name,
            initialVersion = "1.0.8",
            latestVersion = "1.0.8",
            initialSizeKb = 96,
            latestSizeKb = 96,
            changelog = "Hex/bitwise precision stable release.",
            defaultInstalled = false,
            sortOrder = 22,
        ),
        QazPackageListing(
            appId = "pkg_xdraw",
            name = "xdraw",
            initialSubtitle = "X11 canvas pad",
            category = AppCategory.X11_APP,
            iconKey = "media",
            launchTarget = X11AppKind.XDRAW.name,
            initialVersion = "0.9.5",
            latestVersion = "1.1.0",
            initialSizeKb = 175,
            latestSizeKb = 194,
            changelog = "Adds grid snap & PNG vector export to Tier 4.",
            defaultInstalled = false,
            sortOrder = 23,
        ),
        QazPackageListing(
            appId = "pkg_rescue_kit",
            name = "qaz-rescue",
            initialSubtitle = "VFS health probe",
            category = AppCategory.PACKAGE,
            iconKey = "rescue",
            launchTarget = DesktopRoute.SYSTEM_VOLUMES.name,
            initialVersion = "2.0.1",
            latestVersion = "2.2.0",
            initialSizeKb = 210,
            latestSizeKb = 228,
            changelog = "Includes SQLite WAL sparse image fsck & pre-boot StatFs check.",
            defaultInstalled = false,
            sortOrder = 24,
        ),
        QazPackageListing(
            appId = "pkg_py_notes",
            name = "py-notes",
            initialSubtitle = "Tier 4 runner",
            category = AppCategory.PACKAGE,
            iconKey = "help",
            launchTarget = DesktopRoute.PYTHON_CONTAINER.name,
            initialVersion = "1.4.0",
            latestVersion = "1.4.0",
            initialSizeKb = 128,
            latestSizeKb = 128,
            changelog = "Tier 4 Python 3.12 sub-runtime templates.",
            defaultInstalled = false,
            sortOrder = 25,
        ),
        // 6 New Packages
        QazPackageListing(
            appId = "pkg_vfs_sparse",
            name = "sparse-vfs",
            initialSubtitle = "5GB SQLite sparse VFS",
            category = AppCategory.PACKAGE,
            iconKey = "storage",
            launchTarget = LinuxAppKind.STORAGE.name,
            initialVersion = "1.0.0",
            latestVersion = "1.1.5",
            initialSizeKb = 310,
            latestSizeKb = 324,
            changelog = "Adds WAL truncate checkpointing & dynamic GB ceiling resize.",
            defaultInstalled = true,
            sortOrder = 26,
        ),
        QazPackageListing(
            appId = "pkg_secdev_pack",
            name = "secdev-kit",
            initialSubtitle = "JWT, TLS & OWASP suite",
            category = AppCategory.PACKAGE,
            iconKey = "developer",
            launchTarget = LinuxAppKind.ENVCTL.name,
            initialVersion = "1.1.0",
            latestVersion = "1.3.0",
            initialSizeKb = 295,
            latestSizeKb = 312,
            changelog = "Adds HMAC-SHA512, header audit scoring & pipeline hash.",
            defaultInstalled = false,
            sortOrder = 27,
        ),
        QazPackageListing(
            appId = "pkg_cpp_lab",
            name = "qaz-cpp",
            initialSubtitle = "C++20 std::format sandbox",
            category = AppCategory.PACKAGE,
            iconKey = "developer",
            launchTarget = DesktopRoute.TERMINAL.name,
            initialVersion = "1.0.0",
            latestVersion = "1.2.0",
            initialSizeKb = 260,
            latestSizeKb = 276,
            changelog = "Adds std::vector/sort sandbox heuristics & static safety lint.",
            defaultInstalled = false,
            sortOrder = 28,
        ),
        QazPackageListing(
            appId = "pkg_net_probe",
            name = "net-probe",
            initialSubtitle = "DNS & loopback inspector",
            category = AppCategory.PACKAGE,
            iconKey = "network",
            launchTarget = LinuxAppKind.NETSTAT.name,
            initialVersion = "1.0.2",
            latestVersion = "1.0.2",
            initialSizeKb = 165,
            latestSizeKb = 165,
            changelog = "Socket/DNS/loopback telemetry stable.",
            defaultInstalled = false,
            sortOrder = 29,
        ),
        QazPackageListing(
            appId = "pkg_git_vault",
            name = "git-vault",
            initialSubtitle = "Tier 3 SHA snapshots",
            category = AppCategory.PACKAGE,
            iconKey = "files",
            launchTarget = LinuxAppKind.DIFF.name,
            initialVersion = "1.0.0",
            latestVersion = "1.2.1",
            initialSizeKb = 240,
            latestSizeKb = 252,
            changelog = "Adds side-by-side unified diff & rollback preview.",
            defaultInstalled = false,
            sortOrder = 30,
        ),
        QazPackageListing(
            appId = "pkg_theme_forge",
            name = "nebula-forge",
            initialSubtitle = "6x Terminal chroma pack",
            category = AppCategory.PACKAGE,
            iconKey = "settings",
            launchTarget = DesktopRoute.SETTINGS.name,
            initialVersion = "2.0.0",
            latestVersion = "2.1.0",
            initialSizeKb = 198,
            latestSizeKb = 205,
            changelog = "Adds SGR truecolor/OSC-8 tint fidelity across Nebula Glass.",
            defaultInstalled = false,
            sortOrder = 31,
        ),
    )

    fun seededPackageEntities(): List<DesktopAppEntity> = catalog.map { entry ->
        DesktopAppEntity(
            appId = entry.appId,
            name = entry.name,
            subtitle = entry.initialSubtitle,
            category = entry.category.name,
            iconKey = entry.iconKey,
            launchTarget = entry.launchTarget,
            version = entry.initialVersion,
            sizeKb = entry.initialSizeKb,
            isInstalled = entry.defaultInstalled,
            pinnedToDesktop = entry.defaultInstalled,
            sortOrder = entry.sortOrder,
            folderId = entry.folderId,
            pageIndex = entry.pageIndex,
        )
    }

    fun findEntry(appIdOrName: String): QazPackageListing? =
        catalog.firstOrNull {
            it.appId.equals(appIdOrName, ignoreCase = true) || it.name.equals(appIdOrName, ignoreCase = true)
        }

    fun compareSemver(a: String, b: String): Int {
        val pa = a.trim().removePrefix("v").split('.').map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        val pb = b.trim().removePrefix("v").split('.').map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        val maxLen = maxOf(pa.size, pb.size)
        for (i in 0 until maxLen) {
            val va = pa.getOrElse(i) { 0 }
            val vb = pb.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }

    fun hasUpdate(app: DesktopAppEntity): Boolean {
        val entry = findEntry(app.appId) ?: return false
        return compareSemver(app.version, entry.latestVersion) < 0
    }

    fun availableUpdates(apps: List<DesktopAppEntity>): List<Pair<DesktopAppEntity, QazPackageListing>> =
        apps.mapNotNull { app ->
            val entry = findEntry(app.appId) ?: return@mapNotNull null
            if (compareSemver(app.version, entry.latestVersion) < 0) app to entry else null
        }

    fun upgradedEntity(app: DesktopAppEntity): DesktopAppEntity {
        val entry = findEntry(app.appId) ?: return app
        return app.copy(
            version = entry.latestVersion,
            sizeKb = entry.latestSizeKb,
            isInstalled = true,
            pinnedToDesktop = true,
        )
    }
}
