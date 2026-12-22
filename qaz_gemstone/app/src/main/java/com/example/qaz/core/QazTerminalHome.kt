package com.example.qaz.core

import android.content.Context
import com.example.qaz.model.IsolationTier
import java.io.File

/**
 * Prepares QAZ GEMSTONE's private 4-tier isolated filesystem inside app-private filesDir.
 * Completely independent of Termux, tmux, or root.
 */
object QazTerminalHome {

    fun rootDir(context: Context): File = File(context.filesDir, "qaz-home")

    fun tierDir(context: Context, tier: IsolationTier): File =
        File(rootDir(context), tier.dirName)

    fun prepare(context: Context): File {
        val home = rootDir(context)
        check(home.exists() || home.mkdirs()) { "Unable to create QAZ terminal root." }

        IsolationTier.entries.forEach { tier ->
            val dir = tierDir(context, tier)
            check(dir.exists() || dir.mkdirs()) { "Unable to create ${tier.dirName}." }
        }

        // Tier 1: Root Sandbox (host boundary & immutable config)
        val tier1 = tierDir(context, IsolationTier.TIER_1_SANDBOX_ROOT)
        File(tier1, "etc").mkdirs()
        val policyFile = File(tier1, "etc/sandbox.policy")
        if (!policyFile.exists()) {
            policyFile.writeText(
                """
                # QAZ GEMSTONE Level 1 Root Sandbox Policy
                isolation_mode=app_uid_rootless
                termux_binding=PROHIBITED
                tmux_binding=PROHIBITED
                tier_1=read_mostly_host_boundary
                tier_2=terminal_shell_workspace
                tier_3=developer_workflow_vim_x11
                tier_4=python_storage_persistent_volumes
                """.trimIndent() + "\n"
            )
        }

        // Tier 2: Terminal Shell Environment
        val tier2 = tierDir(context, IsolationTier.TIER_2_TERMINAL_SHELL)
        listOf("tmp", "logs", "bin", "scripts").forEach { File(tier2, it).mkdirs() }
        val rcFile = File(tier2, ".qazrc")
        if (!rcFile.exists()) {
            rcFile.writeText(DEFAULT_RC)
            rcFile.setReadable(true, true)
            rcFile.setWritable(true, true)
        }
        val welcomeSh = File(tier2, "scripts/hello_qaz.sh")
        if (!welcomeSh.exists()) {
            welcomeSh.writeText(
                """
                #!/system/bin/sh
                echo "QAZ GEMSTONE Shell Active"
                echo "Tier: Level 2 (Terminal Shell)"
                pwd
                """.trimIndent() + "\n"
            )
        }

        // Tier 3: Developer Workflow (Vim, X11, Plugins, C++20 Sandbox)
        val tier3 = tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW)
        listOf("projects", "notes", "plugins").forEach { File(tier3, it).mkdirs() }
        val starterCpp = File(tier3, "projects/hello_cpp20.cpp")
        if (!starterCpp.exists()) {
            starterCpp.writeText(
                """
                #include <iostream>
                #include <vector>
                #include <algorithm>
                #include <numeric>
                #include <format>

                struct NodeMetric {
                    int tier;
                    int score;
                };

                int main() {
                    std::vector<int> scores = {42, 17, 99, 64};
                    std::sort(scores.begin(), scores.end());
                    int total = std::accumulate(scores.begin(), scores.end(), 0);
                    NodeMetric m = {3, total};
                    std::cout << std::format("QAZ C++{} Tier {} Total={}", 20, m.tier, m.score) << std::endl;
                    return 0;
                }
                """.trimIndent() + "\n"
            )
        }
        val vimNotes = File(tier3, "notes/WORKFLOW.md")
        if (!vimNotes.exists()) {
            vimNotes.writeText(
                """
                # QAZ GEMSTONE Developer Workspace (Level 3)

                - Edit this file with `vim notes/WORKFLOW.md`
                - Switch isolation tiers via `qaz-tier 1|2|3|4`
                - Install desktop applets with `qaz-pkg install xsysmon`
                - Launch X11 windows with `qaz-x11 xclock`
                """.trimIndent() + "\n"
            )
        }
        val samplePluginManifest = File(tier3, "plugins/custom_banner.json")
        if (!samplePluginManifest.exists()) {
            samplePluginManifest.writeText(
                """
                {
                  "pluginId": "user_custom_banner",
                  "name": "Cyberdeck MOTD",
                  "version": "1.0.0",
                  "tier": 3
                }
                """.trimIndent() + "\n"
            )
        }

        // Tier 4: Python & Storage Container (Persistent Volumes)
        val tier4 = tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE)
        listOf("volumes", "notebooks", "datasets").forEach { File(tier4, it).mkdirs() }
        val samplePy = File(tier4, "notebooks/hello_container.py")
        if (!samplePy.exists()) {
            samplePy.writeText(
                """
                # QAZ GEMSTONE Level 4 Python Container Script
                name = "QAZ GEMSTONE"
                tiers = ["L1 Sandbox", "L2 Shell", "L3 Dev", "L4 Python"]
                print("Booting " + name + " container...")
                for i in range(4):
                    print("  Tier ready:", tiers[i])

                def fib(n):
                    a = 0
                    b = 1
                    for _ in range(n):
                        tmp = a + b
                        a = b
                        b = tmp
                    return a

                print("fib(10) =", fib(10))
                """.trimIndent() + "\n"
            )
        }
        val volumeReadme = File(tier4, "volumes/README.txt")
        if (!volumeReadme.exists()) {
            volumeReadme.writeText(
                "Persistent Tier 4 container storage. Mounted SAF folders appear alongside this volume.\n"
            )
        }

        return tier2
    }

    private const val DEFAULT_RC = """
# QAZ GEMSTONE Android shell startup file (Level 2 Terminal Shell)
# Runs inside Android's app sandbox as the QAZ app UID. No root, no Termux, no tmux.
export QAZ_HOME="${'$'}HOME"
export QAZ_PLATFORM="android"
export PATH="/system/bin"
export TERM="xterm-256color"
export TMPDIR="${'$'}QAZ_HOME/tmp"
export PS1="qaz$ "

qaz_help() {
    cat <<'QAZ_HELP'
QAZ GEMSTONE — Standalone Desktop & Terminal Shell

Built-in QAZ Kernel/Container Commands:
  qaz-help             Show this guide
  qaz-info             Show shell, PTY, and sandbox tier details
  qaz-stat             Show live CPU/RAM/battery/thermal/network awareness summary
  qaz-net              Inspect active network transport, DNS, IPv4 & loopback bridges
  qaz-ping <host>      Bounded DNS + TCP/reachability check
  qaz-curl <url>       Fetch HTTP/HTTPS headers and response body preview
  qaz-llm [scan|probe|starter|status]  Manage local offline AI bridge & persona packs
  qaz-tier [1|2|3|4]   Inspect or switch active isolation tier
  qaz-pkg list|install|remove <pkg>  Manage desktop packages
  qaz-x11 <app>        Launch X11 window (xclock, xsysmon, xcalc, xdraw)
  qaz-plugin list      Inspect modular system plugins
  qaz-mount            Show persistent container volumes
  vim <file>           Open built-in modal Vim editor
  python <file.py>     Execute script inside Tier 4 Python container
  grep / hexdump / wc / head / tail  Tier-scoped file analysis tools
  clear                Clear terminal output

Standard Android /system/bin/sh utilities (ls, pwd, cd, mkdir, cat, df, id)
execute directly inside the active isolated workspace tier.
QAZ_HELP
}

alias qaz-help='qaz_help'
printf 'QAZ GEMSTONE PTY ready. Type qaz-help for commands.\n'
"""
}
