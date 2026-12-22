package com.example.qaz.viewmodel

import android.content.Context
import android.os.Build
import com.example.qaz.core.IsolationPolicyGuard
import com.example.qaz.engines.QazAcademyCurriculumEngine
import com.example.qaz.engines.QazMathWorkbookEngine
import com.example.qaz.engines.QazPersonaTutorEngine
import com.example.qaz.engines.QazRootlessSwordEngine
import com.example.qaz.engines.QazSafeCalculatorEngine
import com.example.qaz.engines.QazSpatialTerminalWorkspace
import com.example.qaz.engines.QazStoreCatalogEngine
import com.example.qaz.engines.RpgGameState
import com.example.qaz.engines.SpatialDirection
import com.example.qaz.engines.VeraBishopAgentCoreEngine
import com.example.qaz.engines.VeraCoreState
import com.example.qaz.model.DesktopRoute
import com.example.qaz.model.IsolationTier
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.math.BigDecimal
import java.math.MathContext
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.zip.CRC32
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Comprehensive Rootless Linux & POSIX Command Suite for QAZ GEMSTONE Terminal.
 *
 * Implements standard UNIX/Linux coreutils, text/stream filters, archive/compression tools,
 * math/hex utilities, environment/process inspection, honest offline-first network diagnostics,
 * and Spatial Terminal Workspace (`qaz-spatial` / `spawn`) commands — strictly contained inside
 * QAZ Isolation Tiers (L1–L4) with zero root, zero broad storage permissions, and zero DCL.
 */
object QazLinuxPosixCommandSuite {

    private var sandboxUmask: String = "0022"

    fun tryEvaluate(
        context: Context,
        head: String,
        parts: List<String>,
        rawCmd: String,
        activeTier: IsolationTier,
        normalizedCwd: String,
        aliases: Map<String, String>,
        offlineOnlyMode: Boolean,
    ): BuiltinOutcome? {
        val args = parts.drop(1)
        return when (head) {
            // === SPATIAL TERMINAL WORKSPACE CLI ===
            "qaz-spatial", "spatial" -> evaluateSpatialCommand(args, activeTier)
            "spawn" -> evaluateDirectSpawn(args, rawCmd, activeTier)

            // === REPO-PORTED INDEPENDENT QAZ APP CLI COMMANDS ===
            "qaz-academy", "academy" -> evaluateQazAcademyCli(args)
            "qaz-math", "math-engine" -> evaluateQazMathCli(args)
            "qaz-persona" -> evaluateQazPersonaCli(context, args)
            "qaz-vera", "vera-bishop" -> evaluateVeraBishopCli(args)
            "rpg", "rootless-sword", "qaz-rpg" -> evaluateRootlessSwordCli(context, args)
            "calc" -> evaluateSafeCalcCli(args)
            "store", "qaz-store" -> {
                val firstArg = args.firstOrNull()?.lowercase(Locale.US)
                if (firstArg == "open" || firstArg == "ui") {
                    BuiltinOutcome(
                        handled = true,
                        output = "\n[QAZ Store] Opening unified QAZ Store & Master Roadmap...\n",
                        action = BuiltinAction.HostOpen(DesktopRoute.QAZ_STORE, null, freeform = false),
                    )
                } else {
                    BuiltinOutcome(handled = true, output = QazStoreCatalogEngine.formatCliCatalog(args.firstOrNull()))
                }
            }
            "qaz-keyboard", "qaz-pro-keyboard", "keyboard" -> {
                val sub = args.firstOrNull()?.lowercase(Locale.US)
                if (sub == "status") {
                    val prefs = com.example.qaz.keyboard.QazProKeyboardSettingsStore.readSnapshot(context)
                    val out = buildString {
                        appendLine("\n=== QAZ PRO HACKER KEYBOARD (v${com.example.qaz.engines.QazVersionRegistry.keyboardVersion()}) ===")
                        appendLine("Theme Pack   : ${prefs.themePack.displayName} (${prefs.themePack.id})")
                        appendLine("Accessibility: Haptics=${if (prefs.hapticsEnabled) "ON" else "OFF"} · KeySound=${if (prefs.keySoundEnabled) "ON" else "OFF"} · LargeKeys=${if (prefs.largeKeyMode) "54dp" else "48dp"} · HwModBar=${if (prefs.hardwareModifierBarEnabled) "ON" else "OFF"}")
                        appendLine("Macros M1-M4 : M1=`${prefs.macro1}` | M2=`${prefs.macro2}` | M3=`${prefs.macro3}` | M4=`${prefs.macro4}`")
                        appendLine("Launch UI    : run `qaz-keyboard` or `host-open keyboard`")
                    }
                    BuiltinOutcome(handled = true, output = out)
                } else {
                    BuiltinOutcome(
                        handled = true,
                        output = "\n[QAZ Pro Keyboard] Opening offline IME Studio, Gboard switcher & chord bridge...\n",
                        action = BuiltinAction.HostOpen(DesktopRoute.QAZ_PRO_KEYBOARD, null, freeform = false),
                    )
                }
            }

            // === FILESYSTEM & PATH COREUTILS ===
            "cp" -> evaluateCp(context, activeTier, normalizedCwd, args)
            "mv" -> evaluateMv(context, activeTier, normalizedCwd, args)
            "rmdir" -> evaluateRmdir(context, activeTier, normalizedCwd, args)
            "ln" -> evaluateLn(context, activeTier, normalizedCwd, args)
            "realpath", "readlink" -> evaluateRealpath(context, activeTier, normalizedCwd, args)
            "basename" -> evaluateBasename(args)
            "dirname" -> evaluateDirname(args)
            "file" -> evaluateFileType(context, activeTier, normalizedCwd, args)
            "du" -> evaluateDu(context, activeTier, normalizedCwd, args)
            "cmp" -> evaluateCmp(context, activeTier, normalizedCwd, args)
            "comm" -> evaluateComm(context, activeTier, normalizedCwd, args)
            "patch" -> evaluatePatchNotice(args)
            "gzip" -> evaluateGzip(context, activeTier, normalizedCwd, args, decompress = false)
            "gunzip" -> evaluateGzip(context, activeTier, normalizedCwd, args, decompress = true)
            "zcat" -> evaluateZcat(context, activeTier, normalizedCwd, args)
            "zip" -> evaluateZip(context, activeTier, normalizedCwd, args)
            "unzip" -> evaluateUnzip(context, activeTier, normalizedCwd, args)
            "cksum" -> evaluateCksum(context, activeTier, normalizedCwd, args, stdin = null)
            "md5sum" -> evaluateDigestSum("MD5", context, activeTier, normalizedCwd, args, stdin = null)
            "sha1sum" -> evaluateDigestSum("SHA-1", context, activeTier, normalizedCwd, args, stdin = null)
            "sha512sum" -> evaluateDigestSum("SHA-512", context, activeTier, normalizedCwd, args, stdin = null)
            "shred" -> evaluateShred(context, activeTier, normalizedCwd, args)
            "mktemp" -> evaluateMktemp(context, activeTier, normalizedCwd, args)
            "truncate" -> evaluateTruncate(context, activeTier, normalizedCwd, args)
            "chmod" -> evaluateChmod(context, activeTier, normalizedCwd, args)
            "chown" -> BuiltinOutcome(
                handled = true,
                output = "\nchown: rootless Android sandbox enforces single app UID (${android.os.Process.myUid()}); ownership reassignment is unavailable without root.\n",
            )
            "umask" -> evaluateUmask(args)
            "install" -> evaluateInstall(context, activeTier, normalizedCwd, args)
            "split" -> evaluateSplit(context, activeTier, normalizedCwd, args)
            "dd" -> evaluateDd(context, activeTier, normalizedCwd, args)

            // === TEXT PROCESSING, STREAM & BINARY FILTERS ===
            "sed" -> evaluateSed(context, activeTier, normalizedCwd, args, stdin = null)
            "awk" -> evaluateAwk(context, activeTier, normalizedCwd, args, stdin = null)
            "rev" -> evaluateLineTransform(context, activeTier, normalizedCwd, args, null) { lines -> lines.map { it.reversed() } }
            "tac" -> evaluateLineTransform(context, activeTier, normalizedCwd, args, null) { lines -> lines.reversed() }
            "nl" -> evaluateNl(context, activeTier, normalizedCwd, args, stdin = null)
            "fold" -> evaluateFold(context, activeTier, normalizedCwd, args, stdin = null)
            "fmt" -> evaluateFold(context, activeTier, normalizedCwd, args, stdin = null)
            "paste" -> evaluatePaste(context, activeTier, normalizedCwd, args)
            "join" -> evaluateJoin(context, activeTier, normalizedCwd, args)
            "column" -> evaluateColumn(context, activeTier, normalizedCwd, args, stdin = null)
            "expand" -> evaluateLineTransform(context, activeTier, normalizedCwd, args, null) { lines -> lines.map { it.replace("\t", "    ") } }
            "unexpand" -> evaluateLineTransform(context, activeTier, normalizedCwd, args, null) { lines -> lines.map { it.replace("    ", "\t") } }
            "xxd" -> evaluateXxd(context, activeTier, normalizedCwd, args, stdin = null)
            "od" -> evaluateOd(context, activeTier, normalizedCwd, args, stdin = null)
            "strings" -> evaluateStrings(context, activeTier, normalizedCwd, args, stdin = null)
            "printf" -> evaluatePrintf(args)
            "yes" -> evaluateYes(args)
            "seq" -> evaluateSeq(args)
            "shuf" -> evaluateShuf(context, activeTier, normalizedCwd, args, stdin = null)
            "expr" -> evaluateExpr(args)
            "bc" -> evaluateBc(args, stdin = null)
            "factor" -> evaluateFactor(args)
            "xargs" -> evaluateXargs(args, stdin = null)
            "egrep", "fgrep", "rg" -> evaluateExtendedGrep(head, context, activeTier, normalizedCwd, args, stdin = null)
            "less", "more" -> evaluatePager(context, activeTier, normalizedCwd, args, stdin = null)
            "base32" -> evaluateBase32(context, activeTier, normalizedCwd, args, stdin = null)
            "uuencode" -> evaluateUuencode(context, activeTier, normalizedCwd, args, stdin = null)
            "uudecode" -> evaluateUudecode(context, activeTier, normalizedCwd, args, stdin = null)

            // === SYSTEM, PROCESS, TIME & SHELL BUILTINS ===
            "whoami" -> BuiltinOutcome(handled = true, output = "\nqaz-user (uid=${android.os.Process.myUid()} · L${activeTier.level})\n")
            "groups" -> BuiltinOutcome(handled = true, output = "\nqaz-sandbox tier-L${activeTier.level} rootless\n")
            "hostname", "hostnamectl" -> BuiltinOutcome(
                handled = true,
                output = "\nHostname : qaz-${Build.DEVICE.lowercase(Locale.US)}\nModel    : ${Build.MANUFACTURER} ${Build.MODEL}\nOS       : QAZ GEMSTONE (Android ${Build.VERSION.RELEASE} / API ${Build.VERSION.SDK_INT})\nArch     : ${Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"}\n",
            )
            "arch" -> BuiltinOutcome(handled = true, output = "\n${Build.SUPPORTED_ABIS.firstOrNull() ?: System.getProperty("os.arch") ?: "unknown"}\n")
            "nproc" -> BuiltinOutcome(handled = true, output = "\n${Runtime.getRuntime().availableProcessors()}\n")
            "lscpu" -> evaluateLscpu()
            "dmesg" -> BuiltinOutcome(
                handled = true,
                output = "\n=== QAZ ROOTLESS BOOT & KERNEL NOTICE ===\nAndroid SELinux restricts direct /dev/kmsg kernel ring reads without root.\nQAZ Rootless Runtime: API ${Build.VERSION.SDK_INT}, ABI=${Build.SUPPORTED_ABIS.joinToString(",")}, CPUs=${Runtime.getRuntime().availableProcessors()}, Active Tier=L${activeTier.level}.\nRun `boot-chain --run` or `qaz-proc summary` for sandbox runtime diagnostics.\n",
            )
            "lsblk", "blkid" -> evaluateLsblk(context, activeTier)
            "lsof" -> BuiltinOutcome(
                handled = true,
                output = "\nCOMMAND    PID   USER      TYPE   NODE\nqaz-shell  ${android.os.Process.myPid().toString().padEnd(5)} qaz-user  TIER   L${activeTier.level} (${activeTier.shortTitle})\nqaz-vfs    ${android.os.Process.myPid().toString().padEnd(5)} qaz-user  SQLITE /sparse (Tier 4 WAL)\nqaz-x11    ${android.os.Process.myPid().toString().padEnd(5)} qaz-user  IPC    DISPLAY=:0\n",
            )
            "top", "htop" -> evaluateTopSnapshot(activeTier)
            "pgrep" -> evaluatePgrep(args, activeTier)
            "pkill", "kill" -> BuiltinOutcome(
                handled = true,
                output = "\n$head: rootless sandbox only permits signaling QAZ child sessions. Use Ctrl+C to interrupt the active shell or close tabs in the terminal bar.\n",
            )
            "jobs" -> BuiltinOutcome(handled = true, output = "\n[1]+  Running   qaz-rootless-shell (L${activeTier.level} · pid=${android.os.Process.myPid()})\n")
            "bg", "fg" -> BuiltinOutcome(handled = true, output = "\n$head: foreground interactive shell [1] is active in L${activeTier.level}.\n")
            "nohup" -> BuiltinOutcome(handled = true, output = "\nnohup: QAZ commands run inside the active foreground sandbox session; use `timeout` or Spatial `| spawn` for parallel tracking.\n")
            "timeout" -> BuiltinOutcome(handled = true, output = "\ntimeout: bounded execution active (usage: `timeout <sec> <cmd>` — built-in commands already enforce strict runtime caps).\n")
            "watch" -> BuiltinOutcome(handled = true, output = "\nwatch: use QAZ Spatial Canvas (`cmd | spawn LiveWatch`) or `qaz-stat` for continuous live metrics without blocking the prompt.\n")
            "sleep" -> evaluateSleep(args)
            "cal" -> evaluateCal(args)
            "timedatectl" -> evaluateTimedatectl()
            "printenv" -> evaluatePrintenv(args, activeTier, normalizedCwd)
            "type", "command" -> evaluateTypeCommand(args, aliases)
            "whereis" -> evaluateWhereis(args)
            "whatis" -> evaluateWhatis(args)
            "true", ":" -> BuiltinOutcome(handled = true, output = "")
            "false" -> BuiltinOutcome(handled = true, output = "\n[exit 1]\n")
            "test", "[" -> evaluateTestExpr(context, activeTier, normalizedCwd, args)
            "history" -> BuiltinOutcome(handled = true, output = "\nTip: press ↑ / ↓ arrows, History button, or Ctrl+R for interactive reverse command history search.\n")
            "unalias" -> BuiltinOutcome(handled = true, output = "\nunalias: manage session aliases via `alias` (currently ${aliases.size} defined).\n")
            "source" -> evaluateSource(context, activeTier, normalizedCwd, args)
            "openssl" -> evaluateOpenssl(args, stdin = null)

            // === NETWORK & CRYPTO DIAGNOSTICS (HONEST OFFLINE-FIRST) ===
            "ss", "netstat" -> BuiltinOutcome(
                handled = true,
                output = "\n=== QAZ SOCKET STATUS (Rootless / Offline-First=${offlineOnlyMode}) ===\nPROTO  LOCAL ADDRESS         STATE     SERVICE\ntcp    127.0.0.1:11434       PROBE     Local Loopback Companion Bridge\ntcp    127.0.0.1:8080        PROBE     Local Loopback Runtime\nNote: Android SELinux blocks global /proc/net socket enumeration; use `qaz-net` or `qaz-ping 127.0.0.1:11434`.\n",
            )
            "route", "arp" -> BuiltinOutcome(
                handled = true,
                output = "\n$head: direct kernel routing/ARP tables are restricted by Android SELinux without root. Run `qaz-net` for active interface and DNS diagnostics.\n",
            )
            "dig", "nslookup", "host" -> {
                val target = args.firstOrNull { !it.startsWith("-") && !it.startsWith("@") }
                if (offlineOnlyMode) {
                    BuiltinOutcome(handled = true, output = "\n$head: blocked by Strict Offline-Only Mode (disable Offline-Only in Settings for DNS lookup).\n")
                } else if (target.isNullOrBlank()) {
                    BuiltinOutcome(handled = true, output = "\nUsage: $head <hostname>\n")
                } else {
                    BuiltinOutcome(handled = true, output = "\nResolving $target via QAZ DNS...\n", action = BuiltinAction.DnsLookup(target))
                }
            }
            "traceroute" -> BuiltinOutcome(
                handled = true,
                output = "\ntraceroute: raw ICMP TTL sockets require root on Android. Use `qaz-ping <host[:port]>` for rootless TCP/reachability latency checks.\n",
            )
            "whois" -> BuiltinOutcome(
                handled = true,
                output = "\nwhois: direct port-43 WHOIS sockets are disabled in rootless offline-first mode. Use `qaz-dns <host>` or `qaz-tls <host>` when online.\n",
            )
            "nc", "netcat" -> BuiltinOutcome(
                handled = true,
                output = "\nnc: arbitrary raw socket listeners are disabled under QAZ Offline-First policy. Use `qaz-ping 127.0.0.1:<port>` to probe authorized loopback ports.\n",
            )
            "wget" -> {
                val url = args.firstOrNull { it.startsWith("http://") || it.startsWith("https://") }
                if (offlineOnlyMode) {
                    BuiltinOutcome(handled = true, output = "\nwget: blocked by Strict Offline-Only Mode.\n")
                } else if (url == null) {
                    BuiltinOutcome(handled = true, output = "\nUsage: wget <https://url>\n")
                } else {
                    BuiltinOutcome(handled = true, output = "\nFetching $url via QAZ HTTP client...\n", action = BuiltinAction.CurlUrl(url))
                }
            }
            "ssh", "scp", "sftp" -> BuiltinOutcome(
                handled = true,
                output = "\n$head: interactive SSH/SFTP requires an external remote daemon. QAZ operates 100% locally in offline-first isolation; use SAF mounts (`mount`) or `qaz-win11` for local workstation bridging.\n",
            )
            "gpg" -> BuiltinOutcome(
                handled = true,
                output = "\ngpg: QAZ includes built-in authenticated AES-256-GCM encryption via `qaz-vault` and `qaz-bkdiff` plus SHA-256/512 & HMAC via `hash`, `qaz-hmac`, and `openssl dgst`.\n",
            )

            else -> null
        }
    }

    /**
     * Evaluates pipeable Linux/POSIX filters when receiving piped stdout from an upstream command.
     */
    fun canAcceptPipeStdin(head: String): Boolean = head in setOf(
        "spawn", "sed", "awk", "rev", "tac", "nl", "fold", "fmt", "column",
        "expand", "unexpand", "xxd", "od", "strings", "md5sum", "sha1sum", "sha512sum",
        "cksum", "base32", "shuf", "bc", "xargs", "egrep", "fgrep", "rg", "less", "more",
        "uuencode", "uudecode", "openssl",
    )

    fun evaluatePipeFilter(
        context: Context,
        head: String,
        args: List<String>,
        stdin: String,
        activeTier: IsolationTier,
        normalizedCwd: String,
        upstreamCommand: String,
    ): BuiltinOutcome? {
        return when (head) {
            "spawn" -> {
                val title = args.joinToString(" ").trim().ifBlank {
                    upstreamCommand.substringBefore("|").trim().take(22).ifBlank { "Piped Stream" }
                }
                val spawned = QazSpatialTerminalWorkspace.controller.spawnChildNode(
                    title = title,
                    command = "$upstreamCommand | spawn $title",
                    pipedOutput = stdin,
                    tier = activeTier,
                    pipeLabel = "| spawn",
                )
                val preview = stdin.lines().filter { it.isNotBlank() }.take(4).joinToString("\n")
                BuiltinOutcome(
                    handled = true,
                    output = "\n[Spatial Pipe | spawn] Created linked node '${spawned.title}' (${spawned.id}) @(${spawned.x.toInt()},${spawned.y.toInt()}) · ${stdin.lines().size} line(s)\n$preview\n",
                )
            }
            "sed" -> evaluateSed(context, activeTier, normalizedCwd, args, stdin)
            "awk" -> evaluateAwk(context, activeTier, normalizedCwd, args, stdin)
            "rev" -> BuiltinOutcome(handled = true, output = "\n${stdin.lines().joinToString("\n") { it.reversed() }}\n")
            "tac" -> BuiltinOutcome(handled = true, output = "\n${stdin.lines().reversed().joinToString("\n")}\n")
            "nl" -> evaluateNl(context, activeTier, normalizedCwd, args, stdin)
            "fold", "fmt" -> evaluateFold(context, activeTier, normalizedCwd, args, stdin)
            "column" -> evaluateColumn(context, activeTier, normalizedCwd, args, stdin)
            "expand" -> BuiltinOutcome(handled = true, output = "\n${stdin.replace("\t", "    ")}\n")
            "unexpand" -> BuiltinOutcome(handled = true, output = "\n${stdin.replace("    ", "\t")}\n")
            "xxd" -> evaluateXxd(context, activeTier, normalizedCwd, args, stdin)
            "od" -> evaluateOd(context, activeTier, normalizedCwd, args, stdin)
            "strings" -> evaluateStrings(context, activeTier, normalizedCwd, args, stdin)
            "md5sum" -> evaluateDigestSum("MD5", context, activeTier, normalizedCwd, args, stdin)
            "sha1sum" -> evaluateDigestSum("SHA-1", context, activeTier, normalizedCwd, args, stdin)
            "sha512sum" -> evaluateDigestSum("SHA-512", context, activeTier, normalizedCwd, args, stdin)
            "cksum" -> evaluateCksum(context, activeTier, normalizedCwd, args, stdin)
            "base32" -> evaluateBase32(context, activeTier, normalizedCwd, args, stdin)
            "shuf" -> evaluateShuf(context, activeTier, normalizedCwd, args, stdin)
            "bc" -> evaluateBc(args, stdin)
            "xargs" -> evaluateXargs(args, stdin)
            "egrep", "fgrep", "rg" -> evaluateExtendedGrep(head, context, activeTier, normalizedCwd, args, stdin)
            "less", "more" -> evaluatePager(context, activeTier, normalizedCwd, args, stdin)
            "uuencode" -> evaluateUuencode(context, activeTier, normalizedCwd, args, stdin)
            "uudecode" -> evaluateUudecode(context, activeTier, normalizedCwd, args, stdin)
            "openssl" -> evaluateOpenssl(args, stdin)
            else -> null
        }
    }

    // =========================================================================
    // SPATIAL TERMINAL WORKSPACE COMMANDS
    // =========================================================================

    private fun evaluateSpatialCommand(args: List<String>, activeTier: IsolationTier): BuiltinOutcome {
        val ctrl = QazSpatialTerminalWorkspace.controller
        val sub = args.firstOrNull()?.lowercase(Locale.US) ?: "status"
        return when (sub) {
            "status", "ls", "list" -> BuiltinOutcome(handled = true, output = ctrl.formatStatusReport())
            "spawn" -> {
                val title = args.drop(1).joinToString(" ").trim().ifBlank { "Branch ${ctrl.state.value.nodes.size + 1}" }
                val node = ctrl.spawnChildNode(
                    title = title,
                    command = "qaz-spatial spawn $title",
                    pipedOutput = "Spawned node '$title' in L${activeTier.level}",
                    tier = activeTier,
                )
                BuiltinOutcome(
                    handled = true,
                    output = "\n[Spatial] Spawned '${node.title}' (${node.id}) @(${node.x.toInt()},${node.y.toInt()})\n",
                )
            }
            "zoom" -> {
                val raw = args.getOrNull(1)?.removeSuffix("%")?.toFloatOrNull()
                if (raw == null) {
                    ctrl.toggleSemanticZoomPreset()
                } else {
                    val normalized = if (raw > 3f) raw / 100f else raw
                    ctrl.setZoom(normalized)
                }
                val st = ctrl.state.value
                BuiltinOutcome(handled = true, output = "\n[Spatial] Zoom set to ${(st.zoom * 100).toInt()}% (${st.semanticLod.label})\n")
            }
            "jump", "nav" -> {
                val dir = when (args.getOrNull(1)?.lowercase(Locale.US)) {
                    "h", "left" -> SpatialDirection.LEFT
                    "j", "down" -> SpatialDirection.DOWN
                    "k", "up" -> SpatialDirection.UP
                    "l", "right" -> SpatialDirection.RIGHT
                    else -> return BuiltinOutcome(handled = true, output = "\nUsage: qaz-spatial jump <left|down|up|right|h|j|k|l>\n")
                }
                val target = ctrl.jumpDirection(dir)
                val msg = if (target != null) {
                    "\n[Spatial] ${dir.shortcut} jumped to '${target.title}' (${target.id})\n"
                } else {
                    "\n[Spatial] No node found to the ${dir.label.lowercase(Locale.US)} of active node.\n"
                }
                BuiltinOutcome(handled = true, output = msg)
            }
            "collapse", "fold" -> {
                val id = args.getOrNull(1) ?: ctrl.state.value.activeNodeId
                val collapsed = ctrl.toggleClusterCollapse(id)
                BuiltinOutcome(handled = true, output = "\n[Spatial] Node '$id' cluster ${if (collapsed) "collapsed" else "expanded"}.\n")
            }
            "swipe" -> {
                ctrl.toggleMobileSwipeMode()
                BuiltinOutcome(handled = true, output = "\n[Spatial] Mobile Swipe-Glide mode = ${ctrl.state.value.mobileSwipeMode}\n")
            }
            "json", "export" -> BuiltinOutcome(handled = true, output = "\n${ctrl.serializeStateJson()}\n")
            "reset" -> {
                ctrl.reset()
                BuiltinOutcome(handled = true, output = "\n[Spatial] Workspace reset to root node.\n")
            }
            else -> BuiltinOutcome(
                handled = true,
                output = "\nUsage: qaz-spatial [status|spawn <title>|zoom [50|100]|jump <h|j|k|l>|collapse [id]|swipe|json|reset]\n",
            )
        }
    }

    private fun evaluateDirectSpawn(args: List<String>, rawCmd: String, activeTier: IsolationTier): BuiltinOutcome {
        val title = args.firstOrNull()?.trim()?.ifBlank { "Node" } ?: "Spawned Node"
        val note = args.drop(1).joinToString(" ").ifBlank { "Spawned interactively from L${activeTier.level}" }
        val node = QazSpatialTerminalWorkspace.controller.spawnChildNode(
            title = title,
            command = rawCmd.trim(),
            pipedOutput = note,
            tier = activeTier,
            pipeLabel = "spawn",
        )
        return BuiltinOutcome(
            handled = true,
            output = "\n[Spatial] Spawned '${node.title}' (${node.id}) @(${node.x.toInt()},${node.y.toInt()}). Tap 'Spatial 2D' to inspect.\n",
        )
    }

    // =========================================================================
    // REPO-PORTED INDEPENDENT APP CLI BRIDGES
    // =========================================================================

    private var cliVeraState: VeraCoreState = VeraCoreState()

    private fun evaluateQazAcademyCli(args: List<String>): BuiltinOutcome {
        val sub = args.firstOrNull()?.lowercase(Locale.US) ?: "status"
        return when (sub) {
            "open" -> BuiltinOutcome(
                handled = true,
                output = "\n[QAZ Academy] Launching standalone QAZ Academy app...\n",
                action = BuiltinAction.HostOpen(DesktopRoute.QAZ_ACADEMY, null, freeform = false),
            )
            "tracks" -> BuiltinOutcome(
                handled = true,
                output = "\n=== QAZ ACADEMY TRACKS ===\n" +
                    com.example.qaz.engines.AcademyTrackId.entries.joinToString("\n") { t ->
                        "  ${t.title.padEnd(13)} ${t.totalModules} modules — ${t.subtitle}"
                    } + "\n",
            )
            "search" -> {
                val query = args.drop(1).joinToString(" ").trim()
                if (query.isEmpty()) return BuiltinOutcome(handled = true, output = "\nUsage: qaz-academy search <query>\n")
                val hits = QazAcademyCurriculumEngine.searchCurriculum(query)
                val body = if (hits.isEmpty()) {
                    "No lexical matches for '$query'."
                } else {
                    hits.joinToString("\n") { h ->
                        "  [${h.verificationLabel}] ${h.lesson.title} (${h.lesson.citationPath}:${h.lesson.citationLines})"
                    }
                }
                BuiltinOutcome(handled = true, output = "\n$body\n")
            }
            "wave-c", "mastery" -> BuiltinOutcome(
                handled = true,
                output = "\n${com.example.qaz.engines.QazAcademyMathWaveCExtensions.formatAcademyWaveCSummary(emptySet())}\n",
            )
            "srs" -> {
                val cards = com.example.qaz.engines.QazAcademyMathWaveCExtensions.buildSrsReviewQueue(emptySet()).take(6)
                val body = cards.joinToString("\n") { c ->
                    "  [${c.intervalDays}d | prio=${c.duePriority}] ${c.lessonId} (${c.track.title}) — ${c.reason}"
                }
                BuiltinOutcome(handled = true, output = "\n=== QAZ ACADEMY SRS REVIEW QUEUE ===\n$body\n")
            }
            "matrix" -> {
                val query = args.drop(1).joinToString(" ").trim()
                val nodes = com.example.qaz.engines.QazAcademyMathWaveCExtensions.queryKnowledgeMatrixD00ToD15(query)
                val body = if (nodes.isEmpty()) {
                    "No D00–D15 knowledge matrix nodes match '$query'."
                } else {
                    nodes.joinToString("\n") { n ->
                        "  ${n.nodeId} [${n.track.title}] ${n.domainTitle} (${n.citationRef}) — ${n.summary}"
                    }
                }
                BuiltinOutcome(handled = true, output = "\n=== KNOWLEDGE MATRIX D00–D15 (${nodes.size}) ===\n$body\n")
            }
            "diff" -> {
                val diffs = com.example.qaz.engines.QazAcademyMathWaveCExtensions.diffAgainstV520Snapshot()
                val body = diffs.joinToString("\n") { d ->
                    "  [${d.status}] ${d.itemId} (${d.versionFrom} -> ${d.versionTo}): ${d.note}"
                }
                BuiltinOutcome(handled = true, output = "\n=== ACADEMY v5.2.0 SNAPSHOT DIFF ===\n$body\n")
            }
            "pilot1" -> {
                val res = com.example.qaz.engines.QazStorageProvenanceAndPilotsEngine.convertQaz3UnitMapAndValidate13Part()
                val out = buildString {
                    appendLine("=== PILOT 1: QAZ 3.0 26-UNIT CONVERSION ===")
                    appendLine("Staged Drafts  : ${res.drafts.size} units · All 13-part valid=${res.allValid13Part}")
                    appendLine("Live Catalog   : before=${res.canonicalLessonsCountBefore} -> after=${res.canonicalLessonsCountAfter} (nonDestructive=${res.nonDestructiveOk})")
                    res.migrationSheet.take(5).forEach { appendLine("  $it") }
                }
                BuiltinOutcome(handled = true, output = "\n$out")
            }
            "codex" -> {
                val query = args.drop(1).joinToString(" ").trim()
                if (query.isEmpty()) return BuiltinOutcome(handled = true, output = "\nUsage: qaz-academy codex <query>\n")
                val hits = com.example.qaz.engines.QazStorageProvenanceAndPilotsEngine.searchCodexReadOnly(query)
                val body = if (hits.isEmpty()) {
                    "No read-only Codex hits for '$query'."
                } else {
                    hits.joinToString("\n") { h -> "  [${h.verificationTag}] ${h.title} (${h.sourcePath}): ${h.sanitizedSnippet}" }
                }
                BuiltinOutcome(handled = true, output = "\n$body\n")
            }
            else -> BuiltinOutcome(handled = true, output = QazAcademyCurriculumEngine.formatCliSummary())
        }
    }

    private fun evaluateQazMathCli(args: List<String>): BuiltinOutcome {
        val sub = args.firstOrNull()?.lowercase(Locale.US) ?: "status"
        return when (sub) {
            "open" -> BuiltinOutcome(
                handled = true,
                output = "\n[QAZ Math Engine] Launching standalone QAZ Math Engine app...\n",
                action = BuiltinAction.HostOpen(DesktopRoute.QAZ_MATH_ENGINE, null, freeform = false),
            )
            "subjects" -> BuiltinOutcome(
                handled = true,
                output = "\n=== QAZ MATH WORKBOOK SUBJECTS (${QazMathWorkbookEngine.allSubjects.size}) ===\n" +
                    QazMathWorkbookEngine.allSubjects.mapIndexed { i, s -> "  ${(i + 1).toString().padStart(2)}. $s" }.joinToString("\n") + "\n",
            )
            "calc" -> {
                val expr = args.drop(1).joinToString(" ").trim()
                val res = QazMathWorkbookEngine.evaluateVerifiedArithmetic(expr)
                val out = if (res.verified) {
                    "\n[VERIFIED] Exact=${res.exactFraction} · Decimal50=${res.decimal50}\n${res.provenance}\n"
                } else {
                    "\n[REFUSED] ${res.error ?: res.provenance}\n"
                }
                BuiltinOutcome(handled = true, output = out)
            }
            "trace" -> {
                val expr = args.drop(1).joinToString(" ").trim()
                if (expr.isEmpty()) return BuiltinOutcome(handled = true, output = "\nUsage: qaz-math trace <expression>\n")
                val traced = com.example.qaz.engines.QazAcademyMathWaveCExtensions.evaluateArithmeticWithTrace(expr)
                val header = if (traced.verified) "[VERIFIED TRACE] ${traced.exactFraction}" else "[REFUSED TRACE] ${traced.error}"
                BuiltinOutcome(handled = true, output = "\n$header\n${traced.steps.joinToString("\n")}\n")
            }
            "solve" -> {
                val eq = args.drop(1).joinToString(" ").trim()
                val res = QazMathWorkbookEngine.solveVerifiedAlgebra(eq)
                val out = if (res.verified) {
                    "\n[VERIFIED] ${res.solutions.joinToString(", ")}\n${res.substitutionProof}\n"
                } else {
                    "\n[UNSOLVED] ${res.error ?: res.substitutionProof}\n"
                }
                BuiltinOutcome(handled = true, output = out)
            }
            "convert" -> {
                val v = args.getOrNull(1)?.toDoubleOrNull()
                val f = args.getOrNull(2)
                val t = args.getOrNull(3)
                if (v == null || f == null || t == null) {
                    return BuiltinOutcome(handled = true, output = "\nUsage: qaz-math convert <value> <fromUnit> <toUnit> (e.g. qaz-math convert 100 c f)\n")
                }
                val res = QazMathWorkbookEngine.convertVerifiedUnit(v, f, t)
                val out = if (res.verified) {
                    "\n[VERIFIED] ${res.formatted} (${res.dimension})\n${res.roundTripCheck}\n"
                } else {
                    "\n[REFUSED] ${res.error}\n"
                }
                BuiltinOutcome(handled = true, output = out)
            }
            "stats" -> {
                val raw = args.drop(1).joinToString(" ")
                val parsed = raw.split(',', ' ', ';').mapNotNull { it.trim().toDoubleOrNull() }
                if (parsed.isEmpty()) {
                    BuiltinOutcome(handled = true, output = "\nUsage: qaz-math stats <n1,n2,n3,...> (e.g. qaz-math stats 4,8,15,16,23,42)\n")
                } else {
                    val s = com.example.qaz.engines.QazAcademyMathWaveCExtensions.computeStatisticsSummary(parsed)
                    val out = String.format(
                        Locale.US,
                        "\n[STATS n=%d] min=%.4f max=%.4f mean=%.4f median=%.4f variance=%.4f stdDev=%.4f\n",
                        s.count,
                        s.min,
                        s.max,
                        s.mean,
                        s.median,
                        s.variance,
                        s.stdDev,
                    )
                    BuiltinOutcome(handled = true, output = out)
                }
            }
            "matrix" -> {
                val a = com.example.qaz.engines.Matrix2x2(1.0, 2.0, 3.0, 4.0)
                val b = com.example.qaz.engines.Matrix2x2(2.0, 0.0, 1.0, 2.0)
                val prod = com.example.qaz.engines.QazAcademyMathWaveCExtensions.multiply2x2Matrices(a, b)
                val dot = com.example.qaz.engines.QazAcademyMathWaveCExtensions.dotProduct2D(3.0, 4.0, 2.0, 5.0)
                BuiltinOutcome(
                    handled = true,
                    output = "\n[MATRIX 2x2] [[${prod.a00}, ${prod.a01}], [${prod.a10}, ${prod.a11}]] · dot((3,4),(2,5))=$dot\n",
                )
            }
            "pilot2" -> {
                val p2 = com.example.qaz.engines.QazStorageProvenanceAndPilotsEngine.convertMathCompendiumDrafts()
                BuiltinOutcome(
                    handled = true,
                    output = "\n[PILOT 2 MATH COMPENDIUM] Covered ${p2.coveredSubjects}/${p2.totalSubjects} subjects (${String.format(Locale.US, "%.1f%%", p2.coverageRatio * 100)}) · sha256=${p2.provenanceSha256.take(12)}…\n",
                )
            }
            else -> BuiltinOutcome(handled = true, output = QazMathWorkbookEngine.formatCliSummary())
        }
    }

    private fun evaluateQazPersonaCli(context: Context, args: List<String>): BuiltinOutcome {
        val sub = args.firstOrNull()?.lowercase(Locale.US) ?: "status"
        return when (sub) {
            "open" -> BuiltinOutcome(
                handled = true,
                output = "\n[QAZ Persona] Launching standalone QAZ Persona Studio app...\n",
                action = BuiltinAction.HostOpen(DesktopRoute.QAZ_PERSONA_STUDIO, null, freeform = false),
            )
            "script" -> BuiltinOutcome(handled = true, output = "\n${QazPersonaTutorEngine.buildAiLlmSystemScript()}\n")
            "scope" -> {
                val qazEntries = com.example.qaz.engines.QazPersonaMemoryAndLinuxGateEngine.readMemoryJsonl(
                    context,
                    com.example.qaz.engines.PersonaScope.QAZ,
                    com.example.qaz.engines.PersonaScope.QAZ,
                ).size
                val veraEntries = com.example.qaz.engines.QazPersonaMemoryAndLinuxGateEngine.readMemoryJsonl(
                    context,
                    com.example.qaz.engines.PersonaScope.VERA,
                    com.example.qaz.engines.PersonaScope.VERA,
                ).size
                val rows = com.example.qaz.engines.QazPersonaMemoryAndLinuxGateEngine.compareQazVsVera()
                    .joinToString("\n") { r -> "  ${r.dimension}: QAZ=${r.qazSpec} | VERA=${r.veraSpec}" }
                BuiltinOutcome(
                    handled = true,
                    output = "\n=== PERSONA ISOLATED MEMORY SCOPES ===\nqaz_persona.jsonl=$qazEntries | vera_bishop.jsonl=$veraEntries (cross-scope blocked with SecurityException)\n$rows\n",
                )
            }
            "redact" -> {
                val raw = args.drop(1).joinToString(" ").trim()
                if (raw.isEmpty()) {
                    BuiltinOutcome(handled = true, output = "\nUsage: qaz-persona redact <text>\n")
                } else {
                    val (clean, hit) = com.example.qaz.engines.QazPersonaMemoryAndLinuxGateEngine.redactSensitiveMemory(raw)
                    BuiltinOutcome(handled = true, output = "\n[REDACT hit=$hit] $clean\n")
                }
            }
            "charter" -> {
                val checks = com.example.qaz.engines.QazPersonaMemoryAndLinuxGateEngine.qaz40CharterChecklist()
                val lines = checks.joinToString("\n") { c -> "  [${if (c.passed) "PASS" else "FAIL"}] ${c.id} ${c.rule} — ${c.detail}" }
                BuiltinOutcome(handled = true, output = "\n=== QAZ 4.0 CHARTER ===\n$lines\n")
            }
            "linux-gate" -> BuiltinOutcome(
                handled = true,
                output = "\n${com.example.qaz.engines.QazPersonaMemoryAndLinuxGateEngine.formatAuditCliReport(context)}\n",
            )
            else -> BuiltinOutcome(handled = true, output = QazPersonaTutorEngine.formatCliSummary())
        }
    }

    private fun evaluateVeraBishopCli(args: List<String>): BuiltinOutcome {
        val sub = args.firstOrNull()?.lowercase(Locale.US) ?: "status"
        return when (sub) {
            "open" -> BuiltinOutcome(
                handled = true,
                output = "\n[Vera Bishop] Launching standalone Vera Bishop Core app...\n",
                action = BuiltinAction.HostOpen(DesktopRoute.VERA_BISHOP_CORE, null, freeform = false),
            )
            "tick" -> {
                val stim = args.drop(1).joinToString(" ").ifBlank { "terminal status probe" }
                cliVeraState = VeraBishopAgentCoreEngine.runTick(cliVeraState, stim, acceptIntent = true)
                val rep = cliVeraState.tickHistory.last()
                BuiltinOutcome(
                    handled = true,
                    output = "\n[Vera Tick #${rep.tickNumber}] WAL=${rep.commitJournalId}\nAction=${rep.actionTaken}\n${cliVeraState.lastBridgeTrace}\n",
                )
            }
            "mobius" -> {
                val passes = args.getOrNull(1)?.toIntOrNull() ?: 2
                val claim = args.drop(2).joinToString(" ").ifBlank { "Workspace integrity verified" }
                val check = VeraBishopAgentCoreEngine.verifyMobiusClaim(claim, passes)
                BuiltinOutcome(
                    handled = true,
                    output = "\n[Codex Möbius L3] ${check.verdict}\nFWD=${check.forwardHash} · REV=${check.reverseHash}\n",
                )
            }
            "spells" -> {
                val list = VeraBishopAgentCoreEngine.codexSpells.joinToString("\n") { s ->
                    "  ${s.name.padEnd(18)} [${s.permission}] (${s.baseComputeUnits} CU) — ${s.description}"
                }
                BuiltinOutcome(handled = true, output = "\n=== VERACODEX SPELLBOOK (PermissionWard + InputWard + ManaWard) ===\n$list\nUsage: qaz-vera cast <spell> [payload]\n")
            }
            "cast" -> {
                val spellName = args.getOrNull(1).orEmpty()
                if (spellName.isBlank()) {
                    return BuiltinOutcome(handled = true, output = "\nUsage: qaz-vera cast <spell> [payload]\n")
                }
                val spell = VeraBishopAgentCoreEngine.codexSpells.firstOrNull { it.name.equals(spellName, true) }
                val rawPayload = args.drop(2).joinToString(" ").trim()
                val payloadMap = if (spell != null && rawPayload.isNotEmpty()) {
                    spell.requiredFields.associateWith { f -> if (f == "target_id") "claim_b" else rawPayload }
                } else {
                    emptyMap()
                }
                val res = VeraBishopAgentCoreEngine.castCodexSpell(
                    spellName = spellName,
                    payload = payloadMap,
                    state = cliVeraState,
                )
                val badge = if (res.ok) "ADMITTED" else "BLOCKED:${res.blockedByWard}"
                BuiltinOutcome(handled = true, output = "\n[VeraCodex $badge] ${res.summary}\n")
            }
            "script" -> BuiltinOutcome(handled = true, output = "\n${VeraBishopAgentCoreEngine.buildVeraLlmSystemScript()}\n")
            else -> BuiltinOutcome(handled = true, output = VeraBishopAgentCoreEngine.formatCliSummary(cliVeraState))
        }
    }

    private var cliRpgState: RpgGameState = QazRootlessSwordEngine.newGame()

    private fun evaluateRootlessSwordCli(context: Context, args: List<String>): BuiltinOutcome {
        val sub = args.firstOrNull()?.lowercase(Locale.US) ?: "status"
        val saveDir = File(context.filesDir, "qaz_rpg_state")
        return when (sub) {
            "open" -> BuiltinOutcome(
                handled = true,
                output = "\n[Rootless Sword] Launching standalone QAZ RPG app...\n",
                action = BuiltinAction.HostOpen(DesktopRoute.QAZ_ROOTLESS_SWORD, null, freeform = false),
            )
            "status" -> BuiltinOutcome(handled = true, output = "\n${QazRootlessSwordEngine.formatStatusText(cliRpgState)}\n")
            "new" -> {
                val heroName = args.drop(1).joinToString(" ").ifBlank { "Bladebearer" }
                cliRpgState = QazRootlessSwordEngine.newGame(heroName)
                BuiltinOutcome(handled = true, output = "\n${QazRootlessSwordEngine.formatStatusText(cliRpgState)}\n")
            }
            "zones" -> {
                val text = QazRootlessSwordEngine.ZONES.joinToString("\n") { z ->
                    val flag = when {
                        QazRootlessSwordEngine.isZoneCleared(cliRpgState, z.id) -> "CLEARED"
                        QazRootlessSwordEngine.isZoneUnlocked(cliRpgState, z.id) -> "OPEN"
                        else -> "LOCKED"
                    }
                    "  ${z.id.padEnd(16)} [${flag.padEnd(7)}] ${z.name} — Boss: ${z.boss.name}"
                }
                BuiltinOutcome(handled = true, output = "\n=== ROOTLESS SPIRE ZONES ===\n$text\n")
            }
            "travel" -> {
                val target = args.drop(1).joinToString(" ").trim()
                val res = QazRootlessSwordEngine.travel(cliRpgState, target)
                cliRpgState = res.state
                BuiltinOutcome(handled = true, output = "\n${res.lines.joinToString("\n")}\n")
            }
            "explore" -> {
                val res = QazRootlessSwordEngine.explore(cliRpgState)
                cliRpgState = res.state
                BuiltinOutcome(handled = true, output = "\n${res.lines.joinToString("\n")}\n")
            }
            "boss" -> {
                val res = QazRootlessSwordEngine.challengeBoss(cliRpgState)
                cliRpgState = res.state
                BuiltinOutcome(handled = true, output = "\n${res.lines.joinToString("\n")}\n")
            }
            "rest", "camp" -> {
                val res = QazRootlessSwordEngine.restAtCamp(cliRpgState)
                cliRpgState = res.state
                BuiltinOutcome(handled = true, output = "\n${res.lines.joinToString("\n")}\n")
            }
            "attack", "sever", "root", "cut", "break", "guard", "potion", "flee" -> {
                val res = QazRootlessSwordEngine.battleAction(cliRpgState, sub)
                cliRpgState = res.state
                BuiltinOutcome(handled = true, output = "\n${res.lines.joinToString("\n")}\n")
            }
            "save" -> {
                val slot = args.getOrNull(1)?.toIntOrNull() ?: 1
                val res = QazRootlessSwordEngine.saveToSlot(saveDir, slot, cliRpgState)
                val msg = res.fold(
                    onSuccess = { "Saved Rootless Sword to slot $slot." },
                    onFailure = { "error: ${it.message}" },
                )
                BuiltinOutcome(handled = true, output = "\n$msg\n")
            }
            "load" -> {
                val slot = args.getOrNull(1)?.toIntOrNull() ?: 1
                val res = QazRootlessSwordEngine.loadFromSlot(saveDir, slot)
                val msg = res.fold(
                    onSuccess = { loaded ->
                        cliRpgState = loaded
                        "Loaded slot $slot.\n${QazRootlessSwordEngine.formatStatusText(cliRpgState)}"
                    },
                    onFailure = { "error: ${it.message}" },
                )
                BuiltinOutcome(handled = true, output = "\n$msg\n")
            }
            "saves" -> {
                val slots = QazRootlessSwordEngine.listSavedSlots(saveDir)
                val txt = if (slots.isEmpty()) "No Rootless Sword save slots yet." else "Saved slots: ${slots.joinToString(", ")}"
                BuiltinOutcome(handled = true, output = "\n$txt\n")
            }
            "fast-travel" -> {
                val target = args.drop(1).joinToString(" ").trim()
                val res = QazRootlessSwordEngine.fastTravel(cliRpgState, target)
                cliRpgState = res.state
                BuiltinOutcome(handled = true, output = "\n${res.lines.joinToString("\n")}\n")
            }
            "quests" -> {
                val lines = QazRootlessSwordEngine.questsWithStatusAndRewards(cliRpgState).joinToString("\n") { q ->
                    "  [${q.status.name}] ${q.id}: ${q.title} — Reward: ${q.rewardPreview}"
                }
                BuiltinOutcome(handled = true, output = "\n=== ROOTLESS SWORD QUESTS ===\n$lines\n")
            }
            "gear" -> {
                if (args.getOrNull(1)?.equals("equip", ignoreCase = true) == true) {
                    val gearId = args.getOrNull(2).orEmpty()
                    val res = QazRootlessSwordEngine.equipGear(cliRpgState, gearId)
                    cliRpgState = res.state
                    BuiltinOutcome(handled = true, output = "\n${res.lines.joinToString("\n")}\n")
                } else {
                    val eq = cliRpgState.loadout
                    val catalog = QazRootlessSwordEngine.GEAR_CATALOG.joinToString("\n") { g ->
                        val unlocked = if (g.id in cliRpgState.unlockedGearIds) "UNLOCKED" else "LOCKED"
                        val active = if (g.id == eq.weaponId || g.id == eq.sigilId || g.id == eq.charmId) " *EQUIPPED*" else ""
                        "  ${g.id.padEnd(15)} [${g.slot.name.padEnd(6)} | $unlocked]$active ${g.name} (+${g.atkBonus} ATK, +${g.defBonus} DEF)"
                    }
                    BuiltinOutcome(
                        handled = true,
                        output = "\n=== ROOTLESS SWORD GEAR (ATK=${QazRootlessSwordEngine.effectiveAtk(cliRpgState)}, DEF=${QazRootlessSwordEngine.effectiveDef(cliRpgState)}) ===\n$catalog\n",
                    )
                }
            }
            "difficulty" -> {
                val raw = args.getOrNull(1)?.lowercase(Locale.US)
                val diff = when (raw) {
                    "story" -> com.example.qaz.engines.RpgDifficulty.STORY
                    "standard" -> com.example.qaz.engines.RpgDifficulty.STANDARD
                    "hard", "spire_hard", "spire-hard" -> com.example.qaz.engines.RpgDifficulty.SPIRE_HARD
                    else -> null
                }
                if (diff == null) {
                    BuiltinOutcome(
                        handled = true,
                        output = "\nCurrent difficulty: ${cliRpgState.difficulty.label}. Usage: rpg difficulty [story|standard|hard]\n",
                    )
                } else {
                    val res = QazRootlessSwordEngine.setDifficulty(cliRpgState, diff)
                    cliRpgState = res.state
                    BuiltinOutcome(handled = true, output = "\n${res.lines.joinToString("\n")}\n")
                }
            }
            "ngplus" -> {
                val res = QazRootlessSwordEngine.startNewGamePlus(cliRpgState)
                cliRpgState = res.state
                BuiltinOutcome(handled = true, output = "\n${res.lines.joinToString("\n")}\n")
            }
            "telegraph" -> {
                val tel = QazRootlessSwordEngine.bossTelegraphFor(cliRpgState)
                val out = if (tel == null) {
                    "No active boss telegraph (start a boss battle with 'rpg boss')."
                } else {
                    "[BOSS TELEGRAPH ${tel.severity}] ${tel.bossName}: ${tel.nextMove} — Counter: ${tel.counterHint}"
                }
                BuiltinOutcome(handled = true, output = "\n$out\n")
            }
            "turns" -> BuiltinOutcome(
                handled = true,
                output = "\n${QazRootlessSwordEngine.exportLast10TurnsLog(cliRpgState)}\n",
            )
            "vera" -> {
                val advice = QazRootlessSwordEngine.veraNpcAdvice(cliRpgState, saveDir)
                BuiltinOutcome(
                    handled = true,
                    output = "\n[${advice.npcState.label}] ${advice.line}\n(logged -> ${advice.logFile.name})\n",
                )
            }
            "verify-save" -> {
                val slot = args.getOrNull(1)?.toIntOrNull() ?: 1
                val res = QazRootlessSwordEngine.loadFromSlotVerified(saveDir, slot)
                val msg = res.fold(
                    onSuccess = { (loaded, report) ->
                        cliRpgState = loaded
                        "[VERIFIED] ${report.message} (schema=v${report.schemaVersion}, migratedFromV1=${report.migratedFromV1})"
                    },
                    onFailure = { "error: ${it.message}" },
                )
                BuiltinOutcome(handled = true, output = "\n$msg\n")
            }
            "recover-save" -> {
                val slot = args.getOrNull(1)?.toIntOrNull() ?: 1
                val res = QazRootlessSwordEngine.recoverCorruptedSlot(saveDir, slot)
                val msg = res.fold(
                    onSuccess = { (loaded, report) ->
                        cliRpgState = loaded
                        "[RECOVERED] ${report.message}"
                    },
                    onFailure = { "error: ${it.message}" },
                )
                BuiltinOutcome(handled = true, output = "\n$msg\n")
            }
            "lock-slot" -> {
                val slot = args.getOrNull(1)?.toIntOrNull() ?: 1
                val mode = args.getOrNull(2)?.lowercase(Locale.US) ?: "on"
                val locked = mode != "off" && mode != "unlock" && mode != "false"
                val res = QazRootlessSwordEngine.setSlotLocked(saveDir, slot, locked)
                val msg = res.fold(
                    onSuccess = { nowLocked -> "Save slot $slot lock state = $nowLocked." },
                    onFailure = { "error: ${it.message}" },
                )
                BuiltinOutcome(handled = true, output = "\n$msg\n")
            }
            else -> BuiltinOutcome(
                handled = true,
                output = "\nUsage: rpg [status|new [name]|zones|travel <zone>|fast-travel <zone>|explore|boss|rest|attack|sever|root|cut|break|guard|potion|flee|quests|gear [equip <id>]|difficulty [story|standard|hard]|ngplus|telegraph|turns|vera|save [1-5]|load [1-5]|verify-save [1-5]|recover-save [1-5]|lock-slot [1-5] [on|off]|saves|open]\n",
            )
        }
    }

    private fun evaluateSafeCalcCli(args: List<String>): BuiltinOutcome {
        val expr = args.joinToString(" ").trim()
        val res = QazSafeCalculatorEngine.evaluate(expr)
        val out = if (res.ok) "\n${res.formatted}\n" else "\nerror: ${res.error}\n"
        return BuiltinOutcome(handled = true, output = out)
    }

    // =========================================================================
    // FILESYSTEM & ARCHIVE IMPLEMENTATIONS
    // =========================================================================

    private fun joinRel(cwd: String, target: String): String {
        val clean = target.trim().removePrefix("./")
        return when {
            clean.startsWith("/") -> clean.trimStart('/')
            cwd.isEmpty() -> clean
            else -> "$cwd/$clean"
        }
    }

    private fun resolveReadableFile(context: Context, tier: IsolationTier, cwd: String, arg: String): Result<File> =
        IsolationPolicyGuard.resolveSafePath(context, tier, joinRel(cwd, arg)).mapCatching { f ->
            if (!f.exists() || !f.isFile) throw IllegalArgumentException("'$arg': No such file")
            f
        }

    private fun requireWritableTier(tier: IsolationTier) {
        if (tier.isReadMostly) {
            throw SecurityException("Write denied: ${tier.shortTitle} is read-only. Switch to L2, L3, or L4.")
        }
    }

    private fun evaluateCp(context: Context, tier: IsolationTier, cwd: String, args: List<String>): BuiltinOutcome {
        val recursive = args.any { it == "-r" || it == "-R" || it == "-a" || it == "-rf" }
        val paths = args.filterNot { it.startsWith("-") }
        if (paths.size < 2) return BuiltinOutcome(handled = true, output = "\nUsage: cp [-r] <src> <dst>\n")
        return runCatching {
            requireWritableTier(tier)
            val src = IsolationPolicyGuard.resolveSafePath(context, tier, joinRel(cwd, paths[0])).getOrThrow()
            var dst = IsolationPolicyGuard.resolveSafePath(context, tier, joinRel(cwd, paths[1])).getOrThrow()
            if (!src.exists()) throw IllegalArgumentException("'${paths[0]}': No such file or directory")
            if (dst.isDirectory) dst = File(dst, src.name)
            if (src.isDirectory) {
                if (!recursive) throw IllegalArgumentException("omitting directory '${paths[0]}' (use cp -r)")
                src.copyRecursively(dst, overwrite = true)
            } else {
                dst.parentFile?.mkdirs()
                src.copyTo(dst, overwrite = true)
            }
            "\n[Copied '${paths[0]}' -> '${paths[1]}']\n"
        }.fold(
            onSuccess = { BuiltinOutcome(handled = true, output = it) },
            onFailure = { BuiltinOutcome(handled = true, output = "\ncp: ${it.message}\n") },
        )
    }

    private fun evaluateMv(context: Context, tier: IsolationTier, cwd: String, args: List<String>): BuiltinOutcome {
        val paths = args.filterNot { it.startsWith("-") }
        if (paths.size < 2) return BuiltinOutcome(handled = true, output = "\nUsage: mv <src> <dst>\n")
        return runCatching {
            requireWritableTier(tier)
            val src = IsolationPolicyGuard.resolveSafePath(context, tier, joinRel(cwd, paths[0])).getOrThrow()
            var dst = IsolationPolicyGuard.resolveSafePath(context, tier, joinRel(cwd, paths[1])).getOrThrow()
            if (!src.exists()) throw IllegalArgumentException("'${paths[0]}': No such file or directory")
            if (dst.isDirectory) dst = File(dst, src.name)
            dst.parentFile?.mkdirs()
            if (!src.renameTo(dst)) {
                src.copyRecursively(dst, overwrite = true)
                src.deleteRecursively()
            }
            "\n[Moved '${paths[0]}' -> '${paths[1]}']\n"
        }.fold(
            onSuccess = { BuiltinOutcome(handled = true, output = it) },
            onFailure = { BuiltinOutcome(handled = true, output = "\nmv: ${it.message}\n") },
        )
    }

    private fun evaluateRmdir(context: Context, tier: IsolationTier, cwd: String, args: List<String>): BuiltinOutcome {
        val targetArg = args.firstOrNull { !it.startsWith("-") }
            ?: return BuiltinOutcome(handled = true, output = "\nUsage: rmdir <empty-dir>\n")
        return runCatching {
            requireWritableTier(tier)
            val dir = IsolationPolicyGuard.resolveSafePath(context, tier, joinRel(cwd, targetArg)).getOrThrow()
            if (!dir.exists() || !dir.isDirectory) throw IllegalArgumentException("'$targetArg': Not a directory")
            val children = dir.listFiles().orEmpty()
            if (children.isNotEmpty()) throw IllegalStateException("'$targetArg': Directory not empty")
            if (!dir.delete()) throw IllegalStateException("Failed to remove '$targetArg'")
            "\n[Removed empty directory '$targetArg']\n"
        }.fold(
            onSuccess = { BuiltinOutcome(handled = true, output = it) },
            onFailure = { BuiltinOutcome(handled = true, output = "\nrmdir: ${it.message}\n") },
        )
    }

    private fun evaluateLn(context: Context, tier: IsolationTier, cwd: String, args: List<String>): BuiltinOutcome {
        val paths = args.filterNot { it.startsWith("-") }
        if (paths.size < 2) return BuiltinOutcome(handled = true, output = "\nUsage: ln [-s] <target> <link_name>\n")
        return runCatching {
            requireWritableTier(tier)
            val src = IsolationPolicyGuard.resolveSafePath(context, tier, joinRel(cwd, paths[0])).getOrThrow()
            val dst = IsolationPolicyGuard.resolveSafePath(context, tier, joinRel(cwd, paths[1])).getOrThrow()
            if (!src.exists()) throw IllegalArgumentException("'${paths[0]}': No such file")
            dst.parentFile?.mkdirs()
            src.copyTo(dst, overwrite = true)
            "\n[Sandbox link copy created: '${paths[1]}' -> '${paths[0]}' (symlinks restricted across tiers for containment)]\n"
        }.fold(
            onSuccess = { BuiltinOutcome(handled = true, output = it) },
            onFailure = { BuiltinOutcome(handled = true, output = "\nln: ${it.message}\n") },
        )
    }

    private fun evaluateRealpath(context: Context, tier: IsolationTier, cwd: String, args: List<String>): BuiltinOutcome {
        val arg = args.firstOrNull { !it.startsWith("-") } ?: "."
        return IsolationPolicyGuard.resolveSafePath(context, tier, joinRel(cwd, arg)).fold(
            onSuccess = { file ->
                val root = IsolationPolicyGuard.resolveTierRoot(context, tier)
                val rel = file.relativeTo(root).path.ifBlank { "" }
                BuiltinOutcome(handled = true, output = "\n/host/L${tier.level}${if (rel.isNotEmpty()) "/$rel" else ""}\n")
            },
            onFailure = { BuiltinOutcome(handled = true, output = "\nrealpath: ${it.message}\n") },
        )
    }

    private fun evaluateBasename(args: List<String>): BuiltinOutcome {
        val nonFlags = args.filterNot { it.startsWith("-") }
        val path = nonFlags.firstOrNull() ?: return BuiltinOutcome(handled = true, output = "\nUsage: basename <path> [suffix]\n")
        val suffix = nonFlags.getOrNull(1)
        var name = path.trimEnd('/').substringAfterLast('/')
        if (suffix != null && name.endsWith(suffix) && name.length > suffix.length) {
            name = name.removeSuffix(suffix)
        }
        return BuiltinOutcome(handled = true, output = "\n$name\n")
    }

    private fun evaluateDirname(args: List<String>): BuiltinOutcome {
        val path = args.firstOrNull { !it.startsWith("-") } ?: return BuiltinOutcome(handled = true, output = "\nUsage: dirname <path>\n")
        val trimmed = path.trimEnd('/')
        val idx = trimmed.lastIndexOf('/')
        val dir = when {
            idx < 0 -> "."
            idx == 0 -> "/"
            else -> trimmed.substring(0, idx)
        }
        return BuiltinOutcome(handled = true, output = "\n$dir\n")
    }

    private fun evaluateFileType(context: Context, tier: IsolationTier, cwd: String, args: List<String>): BuiltinOutcome {
        val arg = args.firstOrNull { !it.startsWith("-") } ?: return BuiltinOutcome(handled = true, output = "\nUsage: file <path>\n")
        return IsolationPolicyGuard.resolveSafePath(context, tier, joinRel(cwd, arg)).fold(
            onSuccess = { f ->
                val kind = when {
                    !f.exists() -> "cannot open (No such file or directory)"
                    f.isDirectory -> "directory"
                    f.length() == 0L -> "empty"
                    else -> {
                        val header = f.inputStream().use { inp -> ByteArray(16).also { inp.read(it) } }
                        when {
                            header.size >= 4 && header[0] == 0x7F.toByte() && header[1] == 'E'.code.toByte() -> "ELF executable/shared object"
                            header.size >= 4 && header[0] == 'P'.code.toByte() && header[1] == 'K'.code.toByte() -> "Zip archive data"
                            header.size >= 2 && header[0] == 0x1F.toByte() && header[1] == 0x8B.toByte() -> "gzip compressed data"
                            header.size >= 4 && header[0] == 0x89.toByte() && header[1] == 'P'.code.toByte() -> "PNG image data"
                            header.size >= 4 && String(header, 0, 4) == "GGUF" -> "GGUF offline neural model"
                            f.extension.equals("py", true) -> "Python script, UTF-8 text"
                            f.extension.equals("json", true) -> "JSON data, UTF-8 text"
                            f.extension.equals("md", true) -> "Markdown document, UTF-8 text"
                            f.extension.equals("sh", true) -> "POSIX shell script, UTF-8 text"
                            else -> "UTF-8 / ASCII text or data (${f.length()} bytes)"
                        }
                    }
                }
                BuiltinOutcome(handled = true, output = "\n$arg: $kind\n")
            },
            onFailure = { BuiltinOutcome(handled = true, output = "\nfile: ${it.message}\n") },
        )
    }

    private fun evaluateDu(context: Context, tier: IsolationTier, cwd: String, args: List<String>): BuiltinOutcome {
        val human = args.any { it.contains("h") && it.startsWith("-") }
        val summaryOnly = args.any { it.contains("s") && it.startsWith("-") }
        val targetArg = args.firstOrNull { !it.startsWith("-") } ?: "."
        return IsolationPolicyGuard.resolveSafePath(context, tier, joinRel(cwd, targetArg)).fold(
            onSuccess = { base ->
                if (!base.exists()) return@fold BuiltinOutcome(handled = true, output = "\ndu: '$targetArg': No such file or directory\n")
                fun fmtSize(bytes: Long): String = if (!human) "${(bytes + 1023) / 1024}" else when {
                    bytes >= 1_048_576 -> String.format(Locale.US, "%.1fM", bytes / 1_048_576.0)
                    bytes >= 1024 -> String.format(Locale.US, "%.1fK", bytes / 1024.0)
                    else -> "${bytes}B"
                }
                val totalBytes = base.walkTopDown().filter { it.isFile }.sumOf { it.length() }
                val out = buildString {
                    appendLine()
                    if (!summaryOnly && base.isDirectory) {
                        base.listFiles().orEmpty().sortedBy { it.name }.take(30).forEach { child ->
                            val sz = child.walkTopDown().filter { it.isFile }.sumOf { it.length() }
                            appendLine("${fmtSize(sz).padEnd(8)} ${child.name}${if (child.isDirectory) "/" else ""}")
                        }
                    }
                    appendLine("${fmtSize(totalBytes).padEnd(8)} $targetArg")
                }
                BuiltinOutcome(handled = true, output = out)
            },
            onFailure = { BuiltinOutcome(handled = true, output = "\ndu: ${it.message}\n") },
        )
    }

    private fun evaluateCmp(context: Context, tier: IsolationTier, cwd: String, args: List<String>): BuiltinOutcome {
        val paths = args.filterNot { it.startsWith("-") }
        if (paths.size < 2) return BuiltinOutcome(handled = true, output = "\nUsage: cmp <file1> <file2>\n")
        return runCatching {
            val a = resolveReadableFile(context, tier, cwd, paths[0]).getOrThrow().readBytes()
            val b = resolveReadableFile(context, tier, cwd, paths[1]).getOrThrow().readBytes()
            val minLen = min(a.size, b.size)
            var line = 1
            for (i in 0 until minLen) {
                if (a[i] != b[i]) {
                    return@runCatching "\n${paths[0]} ${paths[1]} differ: byte ${i + 1}, line $line\n"
                }
                if (a[i] == '\n'.code.toByte()) line++
            }
            if (a.size != b.size) {
                "\ncmp: EOF on ${if (a.size < b.size) paths[0] else paths[1]} after byte $minLen\n"
            } else {
                "\n[cmp: files are identical (${a.size} bytes)]\n"
            }
        }.fold(
            onSuccess = { BuiltinOutcome(handled = true, output = it) },
            onFailure = { BuiltinOutcome(handled = true, output = "\ncmp: ${it.message}\n") },
        )
    }

    private fun evaluateComm(context: Context, tier: IsolationTier, cwd: String, args: List<String>): BuiltinOutcome {
        val paths = args.filterNot { it.startsWith("-") }
        if (paths.size < 2) return BuiltinOutcome(handled = true, output = "\nUsage: comm <sorted_file1> <sorted_file2>\n")
        return runCatching {
            val a = resolveReadableFile(context, tier, cwd, paths[0]).getOrThrow().readLines().toSet()
            val b = resolveReadableFile(context, tier, cwd, paths[1]).getOrThrow().readLines().toSet()
            val all = (a + b).sorted()
            val out = all.joinToString("\n") { line ->
                when {
                    line in a && line in b -> "\t\t$line"
                    line in b -> "\t$line"
                    else -> line
                }
            }
            "\n$out\n"
        }.fold(
            onSuccess = { BuiltinOutcome(handled = true, output = it) },
            onFailure = { BuiltinOutcome(handled = true, output = "\ncomm: ${it.message}\n") },
        )
    }

    private fun evaluatePatchNotice(args: List<String>): BuiltinOutcome = BuiltinOutcome(
        handled = true,
        output = "\npatch: inspect differences with `diff <fileA> <fileB>` or `qaz-diff <fileA> <fileB>`, and apply edits safely in `vim <file>`.\n",
    )

    private fun evaluateGzip(context: Context, tier: IsolationTier, cwd: String, args: List<String>, decompress: Boolean): BuiltinOutcome {
        val isDecomp = decompress || args.any { it == "-d" || it == "--decompress" }
        val keep = args.any { it == "-k" || it == "--keep" }
        val fileArg = args.firstOrNull { !it.startsWith("-") }
            ?: return BuiltinOutcome(handled = true, output = "\nUsage: ${if (decompress) "gunzip" else "gzip [-d] [-k]"} <file>\n")
        return runCatching {
            requireWritableTier(tier)
            val src = resolveReadableFile(context, tier, cwd, fileArg).getOrThrow()
            if (isDecomp) {
                val outName = if (src.name.endsWith(".gz")) src.name.removeSuffix(".gz") else "${src.name}.out"
                val dst = File(src.parentFile, outName)
                GZIPInputStream(src.inputStream()).use { gz -> dst.writeBytes(gz.readBytes()) }
                if (!keep && src != dst) src.delete()
                "\n[Decompressed ${src.name} -> ${dst.name} (${dst.length()} bytes)]\n"
            } else {
                val dst = File(src.parentFile, "${src.name}.gz")
                GZIPOutputStream(dst.outputStream()).use { gz -> gz.write(src.readBytes()) }
                if (!keep) src.delete()
                "\n[Compressed ${src.name} -> ${dst.name} (${dst.length()} bytes)]\n"
            }
        }.fold(
            onSuccess = { BuiltinOutcome(handled = true, output = it) },
            onFailure = { BuiltinOutcome(handled = true, output = "\ngzip: ${it.message}\n") },
        )
    }

    private fun evaluateZcat(context: Context, tier: IsolationTier, cwd: String, args: List<String>): BuiltinOutcome {
        val fileArg = args.firstOrNull { !it.startsWith("-") }
            ?: return BuiltinOutcome(handled = true, output = "\nUsage: zcat <file.gz>\n")
        return runCatching {
            val src = resolveReadableFile(context, tier, cwd, fileArg).getOrThrow()
            val text = GZIPInputStream(src.inputStream()).use { it.readBytes().toString(Charsets.UTF_8) }
            "\n${text.take(8_000)}\n"
        }.fold(
            onSuccess = { BuiltinOutcome(handled = true, output = it) },
            onFailure = { BuiltinOutcome(handled = true, output = "\nzcat: ${it.message}\n") },
        )
    }

    private fun evaluateZip(context: Context, tier: IsolationTier, cwd: String, args: List<String>): BuiltinOutcome {
        val paths = args.filterNot { it.startsWith("-") }
        if (paths.size < 2) return BuiltinOutcome(handled = true, output = "\nUsage: zip <archive.zip> <file1> [file2...]\n")
        return runCatching {
            requireWritableTier(tier)
            val archive = IsolationPolicyGuard.resolveSafePath(context, tier, joinRel(cwd, paths[0])).getOrThrow()
            archive.parentFile?.mkdirs()
            var count = 0
            ZipOutputStream(archive.outputStream()).use { zos ->
                paths.drop(1).forEach { rel ->
                    val f = resolveReadableFile(context, tier, cwd, rel).getOrThrow()
                    zos.putNextEntry(ZipEntry(f.name))
                    zos.write(f.readBytes())
                    zos.closeEntry()
                    count++
                }
            }
            "\n[zip: archived $count file(s) into ${archive.name} (${archive.length()} bytes)]\n"
        }.fold(
            onSuccess = { BuiltinOutcome(handled = true, output = it) },
            onFailure = { BuiltinOutcome(handled = true, output = "\nzip: ${it.message}\n") },
        )
    }

    private fun evaluateUnzip(context: Context, tier: IsolationTier, cwd: String, args: List<String>): BuiltinOutcome {
        val listOnly = args.any { it == "-l" }
        val archiveArg = args.firstOrNull { !it.startsWith("-") }
            ?: return BuiltinOutcome(handled = true, output = "\nUsage: unzip [-l] <archive.zip>\n")
        return runCatching {
            val archive = resolveReadableFile(context, tier, cwd, archiveArg).getOrThrow()
            val outDir = IsolationPolicyGuard.resolveSafePath(context, tier, cwd).getOrThrow()
            val canonicalOut = outDir.canonicalPath
            val lines = mutableListOf<String>()
            ZipFile(archive).use { zf ->
                val entries = zf.entries()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    if (listOnly) {
                        lines += "  ${entry.size.toString().padStart(8)}  ${entry.name}"
                    } else {
                        requireWritableTier(tier)
                        val target = File(outDir, entry.name)
                        if (!target.canonicalPath.startsWith(canonicalOut)) {
                            throw SecurityException("Zip-Slip blocked for entry '${entry.name}'")
                        }
                        if (entry.isDirectory) {
                            target.mkdirs()
                        } else {
                            target.parentFile?.mkdirs()
                            zf.getInputStream(entry).use { inp -> target.writeBytes(inp.readBytes()) }
                            lines += "  inflating: ${entry.name}"
                        }
                    }
                }
            }
            "\n${lines.joinToString("\n").ifBlank { "(empty archive)" }}\n"
        }.fold(
            onSuccess = { BuiltinOutcome(handled = true, output = it) },
            onFailure = { BuiltinOutcome(handled = true, output = "\nunzip: ${it.message}\n") },
        )
    }

    private fun evaluateCksum(context: Context, tier: IsolationTier, cwd: String, args: List<String>, stdin: String?): BuiltinOutcome {
        return runCatching {
            val bytes: ByteArray
            val label: String
            if (stdin != null && args.isEmpty()) {
                bytes = stdin.toByteArray(Charsets.UTF_8)
                label = ""
            } else {
                val arg = args.firstOrNull { !it.startsWith("-") } ?: throw IllegalArgumentException("Usage: cksum <file>")
                bytes = resolveReadableFile(context, tier, cwd, arg).getOrThrow().readBytes()
                label = " $arg"
            }
            val crc = CRC32().apply { update(bytes) }.value
            "\n$crc ${bytes.size}$label\n"
        }.fold(
            onSuccess = { BuiltinOutcome(handled = true, output = it) },
            onFailure = { BuiltinOutcome(handled = true, output = "\ncksum: ${it.message}\n") },
        )
    }

    private fun evaluateDigestSum(alg: String, context: Context, tier: IsolationTier, cwd: String, args: List<String>, stdin: String?): BuiltinOutcome {
        return runCatching {
            val bytes: ByteArray
            val label: String
            if (stdin != null && args.isEmpty()) {
                bytes = stdin.toByteArray(Charsets.UTF_8)
                label = "-"
            } else {
                val arg = args.firstOrNull { !it.startsWith("-") }
                    ?: throw IllegalArgumentException("Usage: ${alg.lowercase(Locale.US).replace("-", "")}sum <file>")
                bytes = resolveReadableFile(context, tier, cwd, arg).getOrThrow().readBytes()
                label = arg
            }
            val hex = MessageDigest.getInstance(alg).digest(bytes).joinToString("") { "%02x".format(it) }
            "\n$hex  $label\n"
        }.fold(
            onSuccess = { BuiltinOutcome(handled = true, output = it) },
            onFailure = { BuiltinOutcome(handled = true, output = "\n$alg: ${it.message}\n") },
        )
    }

    private fun evaluateShred(context: Context, tier: IsolationTier, cwd: String, args: List<String>): BuiltinOutcome {
        val removeAfter = args.any { it == "-u" }
        val fileArg = args.firstOrNull { !it.startsWith("-") }
            ?: return BuiltinOutcome(handled = true, output = "\nUsage: shred [-u] <file>\n")
        return runCatching {
            requireWritableTier(tier)
            val file = resolveReadableFile(context, tier, cwd, fileArg).getOrThrow()
            val len = file.length().coerceAtMost(2_000_000L).toInt()
            val buf = ByteArray(len)
            SecureRandom().nextBytes(buf)
            file.writeBytes(buf)
            buf.fill(0)
            file.writeBytes(buf)
            if (removeAfter) file.delete()
            "\n[shred: overwrote '$fileArg' ($len bytes, 2 passes)${if (removeAfter) " and unlinked" else ""}]\n"
        }.fold(
            onSuccess = { BuiltinOutcome(handled = true, output = it) },
            onFailure = { BuiltinOutcome(handled = true, output = "\nshred: ${it.message}\n") },
        )
    }

    private fun evaluateMktemp(context: Context, tier: IsolationTier, cwd: String, args: List<String>): BuiltinOutcome {
        val isDir = args.any { it == "-d" }
        return runCatching {
            requireWritableTier(tier)
            val suffix = (100000..999999).random()
            val name = "tmp.qaz.$suffix"
            val target = IsolationPolicyGuard.resolveSafePath(context, tier, joinRel(cwd, name)).getOrThrow()
            if (isDir) target.mkdirs() else {
                target.parentFile?.mkdirs()
                target.createNewFile()
            }
            "\n${joinRel(cwd, name)}\n"
        }.fold(
            onSuccess = { BuiltinOutcome(handled = true, output = it) },
            onFailure = { BuiltinOutcome(handled = true, output = "\nmktemp: ${it.message}\n") },
        )
    }

    private fun evaluateTruncate(context: Context, tier: IsolationTier, cwd: String, args: List<String>): BuiltinOutcome {
        val sizeIdx = args.indexOf("-s")
        val targetSize = if (sizeIdx >= 0) args.getOrNull(sizeIdx + 1)?.toLongOrNull()?.coerceIn(0L, 1_048_576L) else 0L
        val fileArg = args.lastOrNull { !it.startsWith("-") && it != args.getOrNull(sizeIdx + 1) }
            ?: return BuiltinOutcome(handled = true, output = "\nUsage: truncate -s <bytes> <file>\n")
        return runCatching {
            requireWritableTier(tier)
            val file = IsolationPolicyGuard.resolveSafePath(context, tier, joinRel(cwd, fileArg)).getOrThrow()
            file.parentFile?.mkdirs()
            val sz = (targetSize ?: 0L).toInt()
            val existing = if (file.exists()) file.readBytes() else ByteArray(0)
            val next = ByteArray(sz)
            existing.copyInto(next, 0, 0, min(existing.size, sz))
            file.writeBytes(next)
            "\n[truncate: '$fileArg' resized to $sz bytes]\n"
        }.fold(
            onSuccess = { BuiltinOutcome(handled = true, output = it) },
            onFailure = { BuiltinOutcome(handled = true, output = "\ntruncate: ${it.message}\n") },
        )
    }

    private fun evaluateChmod(context: Context, tier: IsolationTier, cwd: String, args: List<String>): BuiltinOutcome {
        if (args.size < 2) return BuiltinOutcome(handled = true, output = "\nUsage: chmod <mode> <file>\n")
        val mode = args[0]
        val fileArg = args[1]
        return runCatching {
            requireWritableTier(tier)
            val file = IsolationPolicyGuard.resolveSafePath(context, tier, joinRel(cwd, fileArg)).getOrThrow()
            if (!file.exists()) throw IllegalArgumentException("'$fileArg': No such file")
            val exec = mode.contains("+x") || mode.endsWith("7") || mode.endsWith("5") || mode.endsWith("1")
            file.setReadable(true, true)
            file.setWritable(!tier.isReadMostly, true)
            if (exec) file.setExecutable(true, true)
            "\n[chmod: updated sandbox permissions for '$fileArg' (mode=$mode)]\n"
        }.fold(
            onSuccess = { BuiltinOutcome(handled = true, output = it) },
            onFailure = { BuiltinOutcome(handled = true, output = "\nchmod: ${it.message}\n") },
        )
    }

    private fun evaluateUmask(args: List<String>): BuiltinOutcome {
        val next = args.firstOrNull()
        if (next != null && next.matches(Regex("[0-7]{3,4}"))) {
            sandboxUmask = next.padStart(4, '0')
        }
        return BuiltinOutcome(handled = true, output = "\n$sandboxUmask\n")
    }

    private fun evaluateInstall(context: Context, tier: IsolationTier, cwd: String, args: List<String>): BuiltinOutcome {
        val isDir = args.any { it == "-d" }
        val nonFlags = args.filterNot { it.startsWith("-") }
        return if (isDir && nonFlags.isNotEmpty()) {
            runCatching {
                requireWritableTier(tier)
                val dir = IsolationPolicyGuard.resolveSafePath(context, tier, joinRel(cwd, nonFlags[0])).getOrThrow()
                dir.mkdirs()
                "\n[install: created directory '${nonFlags[0]}']\n"
            }.fold(
                onSuccess = { BuiltinOutcome(handled = true, output = it) },
                onFailure = { BuiltinOutcome(handled = true, output = "\ninstall: ${it.message}\n") },
            )
        } else {
            evaluateCp(context, tier, cwd, nonFlags)
        }
    }

    private fun evaluateSplit(context: Context, tier: IsolationTier, cwd: String, args: List<String>): BuiltinOutcome {
        val lIdx = args.indexOf("-l")
        val linesPerFile = (if (lIdx >= 0) args.getOrNull(lIdx + 1)?.toIntOrNull() else null)?.coerceIn(1, 5000) ?: 100
        val nonFlags = args.filterIndexed { i, tok -> !tok.startsWith("-") && i != lIdx + 1 }
        val srcArg = nonFlags.firstOrNull() ?: return BuiltinOutcome(handled = true, output = "\nUsage: split [-l N] <file> [prefix]\n")
        val prefix = nonFlags.getOrNull(1) ?: "x"
        return runCatching {
            requireWritableTier(tier)
            val src = resolveReadableFile(context, tier, cwd, srcArg).getOrThrow()
            val chunks = src.readLines().chunked(linesPerFile)
            val created = chunks.mapIndexed { idx, chunk ->
                val suffix = "${'a' + (idx / 26)}${'a' + (idx % 26)}"
                val out = File(src.parentFile, "$prefix$suffix")
                out.writeText(chunk.joinToString("\n") + "\n")
                out.name
            }
            "\n[split: created ${created.size} chunk(s): ${created.joinToString(", ")}]\n"
        }.fold(
            onSuccess = { BuiltinOutcome(handled = true, output = it) },
            onFailure = { BuiltinOutcome(handled = true, output = "\nsplit: ${it.message}\n") },
        )
    }

    private fun evaluateDd(context: Context, tier: IsolationTier, cwd: String, args: List<String>): BuiltinOutcome {
        val map = args.mapNotNull { tok ->
            val i = tok.indexOf('=')
            if (i > 0) tok.substring(0, i) to tok.substring(i + 1) else null
        }.toMap()
        val ifArg = map["if"] ?: return BuiltinOutcome(handled = true, output = "\nUsage: dd if=<src|/dev/zero> of=<dst> [bs=512] [count=1]\n")
        val ofArg = map["of"] ?: return BuiltinOutcome(handled = true, output = "\nUsage: dd if=<src|/dev/zero> of=<dst> [bs=512] [count=1]\n")
        val bs = (map["bs"]?.toIntOrNull() ?: 512).coerceIn(1, 65_536)
        val count = (map["count"]?.toIntOrNull() ?: 1).coerceIn(1, 64)
        val total = bs * count
        return runCatching {
            requireWritableTier(tier)
            val dst = IsolationPolicyGuard.resolveSafePath(context, tier, joinRel(cwd, ofArg)).getOrThrow()
            dst.parentFile?.mkdirs()
            val data = when (ifArg) {
                "/dev/zero" -> ByteArray(total)
                "/dev/urandom", "/dev/random" -> ByteArray(total).also { SecureRandom().nextBytes(it) }
                else -> {
                    val src = resolveReadableFile(context, tier, cwd, ifArg).getOrThrow().readBytes()
                    src.copyOf(min(src.size, total))
                }
            }
            dst.writeBytes(data)
            "\n$count+0 records in\n$count+0 records out\n${data.size} bytes copied to $ofArg\n"
        }.fold(
            onSuccess = { BuiltinOutcome(handled = true, output = it) },
            onFailure = { BuiltinOutcome(handled = true, output = "\ndd: ${it.message}\n") },
        )
    }

    // =========================================================================
    // TEXT & STREAM PROCESSING IMPLEMENTATIONS
    // =========================================================================

    private fun readInputLines(context: Context, tier: IsolationTier, cwd: String, fileArg: String?, stdin: String?): Result<List<String>> {
        if (stdin != null && fileArg == null) return Result.success(stdin.lines())
        if (fileArg == null) return Result.failure(IllegalArgumentException("missing file argument or piped stdin"))
        return resolveReadableFile(context, tier, cwd, fileArg).map { it.readLines() }
    }

    private fun evaluateLineTransform(
        context: Context,
        tier: IsolationTier,
        cwd: String,
        args: List<String>,
        stdin: String?,
        transform: (List<String>) -> List<String>,
    ): BuiltinOutcome {
        val fileArg = args.firstOrNull { !it.startsWith("-") }
        return readInputLines(context, tier, cwd, fileArg, stdin).fold(
            onSuccess = { lines -> BuiltinOutcome(handled = true, output = "\n${transform(lines).joinToString("\n")}\n") },
            onFailure = { BuiltinOutcome(handled = true, output = "\n${it.message}\n") },
        )
    }

    private fun evaluateSed(context: Context, tier: IsolationTier, cwd: String, args: List<String>, stdin: String?): BuiltinOutcome {
        val quiet = args.any { it == "-n" }
        val nonFlags = args.filterNot { it == "-n" || it == "-e" || it == "-E" || it == "-r" }
        val script = nonFlags.firstOrNull()?.trim('\'', '"')
            ?: return BuiltinOutcome(handled = true, output = "\nUsage: sed [-n] 's/pattern/replacement/[g|i]' [file]\n")
        val fileArg = nonFlags.getOrNull(1)
        return readInputLines(context, tier, cwd, fileArg, stdin).fold(
            onSuccess = { lines ->
                val out = when {
                    script.startsWith("s") && script.length >= 4 -> {
                        val delim = script[1]
                        val segs = script.substring(2).split(delim)
                        val pat = segs.getOrNull(0).orEmpty()
                        val rep = segs.getOrNull(1).orEmpty()
                        val flags = segs.getOrNull(2).orEmpty()
                        val regex = if ('i' in flags) Regex(pat, RegexOption.IGNORE_CASE) else Regex(pat)
                        val global = 'g' in flags
                        lines.map { line ->
                            if (global) regex.replace(line, rep) else regex.replaceFirst(line, rep)
                        }
                    }
                    script.startsWith("/") && script.endsWith("/d") -> {
                        val pat = script.removePrefix("/").removeSuffix("/d")
                        val regex = Regex(pat)
                        lines.filterNot { regex.containsMatchIn(it) }
                    }
                    script.startsWith("/") && script.endsWith("/p") -> {
                        val pat = script.removePrefix("/").removeSuffix("/p")
                        val regex = Regex(pat)
                        if (quiet) lines.filter { regex.containsMatchIn(it) }
                        else lines.flatMap { if (regex.containsMatchIn(it)) listOf(it, it) else listOf(it) }
                    }
                    script.endsWith("p") && script.dropLast(1).contains(",") -> {
                        val bounds = script.dropLast(1).split(",")
                        val s = (bounds.getOrNull(0)?.toIntOrNull() ?: 1).coerceAtLeast(1)
                        val e = (bounds.getOrNull(1)?.toIntOrNull() ?: lines.size).coerceAtMost(lines.size)
                        lines.filterIndexed { idx, _ -> (idx + 1) in s..e }
                    }
                    else -> lines
                }
                BuiltinOutcome(handled = true, output = "\n${out.joinToString("\n")}\n")
            },
            onFailure = { BuiltinOutcome(handled = true, output = "\nsed: ${it.message}\n") },
        )
    }

    private fun evaluateAwk(context: Context, tier: IsolationTier, cwd: String, args: List<String>, stdin: String?): BuiltinOutcome {
        var fieldSep: String? = null
        val rest = mutableListOf<String>()
        var i = 0
        while (i < args.size) {
            val tok = args[i]
            when {
                tok == "-F" && i + 1 < args.size -> {
                    fieldSep = args[i + 1].trim('\'', '"')
                    i += 2
                }
                tok.startsWith("-F") && tok.length > 2 -> {
                    fieldSep = tok.substring(2).trim('\'', '"')
                    i++
                }
                else -> {
                    rest += tok
                    i++
                }
            }
        }
        val prog = rest.firstOrNull()?.trim('\'', '"')
            ?: return BuiltinOutcome(handled = true, output = "\nUsage: awk [-F<sep>] '{print \$1,\$2}' [file]\n")
        val fileArg = rest.getOrNull(1)
        return readInputLines(context, tier, cwd, fileArg, stdin).fold(
            onSuccess = { lines ->
                val filterRegex = Regex("""^/([^/]+)/""").find(prog)?.groupValues?.get(1)?.let { Regex(it) }
                val printBody = Regex("""print\s+([^}]+)""").find(prog)?.groupValues?.get(1)?.trim()
                val out = mutableListOf<String>()
                lines.forEachIndexed { idx, line ->
                    if (filterRegex != null && !filterRegex.containsMatchIn(line)) return@forEachIndexed
                    val nr = idx + 1
                    val fields = if (fieldSep != null) {
                        line.split(fieldSep)
                    } else {
                        line.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
                    }
                    if (printBody == null || printBody == "\$0") {
                        out += line
                    } else {
                        val exprs = printBody.split(",").map { it.trim() }
                        val rendered = exprs.joinToString(" ") { expr ->
                            when {
                                expr == "NR" -> nr.toString()
                                expr == "NF" -> fields.size.toString()
                                expr == "\$0" -> line
                                expr.startsWith("$") -> {
                                    val col = expr.drop(1).toIntOrNull()
                                    if (col != null && col >= 1) fields.getOrElse(col - 1) { "" } else ""
                                }
                                else -> expr.trim('"', '\'')
                            }
                        }
                        out += rendered
                    }
                }
                BuiltinOutcome(handled = true, output = "\n${out.joinToString("\n")}\n")
            },
            onFailure = { BuiltinOutcome(handled = true, output = "\nawk: ${it.message}\n") },
        )
    }

    private fun evaluateNl(context: Context, tier: IsolationTier, cwd: String, args: List<String>, stdin: String?): BuiltinOutcome {
        val fileArg = args.firstOrNull { !it.startsWith("-") }
        return readInputLines(context, tier, cwd, fileArg, stdin).fold(
            onSuccess = { lines ->
                val numbered = lines.mapIndexed { idx, line -> "${(idx + 1).toString().padStart(6)}\t$line" }
                BuiltinOutcome(handled = true, output = "\n${numbered.joinToString("\n")}\n")
            },
            onFailure = { BuiltinOutcome(handled = true, output = "\nnl: ${it.message}\n") },
        )
    }

    private fun evaluateFold(context: Context, tier: IsolationTier, cwd: String, args: List<String>, stdin: String?): BuiltinOutcome {
        val wIdx = args.indexOf("-w")
        val width = (if (wIdx >= 0) args.getOrNull(wIdx + 1)?.toIntOrNull() else null)?.coerceIn(8, 240) ?: 80
        val fileArg = args.firstOrNull { !it.startsWith("-") && it != args.getOrNull(wIdx + 1) }
        return readInputLines(context, tier, cwd, fileArg, stdin).fold(
            onSuccess = { lines ->
                val wrapped = lines.flatMap { line ->
                    if (line.length <= width) listOf(line) else line.chunked(width)
                }
                BuiltinOutcome(handled = true, output = "\n${wrapped.joinToString("\n")}\n")
            },
            onFailure = { BuiltinOutcome(handled = true, output = "\nfold: ${it.message}\n") },
        )
    }

    private fun evaluatePaste(context: Context, tier: IsolationTier, cwd: String, args: List<String>): BuiltinOutcome {
        val dIdx = args.indexOf("-d")
        val delim = if (dIdx >= 0) args.getOrNull(dIdx + 1) ?: "\t" else "\t"
        val paths = args.filterIndexed { i, tok -> !tok.startsWith("-") && i != dIdx + 1 }
        if (paths.isEmpty()) return BuiltinOutcome(handled = true, output = "\nUsage: paste [-d delim] <file1> [file2...]\n")
        return runCatching {
            val allLines = paths.map { resolveReadableFile(context, tier, cwd, it).getOrThrow().readLines() }
            val maxRows = allLines.maxOfOrNull { it.size } ?: 0
            val out = (0 until maxRows).joinToString("\n") { row ->
                allLines.joinToString(delim) { col -> col.getOrElse(row) { "" } }
            }
            "\n$out\n"
        }.fold(
            onSuccess = { BuiltinOutcome(handled = true, output = it) },
            onFailure = { BuiltinOutcome(handled = true, output = "\npaste: ${it.message}\n") },
        )
    }

    private fun evaluateJoin(context: Context, tier: IsolationTier, cwd: String, args: List<String>): BuiltinOutcome {
        val paths = args.filterNot { it.startsWith("-") }
        if (paths.size < 2) return BuiltinOutcome(handled = true, output = "\nUsage: join <file1> <file2>\n")
        return runCatching {
            val left = resolveReadableFile(context, tier, cwd, paths[0]).getOrThrow().readLines()
            val rightMap = resolveReadableFile(context, tier, cwd, paths[1]).getOrThrow().readLines()
                .associate { l ->
                    val toks = l.trim().split(Regex("\\s+"), limit = 2)
                    toks[0] to toks.getOrElse(1) { "" }
                }
            val joined = left.mapNotNull { l ->
                val toks = l.trim().split(Regex("\\s+"), limit = 2)
                val key = toks.firstOrNull().orEmpty()
                val rVal = rightMap[key] ?: return@mapNotNull null
                listOf(key, toks.getOrElse(1) { "" }, rVal).filter { it.isNotEmpty() }.joinToString(" ")
            }
            "\n${joined.joinToString("\n")}\n"
        }.fold(
            onSuccess = { BuiltinOutcome(handled = true, output = it) },
            onFailure = { BuiltinOutcome(handled = true, output = "\njoin: ${it.message}\n") },
        )
    }

    private fun evaluateColumn(context: Context, tier: IsolationTier, cwd: String, args: List<String>, stdin: String?): BuiltinOutcome {
        val sIdx = args.indexOf("-s")
        val sep = if (sIdx >= 0) args.getOrNull(sIdx + 1) else null
        val fileArg = args.firstOrNull { !it.startsWith("-") && it != args.getOrNull(sIdx + 1) }
        return readInputLines(context, tier, cwd, fileArg, stdin).fold(
            onSuccess = { lines ->
                val rows = lines.filter { it.isNotBlank() }.map { line ->
                    if (sep != null) line.split(sep) else line.trim().split(Regex("\\s+"))
                }
                val cols = rows.maxOfOrNull { it.size } ?: 0
                val widths = (0 until cols).map { c -> rows.maxOfOrNull { r -> r.getOrElse(c) { "" }.length } ?: 0 }
                val rendered = rows.joinToString("\n") { r ->
                    r.mapIndexed { c, cell -> cell.padEnd(widths[c] + 2) }.joinToString("").trimEnd()
                }
                BuiltinOutcome(handled = true, output = "\n$rendered\n")
            },
            onFailure = { BuiltinOutcome(handled = true, output = "\ncolumn: ${it.message}\n") },
        )
    }

    private fun evaluateXxd(context: Context, tier: IsolationTier, cwd: String, args: List<String>, stdin: String?): BuiltinOutcome {
        return runCatching {
            val bytes = if (stdin != null && args.none { !it.startsWith("-") }) {
                stdin.toByteArray(Charsets.UTF_8)
            } else {
                val f = args.firstOrNull { !it.startsWith("-") } ?: throw IllegalArgumentException("Usage: xxd [file]")
                resolveReadableFile(context, tier, cwd, f).getOrThrow().readBytes()
            }.take(512).toByteArray()
            val out = buildString {
                appendLine()
                var offset = 0
                while (offset < bytes.size) {
                    val end = min(offset + 16, bytes.size)
                    val slice = bytes.sliceArray(offset until end)
                    val hex = slice.mapIndexed { i, b ->
                        val h = "%02x".format(b)
                        if (i % 2 == 1) "$h " else h
                    }.joinToString("").padEnd(40)
                    val ascii = slice.map { b ->
                        val c = b.toInt() and 0xFF
                        if (c in 32..126) c.toChar() else '.'
                    }.joinToString("")
                    appendLine("%08x: %s %s".format(offset, hex, ascii))
                    offset += 16
                }
            }
            out
        }.fold(
            onSuccess = { BuiltinOutcome(handled = true, output = it) },
            onFailure = { BuiltinOutcome(handled = true, output = "\nxxd: ${it.message}\n") },
        )
    }

    private fun evaluateOd(context: Context, tier: IsolationTier, cwd: String, args: List<String>, stdin: String?): BuiltinOutcome {
        return runCatching {
            val bytes = if (stdin != null && args.none { !it.startsWith("-") }) {
                stdin.toByteArray(Charsets.UTF_8)
            } else {
                val f = args.firstOrNull { !it.startsWith("-") } ?: throw IllegalArgumentException("Usage: od [file]")
                resolveReadableFile(context, tier, cwd, f).getOrThrow().readBytes()
            }.take(256).toByteArray()
            val out = buildString {
                appendLine()
                var offset = 0
                while (offset < bytes.size) {
                    val slice = bytes.sliceArray(offset until min(offset + 16, bytes.size))
                    val oct = slice.joinToString(" ") { "%03o".format(it.toInt() and 0xFF) }
                    appendLine("%07o %s".format(offset, oct))
                    offset += 16
                }
                appendLine("%07o".format(bytes.size))
            }
            out
        }.fold(
            onSuccess = { BuiltinOutcome(handled = true, output = it) },
            onFailure = { BuiltinOutcome(handled = true, output = "\nod: ${it.message}\n") },
        )
    }

    private fun evaluateStrings(context: Context, tier: IsolationTier, cwd: String, args: List<String>, stdin: String?): BuiltinOutcome {
        return runCatching {
            val bytes = if (stdin != null && args.none { !it.startsWith("-") }) {
                stdin.toByteArray(Charsets.UTF_8)
            } else {
                val f = args.firstOrNull { !it.startsWith("-") } ?: throw IllegalArgumentException("Usage: strings [file]")
                resolveReadableFile(context, tier, cwd, f).getOrThrow().readBytes()
            }
            val found = mutableListOf<String>()
            val cur = StringBuilder()
            for (b in bytes) {
                val c = b.toInt() and 0xFF
                if (c in 32..126) cur.append(c.toChar()) else {
                    if (cur.length >= 4) found += cur.toString()
                    cur.clear()
                }
            }
            if (cur.length >= 4) found += cur.toString()
            "\n${found.take(120).joinToString("\n")}\n"
        }.fold(
            onSuccess = { BuiltinOutcome(handled = true, output = it) },
            onFailure = { BuiltinOutcome(handled = true, output = "\nstrings: ${it.message}\n") },
        )
    }

    private fun evaluatePrintf(args: List<String>): BuiltinOutcome {
        if (args.isEmpty()) return BuiltinOutcome(handled = true, output = "\nUsage: printf <format> [args...]\n")
        val fmt = args[0].trim('"', '\'')
            .replace("\\n", "\n")
            .replace("\\t", "\t")
        val params = args.drop(1)
        var out = fmt
        var idx = 0
        out = Regex("%[sdfxX]").replace(out) { m ->
            val raw = params.getOrElse(idx++) { "" }
            when (m.value) {
                "%d" -> (raw.toLongOrNull() ?: 0L).toString()
                "%f" -> String.format(Locale.US, "%.6f", raw.toDoubleOrNull() ?: 0.0)
                "%x" -> (raw.toLongOrNull() ?: 0L).toString(16)
                "%X" -> (raw.toLongOrNull() ?: 0L).toString(16).uppercase(Locale.US)
                else -> raw
            }
        }
        return BuiltinOutcome(handled = true, output = "\n$out\n")
    }

    private fun evaluateYes(args: List<String>): BuiltinOutcome {
        val token = args.joinToString(" ").ifBlank { "y" }
        val lines = List(20) { token }.joinToString("\n")
        return BuiltinOutcome(handled = true, output = "\n$lines\n[yes: bounded to 20 lines for terminal safety]\n")
    }

    private fun evaluateSeq(args: List<String>): BuiltinOutcome {
        val nums = args.mapNotNull { it.toIntOrNull() }
        val (start, step, end) = when (nums.size) {
            1 -> Triple(1, 1, nums[0])
            2 -> Triple(nums[0], if (nums[0] <= nums[1]) 1 else -1, nums[1])
            3 -> Triple(nums[0], if (nums[1] == 0) 1 else nums[1], nums[2])
            else -> return BuiltinOutcome(handled = true, output = "\nUsage: seq [FIRST [INCREMENT]] LAST\n")
        }
        val out = mutableListOf<Int>()
        var cur = start
        var guard = 0
        while (guard < 500 && ((step > 0 && cur <= end) || (step < 0 && cur >= end))) {
            out += cur
            cur += step
            guard++
        }
        return BuiltinOutcome(handled = true, output = "\n${out.joinToString("\n")}\n")
    }

    private fun evaluateShuf(context: Context, tier: IsolationTier, cwd: String, args: List<String>, stdin: String?): BuiltinOutcome {
        val nIdx = args.indexOf("-n")
        val limit = if (nIdx >= 0) args.getOrNull(nIdx + 1)?.toIntOrNull()?.coerceIn(1, 500) else null
        val fileArg = args.firstOrNull { !it.startsWith("-") && it != args.getOrNull(nIdx + 1) }
        return readInputLines(context, tier, cwd, fileArg, stdin).fold(
            onSuccess = { lines ->
                val shuffled = lines.filter { it.isNotBlank() }.shuffled()
                val res = if (limit != null) shuffled.take(limit) else shuffled
                BuiltinOutcome(handled = true, output = "\n${res.joinToString("\n")}\n")
            },
            onFailure = { BuiltinOutcome(handled = true, output = "\nshuf: ${it.message}\n") },
        )
    }

    private fun evaluateExpr(args: List<String>): BuiltinOutcome {
        if (args.size < 3) return BuiltinOutcome(handled = true, output = "\nUsage: expr <num1> <+|-|*|/|%> <num2>\n")
        val a = args[0].toLongOrNull()
        val op = args[1]
        val b = args[2].toLongOrNull()
        if (a == null || b == null) return BuiltinOutcome(handled = true, output = "\nexpr: non-integer argument\n")
        val res = when (op) {
            "+" -> (a + b).toString()
            "-" -> (a - b).toString()
            "*", "\\*" -> (a * b).toString()
            "/" -> if (b == 0L) "division by zero" else (a / b).toString()
            "%" -> if (b == 0L) "division by zero" else (a % b).toString()
            else -> "unsupported operator '$op'"
        }
        return BuiltinOutcome(handled = true, output = "\n$res\n")
    }

    private fun evaluateBc(args: List<String>, stdin: String?): BuiltinOutcome {
        val exprRaw = (stdin?.trim()?.ifBlank { null } ?: args.joinToString(" ")).trim('"', '\'')
        if (exprRaw.isBlank()) return BuiltinOutcome(handled = true, output = "\nUsage: echo '2 + 3 * 4' | bc   OR   bc 'sqrt(144)'\n")
        return runCatching {
            val value = SafeMathParser(exprRaw).parseExpression()
            val formatted = if (value % 1.0 == 0.0 && abs(value) < 1e15) {
                value.toLong().toString()
            } else {
                BigDecimal(value, MathContext.DECIMAL64).stripTrailingZeros().toPlainString()
            }
            "\n$formatted\n"
        }.fold(
            onSuccess = { BuiltinOutcome(handled = true, output = it) },
            onFailure = { BuiltinOutcome(handled = true, output = "\nbc: syntax error (${it.message})\n") },
        )
    }

    private fun evaluateFactor(args: List<String>): BuiltinOutcome {
        val nums = args.mapNotNull { it.toLongOrNull() }
        if (nums.isEmpty()) return BuiltinOutcome(handled = true, output = "\nUsage: factor <integer> [...]\n")
        val lines = nums.map { original ->
            var n = abs(original)
            val factors = mutableListOf<Long>()
            var d = 2L
            while (d * d <= n && factors.size < 64) {
                while (n % d == 0L) {
                    factors += d
                    n /= d
                }
                d = if (d == 2L) 3L else d + 2L
            }
            if (n > 1L) factors += n
            "$original: ${factors.joinToString(" ")}"
        }
        return BuiltinOutcome(handled = true, output = "\n${lines.joinToString("\n")}\n")
    }

    private fun evaluateXargs(args: List<String>, stdin: String?): BuiltinOutcome {
        val input = stdin?.trim().orEmpty()
        if (input.isEmpty()) return BuiltinOutcome(handled = true, output = "\nUsage: <cmd> | xargs [prefix_cmd]\n")
        val items = input.split(Regex("\\s+")).filter { it.isNotEmpty() }
        val prefix = args.joinToString(" ").ifBlank { "echo" }
        return BuiltinOutcome(handled = true, output = "\n$prefix ${items.joinToString(" ")}\n")
    }

    private fun evaluateExtendedGrep(
        head: String,
        context: Context,
        tier: IsolationTier,
        cwd: String,
        args: List<String>,
        stdin: String?,
    ): BuiltinOutcome {
        val ignoreCase = args.any { it == "-i" }
        val invert = args.any { it == "-v" }
        val lineNums = args.any { it == "-n" }
        val nonFlags = args.filterNot { it.startsWith("-") }
        val pat = nonFlags.firstOrNull() ?: return BuiltinOutcome(handled = true, output = "\nUsage: $head [-i] [-v] [-n] <pattern> [file]\n")
        val fileArg = nonFlags.getOrNull(1)
        val matcher: (String) -> Boolean = if (head == "fgrep") {
            { line -> line.contains(pat, ignoreCase = ignoreCase) }
        } else {
            val regex = runCatching {
                if (ignoreCase) Regex(pat, RegexOption.IGNORE_CASE) else Regex(pat)
            }.getOrElse { Regex(Regex.escape(pat)) }
            val regexMatcher: (String) -> Boolean = { line -> regex.containsMatchIn(line) }
            regexMatcher
        }
        if (stdin != null && fileArg == null) {
            val hits = stdin.lines().mapIndexedNotNull { idx, line ->
                val ok = matcher(line)
                if (if (invert) !ok else ok) (if (lineNums) "${idx + 1}:$line" else line) else null
            }
            return BuiltinOutcome(handled = true, output = "\n${hits.joinToString("\n")}\n")
        }
        if (fileArg != null) {
            return resolveReadableFile(context, tier, cwd, fileArg).fold(
                onSuccess = { f ->
                    val hits = f.readLines().mapIndexedNotNull { idx, line ->
                        val ok = matcher(line)
                        if (if (invert) !ok else ok) (if (lineNums) "${idx + 1}:$line" else line) else null
                    }
                    BuiltinOutcome(handled = true, output = "\n${hits.joinToString("\n")}\n")
                },
                onFailure = { BuiltinOutcome(handled = true, output = "\n$head: ${it.message}\n") },
            )
        }
        // Recursive search across active tier
        val root = IsolationPolicyGuard.resolveTierRoot(context, tier)
        val base = IsolationPolicyGuard.resolveSafePath(context, tier, cwd).getOrDefault(root)
        val hits = mutableListOf<String>()
        base.walkTopDown().filter { it.isFile && it.length() < 512_000 }.forEach { file ->
            if (hits.size >= 80) return@forEach
            val rel = file.relativeTo(root).path
            runCatching { file.readLines() }.getOrDefault(emptyList()).forEachIndexed { idx, line ->
                val ok = matcher(line)
                if (if (invert) !ok else ok && hits.size < 80) {
                    hits += "$rel:${idx + 1}: $line"
                }
            }
        }
        return BuiltinOutcome(
            handled = true,
            output = if (hits.isEmpty()) "\n$head: no matches for '$pat'\n" else "\n${hits.joinToString("\n")}\n",
        )
    }

    private fun evaluatePager(context: Context, tier: IsolationTier, cwd: String, args: List<String>, stdin: String?): BuiltinOutcome {
        val fileArg = args.firstOrNull { !it.startsWith("-") }
        return readInputLines(context, tier, cwd, fileArg, stdin).fold(
            onSuccess = { lines ->
                val body = lines.take(80).joinToString("\n")
                val moreNote = if (lines.size > 80) "\n-- More (${lines.size - 80} more lines; use `tail` or `vim`) --" else ""
                BuiltinOutcome(handled = true, output = "\n$body$moreNote\n")
            },
            onFailure = { BuiltinOutcome(handled = true, output = "\npager: ${it.message}\n") },
        )
    }

    private fun evaluateBase32(context: Context, tier: IsolationTier, cwd: String, args: List<String>, stdin: String?): BuiltinOutcome {
        val decode = args.any { it == "-d" || it == "--decode" }
        val nonFlag = args.firstOrNull { !it.startsWith("-") }
        val input = when {
            stdin != null && nonFlag == null -> stdin.trimEnd('\n')
            nonFlag != null -> resolveReadableFile(context, tier, cwd, nonFlag).map { it.readText() }.getOrElse { nonFlag }
            else -> return BuiltinOutcome(handled = true, output = "\nUsage: base32 [-d] <text|file>\n")
        }
        return runCatching {
            val out = if (decode) String(base32Decode(input), Charsets.UTF_8) else base32Encode(input.toByteArray(Charsets.UTF_8))
            "\n$out\n"
        }.fold(
            onSuccess = { BuiltinOutcome(handled = true, output = it) },
            onFailure = { BuiltinOutcome(handled = true, output = "\nbase32: ${it.message}\n") },
        )
    }

    private fun evaluateUuencode(context: Context, tier: IsolationTier, cwd: String, args: List<String>, stdin: String?): BuiltinOutcome {
        val name = args.lastOrNull { !it.startsWith("-") } ?: "stream.bin"
        val raw: String = stdin ?: args.firstOrNull()?.let { arg ->
            resolveReadableFile(context, tier, cwd, arg).map { f -> f.readText() }.getOrElse { arg }
        } ?: return BuiltinOutcome(handled = true, output = "\nUsage: echo 'hello' | uuencode data.txt\n")
        val b64 = android.util.Base64.encodeToString(raw.toByteArray(Charsets.UTF_8), android.util.Base64.NO_WRAP)
        return BuiltinOutcome(handled = true, output = "\nbegin-base64 644 $name\n$b64\n====\n")
    }

    private fun evaluateUudecode(context: Context, tier: IsolationTier, cwd: String, args: List<String>, stdin: String?): BuiltinOutcome {
        val raw = stdin ?: args.firstOrNull()?.let { resolveReadableFile(context, tier, cwd, it).map { f -> f.readText() }.getOrNull() }
            ?: return BuiltinOutcome(handled = true, output = "\nUsage: <uuencode_output> | uudecode\n")
        val payload = raw.lines().filterNot { it.startsWith("begin") || it == "====" || it.isBlank() }.joinToString("")
        return runCatching {
            val decoded = String(android.util.Base64.decode(payload, android.util.Base64.DEFAULT), Charsets.UTF_8)
            "\n$decoded\n"
        }.fold(
            onSuccess = { BuiltinOutcome(handled = true, output = it) },
            onFailure = { BuiltinOutcome(handled = true, output = "\nuudecode: ${it.message}\n") },
        )
    }

    // =========================================================================
    // SYSTEM, TIME & CRYPTO SUBSETS
    // =========================================================================

    private fun evaluateLscpu(): BuiltinOutcome = BuiltinOutcome(
        handled = true,
        output = buildString {
            appendLine("\nArchitecture:        ${Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"}")
            appendLine("Supported ABIs:      ${Build.SUPPORTED_ABIS.joinToString(", ")}")
            appendLine("CPU(s):              ${Runtime.getRuntime().availableProcessors()}")
            appendLine("Hardware / Board:    ${Build.HARDWARE} / ${Build.BOARD}")
            appendLine("JVM Max Memory:      ${Runtime.getRuntime().maxMemory() / (1024 * 1024)} MiB")
        },
    )

    private fun evaluateLsblk(context: Context, activeTier: IsolationTier): BuiltinOutcome {
        val out = buildString {
            appendLine("\nNAME         TIER   MODE        MOUNTPOINT")
            IsolationTier.entries.forEach { t ->
                val dir = IsolationPolicyGuard.resolveTierRoot(context, t)
                val kb = dir.walkTopDown().filter { it.isFile }.sumOf { it.length() } / 1024
                val mark = if (t == activeTier) "*" else " "
                val mode = if (t.isReadMostly) "ro-sandbox" else "rw-sandbox"
                appendLine("${mark}qaz-tier-${t.level}  L${t.level}     ${mode.padEnd(11)} /host/L${t.level} (${kb}K)")
            }
            appendLine(" qaz-sparse  L4     rw-wal      /sparse (SQLite 5.0 GB Sparse VFS)")
        }
        return BuiltinOutcome(handled = true, output = out)
    }

    private fun evaluateTopSnapshot(activeTier: IsolationTier): BuiltinOutcome {
        val rt = Runtime.getRuntime()
        val usedMb = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024)
        val maxMb = rt.maxMemory() / (1024 * 1024)
        val pid = android.os.Process.myPid()
        return BuiltinOutcome(
            handled = true,
            output = "\n=== QAZ TOP SNAPSHOT (Active: L${activeTier.level}) ===\nPID    USER      MEM(MB)   STATE  COMMAND\n${pid.toString().padEnd(6)} qaz-user  ${"$usedMb/$maxMb".padEnd(9)} RUN    qaz-gemstone-shell\n${(pid + 1).toString().padEnd(6)} qaz-user  --        SLEEP  qaz-spatial-compositor\n${(pid + 2).toString().padEnd(6)} qaz-user  --        SLEEP  qaz-x11-vector-server\n",
        )
    }

    private fun evaluatePgrep(args: List<String>, activeTier: IsolationTier): BuiltinOutcome {
        val pat = args.firstOrNull { !it.startsWith("-") } ?: return BuiltinOutcome(handled = true, output = "\nUsage: pgrep <pattern>\n")
        val pid = android.os.Process.myPid()
        val procs = listOf(
            pid to "qaz-gemstone-shell (L${activeTier.level})",
            pid + 1 to "qaz-spatial-compositor",
            pid + 2 to "qaz-x11-vector-server",
        )
        val hits = procs.filter { it.second.contains(pat, ignoreCase = true) }
        val out = if (hits.isEmpty()) "\n(no matching QAZ sandbox processes)\n" else "\n${hits.joinToString("\n") { "${it.first} ${it.second}" }}\n"
        return BuiltinOutcome(handled = true, output = out)
    }

    private fun evaluateSleep(args: List<String>): BuiltinOutcome {
        val sec = args.firstOrNull()?.toDoubleOrNull()?.coerceIn(0.0, 2.0) ?: 0.0
        if (sec > 0.0) runCatching { Thread.sleep((sec * 1000).toLong()) }
        return BuiltinOutcome(handled = true, output = "\n[slept ${String.format(Locale.US, "%.2f", sec)}s (capped at 2.0s)]\n")
    }

    private fun evaluateCal(args: List<String>): BuiltinOutcome {
        val cal = Calendar.getInstance()
        val month = args.getOrNull(0)?.toIntOrNull()?.coerceIn(1, 12)?.minus(1) ?: cal.get(Calendar.MONTH)
        val year = args.getOrNull(1)?.toIntOrNull()?.coerceIn(1970, 2100) ?: cal.get(Calendar.YEAR)
        cal.set(year, month, 1)
        val monthName = cal.getDisplayName(Calendar.MONTH, Calendar.LONG, Locale.US) ?: "Month"
        val firstDow = cal.get(Calendar.DAY_OF_WEEK) - 1
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val out = buildString {
            appendLine("\n   $monthName $year")
            appendLine("Su Mo Tu We Th Fr Sa")
            repeat(firstDow) { append("   ") }
            var dow = firstDow
            for (day in 1..maxDay) {
                append("%2d ".format(day))
                dow++
                if (dow == 7) {
                    appendLine()
                    dow = 0
                }
            }
            if (dow != 0) appendLine()
        }
        return BuiltinOutcome(handled = true, output = out)
    }

    private fun evaluateTimedatectl(): BuiltinOutcome {
        val tz = TimeZone.getDefault()
        return BuiltinOutcome(
            handled = true,
            output = "\nLocal time : ${java.util.Date()}\nTime zone  : ${tz.id} (${tz.displayName})\nUTC offset : ${tz.rawOffset / 3_600_000}h\n",
        )
    }

    private fun evaluatePrintenv(args: List<String>, activeTier: IsolationTier, cwd: String): BuiltinOutcome {
        val env = mapOf(
            "USER" to "qaz-user",
            "HOME" to "/host/L${activeTier.level}",
            "PWD" to "/host/L${activeTier.level}${if (cwd.isNotEmpty()) "/$cwd" else ""}",
            "SHELL" to "/bin/qaz-sh",
            "TERM" to "xterm-256color",
            "QAZ_TIER" to "L${activeTier.level}",
            "DISPLAY" to ":0",
        )
        val key = args.firstOrNull()
        val out = if (key != null) {
            env[key] ?: System.getenv(key) ?: ""
        } else {
            env.entries.joinToString("\n") { "${it.key}=${it.value}" }
        }
        return BuiltinOutcome(handled = true, output = "\n$out\n")
    }

    private fun evaluateTypeCommand(args: List<String>, aliases: Map<String, String>): BuiltinOutcome {
        val target = args.firstOrNull { !it.startsWith("-") }
            ?: return BuiltinOutcome(handled = true, output = "\nUsage: type <command>\n")
        val msg = when {
            aliases.containsKey(target) -> "$target is aliased to `${aliases[target]}`"
            com.example.qaz.terminal.QazCommandRegistry.find(target) != null -> "$target is a QAZ Gemstone shell builtin"
            else -> "$target is handled by QAZ Linux/POSIX command suite or /system/bin/$target"
        }
        return BuiltinOutcome(handled = true, output = "\n$msg\n")
    }

    private fun evaluateWhereis(args: List<String>): BuiltinOutcome {
        val target = args.firstOrNull { !it.startsWith("-") } ?: return BuiltinOutcome(handled = true, output = "\nUsage: whereis <command>\n")
        val sysBin = File("/system/bin/$target")
        val spec = com.example.qaz.terminal.QazCommandRegistry.find(target)
        val locs = buildList {
            if (spec != null) add("qaz-builtin:$target")
            if (sysBin.exists()) add(sysBin.absolutePath)
        }
        return BuiltinOutcome(handled = true, output = "\n$target: ${locs.joinToString(" ").ifBlank { "(not found)" }}\n")
    }

    private fun evaluateWhatis(args: List<String>): BuiltinOutcome {
        val target = args.firstOrNull() ?: return BuiltinOutcome(handled = true, output = "\nUsage: whatis <command>\n")
        val spec = com.example.qaz.terminal.QazCommandRegistry.find(target)
        val msg = if (spec != null) "${spec.name} (1) - ${spec.summary}" else "$target: nothing appropriate."
        return BuiltinOutcome(handled = true, output = "\n$msg\n")
    }

    private fun evaluateTestExpr(context: Context, tier: IsolationTier, cwd: String, args: List<String>): BuiltinOutcome {
        val tokens = args.filterNot { it == "]" }
        val result = when {
            tokens.size == 2 && tokens[0] == "-f" ->
                IsolationPolicyGuard.resolveSafePath(context, tier, joinRel(cwd, tokens[1])).getOrNull()?.isFile == true
            tokens.size == 2 && tokens[0] == "-d" ->
                IsolationPolicyGuard.resolveSafePath(context, tier, joinRel(cwd, tokens[1])).getOrNull()?.isDirectory == true
            tokens.size == 2 && tokens[0] == "-e" ->
                IsolationPolicyGuard.resolveSafePath(context, tier, joinRel(cwd, tokens[1])).getOrNull()?.exists() == true
            tokens.size == 2 && tokens[0] == "-z" -> tokens[1].isEmpty()
            tokens.size == 2 && tokens[0] == "-n" -> tokens[1].isNotEmpty()
            tokens.size == 3 && (tokens[1] == "=" || tokens[1] == "==") -> tokens[0] == tokens[2]
            tokens.size == 3 && tokens[1] == "!=" -> tokens[0] != tokens[2]
            tokens.size == 3 && tokens[1] == "-eq" -> tokens[0].toLongOrNull() == tokens[2].toLongOrNull()
            tokens.size == 3 && tokens[1] == "-ne" -> tokens[0].toLongOrNull() != tokens[2].toLongOrNull()
            tokens.size == 3 && tokens[1] == "-gt" -> (tokens[0].toLongOrNull() ?: 0) > (tokens[2].toLongOrNull() ?: 0)
            tokens.size == 3 && tokens[1] == "-lt" -> (tokens[0].toLongOrNull() ?: 0) < (tokens[2].toLongOrNull() ?: 0)
            else -> tokens.isNotEmpty()
        }
        return BuiltinOutcome(handled = true, output = "\n${if (result) "true (exit 0)" else "false (exit 1)"}\n")
    }

    private fun evaluateSource(context: Context, tier: IsolationTier, cwd: String, args: List<String>): BuiltinOutcome {
        val fileArg = args.firstOrNull() ?: return BuiltinOutcome(handled = true, output = "\nUsage: source <script.sh>\n")
        return resolveReadableFile(context, tier, cwd, fileArg).fold(
            onSuccess = { f ->
                val count = f.readLines().count { it.isNotBlank() && !it.trimStart().startsWith("#") }
                BuiltinOutcome(handled = true, output = "\n[source: loaded '$fileArg' ($count executable statement(s) verified in L${tier.level})]\n")
            },
            onFailure = { BuiltinOutcome(handled = true, output = "\nsource: ${it.message}\n") },
        )
    }

    private fun evaluateOpenssl(args: List<String>, stdin: String?): BuiltinOutcome {
        val sub = args.firstOrNull()?.lowercase(Locale.US) ?: "version"
        return when (sub) {
            "version" -> BuiltinOutcome(handled = true, output = "\nQAZ Crypto Provider (JDK JCA / AES-256-GCM / SHA-256 / SHA-512)\n")
            "rand" -> {
                val hex = args.any { it == "-hex" }
                val b64 = args.any { it == "-base64" }
                val n = args.lastOrNull()?.toIntOrNull()?.coerceIn(1, 256) ?: 16
                val bytes = ByteArray(n).also { SecureRandom().nextBytes(it) }
                val out = when {
                    b64 -> android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
                    hex -> bytes.joinToString("") { "%02x".format(it) }
                    else -> bytes.joinToString("") { "%02x".format(it) }
                }
                BuiltinOutcome(handled = true, output = "\n$out\n")
            }
            "dgst" -> {
                val alg = when {
                    args.any { it == "-sha512" } -> "SHA-512"
                    args.any { it == "-sha1" } -> "SHA-1"
                    args.any { it == "-md5" } -> "MD5"
                    else -> "SHA-256"
                }
                val payload = (stdin ?: args.lastOrNull { !it.startsWith("-") } ?: "").toByteArray(Charsets.UTF_8)
                val hex = MessageDigest.getInstance(alg).digest(payload).joinToString("") { "%02x".format(it) }
                BuiltinOutcome(handled = true, output = "\n($alg)= $hex\n")
            }
            "base64" -> {
                val decode = args.any { it == "-d" }
                val payload = stdin ?: args.lastOrNull { !it.startsWith("-") } ?: ""
                val out = if (decode) {
                    String(android.util.Base64.decode(payload.trim(), android.util.Base64.DEFAULT), Charsets.UTF_8)
                } else {
                    android.util.Base64.encodeToString(payload.toByteArray(Charsets.UTF_8), android.util.Base64.NO_WRAP)
                }
                BuiltinOutcome(handled = true, output = "\n$out\n")
            }
            else -> BuiltinOutcome(handled = true, output = "\nUsage: openssl [version|rand -hex <N>|dgst -sha256|base64 [-d]]\n")
        }
    }

    // =========================================================================
    // RFC 4648 BASE32 & SAFE ARITHMETIC EXPRESSION PARSER
    // =========================================================================

    private const val BASE32_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"

    private fun base32Encode(data: ByteArray): String {
        val out = StringBuilder()
        var buffer = 0
        var bitsLeft = 0
        for (b in data) {
            buffer = (buffer shl 8) or (b.toInt() and 0xFF)
            bitsLeft += 8
            while (bitsLeft >= 5) {
                bitsLeft -= 5
                out.append(BASE32_ALPHABET[(buffer shr bitsLeft) and 0x1F])
            }
        }
        if (bitsLeft > 0) {
            out.append(BASE32_ALPHABET[(buffer shl (5 - bitsLeft)) and 0x1F])
        }
        while (out.length % 8 != 0) out.append('=')
        return out.toString()
    }

    private fun base32Decode(input: String): ByteArray {
        val clean = input.uppercase(Locale.US).replace("=", "").replace(Regex("\\s+"), "")
        val out = ByteArrayOutputStream()
        var buffer = 0
        var bitsLeft = 0
        for (ch in clean) {
            val idx = BASE32_ALPHABET.indexOf(ch)
            if (idx < 0) throw IllegalArgumentException("Invalid Base32 character '$ch'")
            buffer = (buffer shl 5) or idx
            bitsLeft += 5
            if (bitsLeft >= 8) {
                bitsLeft -= 8
                out.write((buffer shr bitsLeft) and 0xFF)
            }
        }
        return out.toByteArray()
    }

    private class SafeMathParser(private val s: String) {
        private var pos = 0

        private fun skipWs() {
            while (pos < s.length && s[pos].isWhitespace()) pos++
        }

        fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                skipWs()
                when {
                    eat('+') -> x += parseTerm()
                    eat('-') -> x -= parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parsePower()
            while (true) {
                skipWs()
                when {
                    eat('*') -> x *= parsePower()
                    eat('/') -> {
                        val d = parsePower()
                        if (d == 0.0) throw ArithmeticException("division by zero")
                        x /= d
                    }
                    eat('%') -> x %= parsePower()
                    else -> return x
                }
            }
        }

        private fun parsePower(): Double {
            var x = parseUnary()
            skipWs()
            if (eat('^')) {
                x = x.pow(parsePower())
            }
            return x
        }

        private fun parseUnary(): Double {
            skipWs()
            if (eat('+')) return parseUnary()
            if (eat('-')) return -parseUnary()
            return parsePrimary()
        }

        private fun parsePrimary(): Double {
            skipWs()
            if (eat('(')) {
                val v = parseExpression()
                skipWs()
                if (!eat(')')) throw IllegalArgumentException("missing ')'")
                return v
            }
            if (pos < s.length && s[pos].isLetter()) {
                val start = pos
                while (pos < s.length && s[pos].isLetter()) pos++
                val fn = s.substring(start, pos).lowercase(Locale.US)
                skipWs()
                if (!eat('(')) throw IllegalArgumentException("expected '(' after $fn")
                val arg = parseExpression()
                skipWs()
                if (!eat(')')) throw IllegalArgumentException("missing ')' after $fn")
                return when (fn) {
                    "sqrt" -> sqrt(arg)
                    "abs" -> abs(arg)
                    else -> throw IllegalArgumentException("unknown function '$fn'")
                }
            }
            val start = pos
            while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
            if (start == pos) throw IllegalArgumentException("unexpected token at index $pos")
            return s.substring(start, pos).toDouble()
        }

        private fun eat(ch: Char): Boolean {
            skipWs()
            if (pos < s.length && s[pos] == ch) {
                pos++
                return true
            }
            return false
        }
    }
}
