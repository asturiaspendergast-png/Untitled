package com.example.qaz.terminal

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

enum class QazCmdGroup(
    val id: String,
    val label: String,
    val paletteCategory: String,
) {
    CORE("core", "Core Shell & Files", "Files & Dev"),
    SESSION("session", "Multiplex & Workspace", "System & Net"),
    SYSTEM("system", "System & Telemetry", "System & Net"),
    BRIDGE("bridge", "Hybrid Storage & Bridge", "Bridge & Storage"),
    SECDEV("secdev", "SecDev & Debug", "SecDev & Debug"),
    TOOLS("tools", "Apps, AI & Media", "AI & Media"),
}

enum class QazCmdOrigin(val label: String) {
    QAZ_BUILTIN("QAZ Built-in"),
    ANDROID_SYSTEM_BIN_SH("Android /system/bin/sh"),
}

data class QazCommandSpec(
    val name: String,
    val aliases: List<String> = emptyList(),
    val group: QazCmdGroup,
    val usage: String,
    val summary: String,
    val detail: String = "",
    val acceptsStdin: Boolean = false,
    val example: String = name,
    val origin: QazCmdOrigin = QazCmdOrigin.QAZ_BUILTIN,
)

data class QazPaletteEntry(
    val command: String,
    val description: String,
    val category: String,
    val acceptsStdin: Boolean = false,
)

/**
 * Unified self-documenting QAZ Terminal command registry inspired by modern
 * UNIX shell command introspection (`help`, `apropos`, `--json` metadata, and
 * Levenshtein typo suggestions). 100% original QAZ GEMSTONE architecture.
 */
object QazCommandRegistry {

    val specs: List<QazCommandSpec> = listOf(
        // CORE
        QazCommandSpec("ls", listOf("dir"), QazCmdGroup.CORE, "ls [-la] [dir]", "List files in active tier or /sparse mount", example = "ls -la"),
        QazCommandSpec("cd", emptyList(), QazCmdGroup.CORE, "cd <dir>", "Change active directory inside isolation tier", example = "cd notes"),
        QazCommandSpec("pwd", emptyList(), QazCmdGroup.CORE, "pwd", "Print current tier working path"),
        QazCommandSpec("cat", emptyList(), QazCmdGroup.CORE, "cat <file|/sparse/path>", "Read UTF-8 file from tier or /sparse VFS", acceptsStdin = true, example = "cat notes/WORKFLOW.md"),
        QazCommandSpec("echo", emptyList(), QazCmdGroup.CORE, "echo <text> [>|>> file]", "Print text or write/append to a tier file", example = "echo \"hello qaz\" | hash sha256"),
        QazCommandSpec("grep", emptyList(), QazCmdGroup.CORE, "grep [-i] <pattern> [file]", "Search pattern across tier files or piped stdin", acceptsStdin = true, example = "grep WORKFLOW"),
        QazCommandSpec("wc", emptyList(), QazCmdGroup.CORE, "wc <file> (or piped)", "Count lines, words, and bytes", acceptsStdin = true, example = "wc notes/WORKFLOW.md"),
        QazCommandSpec("head", emptyList(), QazCmdGroup.CORE, "head [-n N] [file]", "Show first N lines of a file or piped stream", acceptsStdin = true, example = "head -n 10 notes/WORKFLOW.md"),
        QazCommandSpec("tail", emptyList(), QazCmdGroup.CORE, "tail [-n N] [file]", "Show last N lines of a file or piped stream", acceptsStdin = true, example = "tail -n 10 notes/WORKFLOW.md"),
        QazCommandSpec("sort", emptyList(), QazCmdGroup.CORE, "sort [-r] [-u] [-n] [file]", "Sort lines alphabetically or numerically", acceptsStdin = true, example = "sort -u notes/WORKFLOW.md"),
        QazCommandSpec("uniq", emptyList(), QazCmdGroup.CORE, "uniq [-c] [-i] [file]", "Filter or count repeated lines", acceptsStdin = true, example = "uniq -c notes/WORKFLOW.md"),
        QazCommandSpec("cut", emptyList(), QazCmdGroup.CORE, "cut -d<delim> -f<1-based> [file]", "Extract delimited columns from lines or stdin", acceptsStdin = true, example = "echo \"a,b,c\" | cut -d, -f2"),
        QazCommandSpec("tr", emptyList(), QazCmdGroup.CORE, "tr <from> <to>", "Translate characters or convert case (:upper:/:lower:)", acceptsStdin = true, example = "echo \"qaz\" | tr a-z A-Z"),
        QazCommandSpec("tee", emptyList(), QazCmdGroup.CORE, "tee [-a] <file>", "Write piped stdin to a tier file while passing output forward", acceptsStdin = true, example = "qaz-info | tee notes/sysinfo.txt"),
        QazCommandSpec("touch", emptyList(), QazCmdGroup.CORE, "touch <file>", "Create empty file or update timestamp", example = "touch notes/scratch.txt"),
        QazCommandSpec("mkdir", emptyList(), QazCmdGroup.CORE, "mkdir <dir>", "Create directory inside active writable tier", example = "mkdir logs"),
        QazCommandSpec("rm", emptyList(), QazCmdGroup.CORE, "rm <path>", "Delete file or directory inside writable tier", example = "rm notes/scratch.txt"),
        QazCommandSpec("find", emptyList(), QazCmdGroup.CORE, "find [pattern]", "Recursively search entries inside active tier", example = "find .md"),
        QazCommandSpec("tree", emptyList(), QazCmdGroup.CORE, "tree", "Render visual directory tree of active tier"),
        QazCommandSpec("stat", emptyList(), QazCmdGroup.CORE, "stat <path>", "Show metadata, permissions, and SHA-256 checksum", example = "stat notes/WORKFLOW.md"),
        QazCommandSpec("base64", emptyList(), QazCmdGroup.CORE, "base64 [-d] [file|text]", "Encode or decode Base64 from file, arg, or stdin", acceptsStdin = true, example = "echo \"QAZ\" | base64"),
        QazCommandSpec("sha256sum", emptyList(), QazCmdGroup.CORE, "sha256sum [file]", "Compute SHA-256 digest of file or piped stdin", acceptsStdin = true, example = "sha256sum notes/WORKFLOW.md"),
        QazCommandSpec("hexdump", emptyList(), QazCmdGroup.CORE, "hexdump <file>", "Render formatted hex + ASCII byte table", example = "hexdump notes/WORKFLOW.md"),
        QazCommandSpec("tar", emptyList(), QazCmdGroup.CORE, "tar [-cf|-tf|-xf] [archive.zip]", "Pack, list, or zip-slip-safe extract Tier 4 volumes", example = "tar"),

        // SESSION & MULTIPLEX
        QazCommandSpec("clear", emptyList(), QazCmdGroup.SESSION, "clear", "Clear active terminal pane scrollback"),
        QazCommandSpec("alias", emptyList(), QazCmdGroup.SESSION, "alias [name=\"cmd\"]", "List or define shell command aliases", example = "alias ll=\"ls -la\""),
        QazCommandSpec("qaz-tier", emptyList(), QazCmdGroup.SESSION, "qaz-tier <1|2|3|4>", "Switch active isolation tier (L1..L4)", example = "qaz-tier 3"),
        QazCommandSpec("qaz-theme", emptyList(), QazCmdGroup.SESSION, "qaz-theme [list|set <name>]", "Inspect or apply terminal color chroma preset", example = "qaz-theme list"),
        QazCommandSpec("qaz-profile", emptyList(), QazCmdGroup.SESSION, "qaz-profile [list|new <id>]", "Open or inspect shell workspace profiles (Dev L3, Python L4, SecDev, Storage)", example = "qaz-profile list"),
        QazCommandSpec("help", listOf("qaz-help"), QazCmdGroup.SESSION, "help [--all|--json|<group>|<cmd>]", "Show grouped command reference, JSON spec, or man detail", example = "help --all"),
        QazCommandSpec("apropos", emptyList(), QazCmdGroup.SESSION, "apropos <keyword>", "Search commands and aliases by keyword", example = "apropos sparse"),

        // SYSTEM & NET
        QazCommandSpec("qaz-info", emptyList(), QazCmdGroup.SYSTEM, "qaz-info", "Kernel, ABI, active tier, X11, and AI bridge summary"),
        QazCommandSpec("qaz-stat", listOf("qaz-top"), QazCmdGroup.SYSTEM, "qaz-stat", "Live JVM memory, thermal, battery, and mount telemetry"),
        QazCommandSpec("qaz-net", listOf("ifconfig", "ip"), QazCmdGroup.SYSTEM, "qaz-net", "Network transport, DNS, IPv4 prefix, and loopback status"),
        QazCommandSpec("qaz-dns", emptyList(), QazCmdGroup.SYSTEM, "qaz-dns <host>", "Resolve A/AAAA DNS records for hostname", example = "qaz-dns example.com"),
        QazCommandSpec("qaz-ping", listOf("ping"), QazCmdGroup.SYSTEM, "qaz-ping <host[:port]>", "Probe TCP/ICMP latency to loopback or host", example = "qaz-ping 127.0.0.1:11434"),
        QazCommandSpec("qaz-curl", listOf("curl"), QazCmdGroup.SYSTEM, "qaz-curl <https://url>", "Fetch HTTP/HTTPS endpoint headers and body", example = "qaz-curl https://example.com"),
        QazCommandSpec("uname", emptyList(), QazCmdGroup.SYSTEM, "uname [-a]", "Print QAZ Gemstone OS kernel & CPU ABI", example = "uname -a"),
        QazCommandSpec("id", emptyList(), QazCmdGroup.SYSTEM, "id", "Show UID, PID, active tier, and bridge mode"),
        QazCommandSpec("env", emptyList(), QazCmdGroup.SYSTEM, "env", "Show shell and persistent Tier 2 environment variables"),
        QazCommandSpec("df", emptyList(), QazCmdGroup.SYSTEM, "df", "Report host filesystem space & per-tier footprint"),
        QazCommandSpec("free", emptyList(), QazCmdGroup.SYSTEM, "free", "Report JVM heap & native VmRSS memory utilization"),
        QazCommandSpec("ps", emptyList(), QazCmdGroup.SYSTEM, "ps", "Snapshot active PTY, compositor, and engine tasks"),
        QazCommandSpec("which", emptyList(), QazCmdGroup.SYSTEM, "which <cmd>", "Identify builtin, Linux tool, X11 applet, or /system/bin binary", example = "which python"),
        QazCommandSpec("uptime", emptyList(), QazCmdGroup.SYSTEM, "uptime", "Device and QAZ process uptime"),
        QazCommandSpec("date", emptyList(), QazCmdGroup.SYSTEM, "date [-u]", "Current local or UTC ISO-8601 timestamp", example = "date -u"),
        QazCommandSpec("qaz-diag", listOf("diag"), QazCmdGroup.SYSTEM, "qaz-diag [status|export|clear]", "Inspect error consent log, archive integrity, or export privacy-safe bundle", example = "qaz-diag status"),
        QazCommandSpec("qaz-win11", listOf("win11"), QazCmdGroup.SYSTEM, "qaz-win11 [status|wsl-path <p>|win-path <p>|snap <layout>|winget|powershell]", "Windows 11 WSA/WSL2 bridge, Snap Layouts (Win+Z), and WinGet AI script generator", example = "qaz-win11 status"),
        QazCommandSpec("qaz-platform", listOf("multiplatform"), QazCmdGroup.SYSTEM, "qaz-platform [status|list|target <name>|path <p>|script <name>|export|qphase]", "Multi-platform support matrix (Android, ChromeOS/DeX, Win11, Linux, macOS, Web)", example = "qaz-platform status"),
        QazCommandSpec("qaz-qphase", listOf("qaz-release-gate"), QazCmdGroup.SYSTEM, "qaz-qphase [status|manifests|sbom|support-bundle]", "Inspect Q0–Q18 Master Plan closure, per-platform release manifests, unbundled SBOM, and redacted support bundle", example = "qaz-qphase status"),
        QazCommandSpec("qaz-phase", listOf("qphase"), QazCmdGroup.SYSTEM, "qaz-phase [status|list|<0..50>]", "Inspect QAZ Qphase 00–50 Masterplan checklist, version reset truth, and active milestones", example = "qaz-phase status"),
        QazCommandSpec("qaz-evolution", listOf("qevolution"), QazCmdGroup.SYSTEM, "qaz-evolution [status|remaster|era <1..10>]", "Inspect Step 50 Q Evolution Phase (QE.00 Mandatory Full-App Remaster + 1,000 evolutionary steps)", example = "qaz-evolution remaster"),
        QazCommandSpec("qaz-bus", listOf("bus", "trace"), QazCmdGroup.SYSTEM, "qaz-bus [status|tail [N]|filter <domain>|export|replay|clear]", "Inspect Qphase 10 Unified Subsystem Event Bus ring buffer, JSON trace export, and deterministic SHA-256 replay", example = "qaz-bus status"),
        QazCommandSpec("qaz-snapshot", listOf("snapshot", "profile-snap"), QazCmdGroup.SYSTEM, "qaz-snapshot [ls|save <name>|diff <a> <b>|restore <name>|del <name>]", "Qphase 11 deterministic Workspace Profile Snapshots (save, structural diff, 1-tap restore)", example = "qaz-snapshot ls"),
        QazCommandSpec("qaz-search", listOf("tier-search"), QazCmdGroup.CORE, "qaz-search <query> [L2|L3|L4|ALL]", "Qphase 13 offline Tier-scoped full-text search indexer across L2/L3/L4 code and Markdown", example = "qaz-search QAZ ALL"),
        QazCommandSpec("qaz-saf", listOf("saf-watchdog"), QazCmdGroup.BRIDGE, "qaz-saf [status|audit]", "Qphase 14 SAF Grant Health Watchdog detecting stale or revoked document tree URIs", example = "qaz-saf status"),
        QazCommandSpec("qaz-outline", listOf("qaz-lint"), QazCmdGroup.SECDEV, "qaz-outline <file>", "Qphase 15 Vim Symbol Outline & Python/code safety lint gutter inspection", example = "qaz-outline scripts/hello.py"),
        QazCommandSpec("qaz-atlas", listOf("qaz-icon-atlas"), QazCmdGroup.SYSTEM, "qaz-atlas [status|families|style <name>|mood <name>|ship <name>|fx <name>|verify]", "Inspect the 7-sheet / 190-entry QAZ 4K Icon Atlas Pack, verify crop/badge rules, and test orthogonal Mood vs Mascot Style state", example = "qaz-atlas status"),
        QazCommandSpec("qaz-sbom", listOf("sbom"), QazCmdGroup.SYSTEM, "qaz-sbom", "Audit manifest permissions and dependency SBOM inventory"),
        QazCommandSpec("qaz-trust", listOf("trust"), QazCmdGroup.SECDEV, "qaz-trust", "Inspect manifest security audit, strict offline-only status, isolation boundary, and audit log count"),

        // BRIDGE & HYBRID STORAGE
        QazCommandSpec(
            name = "storage",
            aliases = listOf("qaz-storage"),
            group = QazCmdGroup.BRIDGE,
            usage = "storage [status|--boot-check|resize <GB>|flush|ls [path]|cat <path>|write <path> <text>|mkdir <path>|mv <src> <dst>|chmod <mode> <path>|rm <path>]",
            summary = "Hybrid SQLite WAL 5.0 GB sparse container & pre-boot StatFs probe",
            detail = "Inspects host storage headroom, manages /sparse virtual files inside Tier 4 volumes/, and flushes WAL checkpoints.",
            example = "storage status",
        ),
        QazCommandSpec(
            name = "mount",
            aliases = listOf("qaz-mount"),
            group = QazCmdGroup.BRIDGE,
            usage = "mount [--tiers|--sparse]",
            summary = "Display /sparse, parallel /host/L1..L4 tier mounts, and SAF folders",
            example = "mount",
        ),
        QazCommandSpec(
            name = "boot-chain",
            aliases = listOf("boot"),
            group = QazCmdGroup.BRIDGE,
            usage = "boot-chain [--list|--run]",
            summary = "Run or inspect the 5-stage QAZ rootless boot & IPC verification sequence",
            example = "boot-chain --run",
        ),
        QazCommandSpec(
            name = "userspace",
            aliases = listOf("rootfs"),
            group = QazCmdGroup.BRIDGE,
            usage = "userspace [status|ls [path]|check|env]",
            summary = "Rootless container bridge for isolated shell and /sparse filesystem checks",
            example = "userspace status",
        ),
        QazCommandSpec(
            name = "host-open",
            aliases = listOf("qaz-open"),
            group = QazCmdGroup.BRIDGE,
            usage = "host-open <route|linux-app|x11-app> [--freeform]",
            summary = "Bridge terminal directly to any QAZ workspace module or floating window",
            example = "host-open qazdisk",
        ),
        QazCommandSpec("qaz-rescue", emptyList(), QazCmdGroup.BRIDGE, "qaz-rescue", "Verify integrity across all 4 isolated storage tiers"),
        QazCommandSpec("qaz-pkg", emptyList(), QazCmdGroup.BRIDGE, "qaz-pkg [list|check|update|upgrade [name|--all]|info <name>|search <q>|install <name>|remove <name>]", "Manage QAZ Desktop packages and repository updates", example = "qaz-pkg check"),

        // SECDEV & DEBUG
        QazCommandSpec("qaz-jwt", emptyList(), QazCmdGroup.SECDEV, "qaz-jwt <token>", "Decode JWT header/payload and flag alg=none/exp risks", acceptsStdin = true, example = "qaz-jwt "),
        QazCommandSpec("qaz-b64", emptyList(), QazCmdGroup.SECDEV, "qaz-b64 <enc|dec|urlenc|urldec> <text>", "Encode or decode standard / URL-safe Base64", acceptsStdin = true, example = "qaz-b64 enc "),
        QazCommandSpec("qaz-hmac", emptyList(), QazCmdGroup.SECDEV, "qaz-hmac <sha256|sha512> <key> <msg>", "Compute keyed HMAC signature", example = "qaz-hmac sha256 "),
        QazCommandSpec("qaz-hash", listOf("hash"), QazCmdGroup.SECDEV, "hash <sha256|sha512|sha1|md5> [text|file]", "Hash text, file, or piped stdin", acceptsStdin = true, example = "echo \"gemstone\" | hash sha256"),
        QazCommandSpec("qaz-tls", emptyList(), QazCmdGroup.SECDEV, "qaz-tls <host[:port]>", "Inspect TLS protocol, cipher suite, and X.509 certificate", example = "qaz-tls example.com"),
        QazCommandSpec("qaz-audit", emptyList(), QazCmdGroup.SECDEV, "qaz-audit <https://url>", "Audit OWASP HTTP security response headers", example = "qaz-audit https://example.com"),
        QazCommandSpec("qaz-proc", emptyList(), QazCmdGroup.SECDEV, "qaz-proc [summary|status|maps|meminfo|cpuinfo|selinux]", "Inspect process telemetry and SELinux context", example = "qaz-proc summary"),
        QazCommandSpec("qaz-lint", emptyList(), QazCmdGroup.SECDEV, "qaz-lint <file>", "Static secret/safety linter for tier files or piped stdin", acceptsStdin = true, example = "qaz-lint notes/WORKFLOW.md"),
        QazCommandSpec("qaz-diff", emptyList(), QazCmdGroup.SECDEV, "qaz-diff <fileA> <fileB>", "Unified line diff between two container files", example = "qaz-diff "),
        QazCommandSpec("qaz-env", emptyList(), QazCmdGroup.SECDEV, "qaz-env [list|set <K> <V>|unset <K>]", "Persist environment variables in Tier 2 shell config", example = "qaz-env list"),

        // TOOLS, APPS & AI
        QazCommandSpec("qaz-jq", emptyList(), QazCmdGroup.TOOLS, "qaz-jq [file]", "Pretty-print & validate JSON from file or piped stdin", acceptsStdin = true, example = "qaz-jq "),
        QazCommandSpec("qaz-csv", emptyList(), QazCmdGroup.TOOLS, "qaz-csv [file]", "Render aligned ASCII table from CSV file or piped stdin", acceptsStdin = true, example = "qaz-csv "),
        QazCommandSpec("vim", emptyList(), QazCmdGroup.TOOLS, "vim [file]", "Open file in modal Vim Editor", example = "vim notes/WORKFLOW.md"),
        QazCommandSpec("python", listOf("python3"), QazCmdGroup.TOOLS, "python [-c code|repl [stmt]|file]", "Run Python or launch interactive Python REPL inside Tier 4 container", example = "python repl 2 + 2"),
        QazCommandSpec("repl", listOf("pyrepl", "python-repl"), QazCmdGroup.TOOLS, "repl [expr|vars()|reset|ui]", "Stateful Tier 4 Python REPL with persistent vars, defs, classes & history", example = "repl x = 21 * 2"),
        QazCommandSpec("qaz-cpp", listOf("g++", "clang++", "c++"), QazCmdGroup.TOOLS, "qaz-cpp [diag|lint|-c code|file.cpp]", "C++20 sandbox diagnostics, lint, and runner", example = "qaz-cpp diag"),
        QazCommandSpec("qaz-x11", emptyList(), QazCmdGroup.TOOLS, "qaz-x11 <xclock|xsysmon|xcalc|xdraw|xplot|xhex>", "Launch vector X11 applet on DISPLAY=:0", example = "qaz-x11 xclock"),
        QazCommandSpec("qaz-wm", listOf("wm", "x11wm"), QazCmdGroup.TOOLS, "qaz-wm [status|list|open|spawn <app>|focus <id|app>|tile|cascade|float|ws <1..4>|min|max|shade|snap <left|right>|close <id|app>]", "Manage QAZWM multi-window X11 compositor on DISPLAY=:0 (workspaces 1..4, tiling, focus)", example = "qaz-wm tile"),
        QazCommandSpec("qaz-llm", listOf("qaz-companion"), QazCmdGroup.TOOLS, "qaz-llm [ask|scan|scan-ports|selftest|driver|phi3|models|verify|starter|probe|status]", "Offline GGUF/Phi-3 AI Companion & loopback bridge", example = "qaz-llm status"),
        QazCommandSpec("qaz-rag", listOf("rag"), QazCmdGroup.TOOLS, "qaz-rag <query> [L3|L4|ALL]", "Local offline RAG document chunking & provenance citations across Tier 3/4", example = "qaz-rag QAZ"),
        QazCommandSpec("qaz-persona-lab", listOf("persona-lab"), QazCmdGroup.TOOLS, "qaz-persona-lab [run|list]", "Run deterministic QAZ vs Vera Bishop policy-contract and identity-separation checks", example = "qaz-persona-lab run"),
        QazCommandSpec("qaz-kvsim", listOf("kvsim"), QazCmdGroup.TOOLS, "qaz-kvsim [smollm2|tinyllama|phi3] [Q3_K_M|Q4_K_M|Q8_0] [ctx] [availMb]", "Simulate GGUF weights, KV-cache RAM budget & thermal envelope before loading", example = "qaz-kvsim phi3 Q4_K_M 2048 4096"),
        QazCommandSpec("qaz-foundry-queue", listOf("foundry-queue"), QazCmdGroup.TOOLS, "qaz-foundry-queue [list|enqueue <path> <sha256>|verify <id>|pause <id>|resume <id>|clear]", "Manage resumable Model Foundry SHA-256 verification queue & audit ledger", example = "qaz-foundry-queue list"),
        QazCommandSpec("qaz-tool-ledger", listOf("tool-ledger"), QazCmdGroup.TOOLS, "qaz-tool-ledger [list|preview <cmd>|propose <cmd>|approve <id>|deny <id>|clear]", "Dry-run preview and explicit approval/denial audit ledger for companion tool calls", example = "qaz-tool-ledger list"),
        QazCommandSpec("qaz-amp", listOf("skullgems", "qaz-media"), QazCmdGroup.TOOLS, "qaz-amp [status|play|pause|next|prev|eq|viz|skin|wav|m3u|fav]", "Control SkullGems v1.0 music player & DSP", example = "qaz-amp status"),
        QazCommandSpec("qaz-codec", emptyList(), QazCmdGroup.TOOLS, "qaz-codec", "Inspect hardware MediaCodec audio decoders"),
        QazCommandSpec("qaz-plugin", emptyList(), QazCmdGroup.TOOLS, "qaz-plugin", "List active declarative QAZ system plugins"),
        QazCommandSpec("qaz-icongen", emptyList(), QazCmdGroup.TOOLS, "qaz-icongen <App Name>", "Generate borderless QAZ Glass Medallion icon spec", example = "qaz-icongen QAZ Disk"),
        QazCommandSpec("qaz-msg", listOf("messenger"), QazCmdGroup.TOOLS, "qaz-msg", "Open QAZ Messenger channels"),
        QazCommandSpec("qaz-apps", emptyList(), QazCmdGroup.TOOLS, "qaz-apps", "Open Android Applications Place"),
        QazCommandSpec("qaz-power", listOf("power", "qaz-hud", "hud"), QazCmdGroup.TOOLS, "qaz-power", "Open Power Manager & HUD telemetry"),
        QazCommandSpec("qaz-audio", emptyList(), QazCmdGroup.TOOLS, "qaz-audio", "Show audio synth pack settings"),
        QazCommandSpec("qaz-reveal", listOf("qaz-intro"), QazCmdGroup.TOOLS, "qaz-reveal", "Replay Nebula Glass desktop reveal animation"),
        QazCommandSpec("qaz-screensaver", listOf("screensaver"), QazCmdGroup.TOOLS, "qaz-screensaver", "Launch QAZ Bubble Slingshot Screensaver Arena"),
        QazCommandSpec("qaz-gems", listOf("qaz-arcade", "hidden-gems"), QazCmdGroup.TOOLS, "qaz-gems", "Launch isolated Hidden GEMS QAZ Shuttle Arcade & Bubble Ocarina"),
        QazCommandSpec("qaz-mood", listOf("mood"), QazCmdGroup.TOOLS, "qaz-mood [neutral|happy|excited|surprised|frustrated|disappointed|shielded|celebrating|clear]", "Switch or clear live QAZ Companion Orb graphical mood expression", example = "qaz-mood celebrating"),
        QazCommandSpec("qaz-ocarina", listOf("ocarina"), QazCmdGroup.TOOLS, "qaz-ocarina [open|c5..d6] [low|normal|high] [ceramic|crystal|nebula|chime]", "Open Bubble Ocarina Studio or synthesize musical PCM note (Touch-Only, 0 stored audio)", example = "qaz-ocarina open"),
        QazCommandSpec("qaz-scene", listOf("scene"), QazCmdGroup.SESSION, "qaz-scene [list|apply <study_sanctuary|terminal_focus|arcade_nebula|calm_night|high_contrast_rescue>]", "Inspect or apply QAZ Workspace Scene Profile (motion, audio, contrast, layout)", example = "qaz-scene apply study_sanctuary"),
        QazCommandSpec("qaz-arrange", listOf("arrange"), QazCmdGroup.SESSION, "qaz-arrange [preview|apply|undo]", "Non-destructive desktop cluster preview, tidy apply, and 1-tap Undo", example = "qaz-arrange preview"),
        QazCommandSpec("qaz-palette", listOf("palette"), QazCmdGroup.TOOLS, "qaz-palette [status|mascot|ship]", "Extract dominant accent hues from active 4K Atlas Mascot or Bubble Ship to harmonize Nebula Glass", example = "qaz-palette mascot"),
        QazCommandSpec("qaz-atlas-inspect", listOf("atlas-inspect"), QazCmdGroup.TOOLS, "qaz-atlas-inspect [audit|<assetId>|override <role> <assetId>|clear-overrides]", "Inspect 4K Icon Atlas pixel-grid crop coordinates, label exclusion, edge alpha & role overrides", example = "qaz-atlas-inspect audit"),
        QazCommandSpec("qaz-orb-state", listOf("orb-state"), QazCmdGroup.TOOLS, "qaz-orb-state [status|idle|focused|coding|music|arcade_victory|thermal_warning|shielded] [--reduced-motion|--thermal]", "Drive QAZ Companion Orb Mood State Machine with zero-idle-CPU & Mascot Style invariance", example = "qaz-orb-state coding"),
        QazCommandSpec("qaz-space", listOf("spaces"), QazCmdGroup.SESSION, "qaz-space [list|switch <1..4>|rename <1..4> <label>|pin <1..4> <appId>|unpin <1..4> <appId>|reset]", "Manage Desktop Mode Multi-Workspace Virtual Desktops (Spaces 1–4)", example = "qaz-space switch 2"),
        QazCommandSpec("qaz-snap", listOf("snap"), QazCmdGroup.SESSION, "qaz-snap [list|snap <id> <left|right|tl|tr|bl|br|center|max>|min <id>|restore <id>|cycle|close <id>]", "Manage Freeform Window Snap Zones, Tiling Shortcuts & Z-Order Deck", example = "qaz-snap snap terminal left"),
        QazCommandSpec("qaz-ocarina-studio", listOf("ocarina-loop"), QazCmdGroup.TOOLS, "qaz-ocarina-studio [status|rec <note> <hz> [track]|patch <id>|save|scale <id> [note hz]|export <scale>]", "Bubble Ocarina 3-track touch-only loop recorder, synth patch bank & scale trainer (0 raw audio)", example = "qaz-ocarina-studio status"),
        QazCommandSpec("qaz-campaign", listOf("hangar"), QazCmdGroup.TOOLS, "qaz-campaign [status|clear <1..5>|hangar|equip <unlockId>|reset]", "Hidden GEMS multi-stage wave director, boss phases & offline GEM Ship Hangar cosmetics", example = "qaz-campaign status"),
        QazCommandSpec("qaz-eq", listOf("skullgems-eq"), QazCmdGroup.TOOLS, "qaz-eq [status|preset <id>|save <name>|thermal <cool|moderate|severe>|add <title> <path>|export <name>]", "SkullGems 10-band parametric EQ, thermal FFT governor & offline M3U/JSON playlist builder", example = "qaz-eq preset cyberdeck_bass"),
        QazCommandSpec("qaz-vault", listOf("msg-vault"), QazCmdGroup.SECDEV, "qaz-vault [list|templates|add <pass> <template> <text>|open <id> <pass>|export <id> <pass>]", "QAZ Messenger AES-256-GCM encrypted local notes vault & structured engineering templates", example = "qaz-vault list"),
        QazCommandSpec("qaz-xplot", listOf("xplot"), QazCmdGroup.TOOLS, "qaz-xplot <v1,v2,v3,...>", "X11 vector data grapher (DISPLAY=:0) parsing CSV/numeric series with ASCII sparkline", example = "qaz-xplot 10,24,18,35,42"),
        QazCommandSpec("qaz-xhex", listOf("xhex"), QazCmdGroup.TOOLS, "qaz-xhex <relative_file_or_text>", "X11 binary/hex inspector (DISPLAY=:0) with magic-byte signature detection", example = "qaz-xhex notes/WORKFLOW.md"),
        QazCommandSpec("qaz-cpp-proj", listOf("cpp-proj"), QazCmdGroup.TOOLS, "qaz-cpp-proj [scaffold <name> [math_vector|ring_buffer|hash_bench]|analyze <name>]", "C++20 multi-file project templates, #include header graph & UB/bounds safety analyzer", example = "qaz-cpp-proj scaffold vec_demo math_vector"),
        QazCommandSpec("qaz-fim", listOf("fim"), QazCmdGroup.SECDEV, "qaz-fim [seal|verify|chain]", "SecDev offline File Integrity Monitor & tamper-evident SHA-256 hash chain ledger", example = "qaz-fim verify"),
        QazCommandSpec("qaz-bkdiff", listOf("bkdiff"), QazCmdGroup.SECDEV, "qaz-bkdiff [ls|create <pass> [name]|verify <file.qazbk1> <pass>]", "Incremental AES-256-GCM encrypted .qazbk1 backup diff & key-check wizard", example = "qaz-bkdiff ls"),
        QazCommandSpec("qaz-governor", listOf("governor"), QazCmdGroup.SYSTEM, "qaz-governor [status|cool|warm|throttle|rescue|eval <bat%> <thermal0..4> <frameMs>]", "Real-time thermal, battery & frame-jank budget governor for blur, FFT & AI threads", example = "qaz-governor status"),
        QazCommandSpec("qaz-hwprofile", listOf("hwprofile"), QazCmdGroup.SYSTEM, "qaz-hwprofile [status|export]", "Honest rootless hardware, ABI, JVM & sensor capability profiler + JSON/MD exporter", example = "qaz-hwprofile status"),
        QazCommandSpec("qaz-cmd", listOf("ctrlk", "fuzzy"), QazCmdGroup.SESSION, "qaz-cmd [<query>|shortcuts]", "Global Ctrl+K fuzzy command palette across apps, CLI, Python modules & Qphases + shortcut sheet", example = "qaz-cmd fim"),
        QazCommandSpec("qaz-a11y", listOf("a11y"), QazCmdGroup.SYSTEM, "qaz-a11y [audit [fontScale]|export]", "WCAG 2.1 contrast, 48dp touch-target, TalkBack & 1.0x–2.0x dynamic font-scale auditor", example = "qaz-a11y audit 2.0"),
        QazCommandSpec("qaz-layout", listOf("adaptive-layout"), QazCmdGroup.SESSION, "qaz-layout [status|phone|foldable|tablet|desktop]", "Adaptive tablet, foldable hinge posture & external desktop canonical layout resolver", example = "qaz-layout foldable"),
        QazCommandSpec("qaz-plugin-guard", listOf("plugin-guard"), QazCmdGroup.SECDEV, "qaz-plugin-guard [status|trip <pluginId>|rollback <pluginId>]", "Declarative zero-DCL plugin quota monitor, auto-quarantine & 1-tap rollback", example = "qaz-plugin-guard status"),
        QazCommandSpec("qaz-wiki", listOf("drills"), QazCmdGroup.SESSION, "qaz-wiki [list|search <q>|read <id>|complete <id>]", "Searchable offline QAZ documentation wiki & guided terminal drills", example = "qaz-wiki list"),
        QazCommandSpec("qaz-repair", listOf("tier-repair"), QazCmdGroup.SYSTEM, "qaz-repair [status|fix <L1|L2|L3|L4|ALL>|reset-prefs|export]", "Bootloader recovery diagnostics suite with non-destructive tier repair & redacted log export", example = "qaz-repair status"),
        QazCommandSpec("qaz-contracts", listOf("contracts"), QazCmdGroup.SYSTEM, "qaz-contracts [verify|sample]", "Android-free platform-neutral contract serialization & forward-compatibility suite", example = "qaz-contracts verify"),
        QazCommandSpec("qaz-pkg-spec", listOf("pkg-spec"), QazCmdGroup.TOOLS, "qaz-pkg-spec [win11|linux|export]", "Generate reproducible Windows 11 (.msi) and Linux (.deb) packaging manifests & PTY contracts", example = "qaz-pkg-spec win11"),
        QazCommandSpec("qaz-pwa-pair", listOf("pwa-pair"), QazCmdGroup.SECDEV, "qaz-pwa-pair [status|start|selftest|revoke]", "Opt-in local-loopback HMAC-SHA256 read-only PWA pairing protocol with replay protection", example = "qaz-pwa-pair status"),
        QazCommandSpec("qaz-bench", listOf("bench"), QazCmdGroup.SYSTEM, "qaz-bench [run|history]", "Automated wall-clock performance regression benchmarks for Atlas, Fuzzy CLI, Python & SHA-256", example = "qaz-bench run"),
        QazCommandSpec("qaz-evidence", listOf("evidence-pack"), QazCmdGroup.SECDEV, "qaz-evidence [masterplan|release|inject-failure [checkId]]", "Generate SHA-256 Pre-Evolution Pack or run P11 Masterplan Evidence Gate & P12 Release Readiness", example = "qaz-evidence"),
        QazCommandSpec("qaz-remaster", listOf("remaster"), QazCmdGroup.SYSTEM, "qaz-remaster [audit|trim-cache|seal-snapshot]", "Run QE.00 Full-App Remaster Gate audit, trim 4K Atlas LRU cache, or seal qaz-workspace-snapshot-v1", example = "qaz-remaster audit"),
        QazCommandSpec("qaz-qe-flow", listOf("qe-flow"), QazCmdGroup.SYSTEM, "qaz-qe-flow [status|audit|record <stream> <from> <to>|reset]", "QE.0001–QE.0010 StateFlow lifecycle invariants, collector ceilings & thermal cadence auditor", example = "qaz-qe-flow audit"),
        QazCommandSpec("qaz-qe-contain", listOf("qe-contain"), QazCmdGroup.SECDEV, "qaz-qe-contain [status|probe|check <L1|L2|L3|L4> <path>]", "QE.0011–QE.0020 Canonical L1–L4 tier path containment guard & 10-vector adversarial probe suite", example = "qaz-qe-contain probe"),
        QazCommandSpec("qaz-qe-redact", listOf("qe-redact"), QazCmdGroup.SECDEV, "qaz-qe-redact [status|selftest|capture <INFO|WARN|ERROR> <msg>|clear]", "QE.0021–QE.0030 Structured error telemetry secret/path redactor & checksummed JSONL log", example = "qaz-qe-redact selftest"),
        QazCommandSpec("qaz-qe-boot", listOf("qe-boot"), QazCmdGroup.SYSTEM, "qaz-qe-boot [verify|drill|cert]", "QE.0031–QE.0040 Deterministic 6-stage boot recovery verification & SHA-256 recovery certificate", example = "qaz-qe-boot verify"),
        QazCommandSpec("qaz-qe-persist", listOf("qe-persist"), QazCmdGroup.TOOLS, "qaz-qe-persist [status|selftest|bench]", "QE.0041–QE.0050 Atomic JSON & checksummed JSONL writer with corruption quarantine & rotation benchmark", example = "qaz-qe-persist bench"),
        QazCommandSpec("qaz-qe-mem", listOf("qe-mem"), QazCmdGroup.SYSTEM, "qaz-qe-mem [status|audit|trim|stress]", "QE.0051–QE.0060 Memory-bounded LRU cache governance with thermal budget scaling & Atlas cache trim", example = "qaz-qe-mem audit"),
        QazCommandSpec("qaz-qe-jobs", listOf("qe-jobs"), QazCmdGroup.SYSTEM, "qaz-qe-jobs [status|audit|drill]", "QE.0061–QE.0070 Coroutine cancellation discipline, structured scope guards & thermal concurrency cap", example = "qaz-qe-jobs drill"),
        QazCommandSpec("qaz-qe-contracts", listOf("qe-contracts"), QazCmdGroup.SYSTEM, "qaz-qe-contracts [status|verify|export]", "QE.0071–QE.0080 Android-free platform-neutral contract boundary & forward-compatibility verifier", example = "qaz-qe-contracts verify"),
        QazCommandSpec("qaz-qe-version", listOf("qe-version"), QazCmdGroup.SYSTEM, "qaz-qe-version [verify|simulate <versionCode>|export]", "QE.0081–QE.0090 Play Console monotonic versionCode (>=24) & Beta ordinal progression gate", example = "qaz-qe-version verify"),
        QazCommandSpec("qaz-qe-policy", listOf("qe-policy"), QazCmdGroup.SECDEV, "qaz-qe-policy [audit|check-host <host>|export]", "QE.0091–QE.0100 Strict offline-first, loopback-only, zero-DCL & rootless policy enforcement audit", example = "qaz-qe-policy audit"),
        QazCommandSpec("qaz-qe-pystdlib", listOf("qe-pystdlib"), QazCmdGroup.TOOLS, "qaz-qe-pystdlib [audit|module <qaz_name>]", "QE.0101–QE.0110 QAZ Python stdlib 12-module parity, boundary & adversarial edge-case auditor", example = "qaz-qe-pystdlib audit"),
        QazCommandSpec("qaz-qe-pypkg", listOf("qe-pypkg"), QazCmdGroup.TOOLS, "qaz-qe-pypkg [audit|resolve <module>|scaffold <pkg_name>]", "QE.0111–QE.0120 Tier 4 virtual package & import resolver with canonical containment & cycle guard", example = "qaz-qe-pypkg audit"),
        QazCommandSpec("qaz-qe-pynb", listOf("qe-pynb"), QazCmdGroup.TOOLS, "qaz-qe-pynb [audit|diff]", "QE.0121–QE.0130 Interactive notebook cell execution, SHA-256 fingerprinting & Markdown diff export", example = "qaz-qe-pynb diff"),
        QazCommandSpec("qaz-qe-pybridge", listOf("qe-pybridge"), QazCmdGroup.TOOLS, "qaz-qe-pybridge [audit|status]", "QE.0131–QE.0140 Live contract verification across all 6 QAZ app-bridge Python modules", example = "qaz-qe-pybridge audit"),
        QazCommandSpec("qaz-qe-pybudget", listOf("qe-pybudget"), QazCmdGroup.TOOLS, "qaz-qe-pybudget [profile|drill-runaway|status]", "QE.0141–QE.0150 Thermal-governed Python execution step budget, runaway-loop kill & profiler", example = "qaz-qe-pybudget profile"),
        QazCommandSpec("qaz-qe-pyast", listOf("qe-pyast"), QazCmdGroup.TOOLS, "qaz-qe-pyast [audit|lint <code>]", "QE.0151–QE.0160 AST-aware Python syntax diagnostics, delimiter balance & security lint rules", example = "qaz-qe-pyast audit"),
        QazCommandSpec("qaz-qe-pydata", listOf("qe-pydata"), QazCmdGroup.TOOLS, "qaz-qe-pydata [audit|demo|export]", "QE.0161–QE.0170 Pure-Kotlin Dataframe-lite CSV/JSON tabular filter, sort, aggregate & export", example = "qaz-qe-pydata audit"),
        QazCommandSpec("qaz-qe-pycrypto", listOf("qe-pycrypto"), QazCmdGroup.SECDEV, "qaz-qe-pycrypto [audit|sha256 <text>]", "QE.0171–QE.0180 SHA-256/512 KAT, HMAC-SHA256, PBKDF2 & AES-256-GCM tamper-proof recipes", example = "qaz-qe-pycrypto audit"),
        QazCommandSpec("qaz-qe-pytext", listOf("qe-pytext"), QazCmdGroup.TOOLS, "qaz-qe-pytext [audit|check-regex <pattern>]", "QE.0181–QE.0190 ReDoS-safe regex validator, structured log-stream parser & secret redactor", example = "qaz-qe-pytext audit"),
        QazCommandSpec("qaz-qe-pytest", listOf("qe-pytest"), QazCmdGroup.TOOLS, "qaz-qe-pytest [run|audit|export]", "QE.0191–QE.0200 Reproducible Python test runner with SHA-256 run fingerprint & Markdown report", example = "qaz-qe-pytest run"),
        QazCommandSpec("qaz-qe-vt", listOf("qe-vt"), QazCmdGroup.SESSION, "qaz-qe-vt [audit|width <text>|parse <raw>]", "QE.0201–QE.0210 VT100/ANSI 24-bit TrueColor parser, OSC injection blocker & Unicode width fidelity", example = "qaz-qe-vt audit"),
        QazCommandSpec("qaz-qe-mux", listOf("qe-mux"), QazCmdGroup.SESSION, "qaz-qe-mux [audit|status|split <v|h>|new-tab <label>|reset]", "QE.0211–QE.0220 Native QAZ multi-pane terminal tiling & atomic Tier 1 tab session persistence", example = "qaz-qe-mux audit"),
        QazCommandSpec("qaz-qe-pipes", listOf("qe-pipes"), QazCmdGroup.CORE, "qaz-qe-pipes [audit|eval <pipeline>]", "QE.0221–QE.0230 UNIX pipe, redirection & POSIX exit-code chaining semantics with L1 write guard", example = "qaz-qe-pipes audit"),
        QazCommandSpec("qaz-qe-macros", listOf("qe-macros"), QazCmdGroup.SESSION, "qaz-qe-macros [audit|list|preview <recipeId> [args...]]", "QE.0231–QE.0240 Parameterized command macro recipes with injection guard & SHA-256 replay digest", example = "qaz-qe-macros audit"),
        QazCommandSpec("qaz-qe-man", listOf("qe-man"), QazCmdGroup.SESSION, "qaz-qe-man [audit|<cmd>|fuzzy <query>|export]", "QE.0241–QE.0250 Command registry introspection, fuzzy search, offline man pages & Markdown manual", example = "qaz-qe-man audit"),
        QazCommandSpec("qaz-qe-vim", listOf("qe-vim"), QazCmdGroup.TOOLS, "qaz-qe-vim [audit|marks|outline <source>]", "QE.0251–QE.0260 Vim modal editing, multi-buffer marks, bracket balance & symbol outline engine", example = "qaz-qe-vim audit"),
        QazCommandSpec("qaz-qe-cpp", listOf("qe-cpp"), QazCmdGroup.TOOLS, "qaz-qe-cpp [audit|scan <snippet>]", "QE.0261–QE.0270 C++20 sandbox multi-file #include cycle detector, UB scanner & zero-DCL guard", example = "qaz-qe-cpp audit"),
        QazCommandSpec("qaz-qe-inspect", listOf("qe-inspect"), QazCmdGroup.CORE, "qaz-qe-inspect [audit|view <raw>]", "QE.0271–QE.0280 Structured JSON tree, aligned CSV table & key=value stdout inspection views", example = "qaz-qe-inspect audit"),
        QazCommandSpec("qaz-qe-exportlog", listOf("qe-exportlog"), QazCmdGroup.SECDEV, "qaz-qe-exportlog [audit|scrub <text>]", "QE.0281–QE.0290 Secret-redacting terminal session exporter & SHA-256 shareable Markdown log", example = "qaz-qe-exportlog audit"),
        QazCommandSpec("qaz-qe-keys", listOf("qe-keys"), QazCmdGroup.SESSION, "qaz-qe-keys [audit|list|remap <action> <chord>|reset]", "QE.0291–QE.0300 Hardware keyboard chord registry, conflict guard & 48dp pointer ergonomics", example = "qaz-qe-keys audit"),
        QazCommandSpec("qaz-qe-tierquota", listOf("qe-tierquota"), QazCmdGroup.BRIDGE, "qaz-qe-tierquota [audit|status]", "QE.0301–QE.0310 L1–L4 logical isolation boundary audit, disjoint roots & byte quota enforcement", example = "qaz-qe-tierquota audit"),
        QazCommandSpec("qaz-qe-wal", listOf("qe-wal"), QazCmdGroup.BRIDGE, "qaz-qe-wal [audit|compact]", "QE.0311–QE.0320 SQLite WAL sparse container integrity check, TRUNCATE checkpoint & VACUUM compaction", example = "qaz-qe-wal audit"),
        QazCommandSpec("qaz-qe-dualops", listOf("qe-dualops"), QazCmdGroup.CORE, "qaz-qe-dualops [audit|stack|undo]", "QE.0321–QE.0330 DualFiles cross-tier batch copy/move workflows with atomic Tier 1 undo stack", example = "qaz-qe-dualops audit"),
        QazCommandSpec("qaz-qe-saf", listOf("qe-saf"), QazCmdGroup.BRIDGE, "qaz-qe-saf [audit|list]", "QE.0331–QE.0340 SAF document tree grant health detection, guided re-grant & zero broad permissions", example = "qaz-qe-saf audit"),
        QazCommandSpec("qaz-qe-zipguard", listOf("qe-zipguard"), QazCmdGroup.SECDEV, "qaz-qe-zipguard [audit]", "QE.0341–QE.0350 ZIP/archive Zip-Slip traversal, bomb-ratio (>100x), zero-DCL & SHA-256 preflight", example = "qaz-qe-zipguard audit"),
        QazCommandSpec("qaz-qe-diff", listOf("qe-diff"), QazCmdGroup.TOOLS, "qaz-qe-diff [audit]", "QE.0351–QE.0360 Visual unified & side-by-side text/code diffing with binary guard & L3 patch export", example = "qaz-qe-diff audit"),
        QazCommandSpec("qaz-qe-search", listOf("qe-search"), QazCmdGroup.TOOLS, "qaz-qe-search [audit|query <terms>]", "QE.0361–QE.0370 Incremental offline full-text L2–L4 workspace search index with L1 & binary guards", example = "qaz-qe-search audit"),
        QazCommandSpec("qaz-qe-snapshot", listOf("qe-snapshot"), QazCmdGroup.SESSION, "qaz-qe-snapshot [audit]", "QE.0371–QE.0380 Portable SHA-256 workspace snapshot export, non-destructive dry-run & atomic restore", example = "qaz-qe-snapshot audit"),
        QazCommandSpec("qaz-qe-backup", listOf("qe-backup"), QazCmdGroup.SECDEV, "qaz-qe-backup [audit]", "QE.0381–QE.0390 AES-256-GCM + PBKDF2-SHA256 encrypted backup envelopes with tamper & passphrase checks", example = "qaz-qe-backup audit"),
        QazCommandSpec("qaz-qe-trash", listOf("qe-trash"), QazCmdGroup.CORE, "qaz-qe-trash [audit|list|purge]", "QE.0391–QE.0400 14-day soft-delete Trash vault with SHA-256 restore, L1 block & auto-expiry purge", example = "qaz-qe-trash audit"),
        QazCommandSpec("qaz-qe-llamajni", listOf("qe-llamajni"), QazCmdGroup.SYSTEM, "qaz-qe-llamajni [audit|abi]", "QE.0401–QE.0410 Embedded llama.cpp JNI lifecycle, ABI readiness, double-free & zero-DCL audit", example = "qaz-qe-llamajni audit"),
        QazCommandSpec("qaz-qe-loopback", listOf("qe-loopback"), QazCmdGroup.SECDEV, "qaz-qe-loopback [audit|check <url>]", "QE.0411–QE.0420 Loopback 127.0.0.1 bridge isolation, SSRF/userinfo blocking & SSE stream parser", example = "qaz-qe-loopback audit"),
        QazCommandSpec("qaz-qe-foundry", listOf("qe-foundry"), QazCmdGroup.SECDEV, "qaz-qe-foundry [audit|list]", "QE.0421–QE.0430 Starter Model Foundry fail-closed SHA-256 pin verification & zero-bundled-weights gate", example = "qaz-qe-foundry audit"),
        QazCommandSpec("qaz-qe-gguf", listOf("qe-gguf"), QazCmdGroup.TOOLS, "qaz-qe-gguf [audit|plan <quant> <paramsB> <ctx> <ramMb>]", "QE.0431–QE.0440 GGUF v2/v3 header parser, SHA-256 drift rescan & KV-cache quantization fit planner", example = "qaz-qe-gguf audit"),
        QazCommandSpec("qaz-qe-prompttpl", listOf("qe-prompttpl"), QazCmdGroup.TOOLS, "qaz-qe-prompttpl [audit|detect <modelName>]", "QE.0441–QE.0450 Model-specific prompt template fidelity (ChatML/Zephyr/Phi-3/Llama-3) & token sanitization", example = "qaz-qe-prompttpl audit"),
        QazCommandSpec("qaz-qe-personas", listOf("qe-personas"), QazCmdGroup.SECDEV, "qaz-qe-personas [audit|check <prompt>]", "QE.0451–QE.0460 QAZ Core doctrine adherence, Vera Bishop isolation, bleed guard & jailbreak blocker", example = "qaz-qe-personas audit"),
        QazCommandSpec("qaz-qe-aimem", listOf("qe-aimem"), QazCmdGroup.SECDEV, "qaz-qe-aimem [audit]", "QE.0461–QE.0470 Local opt-in AES-256-GCM encrypted companion memory vault with atomic wipe", example = "qaz-qe-aimem audit"),
        QazCommandSpec("qaz-qe-ragidx", listOf("qe-ragidx"), QazCmdGroup.TOOLS, "qaz-qe-ragidx [audit]", "QE.0471–QE.0480 Offline RAG document chunking, lexical ranking & L2–L4 file-line provenance citations", example = "qaz-qe-ragidx audit"),
        QazCommandSpec("qaz-qe-aitools", listOf("qe-aitools"), QazCmdGroup.SECDEV, "qaz-qe-aitools [audit|dryrun <tool> <tier1-4> <path>]", "QE.0481–QE.0490 Consent-gated companion tool dry-run classifier, approval token & injection blocker", example = "qaz-qe-aitools audit"),
        QazCommandSpec("qaz-qe-aibench", listOf("qe-aibench"), QazCmdGroup.SYSTEM, "qaz-qe-aibench [audit|budget <nominal|moderate|severe|critical>]", "QE.0491–QE.0500 Thermal-aware token generation budget & SHA-256 benchmark ledger persistence", example = "qaz-qe-aibench audit"),
        QazCommandSpec("qaz-qe-atlasdec", listOf("qe-atlasdec"), QazCmdGroup.SYSTEM, "qaz-qe-atlasdec [audit|trim]", "QE.0501–QE.0510 7-sheet / 190-sprite 4K Icon Atlas sub-region decode verification & LRU cache budget", example = "qaz-qe-atlasdec audit"),
        QazCommandSpec("qaz-qe-atlasstate", listOf("qe-atlasstate"), QazCmdGroup.SYSTEM, "qaz-qe-atlasstate [audit]", "QE.0511–QE.0520 Orthogonal Mascot Style, runtime Mood, Bubble Ship & arcade-only Combat FX state audit", example = "qaz-qe-atlasstate audit"),
        QazCommandSpec("qaz-qe-nebula", listOf("qe-nebula"), QazCmdGroup.TOOLS, "qaz-qe-nebula [audit]", "QE.0521–QE.0530 Dynamic palette extraction, WCAG AA contrast & thermal-scaled Nebula Glass tint harmony", example = "qaz-qe-nebula audit"),
        QazCommandSpec("qaz-qe-modebound", listOf("qe-modebound"), QazCmdGroup.SESSION, "qaz-qe-modebound [audit]", "QE.0531–QE.0540 Mobile Shell vs QAZ Desktop Mode touch/pointer interaction boundaries & inertia override", example = "qaz-qe-modebound audit"),
        QazCommandSpec("qaz-qe-deskshell", listOf("qe-deskshell"), QazCmdGroup.SESSION, "qaz-qe-deskshell [audit|presets]", "QE.0541–QE.0550 Desktop layout presets, deduplicated workspace dock pinning, folder orbs & atomic save", example = "qaz-qe-deskshell audit"),
        QazCommandSpec("qaz-qe-vdesk", listOf("qe-vdesk"), QazCmdGroup.SESSION, "qaz-qe-vdesk [audit|snap <left|right|max> <w> <h>]", "QE.0551–QE.0560 Multi-workspace virtual desktops (4 spaces), freeform snap tiling & Z-order focus stack", example = "qaz-qe-vdesk audit"),
        QazCommandSpec("qaz-qe-motion", listOf("qe-motion"), QazCmdGroup.SYSTEM, "qaz-qe-motion [audit]", "QE.0561–QE.0570 Stage A bounded entrance reveal (<=300ms) & Stage B 0Hz zero-idle-CPU stillness gate", example = "qaz-qe-motion audit"),
        QazCommandSpec("qaz-qe-themestudio", listOf("qe-themestudio"), QazCmdGroup.TOOLS, "qaz-qe-themestudio [audit]", "QE.0571–QE.0580 Theme Studio WCAG AA/AAA contrast auditing & SHA-256 custom theme pack import/export", example = "qaz-qe-themestudio audit"),
        QazCommandSpec("qaz-qe-adaptive", listOf("qe-adaptive"), QazCmdGroup.SYSTEM, "qaz-qe-adaptive [audit|plan <widthDp> <heightDp>]", "QE.0581–QE.0590 Adaptive Compact/Medium/Expanded WindowSizeClass, foldable hinge & DeX layout planner", example = "qaz-qe-adaptive audit"),
        QazCommandSpec("qaz-qe-brandlint", listOf("qe-brandlint"), QazCmdGroup.SECDEV, "qaz-qe-brandlint [audit|check <text>]", "QE.0591–QE.0600 Branding provenance lint, original QAZ terminology hygiene & Play Store title check", example = "qaz-qe-brandlint audit"),
        QazCommandSpec("qaz-qe-gemsiso", listOf("qe-gemsiso"), QazCmdGroup.SECDEV, "qaz-qe-gemsiso [audit]", "QE.0601–QE.0610 Hidden GEMS virtual workspace isolation, zero-mutation storage guard & snapshot restore", example = "qaz-qe-gemsiso audit"),
        QazCommandSpec("qaz-qe-gemscombat", listOf("qe-gemscombat"), QazCmdGroup.TOOLS, "qaz-qe-gemscombat [audit|wave <1..50>]", "QE.0611–QE.0620 Hidden GEMS shuttle collision physics, boss phase choreography & thermal wave director", example = "qaz-qe-gemscombat audit"),
        QazCommandSpec("qaz-qe-gemshangar", listOf("qe-gemshangar"), QazCmdGroup.TOOLS, "qaz-qe-gemshangar [audit|ships]", "QE.0621–QE.0630 4K Atlas Bubble Ship hangar loadouts, combat FX & atomic offline GEM ledger", example = "qaz-qe-gemshangar audit"),
        QazCommandSpec("qaz-qe-orbphys", listOf("qe-orbphys"), QazCmdGroup.SYSTEM, "qaz-qe-orbphys [audit]", "QE.0631–QE.0640 Companion Orb damped wall-bounce physics, 4-bounce laser trigger & instant capture", example = "qaz-qe-orbphys audit"),
        QazCommandSpec("qaz-qe-ocsynth", listOf("qe-ocsynth"), QazCmdGroup.TOOLS, "qaz-qe-ocsynth [audit|timbres]", "QE.0641–QE.0650 Bubble Ocarina touch-first 16-bit PCM synthesis, ADSR envelope & timbre library", example = "qaz-qe-ocsynth audit"),
        QazCommandSpec("qaz-qe-ocstudio", listOf("qe-ocstudio"), QazCmdGroup.TOOLS, "qaz-qe-ocstudio [audit|scales]", "QE.0651–QE.0660 Bubble Ocarina scale trainer, 4-track quantized looper & atomic JSON/notation export", example = "qaz-qe-ocstudio audit"),
        QazCommandSpec("qaz-qe-ocbreath", listOf("qe-ocbreath"), QazCmdGroup.SECDEV, "qaz-qe-ocbreath [audit]", "QE.0661–QE.0670 Opt-in local-only breath envelope RMS controller with strict zero-disk audio privacy", example = "qaz-qe-ocbreath audit"),
        QazCommandSpec("qaz-qe-skullgems", listOf("qe-skullgems"), QazCmdGroup.TOOLS, "qaz-qe-skullgems [audit|presets]", "QE.0671–QE.0680 SkullGems 10-band parametric EQ, thermal spectrum DSP & offline M3U/JSON queue", example = "qaz-qe-skullgems audit"),
        QazCommandSpec("qaz-qe-messenger", listOf("qe-messenger"), QazCmdGroup.SECDEV, "qaz-qe-messenger [audit]", "QE.0681–QE.0690 QAZ Messenger local offline channels, AES-256-GCM notes vault & redacted export", example = "qaz-qe-messenger audit"),
        QazCommandSpec("qaz-qe-x11suite", listOf("qe-x11suite"), QazCmdGroup.TOOLS, "qaz-qe-x11suite [audit|calc <expr>]", "QE.0691–QE.0700 Native Compose X11 vector applet suite (xclock, xsysmon, xcalc, xdraw, xplot, xhex)", example = "qaz-qe-x11suite audit"),
        QazCommandSpec("qaz-qe-telemetry", listOf("qe-telemetry"), QazCmdGroup.SYSTEM, "qaz-qe-telemetry [audit]", "QE.0701–QE.0710 Honest rootless telemetry tagging (REAL/ESTIMATED/UNAVAILABLE) with zero fabrication", example = "qaz-qe-telemetry audit"),
        QazCommandSpec("qaz-qe-pollbackoff", listOf("qe-pollbackoff"), QazCmdGroup.SYSTEM, "qaz-qe-pollbackoff [audit]", "QE.0711–QE.0720 Adaptive refresh cadence, exponential idle backoff & zero-wakelock background suspend", example = "qaz-qe-pollbackoff audit"),
        QazCommandSpec("qaz-qe-powerprof", listOf("qe-powerprof"), QazCmdGroup.SYSTEM, "qaz-qe-powerprof [audit|profiles]", "QE.0721–QE.0730 Performance, Balanced & Battery Saver power profiles with OS power-saver override", example = "qaz-qe-powerprof audit"),
        QazCommandSpec("qaz-qe-thermgov", listOf("qe-thermgov"), QazCmdGroup.SYSTEM, "qaz-qe-thermgov [audit|tier <0..4>]", "QE.0731–QE.0740 Thermal workload governor with monotonic AI/FPS/blur throttling & hysteresis guard", example = "qaz-qe-thermgov audit"),
        QazCommandSpec("qaz-qe-lowmem", listOf("qe-lowmem"), QazCmdGroup.SYSTEM, "qaz-qe-lowmem [audit]", "QE.0741–QE.0750 Low-memory ComponentCallbacks2 LRU bitmap eviction with dirty-state pin protection", example = "qaz-qe-lowmem audit"),
        QazCommandSpec("qaz-qe-audiohapt", listOf("qe-audiohapt"), QazCmdGroup.TOOLS, "qaz-qe-audiohapt [audit]", "QE.0751–QE.0760 Independent Soundscape, Music & Haptics channels with master mute & atomic save", example = "qaz-qe-audiohapt audit"),
        QazCommandSpec("qaz-qe-talkback", listOf("qe-talkback"), QazCmdGroup.SECDEV, "qaz-qe-talkback [audit]", "QE.0761–QE.0770 TalkBack semantics, non-generic descriptions, focus traversal order & >=2dp ring audit", example = "qaz-qe-talkback audit"),
        QazCommandSpec("qaz-qe-a11yvis", listOf("qe-a11yvis"), QazCmdGroup.SECDEV, "qaz-qe-a11yvis [audit]", "QE.0771–QE.0780 48dp minimum touch targets, WCAG 2.1 contrast ratio & color-blind-safe badge audit", example = "qaz-qe-a11yvis audit"),
        QazCommandSpec("qaz-qe-a11ymot", listOf("qe-a11ymot"), QazCmdGroup.SECDEV, "qaz-qe-a11ymot [audit|scale <1.0..2.0>]", "QE.0781–QE.0790 Dynamic 1.0x–2.0x font-scale single-column reflow & OS reduced-motion compliance", example = "qaz-qe-a11ymot audit"),
        QazCommandSpec("qaz-qe-diagpriv", listOf("qe-diagpriv"), QazCmdGroup.SECDEV, "qaz-qe-diagpriv [audit|scrub <text>]", "QE.0791–QE.0800 Redacted local diagnostics bundle, SHA-256 digest & zero-auto-upload privacy audit", example = "qaz-qe-diagpriv audit"),
        QazCommandSpec("qaz-qe-apicompat", listOf("qe-apicompat"), QazCmdGroup.SYSTEM, "qaz-qe-apicompat [audit|api <26..36>]", "QE.0801–QE.0810 Android API 26–36 multi-OEM capability gating, Photo Picker & Edge-to-Edge matrix", example = "qaz-qe-apicompat audit"),
        QazCommandSpec("qaz-qe-dexcos", listOf("qe-dexcos"), QazCmdGroup.SESSION, "qaz-qe-dexcos [audit]", "QE.0811–QE.0820 Samsung DeX & ChromeOS freeform windowing, min bounds, hover & keyboard shortcuts", example = "qaz-qe-dexcos audit"),
        QazCommandSpec("qaz-qe-kmpcore", listOf("qe-kmpcore"), QazCmdGroup.TOOLS, "qaz-qe-kmpcore [audit]", "QE.0821–QE.0830 Shared Kotlin Multiplatform pure domain contracts, JSON schema & forward-compat check", example = "qaz-qe-kmpcore audit"),
        QazCommandSpec("qaz-qe-win11pty", listOf("qe-win11pty"), QazCmdGroup.TOOLS, "qaz-qe-win11pty [audit]", "QE.0831–QE.0840 Windows 11 x64 Compose Desktop ConPTY adapter, CRLF norm & metacharacter guard", example = "qaz-qe-win11pty audit"),
        QazCommandSpec("qaz-qe-win11pkg", listOf("qe-win11pkg"), QazCmdGroup.SECDEV, "qaz-qe-win11pkg [audit]", "QE.0841–QE.0850 Windows relative path safety, UNC/DOS-name blocker & per-user MSI manifest", example = "qaz-qe-win11pkg audit"),
        QazCommandSpec("qaz-qe-linuxpty", listOf("qe-linuxpty"), QazCmdGroup.TOOLS, "qaz-qe-linuxpty [audit]", "QE.0851–QE.0860 Linux x86_64 POSIX PTY adapter, LD_PRELOAD env sanitizer & signal routing", example = "qaz-qe-linuxpty audit"),
        QazCommandSpec("qaz-qe-linuxpkg", listOf("qe-linuxpkg"), QazCmdGroup.TOOLS, "qaz-qe-linuxpkg [audit]", "QE.0861–QE.0870 Linux XDG path resolver, .desktop entry & reproducible .deb/.rpm spec generator", example = "qaz-qe-linuxpkg audit"),
        QazCommandSpec("qaz-qe-webpwa", listOf("qe-webpwa"), QazCmdGroup.SECDEV, "qaz-qe-webpwa [audit]", "QE.0871–QE.0880 Browser PWA read-only companion mirror, 50MB quota governor & strict CSP policy", example = "qaz-qe-webpwa audit"),
        QazCommandSpec("qaz-qe-localconn", listOf("qe-localconn"), QazCmdGroup.SECDEV, "qaz-qe-localconn [audit]", "QE.0881–QE.0890 Signed local-connector HMAC-SHA256 pairing with loopback origin & replay defense", example = "qaz-qe-localconn audit"),
        QazCommandSpec("qaz-qe-parity", listOf("qe-parity"), QazCmdGroup.SYSTEM, "qaz-qe-parity [audit]", "QE.0891–QE.0900 Honest cross-platform capability negotiation & parity matrix across 4 platforms", example = "qaz-qe-parity audit"),
        QazCommandSpec("qaz-qe-perfbench", listOf("qe-perfbench"), QazCmdGroup.SYSTEM, "qaz-qe-perfbench [audit]", "QE.0901–QE.0910 Repeatable startup, frame-pacing & JVM memory benchmark baselines", example = "qaz-qe-perfbench audit"),
        QazCommandSpec("qaz-qe-composeperf", listOf("qe-composeperf"), QazCmdGroup.SYSTEM, "qaz-qe-composeperf [audit]", "QE.0911–QE.0920 Compose recomposition profiling, state-ownership & zero-idle-spin audit", example = "qaz-qe-composeperf audit"),
        QazCommandSpec("qaz-qe-hygiene", listOf("qe-hygiene"), QazCmdGroup.SECDEV, "qaz-qe-hygiene [audit]", "QE.0921–QE.0930 Dead-code/script strict-mode hardening, zero-DCL & secret leak guard", example = "qaz-qe-hygiene audit"),
        QazCommandSpec("qaz-qe-apkaudit", listOf("qe-apkaudit"), QazCmdGroup.SYSTEM, "qaz-qe-apkaudit [audit]", "QE.0931–QE.0940 APK/AAB size budget, ABI split, R8 keep-rules & zero-bundled-weights audit", example = "qaz-qe-apkaudit audit"),
        QazCommandSpec("qaz-qe-preflight", listOf("qe-preflight"), QazCmdGroup.SECDEV, "qaz-qe-preflight [audit]", "QE.0941–QE.0950 Fail-closed preflight CI gate & 5-fixture negative security verification", example = "qaz-qe-preflight audit"),
        QazCommandSpec("qaz-qe-sbom", listOf("qe-sbom"), QazCmdGroup.SECDEV, "qaz-qe-sbom [audit]", "QE.0951–QE.0960 Deterministic SBOM manifest, third-party notices & unbundled model licenses", example = "qaz-qe-sbom audit"),
        QazCommandSpec("qaz-qe-relmanifest", listOf("qe-relmanifest"), QazCmdGroup.SYSTEM, "qaz-qe-relmanifest [audit]", "QE.0961–QE.0970 Per-platform release manifests & reproducible SHA-256 checksum verification", example = "qaz-qe-relmanifest audit"),
        QazCommandSpec("qaz-qe-rollback", listOf("qe-rollback"), QazCmdGroup.SECDEV, "qaz-qe-rollback [audit]", "QE.0971–QE.0980 Redacted local support bundles & non-destructive atomic rollback playbooks", example = "qaz-qe-rollback audit"),
        QazCommandSpec("qaz-qe-e2egates", listOf("qe-e2egates"), QazCmdGroup.SYSTEM, "qaz-qe-e2egates [audit]", "QE.0981–QE.0990 End-to-end Robolectric, JVM & physical device acceptance gate matrix", example = "qaz-qe-e2egates audit"),
        QazCommandSpec("qaz-qe-nextplan", listOf("qe-nextplan"), QazCmdGroup.SYSTEM, "qaz-qe-nextplan [audit]", "QE.0991–QE.1000 Recursive Next-Era Roadmap Synthesis Gate -> Remaster v2.0 Phase 0", example = "qaz-qe-nextplan audit"),
        QazCommandSpec("qaz-rv2-phase0", listOf("rv2-phase0", "remaster-v2"), QazCmdGroup.SYSTEM, "qaz-rv2-phase0 [audit|matrix|roadmap]", "Remaster v2.0 Phase 0 (RV2.00) Baseline, Inventory, Version Truth & Honest Platform Matrix", example = "qaz-rv2-phase0 matrix"),
        QazCommandSpec("qaz-rv2-phase1", listOf("rv2-phase1"), QazCmdGroup.SYSTEM, "qaz-rv2-phase1 [audit|workspace]", "Remaster v2.0 Phase 1 (RV2.01) KMP :shared-contracts & JVM :desktop-app Vertical Slice Audit", example = "qaz-rv2-phase1 workspace"),
        QazCommandSpec("qaz-rv2-phase2", listOf("rv2-phase2", "qazproj"), QazCmdGroup.SYSTEM, "qaz-rv2-phase2 [audit|paths|roundtrip|backup]", "Remaster v2.0 Phase 2 (RV2.02) Portable .qazproj Format, XDG/Known Folders & AES-256-GCM Backup Audit", example = "qaz-rv2-phase2 paths"),
        QazCommandSpec("qaz-rv2-phase3", listOf("rv2-phase3", "qaz-pty-matrix"), QazCmdGroup.SYSTEM, "qaz-rv2-phase3 [audit|matrix|keymap]", "Remaster v2.0 Phase 3 (RV2.03) Multi-Platform Terminal PTY (Android/Linux/Win11 ConPTY) & 6-Layout Programmer Keyboard Audit", example = "qaz-rv2-phase3 matrix"),
        QazCommandSpec("qaz-rv2-phase4", listOf("rv2-phase4", "qaz-py-matrix"), QazCmdGroup.SYSTEM, "qaz-rv2-phase4 [audit|matrix|doctor|toml]", "Remaster v2.0 Phase 4 (RV2.04) CPython 3.12 Baseline, No-Silent-Fallback Guard & 11-Package Scientific Matrix", example = "qaz-rv2-phase4 matrix"),
        QazCommandSpec("qaz-rv2-phase5", listOf("rv2-phase5", "qaz-vera-bridge"), QazCmdGroup.SYSTEM, "qaz-rv2-phase5 [audit|rehydrate|bridge|isolation]", "Remaster v2.0 Phase 5 (RV2.05) Vera Bishop Package Rehydrator, Versioned Bridge v1.0.0 & Strict LLM Separation", example = "qaz-rv2-phase5 rehydrate"),
        QazCommandSpec("qaz-rv2-phase6", listOf("rv2-phase6", "qaz-ai-parity", "qaz-repl-vim"), QazCmdGroup.SYSTEM, "qaz-rv2-phase6 [audit|matrix|repl-vim|provenance|full]", "Remaster v2.0 Phase 6 (RV2.06) Local AI Backend Parity (llama.cpp/LiteRT/ONNX) & 12-Point Python REPL + Vim Audit", example = "qaz-rv2-phase6 repl-vim"),
        QazCommandSpec("qaz-rv2-phase7", listOf("rv2-phase7", "qaz-avatar-bakeoff"), QazCmdGroup.SYSTEM, "qaz-rv2-phase7 [audit|rig|bakeoff|assets|full]", "Remaster v2.0 Phase 7 (RV2.07) 39-Bone AvatarRigContract v1.0.0, Asset Recovery & Godot/Filament Bake-Off Gate", example = "qaz-rv2-phase7 bakeoff"),
        QazCommandSpec("qaz-rv2-phase8", listOf("rv2-phase8", "qaz-cyberdeck", "qaz-palette-v2"), QazCmdGroup.SYSTEM, "qaz-rv2-phase8 [audit|workspaces|a11y|palette <q>|full]", "Remaster v2.0 Phase 8 (RV2.08) QAZ Neural Cyberdeck Tokens, 10 Workspaces, Adaptive Panes, Ctrl+K Palette & WCAG A11y", example = "qaz-rv2-phase8 workspaces"),
        QazCommandSpec("qaz-rv2-phase9", listOf("rv2-phase9", "qaz-workbench", "qaz-ipynb", "qaz-wasm-poc"), QazCmdGroup.SYSTEM, "qaz-rv2-phase9 [audit|lsp-dap|git|ipynb|remote|plugins|full]", "Remaster v2.0 Phase 9 (RV2.09) Developer Workbench Expansion: Permissioned LSP/DAP, Git UI, .ipynb, Remote & Zero-DCL WASM PoC", example = "qaz-rv2-phase9 ipynb"),
        QazCommandSpec("qaz-rv2-phase10", listOf("rv2-phase10", "qaz-link", "qaz-sync-v2"), QazCmdGroup.SECDEV, "qaz-rv2-phase10 [audit|qr|crypto|sync|full]", "Remaster v2.0 Phase 10 (RV2.10) QAZ Link LAN QR Pairing, HMAC Mutual Auth, Revocable Scopes & AES-256-GCM E2E Sync", example = "qaz-rv2-phase10 qr"),
        QazCommandSpec("qaz-rv2-phase11", listOf("rv2-phase11", "qaz-release-gate", "qaz-sbom-v2", "qaz-compat"), QazCmdGroup.SYSTEM, "qaz-rv2-phase11 [audit|sbom|privacy|compat|full]", "Remaster v2.0 Phase 11 (RV2.11) Final Release Hardening, Deterministic CycloneDX SBOM, Privacy/A11y & Honest Hardware Sign-Off Gate", example = "qaz-rv2-phase11 compat"),
        QazCommandSpec("qaz-version", listOf("version"), QazCmdGroup.SYSTEM, "qaz-version", "Run canonical Beta_Version 1.0 audit and print JSONL history"),
        QazCommandSpec("qaz-probe", emptyList(), QazCmdGroup.SYSTEM, "qaz-probe", "Probe PTY, Python subset, C++20 sandbox, X11, and storage engines"),
        QazCommandSpec("qaz-term-caps", listOf("term-caps", "keybridge"), QazCmdGroup.SYSTEM, "qaz-term-caps [test|matrix]", "P3 terminal protocol capabilities (OSC 133/7/8/52, ?2004/?1004, mouse, Kitty/modifyOtherKeys keybridge)", example = "qaz-term-caps test"),
        QazCommandSpec("qaz-ime-check", listOf("ime-check", "kbd-check"), QazCmdGroup.SYSTEM, "qaz-ime-check [posture]", "Run P4–P8 QAZ Pro IME layout coverage, Android 16 privacy & manifest self-check", example = "qaz-ime-check"),
        QazCommandSpec("qaz-py", listOf("pymod"), QazCmdGroup.TOOLS, "qaz-py [--caps|ls|inspect <mod>|run <mod>.<fn> [args]|eval <expr>|graph [file]|test]", "Inspect, dependency-graph, run, and self-test the 18 bundled QAZ methodology Python modules (stdlib + app bridges)", example = "qaz-py ls"),
        QazCommandSpec("qaz-nb", listOf("notebook"), QazCmdGroup.TOOLS, "qaz-nb [ls|run [name]|export [name]|new <name>]", "Run, list, create, and Markdown-export Tier 4 interactive Python Notebooks (.qaznb.json)", example = "qaz-nb run"),
        QazCommandSpec("qaz-macro", listOf("macro"), QazCmdGroup.SESSION, "qaz-macro [ls|show <name>|save <name> <steps>|run <name> [args]|del <name>|rec start|rec stop <name>]", "Record, save, and replay parameterized multi-command Tier 2 terminal pipeline macros", example = "qaz-macro ls"),
        QazCommandSpec("qaz-inspect", listOf("inspect"), QazCmdGroup.TOOLS, "qaz-inspect [json|csv|text]", "Auto-classify JSON, CSV, or key-value stdout into structured trees and aligned tables", acceptsStdin = true, example = "qaz-inspect {\"qaz\":1}"),
        QazCommandSpec("qaz-docs", listOf("man"), QazCmdGroup.SESSION, "qaz-docs [query]", "Browse QAZ Built-in vs Android /system/bin/sh offline reference"),
        QazCommandSpec("qaz-lessons", emptyList(), QazCmdGroup.SESSION, "qaz-lessons", "List interactive offline terminal learning lessons"),
        QazCommandSpec("qaz-redact", emptyList(), QazCmdGroup.SECDEV, "qaz-redact <text>", "Preview TerminalSecretsRedactor masking on sample text", acceptsStdin = true, example = "qaz-redact Bearer secret_token_123"),
        QazCommandSpec("qaz-mirror", emptyList(), QazCmdGroup.TOOLS, "qaz-mirror", "Show read-only APK source mirror vs editable Tier 3 working-copy paths"),
        QazCommandSpec("qaz-wireless", listOf("qaz-wifi-debug"), QazCmdGroup.SECDEV, "qaz-wireless [--settings|--dev]", "Authorized Wi-Fi & Wireless ADB debug diagnostics (requires in-app release toggle)", example = "qaz-wireless"),
        QazCommandSpec("qaz-bt-debug", listOf("qaz-bluetooth"), QazCmdGroup.SECDEV, "qaz-bt-debug [--settings]", "Authorized zero-permission Bluetooth hardware debug & OS settings", example = "qaz-bt-debug"),
        QazCommandSpec("qaz-remote", emptyList(), QazCmdGroup.SECDEV, "qaz-remote [status|probe <host>|tls <host>|recipes]", "Authorized remote terminal diagnostics (locked by default offline-only policy)", example = "qaz-remote status"),
        QazCommandSpec("qaz-crash-log", listOf("qaz-recovery"), QazCmdGroup.SYSTEM, "qaz-crash-log [--clear|--drill]", "Inspect bootloader crash log, clear recovery flag, or run a safe recovery drill", example = "qaz-crash-log"),

        // SPATIAL TERMINAL WORKSPACE & VISUAL PIPES
        QazCommandSpec("qaz-spatial", listOf("spatial"), QazCmdGroup.SESSION, "qaz-spatial [status|spawn <title>|zoom [50|100]|jump <h|j|k|l>|collapse [id]|swipe|json|reset]", "Control Spatial 2D Terminal Canvas, magnetic auto-tiling, Alt+HJKL jumps & semantic zoom LOD", example = "qaz-spatial status"),
        QazCommandSpec("spawn", emptyList(), QazCmdGroup.SESSION, "<cmd> | spawn [title]", "Visual Pipe: fork stdout into a linked non-overlapping Spatial Canvas node", acceptsStdin = true, example = "ls -la | spawn WorkspaceFiles"),

        // INDEPENDENT REPO-PORTED QAZ APPS (EDUCATION & AI PERSONAS)
        QazCommandSpec("qaz-academy", listOf("academy"), QazCmdGroup.TOOLS, "qaz-academy [status|tracks|search <q>|wave-c|srs|matrix [q]|diff|pilot1|codex <q>|open]", "Launch QAZ Academy (4 tracks, D01–D21 mastery, SRS, D00–D15 matrix, Pilot 1 & Codex search)", example = "qaz-academy status"),
        QazCommandSpec("qaz-math", listOf("math-engine"), QazCmdGroup.TOOLS, "qaz-math [status|subjects|calc <expr>|trace <expr>|solve <eq>|convert <v> <f> <t>|stats <nums>|matrix|pilot2|open]", "Launch QAZ Math Engine (33 workbooks, step traces, stats, 2x2 matrix, Pilot 2 & Unit Analysis)", example = "qaz-math calc (3+5)*7/4"),
        QazCommandSpec("qaz-persona", emptyList(), QazCmdGroup.TOOLS, "qaz-persona [status|script|scope|redact <text>|charter|linux-gate|open]", "Launch QAZ Persona Studio (Socratic tutor, isolated JSONL scope, PII redactor & Charter 4.0)", example = "qaz-persona script"),
        QazCommandSpec("qaz-vera", listOf("vera-bishop"), QazCmdGroup.TOOLS, "qaz-vera [status|tick <stim>|mobius <n> <claim>|spells|cast <spell>|script|open]", "Launch Vera Bishop Core (Botanical tick loop, 7 Laws, Möbius L3, VeraCodex Spellbook & Wards)", example = "qaz-vera spells"),
        QazCommandSpec("rpg", listOf("rootless-sword", "qaz-rpg"), QazCmdGroup.TOOLS, "rpg [status|new|zones|travel|fast-travel|explore|boss|rest|attack|sever|root|cut|break|guard|potion|flee|quests|gear|difficulty|ngplus|telegraph|turns|vera|save|load|verify-save|recover-save|lock-slot|open]", "Play Rootless Sword — deterministic 5-zone RPG with gear, statuses, boss telegraphs & verified saves", example = "rpg status"),
        QazCommandSpec("calc", emptyList(), QazCmdGroup.TOOLS, "calc <expression>", "Evaluate a safe allow-list math expression (^, pi, e, sqrt, sin, cos, log, min, max)", example = "calc sqrt(144) + 2 ^ 5"),
        QazCommandSpec("store", listOf("qaz-store"), QazCmdGroup.TOOLS, "store [games|learn|build|companion|tools]", "Show unified QAZ Store catalog shared across Mobile and Desktop layouts", example = "store"),
        QazCommandSpec("qaz-provenance", listOf("provenance"), QazCmdGroup.SECDEV, "qaz-provenance [gate|pilots|android|codex <q>|read-check <path> <bytes>]", "Phase 9 storage provenance gate, Pilots 1–4 & Android 64 KiB read boundary audit", example = "qaz-provenance gate"),
        QazCommandSpec("qaz-persona-audit", listOf("persona-audit"), QazCmdGroup.SECDEV, "qaz-persona-audit [audit|charter|compare|redact <text>|injection <text>]", "Phase 10 Wave D persona memory scope, PII redaction, QAZ 4.0 charter & Debian 13.8 GNOME gate", example = "qaz-persona-audit audit"),

        // FULL ROOTLESS LINUX & POSIX COREUTILS SUITE
        QazCommandSpec("cp", emptyList(), QazCmdGroup.CORE, "cp [-r] <src> <dst>", "Copy files or directories inside active writable isolation tier", example = "cp a.txt b.txt"),
        QazCommandSpec("mv", emptyList(), QazCmdGroup.CORE, "mv <src> <dst>", "Move or rename files inside active writable isolation tier", example = "mv old.txt new.txt"),
        QazCommandSpec("rmdir", emptyList(), QazCmdGroup.CORE, "rmdir <empty-dir>", "Remove an empty directory inside active writable tier", example = "rmdir tmpdir"),
        QazCommandSpec("ln", emptyList(), QazCmdGroup.CORE, "ln [-s] <target> <link>", "Create sandbox-contained file link inside active tier", example = "ln -s a.txt b.txt"),
        QazCommandSpec("realpath", listOf("readlink"), QazCmdGroup.CORE, "realpath <path>", "Print canonical /host/L{tier} sandbox path", example = "realpath ."),
        QazCommandSpec("basename", emptyList(), QazCmdGroup.CORE, "basename <path> [suffix]", "Strip directory and optional suffix from path", example = "basename /dir/app.py .py"),
        QazCommandSpec("dirname", emptyList(), QazCmdGroup.CORE, "dirname <path>", "Strip final filename component from path", example = "dirname /dir/sub/file.txt"),
        QazCommandSpec("file", emptyList(), QazCmdGroup.CORE, "file <path>", "Identify file type via magic bytes (ELF, ZIP, GZIP, PNG, GGUF, UTF-8)", example = "file notes/WORKFLOW.md"),
        QazCommandSpec("du", emptyList(), QazCmdGroup.CORE, "du [-h] [-s] [path]", "Estimate file and directory disk usage inside tier", example = "du -sh ."),
        QazCommandSpec("cmp", emptyList(), QazCmdGroup.CORE, "cmp <file1> <file2>", "Compare two files byte by byte", example = "cmp a.txt b.txt"),
        QazCommandSpec("comm", emptyList(), QazCmdGroup.CORE, "comm <file1> <file2>", "Compare two sorted files line by line in 3 columns", example = "comm a.txt b.txt"),
        QazCommandSpec("gzip", listOf("gunzip", "zcat"), QazCmdGroup.CORE, "gzip [-d|-k] <file> | gunzip <file.gz> | zcat <file.gz>", "Compress, decompress, or stream GZIP files inside writable tier", example = "gzip -k notes.txt"),
        QazCommandSpec("zip", listOf("unzip"), QazCmdGroup.CORE, "zip <out.zip> <files...> | unzip [-l] <arc.zip>", "Create or Zip-Slip-safe extract ZIP archives inside tier", example = "unzip -l archive.zip"),
        QazCommandSpec("cksum", listOf("md5sum", "sha1sum", "sha512sum"), QazCmdGroup.SECDEV, "cksum|md5sum|sha1sum|sha512sum [file]", "Compute CRC32, MD5, SHA-1, or SHA-512 checksums from file or stdin", acceptsStdin = true, example = "echo qaz | sha512sum"),
        QazCommandSpec("shred", listOf("truncate", "mktemp", "chmod", "umask", "split", "dd"), QazCmdGroup.CORE, "shred|truncate|mktemp|chmod|umask|split|dd ...", "POSIX file maintenance, byte slicing, permissions & temporary files", example = "mktemp"),
        QazCommandSpec("sed", listOf("awk"), QazCmdGroup.CORE, "sed 's/old/new/g' [file] | awk '{print $1}' [file]", "Stream editor substitutions and field-based AWK text processing", acceptsStdin = true, example = "echo \"a b c\" | awk '{print $2}'"),
        QazCommandSpec("rev", listOf("tac", "nl", "fold", "fmt", "paste", "join", "column", "expand", "unexpand"), QazCmdGroup.CORE, "rev|tac|nl|fold|paste|join|column|expand|unexpand", "POSIX text stream transformers and column formatters", acceptsStdin = true, example = "echo \"hello\" | rev"),
        QazCommandSpec("xxd", listOf("od", "strings"), QazCmdGroup.SECDEV, "xxd|od|strings [file]", "Hex dump, octal dump, and printable ASCII string extractor", acceptsStdin = true, example = "echo \"QAZ\" | xxd"),
        QazCommandSpec("printf", listOf("seq", "yes", "shuf", "expr", "bc", "factor", "xargs"), QazCmdGroup.CORE, "printf|seq|yes|shuf|expr|bc|factor|xargs", "Formatted output, numeric sequences, arbitrary precision bc calculator & prime factoring", acceptsStdin = true, example = "bc <<< \"2^10 + 24\""),
        QazCommandSpec("egrep", listOf("fgrep", "rg", "less", "more"), QazCmdGroup.CORE, "egrep|fgrep|rg <pattern> [file] | less [file]", "Regex/fixed-string search and paged file inspection", acceptsStdin = true, example = "rg WORKFLOW"),
        QazCommandSpec("base32", listOf("uuencode", "uudecode", "openssl"), QazCmdGroup.SECDEV, "base32 [-d] | uuencode | uudecode | openssl <dgst|rand|base64>", "RFC4648 Base32, UUencoding, and OpenSSL-style digests & CSPRNG", acceptsStdin = true, example = "openssl rand -hex 16"),
        QazCommandSpec("whoami", listOf("groups", "hostname", "hostnamectl", "arch", "nproc", "lscpu", "lsblk", "lsof", "dmesg", "top", "htop", "pgrep", "jobs", "cal", "timedatectl", "printenv", "type", "whereis", "whatis", "test", "ss", "dig", "nslookup", "wget"), QazCmdGroup.SYSTEM, "whoami|hostname|nproc|lscpu|lsblk|lsof|top|cal|printenv|type|test|ss|dig|wget", "Rootless Linux system, hardware, calendar, environment & honest network diagnostics", example = "lscpu"),
    )

    fun find(nameOrAlias: String): QazCommandSpec? {
        val q = nameOrAlias.trim().lowercase(Locale.US)
        if (q.isEmpty()) return null
        return specs.firstOrNull { spec ->
            spec.name.equals(q, ignoreCase = true) || spec.aliases.any { it.equals(q, ignoreCase = true) }
        }
    }

    fun allCommandNames(): Set<String> = buildSet {
        specs.forEach { spec ->
            add(spec.name)
            spec.aliases.forEach { add(it) }
        }
    }

    fun apropos(keyword: String): List<QazCommandSpec> {
        val q = keyword.trim().lowercase(Locale.US)
        if (q.isEmpty()) return specs
        return specs.filter { spec ->
            spec.name.contains(q, ignoreCase = true) ||
                spec.summary.contains(q, ignoreCase = true) ||
                spec.detail.contains(q, ignoreCase = true) ||
                spec.usage.contains(q, ignoreCase = true) ||
                spec.group.label.contains(q, ignoreCase = true) ||
                spec.aliases.any { it.contains(q, ignoreCase = true) }
        }
    }

    fun editDistance(a: String, b: String): Int {
        val la = a.length
        val lb = b.length
        if (la == 0) return lb
        if (lb == 0) return la
        var prev = IntArray(lb + 1) { it }
        var cur = IntArray(lb + 1)
        for (i in 1..la) {
            cur[0] = i
            for (j in 1..lb) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                cur[j] = minOf(
                    cur[j - 1] + 1,
                    prev[j] + 1,
                    prev[j - 1] + cost,
                )
            }
            val tmp = prev
            prev = cur
            cur = tmp
        }
        return prev[lb]
    }

    fun suggestions(unknownCmd: String, limit: Int = 3): List<String> {
        val q = unknownCmd.trim().lowercase(Locale.US)
        if (q.isEmpty()) return emptyList()
        val candidates = specs.map { it.name }.distinct()
        val scored = candidates.mapNotNull { candidate ->
            val d = editDistance(q, candidate)
            val prefixMatch = candidate.startsWith(q.take(3))
            when {
                d <= 3 -> d to candidate
                prefixMatch -> 4 to candidate
                candidate.contains(q) || q.contains(candidate) -> 4 to candidate
                else -> null
            }
        }.sortedWith(compareBy<Pair<Int, String>> { it.first }.thenBy { it.second })
        return scored.map { it.second }.distinct().take(limit)
    }

    fun formatJsonReference(): String {
        val arr = JSONArray()
        specs.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("name", s.name)
                    put("aliases", JSONArray(s.aliases))
                    put("group", s.group.id)
                    put("usage", s.usage)
                    put("summary", s.summary)
                    put("accepts_stdin", s.acceptsStdin)
                }
            )
        }
        return arr.toString(2)
    }

    fun formatHelp(args: List<String>, activeTierLevel: Int, themeLabel: String): String {
        val arg = args.firstOrNull()?.lowercase(Locale.US)
        if (arg == "--json") {
            return "\n${formatJsonReference()}\n"
        }
        if (arg == "--all") {
            return buildString {
                appendLine("\n=== QAZ GEMSTONE COMPLETE COMMAND REFERENCE (${specs.size} commands) ===")
                QazCmdGroup.entries.forEach { group ->
                    appendLine("\n[${group.label}]")
                    specs.filter { it.group == group }.forEach { spec ->
                        val pipeTag = if (spec.acceptsStdin) " [stdin|pipe]" else ""
                        appendLine("  ${spec.name.padEnd(13)} ${spec.summary}$pipeTag")
                    }
                }
            }
        }
        if (arg != null) {
            val groupMatch = QazCmdGroup.entries.firstOrNull {
                it.id.equals(arg, ignoreCase = true) || it.label.contains(arg, ignoreCase = true)
            }
            if (groupMatch != null) {
                return buildString {
                    appendLine("\n=== GROUP: ${groupMatch.label} ===")
                    specs.filter { it.group == groupMatch }.forEach { s ->
                        appendLine("  ${s.usage.padEnd(36)} — ${s.summary}")
                    }
                }
            }
            val spec = find(arg)
            if (spec != null) {
                return buildString {
                    appendLine("\n=== COMMAND: ${spec.name} ===")
                    appendLine("Group   : ${spec.group.label}")
                    appendLine("Usage   : ${spec.usage}")
                    if (spec.aliases.isNotEmpty()) appendLine("Aliases : ${spec.aliases.joinToString(", ")}")
                    appendLine("Summary : ${spec.summary}")
                    if (spec.detail.isNotBlank()) appendLine("Detail  : ${spec.detail}")
                    appendLine("Pipes   : ${if (spec.acceptsStdin) "Accepts stdin via `|`" else "Standalone/generator"}")
                    append("Example : ${spec.example}\n")
                }
            }
            val didYouMean = suggestions(arg)
            val hint = if (didYouMean.isNotEmpty()) " Did you mean: ${didYouMean.joinToString(", ")}?" else ""
            return "\nhelp: unknown topic '$arg'.$hint Try `help --all` or `apropos <keyword>`.\n"
        }

        return buildString {
            appendLine("\n=== QAZ GEMSTONE TERMINAL (Active: L$activeTierLevel · Theme: $themeLabel) ===")
            appendLine("Shell & Pipes : Supports UNIX pipes (`cat file | grep foo | sort | wc`), `;`, `&&`, and `>|>>` redirection.")
            QazCmdGroup.entries.forEach { group ->
                val names = specs.filter { it.group == group }.joinToString(" · ") { it.name }
                appendLine("${group.label.padEnd(23)}: $names")
            }
            append("Introspection          : help --all · help --json · help <cmd> · apropos <keyword>\n")
        }
    }

    fun autocompleteCatalog(): List<String> = buildList {
        specs.forEach { add(it.example) }
        add("cat notes/WORKFLOW.md | grep QAZ | wc")
        add("echo \"gemstone\" | hash sha256")
        add("storage status")
        add("boot-chain --run")
        add("qaz-pkg upgrade --all")
        add("qazdisk")
        add("bootchain")
        add("jq")
        add("diff")
        add("envctl")
        add("netstat")
    }.distinct()

    fun paletteCategories(): List<String> =
        listOf("All", "SecDev & Debug", "Bridge & Storage", "System & Net", "Files & Dev", "AI & Media")

    fun toPaletteEntries(): List<QazPaletteEntry> = specs.map { spec ->
        val pipeSuffix = if (spec.acceptsStdin) " [pipe]" else ""
        QazPaletteEntry(
            command = spec.example,
            description = "${spec.summary}$pipeSuffix",
            category = spec.group.paletteCategory,
            acceptsStdin = spec.acceptsStdin,
        )
    }
}
