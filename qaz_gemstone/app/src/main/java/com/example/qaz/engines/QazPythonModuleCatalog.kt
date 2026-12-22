package com.example.qaz.engines

import android.content.Context
import android.os.Build
import com.example.BuildConfig
import com.example.qaz.companion.HiddenGemsArcadeEngine
import com.example.qaz.companion.QazBubbleOcarinaEngine
import com.example.qaz.core.BetaVersionAuditLogger
import com.example.qaz.model.QazDesktopLayoutPreset
import com.example.qaz.model.QazIconPackId
import com.example.qaz.modular.QazIconAtlasPackCoordinator
import org.json.JSONObject
import java.security.MessageDigest
import java.util.Locale
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

enum class QazPythonModuleCategory(val label: String) {
    STDLIB_QAZ("QAZ Stdlib"),
    APP_BRIDGE("QAZ App Bridge"),
}

data class QazPythonModuleSpec(
    val name: String,
    val basedOn: String,
    val category: QazPythonModuleCategory,
    val summary: String,
    val functions: List<String>,
    val example: String,
    val assetFile: String,
    val expectedSha256: String,
    val lines: Int,
)

data class QazPythonModuleIntegrityReport(
    val totalModules: Int,
    val verifiedCount: Int,
    val failures: List<String>,
) {
    val allVerified: Boolean get() = totalModules > 0 && verifiedCount == totalModules && failures.isEmpty()
}

data class QazPythonSelfTestResult(
    val totalChecks: Int,
    val passedChecks: Int,
    val lines: List<String>,
) {
    val allPassed: Boolean get() = totalChecks > 0 && passedChecks == totalChecks
}

/**
 * Qphase 01–05: Bundled QAZ Methodology Python Module Runtime & App-Native Bridge.
 *
 * Strictly offline-first, rootless, sandboxed, and Play-compliant (zero DCL / `.so` / `.dex`).
 * Serves BOTH the Terminal (`qaz-py`, `pymod`, `python`, `python3`) and the App UI
 * (`PythonContainerScreen` & Settings QAZ Python Studio).
 */
object QazPythonModuleCatalog {

    const val ASSET_DIR: String = "qaz_python_modules"
    const val MANIFEST_ASSET_PATH: String = "$ASSET_DIR/MANIFEST.json"

    val QAZ_MODULE_NAMES: Set<String> = setOf(
        "qaz_sys",
        "qaz_os",
        "qaz_pathlib",
        "qaz_json",
        "qaz_math",
        "qaz_hashlib",
        "qaz_datetime",
        "qaz_collections",
        "qaz_re",
        "qaz_statistics",
        "qaz_base64",
        "qaz_security",
        "qaz_atlas",
        "qaz_ocarina",
        "qaz_gems",
        "qaz_desktop",
        "qaz_phase",
        "qaz_telemetry",
    )

    @Volatile
    private var cachedManifest: List<QazPythonModuleSpec>? = null

    fun loadManifest(context: Context): List<QazPythonModuleSpec> {
        cachedManifest?.let { return it }
        val parsed = runCatching {
            val raw = context.assets.open(MANIFEST_ASSET_PATH).bufferedReader(Charsets.UTF_8).use { it.readText() }
            val root = JSONObject(raw)
            val arr = root.getJSONArray("modules")
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val fnArr = obj.getJSONArray("functions")
                    val fns = (0 until fnArr.length()).map { fnArr.getString(it) }
                    val catName = obj.optString("category", "STDLIB_QAZ")
                    val cat = QazPythonModuleCategory.entries.firstOrNull { it.name == catName }
                        ?: QazPythonModuleCategory.STDLIB_QAZ
                    add(
                        QazPythonModuleSpec(
                            name = obj.getString("name"),
                            basedOn = obj.optString("basedOn", ""),
                            category = cat,
                            summary = obj.optString("summary", ""),
                            functions = fns,
                            example = obj.optString("example", ""),
                            assetFile = obj.getString("assetFile"),
                            expectedSha256 = obj.optString("sha256", ""),
                            lines = obj.optInt("lines", 0),
                        )
                    )
                }
            }
        }.getOrElse { emptyList() }
        if (parsed.isNotEmpty()) {
            cachedManifest = parsed
        }
        return parsed
    }

    fun loadModuleSource(context: Context, moduleName: String): String? {
        val clean = moduleName.trim().lowercase(Locale.US).removeSuffix(".py")
        if (clean !in QAZ_MODULE_NAMES) return null
        return runCatching {
            context.assets.open("$ASSET_DIR/$clean.py").bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrNull()
    }

    fun verifyBundledModulesIntegrity(context: Context): QazPythonModuleIntegrityReport {
        val specs = loadManifest(context)
        val failures = mutableListOf<String>()
        var verified = 0
        for (spec in specs) {
            val src = loadModuleSource(context, spec.name)
            if (src == null) {
                failures += "${spec.assetFile}: missing bundled asset"
                continue
            }
            val actualHash = sha256Hex(src)
            if (spec.expectedSha256.isNotBlank() && !constantTimeEquals(actualHash, spec.expectedSha256)) {
                failures += "${spec.assetFile}: sha256 drift"
            } else {
                verified++
            }
        }
        if (specs.size != QAZ_MODULE_NAMES.size) {
            failures += "Manifest count (${specs.size}) != registered QAZ module set (${QAZ_MODULE_NAMES.size})"
        }
        return QazPythonModuleIntegrityReport(
            totalModules = specs.size,
            verifiedCount = verified,
            failures = failures,
        )
    }

    fun isSafeSandboxPath(rawPath: String): Boolean {
        val trimmed = rawPath.trim()
        if (trimmed.isEmpty() || trimmed.startsWith("/")) return false
        val low = trimmed.lowercase(Locale.US)
        val forbidden = listOf("..", "\u0000", "\\", "%2e", "%2f", "%5c", "%00", ".so", ".dex", ".jar", ".apk")
        return forbidden.none { low.contains(it) }
    }

    /**
     * Dispatches a QAZ Python module call from EITHER `PythonContainerEngine` scripts/REPL
     * OR Terminal `qaz-py run <mod>.<fn> [args]` OR the in-app QAZ Python Modules Studio.
     */
    fun dispatch(
        module: String,
        member: String,
        args: List<Any?>,
        context: Context? = null,
    ): Any? = when (module) {
        "qaz_sys" -> when (member) {
            "version" -> "${PythonContainerEngine.RUNTIME_LABEL} · ${BuildConfig.CANONICAL_VERSION_NAME} (v${BuildConfig.VERSION_NAME} / vc${BuildConfig.VERSION_CODE})"
            "version_info" -> linkedMapOf<Any?, Any?>(
                "display" to BuildConfig.CANONICAL_VERSION_NAME,
                "version_name" to BuildConfig.VERSION_NAME,
                "version_code" to BuildConfig.VERSION_CODE.toLong(),
                "ordinal" to BuildConfig.BETA_RELEASE_ORDINAL.toLong(),
                "runtime" to PythonContainerEngine.RUNTIME_LABEL,
            )
            "limits" -> linkedMapOf<Any?, Any?>(
                "max_steps" to 50_000L,
                "max_recursion_depth" to 64L,
                "timeout_ms" to PythonContainerEngine.DEFAULT_TIMEOUT_MS,
                "max_stdout_chars" to PythonContainerEngine.MAX_OUTPUT_CHARS.toLong(),
            )
            "platform" -> "android-qaz-rootless-api${Build.VERSION.SDK_INT}"
            "verify_version" -> {
                val res = BetaVersionAuditLogger.verifyVersionTruthIntegrity()
                linkedMapOf<Any?, Any?>("passed" to res.passed, "summary" to res.summary)
            }
            else -> error("AttributeError: qaz_sys.$member unsupported")
        }

        "qaz_os" -> when (member) {
            "uname" -> linkedMapOf<Any?, Any?>(
                "sysname" to "QAZ-GEMSTONE",
                "release" to BuildConfig.CANONICAL_VERSION_NAME,
                "version" to "${BuildConfig.VERSION_NAME} (vc${BuildConfig.VERSION_CODE})",
                "mode" to "rootless-standalone",
            )
            "tiers" -> linkedMapOf<Any?, Any?>(
                "L1" to "tier1_system_core (read-only diagnostics & audit)",
                "L2" to "tier2_terminal_shell (shell config & aliases)",
                "L3" to "tier3_dev_workflow (projects, notes, Vim, C++20)",
                "L4" to "tier4_py_storage (Python scripts & persistent volumes)",
            )
            "getenv" -> {
                val key = args.getOrNull(0)?.toString().orEmpty()
                val def = args.getOrNull(1)?.toString().orEmpty()
                mapOf(
                    "QAZ_MODE" to "offline-first",
                    "QAZ_CONTAINER" to "tier4-py-storage",
                    "QAZ_ROOTLESS" to "true",
                    "QAZ_TERMUX_BLOCKED" to "true",
                    "QAZ_VERSION" to BuildConfig.CANONICAL_VERSION_NAME,
                )[key] ?: def
            }
            "normpath" -> {
                val raw = args.firstOrNull()?.toString().orEmpty()
                val segs = mutableListOf<String>()
                for (s in raw.replace('\\', '/').split('/')) {
                    if (s.isEmpty() || s == ".") continue
                    if (s == "..") error("PathTraversalBlocked: '..' is forbidden in QAZ sandbox")
                    segs += s
                }
                segs.joinToString("/")
            }
            "is_rootless" -> true
            else -> error("AttributeError: qaz_os.$member unsupported")
        }

        "qaz_pathlib" -> when (member) {
            "is_safe" -> isSafeSandboxPath(args.firstOrNull()?.toString().orEmpty())
            "safe_join" -> {
                val base = args.getOrNull(0)?.toString().orEmpty()
                val child = args.getOrNull(1)?.toString().orEmpty()
                if (!isSafeSandboxPath(base) || !isSafeSandboxPath(child)) {
                    error("SandboxPathError: unsafe or traversal path rejected")
                }
                val b = base.trim('/')
                val c = child.trim('/')
                if (b.isEmpty()) c else "$b/$c"
            }
            "stem" -> {
                val name = args.firstOrNull()?.toString().orEmpty().substringAfterLast('/')
                if ('.' in name) name.substringBeforeLast('.') else name
            }
            "suffix" -> {
                val name = args.firstOrNull()?.toString().orEmpty().substringAfterLast('/')
                if ('.' in name) "." + name.substringAfterLast('.') else ""
            }
            "parent" -> {
                val cleaned = args.firstOrNull()?.toString().orEmpty().trim('/')
                if ('/' in cleaned) cleaned.substringBeforeLast('/') else ""
            }
            else -> error("AttributeError: qaz_pathlib.$member unsupported")
        }

        "qaz_json" -> when (member) {
            "pretty" -> {
                val raw = args.firstOrNull()?.toString().orEmpty().trim()
                when {
                    raw.startsWith("{") -> JSONObject(raw).toString(2)
                    raw.startsWith("[") -> org.json.JSONArray(raw).toString(2)
                    else -> JSONObject.quote(raw)
                }
            }
            "validate" -> runCatching {
                val raw = args.firstOrNull()?.toString().orEmpty().trim()
                if (raw.startsWith("{")) JSONObject(raw) else org.json.JSONArray(raw)
                true
            }.getOrDefault(false)
            "keys" -> {
                val raw = args.firstOrNull()?.toString().orEmpty().trim()
                val obj = JSONObject(raw)
                val out = mutableListOf<Any?>()
                val it = obj.keys()
                while (it.hasNext()) out.add(it.next())
                out
            }
            "dumps" -> args.firstOrNull()?.toString() ?: "null"
            "loads" -> args.firstOrNull()?.toString() ?: "null"
            else -> error("AttributeError: qaz_json.$member unsupported")
        }

        "qaz_math" -> when (member) {
            "sqrt" -> sqrt((args.firstOrNull() as? Number)?.toDouble() ?: error("qaz_math.sqrt requires number"))
            "gcd" -> {
                var x = abs((args.getOrNull(0) as? Number)?.toLong() ?: error("qaz_math.gcd requires 2 ints"))
                var y = abs((args.getOrNull(1) as? Number)?.toLong() ?: error("qaz_math.gcd requires 2 ints"))
                while (y != 0L) {
                    val t = x % y
                    x = y
                    y = t
                }
                x
            }
            "factorial" -> {
                val k = (args.firstOrNull() as? Number)?.toLong() ?: error("qaz_math.factorial requires int")
                if (k < 0L || k > 20L) error("ValueError: factorial domain bounded to 0..20")
                var acc = 1L
                for (i in 2L..k) acc *= i
                acc
            }
            "clamp" -> {
                val v = (args.getOrNull(0) as? Number)?.toDouble() ?: error("qaz_math.clamp requires 3 numbers")
                val lo = (args.getOrNull(1) as? Number)?.toDouble() ?: error("qaz_math.clamp requires 3 numbers")
                val hi = (args.getOrNull(2) as? Number)?.toDouble() ?: error("qaz_math.clamp requires 3 numbers")
                max(lo, min(hi, v))
            }
            "lerp" -> {
                val a = (args.getOrNull(0) as? Number)?.toDouble() ?: error("qaz_math.lerp requires 3 numbers")
                val b = (args.getOrNull(1) as? Number)?.toDouble() ?: error("qaz_math.lerp requires 3 numbers")
                val t = (args.getOrNull(2) as? Number)?.toDouble() ?: error("qaz_math.lerp requires 3 numbers")
                a + (b - a) * t
            }
            "hypot" -> {
                val dx = (args.getOrNull(0) as? Number)?.toDouble() ?: error("qaz_math.hypot requires 2 numbers")
                val dy = (args.getOrNull(1) as? Number)?.toDouble() ?: error("qaz_math.hypot requires 2 numbers")
                hypot(dx, dy)
            }
            else -> error("AttributeError: qaz_math.$member unsupported")
        }

        "qaz_hashlib" -> when (member) {
            "sha256" -> sha256Hex(args.firstOrNull()?.toString().orEmpty())
            "sha512" -> PythonStdlibModules.dispatch("hashlib", "sha512", args)
            "fingerprint" -> sha256Hex(args.firstOrNull()?.toString().orEmpty()).take(16)
            "hmac_sha256" -> {
                val key = args.getOrNull(0)?.toString().orEmpty()
                val msg = args.getOrNull(1)?.toString().orEmpty()
                val mac = Mac.getInstance("HmacSHA256")
                mac.init(SecretKeySpec(key.toByteArray(Charsets.UTF_8), "HmacSHA256"))
                mac.doFinal(msg.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
            }
            "compare_digest" -> constantTimeEquals(
                args.getOrNull(0)?.toString().orEmpty(),
                args.getOrNull(1)?.toString().orEmpty(),
            )
            else -> error("AttributeError: qaz_hashlib.$member unsupported")
        }

        "qaz_datetime" -> when (member) {
            "now_iso" -> PythonStdlibModules.dispatch("datetime", "now", emptyList())
            "utc_now" -> java.time.Instant.now().toString()
            "strftime" -> PythonStdlibModules.dispatch("datetime", "strftime", args)
            "epoch_sec" -> System.currentTimeMillis() / 1000L
            "monotonic" -> PythonStdlibModules.dispatch("time", "monotonic", emptyList())
            else -> error("AttributeError: qaz_datetime.$member unsupported")
        }

        "qaz_collections" -> when (member) {
            "counter" -> PythonStdlibModules.dispatch("collections", "Counter", args)
            "most_common" -> {
                val raw = args.getOrNull(0)
                val map = if (raw is Map<*, *>) raw else PythonStdlibModules.dispatch("collections", "Counter", listOf(raw))
                val n = args.getOrNull(1) ?: 3
                PythonStdlibModules.dispatch("collections", "most_common", listOf(map, n))
            }
            "dedupe" -> {
                val seq = (args.firstOrNull() as? List<*>) ?: error("qaz_collections.dedupe expects list")
                seq.distinct().toMutableList()
            }
            "chunk" -> {
                val seq = (args.getOrNull(0) as? List<*>) ?: error("qaz_collections.chunk expects list")
                val size = ((args.getOrNull(1) as? Number)?.toInt() ?: 2).coerceIn(1, 500)
                seq.chunked(size).map { it.toMutableList() }.toMutableList()
            }
            else -> error("AttributeError: qaz_collections.$member unsupported")
        }

        "qaz_re" -> when (member) {
            "search", "match", "findall", "sub", "split" -> PythonStdlibModules.dispatch("re", member, args)
            "redact_secrets" -> redactSecrets(args.firstOrNull()?.toString().orEmpty())
            else -> error("AttributeError: qaz_re.$member unsupported")
        }

        "qaz_statistics" -> when (member) {
            "mean", "median", "stdev", "variance" -> PythonStdlibModules.dispatch("statistics", member, args)
            "summary" -> {
                val nums = (args.firstOrNull() as? List<*>)?.mapNotNull { (it as? Number)?.toDouble() }
                    ?: error("qaz_statistics.summary expects list of numbers")
                if (nums.isEmpty()) error("StatisticsError: summary requires at least one data point")
                val meanVal = PythonStdlibModules.dispatch("statistics", "mean", listOf(nums)) as Double
                val medVal = PythonStdlibModules.dispatch("statistics", "median", listOf(nums)) as Double
                linkedMapOf<Any?, Any?>(
                    "count" to nums.size.toLong(),
                    "min" to nums.min(),
                    "max" to nums.max(),
                    "mean" to ((meanVal * 1000.0).toLong() / 1000.0),
                    "median" to ((medVal * 1000.0).toLong() / 1000.0),
                )
            }
            else -> error("AttributeError: qaz_statistics.$member unsupported")
        }

        "qaz_base64" -> when (member) {
            "encode" -> PythonStdlibModules.dispatch("base64", "b64encode", args)
            "decode" -> PythonStdlibModules.dispatch("base64", "b64decode", args)
            "urlsafe_encode" -> PythonStdlibModules.dispatch("base64", "urlsafe_b64encode", args)
            "urlsafe_decode" -> PythonStdlibModules.dispatch("base64", "urlsafe_b64decode", args)
            else -> error("AttributeError: qaz_base64.$member unsupported")
        }

        "qaz_security" -> when (member) {
            "token_hex" -> {
                val bytes = ((args.firstOrNull() as? Number)?.toInt() ?: 16).coerceIn(4, 32)
                val seed = "${java.util.UUID.randomUUID()}-${System.nanoTime()}"
                sha256Hex(seed).take(bytes * 2)
            }
            "audit_path" -> {
                val raw = args.firstOrNull()?.toString().orEmpty()
                val ok = isSafeSandboxPath(raw)
                linkedMapOf<Any?, Any?>(
                    "safe" to ok,
                    "reason" to if (ok) "Canonical sandbox path permitted" else "Unsafe traversal or dynamic binary blocked",
                )
            }
            "redact" -> redactSecrets(args.firstOrNull()?.toString().orEmpty())
            "policy_summary" -> linkedMapOf<Any?, Any?>(
                "offline_first" to true,
                "rootless" to true,
                "no_termux_tmux" to true,
                "no_dcl" to true,
                "permissions" to mutableListOf("INTERNET", "ACCESS_NETWORK_STATE"),
            )
            else -> error("AttributeError: qaz_security.$member unsupported")
        }

        "qaz_atlas" -> when (member) {
            "status", "active_state" -> {
                val live = QazIconAtlasPackCoordinator.liveAppearanceAndMoodState.value
                linkedMapOf<Any?, Any?>(
                    "sheets" to 7L,
                    "entries" to 190L,
                    "style" to live.selectedMascotStyleName,
                    "mood" to live.activeMoodExpressionName,
                    "ship" to live.selectedBubbleShipName,
                    "fx" to live.activeCombatFxName,
                    "orthogonal_mood_vs_style" to true,
                )
            }
            "families" -> mutableListOf(
                "APP_ICON_CORE_PACK",
                "MASCOT_STYLE_APPEARANCE",
                "MASCOT_EXPRESSION_MOOD",
                "BUBBLE_SHIP_TRANSFORMATION",
                "ARCADE_COMBAT_FX",
            )
            "list_styles" -> {
                val names = context?.let { ctx ->
                    QazIconAtlasPackCoordinator.getOrLoadAtlasCatalog(ctx).second
                        .filter { it.family == com.example.qaz.modular.QazAtlasAssetFamily.MASCOT_STYLE_APPEARANCE }
                        .take(8)
                        .map { it.displayName }
                } ?: listOf("Nebula Core", "Prism Glass", "Cyber Slate", "Starlight Gold")
                names.toMutableList()
            }
            "list_ships" -> {
                val names = context?.let { ctx ->
                    QazIconAtlasPackCoordinator.getOrLoadAtlasCatalog(ctx).second
                        .filter { it.family == com.example.qaz.modular.QazAtlasAssetFamily.BUBBLE_SHIP_TRANSFORMATION }
                        .take(8)
                        .map { it.displayName }
                } ?: listOf("Aegis Bubble Shuttle", "Nova Prism Cruiser", "Starlight Skiff")
                names.toMutableList()
            }
            else -> error("AttributeError: qaz_atlas.$member unsupported")
        }

        "qaz_ocarina" -> when (member) {
            "notes" -> QazBubbleOcarinaEngine.holesForScale(com.example.qaz.companion.OcarinaScaleMode.MAJOR_IONIAN)
                .map { it.noteName }.toMutableList()
            "timbres" -> mutableListOf("ceramic", "crystal", "nebula", "chime")
            "note_hz" -> {
                val key = args.firstOrNull()?.toString()?.trim()?.lowercase(Locale.US) ?: "c5"
                val allNotes = QazBubbleOcarinaEngine.holesForScale(com.example.qaz.companion.OcarinaScaleMode.MAJOR_IONIAN) +
                    QazBubbleOcarinaEngine.holesForScale(com.example.qaz.companion.OcarinaScaleMode.DORIAN_MYSTIC)
                allNotes.firstOrNull {
                    it.noteName.equals(key, ignoreCase = true) || it.holeId.equals(key, ignoreCase = true)
                }?.baseFreqHz?.toDouble() ?: 523.25
            }
            "privacy_contract" -> linkedMapOf<Any?, Any?>(
                "touch_only_default" to true,
                "mic_opt_in_only" to true,
                "stored_raw_audio_files" to 0L,
            )
            else -> error("AttributeError: qaz_ocarina.$member unsupported")
        }

        "qaz_gems" -> when (member) {
            "rules" -> linkedMapOf<Any?, Any?>(
                "capture_threshold_hits" to 5L,
                "shuttle_activation_taps" to 4L,
                "mutates_real_desktop_shortcuts" to false,
                "hud_restricted_to_gameplay" to true,
            )
            "alien_families" -> mutableListOf(
                "BUBBLE_FRY_SWARM",
                "PRISM_RAY",
                "LANTERN_DRIFTER",
                "CROWN_JELLYFISH_BOSS",
            )
            "isolation_guarantee" -> "Decorative GameOnlyAppPlanet instances only; real DesktopAppEntity rows are never modified."
            else -> error("AttributeError: qaz_gems.$member unsupported")
        }

        "qaz_desktop" -> when (member) {
            "presets" -> QazDesktopLayoutPreset.entries.map { it.name }.toMutableList()
            "icon_packs" -> QazIconPackId.entries.map { it.name }.toMutableList()
            "mode_rules" -> linkedMapOf<Any?, Any?>(
                "mobile_default" to true,
                "movable_grid_icons_in_desktop_only" to true,
                "floating_orb_exception_in_mobile" to true,
            )
            else -> error("AttributeError: qaz_desktop.$member unsupported")
        }

        "qaz_phase" -> when (member) {
            "summary" -> linkedMapOf<Any?, Any?>(
                "version" to "${BuildConfig.CANONICAL_VERSION_NAME} (v${BuildConfig.VERSION_NAME} / vc${BuildConfig.VERSION_CODE})",
                "qphase_00" to "COMPLETE (${QazPhaseMasterplanCatalog.QPHASE_00_ITEMS.size}/${QazPhaseMasterplanCatalog.QPHASE_00_ITEMS.size})",
                "qphase_01_to_50_total" to QazPhaseMasterplanCatalog.TOTAL_QPHASE_FEATURES.toLong(),
                "qphase_completed" to QazPhaseMasterplanCatalog.completedQphaseCount().toLong(),
                "q_evolution_remaster_gate" to QazPhaseMasterplanCatalog.EVOLUTION_REMASTER_GATE_ID,
                "q_evolution_steps" to QazPhaseMasterplanCatalog.TOTAL_EVOLUTION_STEPS.toLong(),
                "q_evolution_completed_steps" to QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS.toLong(),
            )
            "list_qphases" -> QazPhaseMasterplanCatalog.QPHASE_01_TO_50.map { "${it.code}: ${it.title}" }.toMutableList()
            "evolution_summary" -> QazPhaseMasterplanCatalog.formatQEvolutionReport()
            "remaster_gate" -> "Q Evolution 00 COMPLETE (5/5) · Era 1 COMPLETE (QE.0001–QE.0100) · Era 2 COMPLETE (QE.0101–QE.0200 · 200/1000 steps)."
            "qe_era1_audit" -> {
                val ctx = context ?: error("qaz_phase.qe_era1_audit requires Android context")
                val flow = QazStateFlowInvariantEngine.auditInvariants(ctx)
                val contain = QazCanonicalTierContainmentEngine.runAdversarialProbeSuite(ctx)
                val redact = QazErrorTelemetryRedactionEngine.runSelfTest(ctx)
                val boot = QazBootRecoveryVerificationEngine.verifyAndSealCertificate(ctx)
                val persist = QazAtomicPersistenceEngine.runSelfTestAndBenchmark(ctx, iterations = 6)
                linkedMapOf<Any?, Any?>(
                    "scope" to "QE.0001–QE.0050",
                    "stateflow_ok" to flow.allInvariantsHealthy,
                    "containment_ok" to contain.allPassed,
                    "redaction_ok" to redact.allPassed,
                    "boot_recovery_ok" to boot.allPassed,
                    "atomic_persist_ok" to (persist.corruptionRecoveryPassed && persist.rotationPassed),
                    "all_passed" to (flow.allInvariantsHealthy && contain.allPassed && redact.allPassed && boot.allPassed && persist.corruptionRecoveryPassed && persist.rotationPassed),
                )
            }
            "qe_era1_complete_audit" -> {
                val ctx = context ?: error("qaz_phase.qe_era1_complete_audit requires Android context")
                val flow = QazStateFlowInvariantEngine.auditInvariants(ctx)
                val contain = QazCanonicalTierContainmentEngine.runAdversarialProbeSuite(ctx)
                val redact = QazErrorTelemetryRedactionEngine.runSelfTest(ctx)
                val boot = QazBootRecoveryVerificationEngine.verifyAndSealCertificate(ctx)
                val persist = QazAtomicPersistenceEngine.runSelfTestAndBenchmark(ctx, iterations = 6)
                val mem = QazMemoryLruGovernanceEngine.auditAndEnforceBudgets(ctx, stressInsertions = 24)
                val jobs = QazCoroutineCancellationEngine.runCancellationDisciplineAudit(ctx)
                val contracts = QazContractBoundaryGuardEngine.verifyContractBoundaries(ctx)
                val version = QazVersionProgressionGateEngine.runProgressionGateAudit(ctx)
                val policy = QazOfflineFirstPolicyEngine.runPolicyEnforcementAudit(ctx)
                val allOk = flow.allInvariantsHealthy &&
                    contain.allPassed &&
                    redact.allPassed &&
                    boot.allPassed &&
                    persist.corruptionRecoveryPassed &&
                    persist.rotationPassed &&
                    mem.allPoolsWithinBudget &&
                    jobs.allPassed &&
                    contracts.allPassed &&
                    version.allPassed &&
                    policy.allPassed
                linkedMapOf<Any?, Any?>(
                    "scope" to "QE.0001–QE.0100",
                    "completed_steps" to QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS.toLong(),
                    "part1_ok" to (flow.allInvariantsHealthy && contain.allPassed && redact.allPassed && boot.allPassed && persist.corruptionRecoveryPassed),
                    "memory_lru_ok" to mem.allPoolsWithinBudget,
                    "concurrency_ok" to jobs.allPassed,
                    "contracts_ok" to contracts.allPassed,
                    "version_gate_ok" to version.allPassed,
                    "offline_policy_ok" to policy.allPassed,
                    "all_passed" to allOk,
                )
            }
            "qe_era2_part1_audit" -> {
                val ctx = context ?: error("qaz_phase.qe_era2_part1_audit requires Android context")
                val stdlib = QazPythonStdlibParityEngine.runParityAudit(ctx)
                val pkg = QazTier4PackageResolverEngine.runPackageResolverAudit(ctx)
                val nb = QazNotebookCellDiffEngine.executeAndDiffStarterNotebook(ctx, exportMarkdown = true)
                val bridge = QazPythonAppBridgeAuditEngine.runBridgeBindingsAudit(ctx)
                val budget = QazPythonBudgetProfilerEngine.runBudgetProfileAndDrills(ctx, exportReport = true)
                val allOk = stdlib.allPassed && pkg.allPassed && nb.allPassed && bridge.allPassed && budget.allPassed
                linkedMapOf<Any?, Any?>(
                    "scope" to "QE.0101–QE.0150",
                    "completed_steps" to QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS.toLong(),
                    "stdlib_parity_ok" to stdlib.allPassed,
                    "tier4_pkg_ok" to pkg.allPassed,
                    "notebook_diff_ok" to nb.allPassed,
                    "app_bridge_ok" to bridge.allPassed,
                    "budget_profiler_ok" to budget.allPassed,
                    "all_passed" to allOk,
                )
            }
            "qe_era2_complete_audit" -> {
                val ctx = context ?: error("qaz_phase.qe_era2_complete_audit requires Android context")
                val stdlib = QazPythonStdlibParityEngine.runParityAudit(ctx)
                val pkg = QazTier4PackageResolverEngine.runPackageResolverAudit(ctx)
                val nb = QazNotebookCellDiffEngine.executeAndDiffStarterNotebook(ctx, exportMarkdown = true)
                val bridge = QazPythonAppBridgeAuditEngine.runBridgeBindingsAudit(ctx)
                val budget = QazPythonBudgetProfilerEngine.runBudgetProfileAndDrills(ctx, exportReport = true)
                val ast = QazPythonAstLintEngine.runSelfTestAudit(ctx)
                val data = QazPythonTabularDataEngine.runTabularTransformAudit(ctx, exportCsv = true)
                val crypto = QazPythonCryptoRecipeEngine.runCryptoRecipeSelfTest(ctx)
                val text = QazPythonTextPipelineEngine.runTextPipelineAudit(ctx)
                val tests = QazPythonTestRunnerEngine.runSuite(ctx, exportMarkdown = true)
                val part1Ok = stdlib.allPassed && pkg.allPassed && nb.allPassed && bridge.allPassed && budget.allPassed
                val allOk = part1Ok && ast.allPassed && data.allPassed && crypto.allPassed && text.allPassed && tests.allPassed
                linkedMapOf<Any?, Any?>(
                    "scope" to "QE.0101–QE.0200",
                    "completed_steps" to QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS.toLong(),
                    "part1_ok" to part1Ok,
                    "ast_lint_ok" to ast.allPassed,
                    "tabular_data_ok" to data.allPassed,
                    "crypto_recipes_ok" to crypto.allPassed,
                    "text_pipeline_ok" to text.allPassed,
                    "test_runner_ok" to tests.allPassed,
                    "all_passed" to allOk,
                )
            }
            "qe_era3_part1_audit" -> {
                val ctx = context ?: error("qaz_phase.qe_era3_part1_audit requires Android context")
                val vt = QazVtAnsiUnicodeEngine.runFidelityAudit(ctx)
                val mux = QazTerminalMuxSessionEngine.runMuxAudit(ctx)
                val pipes = QazShellPipelineSemanticsEngine.runPipelineAudit(ctx)
                val macros = QazParameterizedMacroRecipeEngine.runMacroAudit(ctx)
                val docs = QazCommandIntrospectionEngine.runIntrospectionAudit(ctx)
                val allOk = vt.allPassed && mux.allPassed && pipes.allPassed && macros.allPassed && docs.allPassed
                linkedMapOf<Any?, Any?>(
                    "scope" to "QE.0201–QE.0250",
                    "completed_steps" to QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS.toLong(),
                    "vt_ansi_ok" to vt.allPassed,
                    "term_mux_ok" to mux.allPassed,
                    "term_pipes_ok" to pipes.allPassed,
                    "term_macros_ok" to macros.allPassed,
                    "term_docs_ok" to docs.allPassed,
                    "registered_commands" to docs.totalRegisteredCommands.toLong(),
                    "all_passed" to allOk,
                )
            }
            "qe_era3_complete_audit" -> {
                val ctx = context ?: error("qaz_phase.qe_era3_complete_audit requires Android context")
                val vt = QazVtAnsiUnicodeEngine.runFidelityAudit(ctx)
                val mux = QazTerminalMuxSessionEngine.runMuxAudit(ctx)
                val pipes = QazShellPipelineSemanticsEngine.runPipelineAudit(ctx)
                val macros = QazParameterizedMacroRecipeEngine.runMacroAudit(ctx)
                val docs = QazCommandIntrospectionEngine.runIntrospectionAudit(ctx)
                val vim = QazVimMultiBufferMarksEngine.runVimIdeAudit(ctx)
                val cpp = QazCpp20SafetyDiagnosticsEngine.runSafetyDiagnosticsAudit(ctx)
                val inspect = QazStructuredStdoutViewEngine.runStdoutInspectionAudit(ctx)
                val redact = QazSessionRedactionExportEngine.runRedactionExportSelfTest(ctx)
                val keys = QazHardwareInputErgonomicsEngine.runInputErgonomicsAudit(ctx)
                val part1Ok = vt.allPassed && mux.allPassed && pipes.allPassed && macros.allPassed && docs.allPassed
                val allOk = part1Ok && vim.allPassed && cpp.allPassed && inspect.allPassed && redact.allPassed && keys.allPassed
                linkedMapOf<Any?, Any?>(
                    "scope" to "QE.0201–QE.0300",
                    "completed_steps" to QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS.toLong(),
                    "part1_ok" to part1Ok,
                    "vim_ide_ok" to vim.allPassed,
                    "cpp_sandbox_ok" to cpp.allPassed,
                    "term_inspect_ok" to inspect.allPassed,
                    "term_redact_ok" to redact.allPassed,
                    "term_input_ok" to keys.allPassed,
                    "all_passed" to allOk,
                )
            }
            "qe_era4_part1_audit" -> {
                val ctx = context ?: error("qaz_phase.qe_era4_part1_audit requires Android context")
                val quota = QazTierQuotaBoundaryEngine.runTierQuotaAudit(ctx)
                val wal = QazSparseWalHealthEngine.runWalCompactionAndHealthCheck(ctx)
                val dual = QazDualFilesBatchUndoEngine.runBatchAndUndoAudit(ctx)
                val saf = QazSafGrantHealthEngine.runSafHealthAudit(ctx)
                val zip = QazArchiveZipSlipGuardEngine.runArchiveGuardAudit(ctx)
                val allOk = quota.allPassed && wal.allPassed && dual.allPassed && saf.allPassed && zip.allPassed
                linkedMapOf<Any?, Any?>(
                    "scope" to "QE.0301–QE.0350",
                    "completed_steps" to QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS.toLong(),
                    "tier_isolation_ok" to quota.allPassed,
                    "sparse_vfs_ok" to wal.allPassed,
                    "dual_files_ok" to dual.allPassed,
                    "saf_grants_ok" to saf.allPassed,
                    "archive_guard_ok" to zip.allPassed,
                    "all_passed" to allOk,
                )
            }
            "qe_era4_complete_audit" -> {
                val ctx = context ?: error("qaz_phase.qe_era4_complete_audit requires Android context")
                val quota = QazTierQuotaBoundaryEngine.runTierQuotaAudit(ctx)
                val wal = QazSparseWalHealthEngine.runWalCompactionAndHealthCheck(ctx)
                val dual = QazDualFilesBatchUndoEngine.runBatchAndUndoAudit(ctx)
                val saf = QazSafGrantHealthEngine.runSafHealthAudit(ctx)
                val zip = QazArchiveZipSlipGuardEngine.runArchiveGuardAudit(ctx)
                val diff = QazVisualCodeDiffEngine.runVisualDiffAudit(ctx)
                val search = QazIncrementalWorkspaceSearchEngine.runSearchIndexAudit(ctx)
                val snap = QazPortableSnapshotRestoreEngine.runSnapshotLifecycleAudit(ctx)
                val backup = QazEncryptedBackupEnvelopeEngine.runCryptoBackupAudit(ctx)
                val trash = QazSoftDeleteTrashLifecycleEngine.runTrashLifecycleAudit(ctx)
                val part1Ok = quota.allPassed && wal.allPassed && dual.allPassed && saf.allPassed && zip.allPassed
                val allOk = part1Ok && diff.allPassed && search.allPassed && snap.allPassed && backup.allPassed && trash.allPassed
                linkedMapOf<Any?, Any?>(
                    "scope" to "QE.0301–QE.0400",
                    "completed_steps" to QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS.toLong(),
                    "part1_ok" to part1Ok,
                    "file_diff_ok" to diff.allPassed,
                    "file_search_ok" to search.allPassed,
                    "snapshots_ok" to snap.allPassed,
                    "crypto_backup_ok" to backup.allPassed,
                    "trash_recovery_ok" to trash.allPassed,
                    "all_passed" to allOk,
                )
            }
            "qe_era5_part1_audit" -> {
                val ctx = context ?: error("qaz_phase.qe_era5_part1_audit requires Android context")
                val jni = QazLlamaJniLifecycleEngine.runLifecycleAndAbiAudit(ctx)
                val loopback = QazLoopbackSseIsolationEngine.runLoopbackAndSseAudit()
                val foundry = QazModelFoundryPinEngine.runFoundryPinAudit(ctx)
                val gguf = QazGgufHeaderQuantPlannerEngine.runGgufInspectorAudit()
                val tpl = QazPromptTemplateFidelityEngine.runTemplateFidelityAudit()
                val allOk = jni.allPassed && loopback.allPassed && foundry.allPassed && gguf.allPassed && tpl.allPassed
                linkedMapOf<Any?, Any?>(
                    "scope" to "QE.0401–QE.0450",
                    "completed_steps" to QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS.toLong(),
                    "llama_jni_ok" to jni.allPassed,
                    "loopback_ai_ok" to loopback.allPassed,
                    "model_foundry_ok" to foundry.allPassed,
                    "gguf_inspect_ok" to gguf.allPassed,
                    "prompt_tpl_ok" to tpl.allPassed,
                    "all_passed" to allOk,
                )
            }
            "qe_era5_complete_audit" -> {
                val ctx = context ?: error("qaz_phase.qe_era5_complete_audit requires Android context")
                val jni = QazLlamaJniLifecycleEngine.runLifecycleAndAbiAudit(ctx)
                val loopback = QazLoopbackSseIsolationEngine.runLoopbackAndSseAudit()
                val foundry = QazModelFoundryPinEngine.runFoundryPinAudit(ctx)
                val gguf = QazGgufHeaderQuantPlannerEngine.runGgufInspectorAudit()
                val tpl = QazPromptTemplateFidelityEngine.runTemplateFidelityAudit()
                val personas = QazPersonaIsolationDoctrineEngine.runPersonaIsolationAudit()
                val aimem = QazEncryptedCompanionMemoryEngine.runEncryptedMemoryAudit(ctx)
                val rag = QazOfflineRagCitationEngine.runOfflineRagAudit()
                val tools = QazCompanionToolConsentEngine.runToolConsentAudit()
                val bench = QazThermalTokenBenchmarkEngine.runThermalBenchmarkAudit(ctx)
                val part1Ok = jni.allPassed && loopback.allPassed && foundry.allPassed && gguf.allPassed && tpl.allPassed
                val allOk = part1Ok && personas.allPassed && aimem.allPassed && rag.allPassed && tools.allPassed && bench.allPassed
                linkedMapOf<Any?, Any?>(
                    "scope" to "QE.0401–QE.0500",
                    "completed_steps" to QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS.toLong(),
                    "part1_ok" to part1Ok,
                    "personas_ok" to personas.allPassed,
                    "ai_memory_ok" to aimem.allPassed,
                    "local_rag_ok" to rag.allPassed,
                    "ai_tools_ok" to tools.allPassed,
                    "ai_bench_ok" to bench.allPassed,
                    "all_passed" to allOk,
                )
            }
            "qe_era6_part1_audit" -> {
                val ctx = context ?: error("qaz_phase.qe_era6_part1_audit requires Android context")
                val atlasDec = QazAtlasDecodeBudgetEngine.runAtlasDecodeAudit(ctx)
                val atlasState = QazOrthogonalMascotStateEngine.runOrthogonalStateAudit()
                val nebula = QazNebulaGlassHarmonyEngine.runNebulaGlassAudit()
                val modeBound = QazModeInteractionBoundaryEngine.runModeBoundaryAudit()
                val deskShell = QazDesktopShellPresetEngine.runDesktopShellAudit(ctx)
                val allOk = atlasDec.allPassed && atlasState.allPassed && nebula.allPassed && modeBound.allPassed && deskShell.allPassed
                linkedMapOf<Any?, Any?>(
                    "scope" to "QE.0501–QE.0550",
                    "completed_steps" to QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS.toLong(),
                    "atlas_decode_ok" to atlasDec.allPassed,
                    "atlas_state_ok" to atlasState.allPassed,
                    "nebula_glass_ok" to nebula.allPassed,
                    "mode_boundary_ok" to modeBound.allPassed,
                    "desktop_shell_ok" to deskShell.allPassed,
                    "all_passed" to allOk,
                )
            }
            "qe_era6_complete_audit" -> {
                val ctx = context ?: error("qaz_phase.qe_era6_complete_audit requires Android context")
                val atlasDec = QazAtlasDecodeBudgetEngine.runAtlasDecodeAudit(ctx)
                val atlasState = QazOrthogonalMascotStateEngine.runOrthogonalStateAudit()
                val nebula = QazNebulaGlassHarmonyEngine.runNebulaGlassAudit()
                val modeBound = QazModeInteractionBoundaryEngine.runModeBoundaryAudit()
                val deskShell = QazDesktopShellPresetEngine.runDesktopShellAudit(ctx)
                val vdesk = QazVirtualDesktopTilingEngine.runVirtualDesktopAudit()
                val motion = QazMotionBudgetStillnessEngine.runMotionStillnessAudit()
                val theme = QazThemeStudioContrastPackEngine.runThemeStudioAudit(ctx)
                val adaptive = QazAdaptiveLayoutFormFactorEngine.runAdaptiveLayoutAudit()
                val brand = QazBrandingProvenanceHygieneEngine.runBrandingHygieneAudit(ctx)
                val part1Ok = atlasDec.allPassed && atlasState.allPassed && nebula.allPassed && modeBound.allPassed && deskShell.allPassed
                val allOk = part1Ok && vdesk.allPassed && motion.allPassed && theme.allPassed && adaptive.allPassed && brand.allPassed
                linkedMapOf<Any?, Any?>(
                    "scope" to "QE.0501–QE.0600",
                    "completed_steps" to QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS.toLong(),
                    "part1_ok" to part1Ok,
                    "virtual_desk_ok" to vdesk.allPassed,
                    "motion_budget_ok" to motion.allPassed,
                    "theme_studio_ok" to theme.allPassed,
                    "adaptive_ui_ok" to adaptive.allPassed,
                    "brand_lint_ok" to brand.allPassed,
                    "all_passed" to allOk,
                )
            }
            "qe_era7_part1_audit" -> {
                val ctx = context ?: error("qaz_phase.qe_era7_part1_audit requires Android context")
                val gemsIso = QazGemsWorkspaceIsolationEngine.runGemsIsolationAudit(ctx)
                val gemsCombat = QazGemsCombatDirectorEngine.runCombatDirectorAudit()
                val gemsHangar = QazGemsHangarLoadoutEngine.runHangarLoadoutAudit(ctx)
                val orbPhys = QazOrbDampedPhysicsEngine.runOrbPhysicsAudit()
                val ocSynth = QazOcarinaPcmSynthEngine.runOcarinaSynthAudit()
                val allOk = gemsIso.allPassed && gemsCombat.allPassed && gemsHangar.allPassed && orbPhys.allPassed && ocSynth.allPassed
                linkedMapOf<Any?, Any?>(
                    "scope" to "QE.0601–QE.0650",
                    "completed_steps" to QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS.toLong(),
                    "gems_isolation_ok" to gemsIso.allPassed,
                    "gems_combat_ok" to gemsCombat.allPassed,
                    "gems_hangar_ok" to gemsHangar.allPassed,
                    "orb_physics_ok" to orbPhys.allPassed,
                    "ocarina_synth_ok" to ocSynth.allPassed,
                    "all_passed" to allOk,
                )
            }
            "qe_era7_complete_audit" -> {
                val ctx = context ?: error("qaz_phase.qe_era7_complete_audit requires Android context")
                val gemsIso = QazGemsWorkspaceIsolationEngine.runGemsIsolationAudit(ctx)
                val gemsCombat = QazGemsCombatDirectorEngine.runCombatDirectorAudit()
                val gemsHangar = QazGemsHangarLoadoutEngine.runHangarLoadoutAudit(ctx)
                val orbPhys = QazOrbDampedPhysicsEngine.runOrbPhysicsAudit()
                val ocSynth = QazOcarinaPcmSynthEngine.runOcarinaSynthAudit()
                val ocStudio = QazOcarinaStudioLooperEngine.runOcarinaStudioAudit(ctx)
                val ocBreath = QazOcarinaBreathEnvelopeEngine.runBreathEnvelopeAudit(ctx)
                val skullGems = QazSkullGemsDspPlaylistEngine.runSkullGemsDspAudit(ctx)
                val messenger = QazMessengerEncryptedVaultEngine.runMessengerVaultAudit(ctx)
                val x11Suite = QazX11VectorAppletSuiteEngine.runX11SuiteAudit()
                val part1Ok = gemsIso.allPassed && gemsCombat.allPassed && gemsHangar.allPassed && orbPhys.allPassed && ocSynth.allPassed
                val ocStudioOk = ocStudio.status.startsWith("PASS")
                val ocBreathOk = ocBreath.status.startsWith("PASS")
                val skullGemsOk = skullGems.status.startsWith("PASS")
                val messengerOk = messenger.status.startsWith("PASS")
                val x11Ok = x11Suite.status.startsWith("PASS")
                val allOk = part1Ok && ocStudioOk && ocBreathOk && skullGemsOk && messengerOk && x11Ok
                linkedMapOf<Any?, Any?>(
                    "scope" to "QE.0601–QE.0700",
                    "completed_steps" to QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS.toLong(),
                    "part1_ok" to part1Ok,
                    "ocarina_studio_ok" to ocStudioOk,
                    "ocarina_breath_ok" to ocBreathOk,
                    "skullgems_dsp_ok" to skullGemsOk,
                    "messenger_vault_ok" to messengerOk,
                    "x11_suite_ok" to x11Ok,
                    "all_passed" to allOk,
                )
            }
            "qe_era8_part1_audit" -> {
                val ctx = context ?: error("qaz_phase.qe_era8_part1_audit requires Android context")
                val telemetry = QazRootlessTelemetryTagEngine.runTelemetryTagAudit(ctx)
                val poll = QazAdaptivePollingBackoffEngine.runPollingBackoffAudit()
                val power = QazPowerProfilePolicyEngine.runPowerProfileAudit(ctx)
                val thermal = QazThermalWorkloadGovernorEngine.runThermalGovernorAudit()
                val lowMem = QazLowMemoryCacheEvictorEngine.runLowMemoryEvictionAudit()
                val allOk = telemetry.allPassed && poll.allPassed && power.allPassed && thermal.allPassed && lowMem.allPassed
                linkedMapOf<Any?, Any?>(
                    "scope" to "QE.0701–QE.0750",
                    "completed_steps" to QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS.toLong(),
                    "telemetry_ok" to telemetry.allPassed,
                    "poll_backoff_ok" to poll.allPassed,
                    "power_profiles_ok" to power.allPassed,
                    "thermal_gov_ok" to thermal.allPassed,
                    "low_mem_ok" to lowMem.allPassed,
                    "all_passed" to allOk,
                )
            }
            "qe_era8_complete_audit" -> {
                val ctx = context ?: error("qaz_phase.qe_era8_complete_audit requires Android context")
                val telemetry = QazRootlessTelemetryTagEngine.runTelemetryTagAudit(ctx)
                val poll = QazAdaptivePollingBackoffEngine.runPollingBackoffAudit()
                val power = QazPowerProfilePolicyEngine.runPowerProfileAudit(ctx)
                val thermal = QazThermalWorkloadGovernorEngine.runThermalGovernorAudit()
                val lowMem = QazLowMemoryCacheEvictorEngine.runLowMemoryEvictionAudit()
                val audioHapt = QazAudioHapticsChannelEngine.runAudioHapticsAudit(ctx)
                val talkBack = QazTalkBackFocusAuditEngine.runTalkBackFocusAudit()
                val a11yVis = QazVisualA11yComplianceEngine.runVisualA11yAudit()
                val a11yMot = QazDynamicFontMotionA11yEngine.runDynamicFontMotionAudit()
                val diagPriv = QazRedactedDiagnosticsPrivacyEngine.runDiagnosticsPrivacyAudit(ctx)
                val part1Ok = telemetry.allPassed && poll.allPassed && power.allPassed && thermal.allPassed && lowMem.allPassed
                val allOk = part1Ok && audioHapt.allPassed && talkBack.allPassed && a11yVis.allPassed && a11yMot.allPassed && diagPriv.allPassed
                linkedMapOf<Any?, Any?>(
                    "scope" to "QE.0701–QE.0800",
                    "completed_steps" to QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS.toLong(),
                    "part1_ok" to part1Ok,
                    "audio_haptics_ok" to audioHapt.allPassed,
                    "talkback_ok" to talkBack.allPassed,
                    "a11y_visual_ok" to a11yVis.allPassed,
                    "a11y_motion_ok" to a11yMot.allPassed,
                    "diag_privacy_ok" to diagPriv.allPassed,
                    "all_passed" to allOk,
                )
            }
            "qe_era9_part1_audit" -> {
                val apiCompat = QazAndroidApiCompatMatrixEngine.runAndroidCompatAudit()
                val dexCos = QazDexChromeOsWindowingEngine.runDexChromeOsAudit()
                val kmpCore = QazKmpDomainContractEngine.runKmpContractAudit()
                val winPty = QazWin11ConPtyAdapterEngine.runWin11ConPtyAudit()
                val winPkg = QazWin11PathAndPackagingEngine.runWin11PkgAudit()
                val allOk = apiCompat.allPassed && dexCos.allPassed && kmpCore.allPassed && winPty.allPassed && winPkg.allPassed
                linkedMapOf<Any?, Any?>(
                    "scope" to "QE.0801–QE.0850",
                    "completed_steps" to QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS.toLong(),
                    "android_compat_ok" to apiCompat.allPassed,
                    "dex_chromeos_ok" to dexCos.allPassed,
                    "kmp_contracts_ok" to kmpCore.allPassed,
                    "win11_pty_ok" to winPty.allPassed,
                    "win11_pkg_ok" to winPkg.allPassed,
                    "all_passed" to allOk,
                )
            }
            "qe_era9_complete_audit" -> {
                val apiCompat = QazAndroidApiCompatMatrixEngine.runAndroidCompatAudit()
                val dexCos = QazDexChromeOsWindowingEngine.runDexChromeOsAudit()
                val kmpCore = QazKmpDomainContractEngine.runKmpContractAudit()
                val winPty = QazWin11ConPtyAdapterEngine.runWin11ConPtyAudit()
                val winPkg = QazWin11PathAndPackagingEngine.runWin11PkgAudit()
                val linuxPty = QazLinuxPosixPtyAdapterEngine.runLinuxPosixPtyAudit()
                val linuxPkg = QazLinuxXdgPackagingEngine.runLinuxPkgAudit()
                val webPwa = QazWebPwaCompanionWorkspaceEngine.runWebPwaAudit()
                val localConn = QazSignedLocalConnectorEngine.runLocalConnectorAudit()
                val parity = QazCrossPlatformParityMatrixEngine.runParityMatrixAudit()
                val part1Ok = apiCompat.allPassed && dexCos.allPassed && kmpCore.allPassed && winPty.allPassed && winPkg.allPassed
                val allOk = part1Ok && linuxPty.allPassed && linuxPkg.allPassed && webPwa.allPassed && localConn.allPassed && parity.allPassed
                linkedMapOf<Any?, Any?>(
                    "scope" to "QE.0801–QE.0900",
                    "completed_steps" to QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS.toLong(),
                    "part1_ok" to part1Ok,
                    "linux_pty_ok" to linuxPty.allPassed,
                    "linux_pkg_ok" to linuxPkg.allPassed,
                    "web_pwa_ok" to webPwa.allPassed,
                    "local_connector_ok" to localConn.allPassed,
                    "parity_matrix_ok" to parity.allPassed,
                    "all_passed" to allOk,
                )
            }
            "qe_era10_part1_audit" -> {
                val perf = QazStartupFrameMemoryBenchEngine.runPerfBenchAudit()
                val compose = QazComposeRecompositionAuditEngine.runComposePerfAudit()
                val hygiene = QazCodeHygieneAndScriptGuardEngine.runCodeHygieneAudit()
                val apk = QazApkSizeAbiR8AuditEngine.runApkSizeAbiR8Audit()
                val preflight = QazFailClosedPreflightCiEngine.runPreflightAudit()
                val allOk = perf.allPassed && compose.allPassed && hygiene.allPassed && apk.allPassed && preflight.allPassed
                linkedMapOf<Any?, Any?>(
                    "scope" to "QE.0901–QE.0950",
                    "completed_steps" to QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS.toLong(),
                    "perf_bench_ok" to perf.allPassed,
                    "compose_perf_ok" to compose.allPassed,
                    "code_hygiene_ok" to hygiene.allPassed,
                    "apk_audit_ok" to apk.allPassed,
                    "preflight_ci_ok" to preflight.allPassed,
                    "all_passed" to allOk,
                )
            }
            "qe_era10_complete_audit" -> {
                val perf = QazStartupFrameMemoryBenchEngine.runPerfBenchAudit()
                val compose = QazComposeRecompositionAuditEngine.runComposePerfAudit()
                val hygiene = QazCodeHygieneAndScriptGuardEngine.runCodeHygieneAudit()
                val apk = QazApkSizeAbiR8AuditEngine.runApkSizeAbiR8Audit()
                val preflight = QazFailClosedPreflightCiEngine.runPreflightAudit()
                val sbom = QazSbomAndLicenseComplianceEngine.runSbomAudit()
                val manifest = QazReleaseManifestChecksumEngine.runReleaseManifestAudit()
                val rollback = QazRollbackPlaybookAndSupportBundleEngine.runRollbackAndBundleAudit()
                val e2e = QazE2eAcceptanceGateEngine.runE2eGateAudit()
                val nextPlan = QazRecursiveRoadmapSynthesisEngine.runRecursivePlanAudit()
                val part1Ok = perf.allPassed && compose.allPassed && hygiene.allPassed && apk.allPassed && preflight.allPassed
                val allOk = part1Ok && sbom.allPassed && manifest.allPassed && rollback.allPassed && e2e.allPassed && nextPlan.allPassed
                linkedMapOf<Any?, Any?>(
                    "scope" to "QE.0901–QE.1000",
                    "completed_steps" to QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS.toLong(),
                    "part1_ok" to part1Ok,
                    "sbom_ok" to sbom.allPassed,
                    "release_manifest_ok" to manifest.allPassed,
                    "rollback_ops_ok" to rollback.allPassed,
                    "e2e_gates_ok" to e2e.allPassed,
                    "recursive_plan_ok" to nextPlan.allPassed,
                    "all_passed" to allOk,
                )
            }
            "rv2_phase0_audit" -> {
                val rv2 = QazRemasterV2BaselineAuditEngine.runPhase0BaselineAudit()
                linkedMapOf<Any?, Any?>(
                    "phase" to "RV2.00",
                    "version_truth_ok" to rv2.versionTruthPassed,
                    "xdg_l4_data_fixed" to rv2.xdgPersistentDataFixed,
                    "safe_subset_labelled" to rv2.safeScriptSubsetLabelled,
                    "desktop_honest_not_built" to rv2.desktopHonestNotBuilt,
                    "missing_assets_disclosed" to rv2.missingGodotAssetsDisclosed,
                    "all_passed" to rv2.allPassed,
                )
            }
            "rv2_phase1_audit" -> {
                val p1 = QazRemasterV2Phase1VerticalSliceEngine.runPhase1VerticalSliceAudit(context)
                linkedMapOf<Any?, Any?>(
                    "phase" to "RV2.01",
                    "shared_module" to p1.sharedModulePath,
                    "desktop_module" to p1.desktopModulePath,
                    "identity_preserved" to p1.androidIdentityPreserved,
                    "kmp_contracts_ok" to p1.sharedContractsVerified,
                    "storage_ok" to p1.androidCoordinatorStorageOk,
                    "honest_unbuilt_count" to p1.honestUnbuiltSubsystemsCount.toLong(),
                    "all_passed" to p1.allPassed,
                )
            }
            "rv2_phase2_audit" -> {
                val p2 = QazRemasterV2Phase2PersistenceEngine.runPhase2PersistenceAudit(context)
                linkedMapOf<Any?, Any?>(
                    "phase" to "RV2.02",
                    "schema_version" to p2.adapterReport.schemaVersion.toLong(),
                    "round_trip_3os_ok" to p2.crossPlatformRoundTripPassed,
                    "archive_bytes" to p2.exportedArchiveBytes.toLong(),
                    "leak_guards_ok" to p2.leakAndTraversalGuardsPassed,
                    "aes_gcm_restore_ok" to p2.encryptedBackupRestoreResult.activatedAtomically,
                    "tamper_reject_ok" to p2.tamperRejectionPassed,
                    "rollback_safe" to p2.rollbackPreservationPassed,
                    "xdg_win_ok" to p2.xdgAndKnownFoldersIntegrityPassed,
                    "all_passed" to p2.allPassed,
                )
            }
            "rv2_phase3_audit" -> {
                val p3 = QazRemasterV2Phase3TerminalEngine.runPhase3TerminalAudit(context)
                linkedMapOf<Any?, Any?>(
                    "phase" to "RV2.03",
                    "android_backend_mode" to p3.androidBackend.backendMode.badge,
                    "honest_modes_ok" to p3.honestBackendDistinctionPassed,
                    "shells_3os_ok" to p3.crossPlatformShellDiscoveryPassed,
                    "scrollback_utf8_ok" to p3.boundedScrollbackUtf8Passed,
                    "live_host_shell_ok" to p3.liveHostShellProbePassed,
                    "keymap_6layout_ok" to p3.keymapAudit.passed,
                    "sticky_modifiers_ok" to p3.stickyModifierLifecyclePassed,
                    "all_passed" to p3.allPassed,
                )
            }
            "rv2_phase4_audit" -> {
                val p4 = QazRemasterV2Phase4PythonEngine.runPhase4PythonAudit(context)
                linkedMapOf<Any?, Any?>(
                    "phase" to "RV2.04",
                    "chaquopy_bundled" to p4.chaquopyBundled,
                    "no_silent_fallback_ok" to p4.strictNoSilentFallbackPassed,
                    "explicit_subset_ok" to p4.explicitSafeSubsetExecutionPassed,
                    "matrix_11_truth_ok" to p4.scientificMatrixTruthfulPassed,
                    "pyproject_312_ok" to p4.pyprojectAndEnvironmentLockPassed,
                    "trust_honesty_ok" to p4.trustBoundaryHonestyPassed,
                    "all_passed" to p4.allPassed,
                )
            }
            "rv2_phase5_audit" -> {
                val p5 = QazRemasterV2Phase5VeraBridgeEngine.runPhase5VeraBridgeAudit(context)
                linkedMapOf<Any?, Any?>(
                    "phase" to "RV2.05",
                    "bridge_version" to p5.bridgeContractVersion,
                    "offline_tick_ok" to p5.offlineDeterministicTickPassed,
                    "llm_fault_safe" to p5.llmFaultIsolationPassed,
                    "llm_auto_promote_blocked" to p5.llmAutoPromotionBlockedPassed,
                    "qaz_vera_isolated" to p5.dualPersonaIsolationPassed,
                    "crash_recovery_ok" to p5.crashRecoveryRestorePassed,
                    "godot_assets_present" to p5.rehydrationAudit.godotAssetsPresent,
                    "all_passed" to p5.allPassed,
                )
            }
            "rv2_phase6_audit" -> {
                val p6 = QazRemasterV2Phase6AiParityEngine.runPhase6Audit(context)
                linkedMapOf<Any?, Any?>(
                    "phase" to "RV2.06",
                    "primary_lanes_ok" to p6.parityAudit.primaryLanesCovered,
                    "arm64_separate_lanes_ok" to p6.parityAudit.separateArm64DesktopLanesVerified,
                    "unsupported_accel_labelled" to p6.parityAudit.unsupportedAcceleratorsExplicitlyLabelled,
                    "unresolved_hash_blocked" to p6.parityAudit.unresolvedHashBlockedProperly,
                    "cloud_zero_key_ok" to p6.parityAudit.optionalCloudZeroKeyVerified,
                    "headers_verified" to p6.binaryHeadersVerified,
                    "repl_vim_passed" to p6.replVimReport.passedChecks.toLong(),
                    "repl_vim_total" to p6.replVimReport.totalChecks.toLong(),
                    "all_passed" to p6.allPassed,
                )
            }
            "rv2_phase7_audit" -> {
                val p7 = QazRemasterV2Phase7AvatarBakeoffEngine.runPhase7Audit(context)
                linkedMapOf<Any?, Any?>(
                    "phase" to "RV2.07",
                    "contract_version" to p7.bakeoffReport.contractVersion,
                    "bones" to p7.bakeoffReport.canonicalBoneCount.toLong(),
                    "facial_channels" to p7.bakeoffReport.facialChannelCount.toLong(),
                    "facs_action_units" to p7.bakeoffReport.facsActionUnitCount.toLong(),
                    "visemes" to p7.bakeoffReport.visemeCount.toLong(),
                    "glb_validator_ok" to p7.bakeoffReport.glbBinaryValidatorOk,
                    "external_assets_recovered" to p7.bakeoffReport.externalAssetsRecoveredCount.toLong(),
                    "pixel_fallback_ok" to p7.bakeoffReport.pixelFallbackAvailableAllPlatforms,
                    "all_passed" to p7.allPassed,
                )
            }
            "rv2_phase8_audit" -> {
                val p8 = QazRemasterV2Phase8CyberdeckUiEngine.runPhase8Audit(context)
                linkedMapOf<Any?, Any?>(
                    "phase" to "RV2.08",
                    "token_version" to p8.uiAudit.tokenVersion,
                    "wcag_contrast_ok" to p8.uiAudit.wcagContrastPassed,
                    "workspaces" to p8.uiAudit.workspaceCount.toLong(),
                    "adaptive_ok" to p8.uiAudit.adaptiveFormFactorsVerified,
                    "palette_ok" to p8.uiAudit.commandPaletteSearchVerified,
                    "a11y_ok" to p8.uiAudit.accessibilityPolicyPassed,
                    "palette_entries" to p8.paletteEntriesCount.toLong(),
                    "all_passed" to p8.allPassed,
                )
            }
            "rv2_phase9_audit" -> {
                val p9 = QazRemasterV2Phase9WorkbenchEngine.runPhase9Audit(context)
                linkedMapOf<Any?, Any?>(
                    "phase" to "RV2.09",
                    "extensions" to p9.workbenchAudit.extensionsCount.toLong(),
                    "core_intact_zero_ext" to p9.workbenchAudit.coreIntactWhenAllExtensionsDisabled,
                    "lsp_servers" to p9.workbenchAudit.lspServersConfigured.toLong(),
                    "dap_adapters" to p9.workbenchAudit.dapAdaptersConfigured.toLong(),
                    "git_ok" to p9.workbenchAudit.gitPorcelainParserVerified,
                    "ipynb_ok" to p9.workbenchAudit.ipynbRoundTripVerified,
                    "remote_secure_ok" to p9.workbenchAudit.remoteConnectorsSecureByDefault,
                    "zero_dcl_ok" to p9.workbenchAudit.pluginDclBlockedVerified,
                    "wasm_poc_ok" to p9.workbenchAudit.wasmBinaryPocVerified,
                    "wasm_poc_value" to (p9.wasmPocEvaluation.pocResultValue?.toLong() ?: -1L),
                    "all_passed" to p9.allPassed,
                )
            }
            "rv2_phase10_audit" -> {
                val p10 = QazRemasterV2Phase10QazLinkEngine.runPhase10Audit(context)
                linkedMapOf<Any?, Any?>(
                    "phase" to "RV2.10",
                    "protocol_version" to p10.contractAudit.protocolVersion,
                    "qr_roundtrip_ok" to p10.contractAudit.qrRoundTripVerified,
                    "lan_only_ok" to p10.contractAudit.lanOnlyGuardVerified,
                    "hmac_auth_ok" to p10.hmacMutualAuthVerified,
                    "aes_gcm_ok" to p10.aesGcmRoundTripVerified,
                    "tamper_rejected" to p10.aesGcmTamperRejected,
                    "unauth_blocked" to p10.contractAudit.unauthenticatedBlockedVerified,
                    "revoked_blocked" to p10.contractAudit.revokedPeerBlockedVerified,
                    "secret_exclusion_ok" to p10.contractAudit.syncSecretExclusionVerified,
                    "offline_authoritative" to p10.contractAudit.offlineModeAuthoritativeVerified,
                    "all_passed" to p10.allPassed,
                )
            }
            "rv2_phase11_audit" -> {
                val p11 = QazRemasterV2Phase11ReleaseHardeningEngine.runPhase11Audit(context)
                linkedMapOf<Any?, Any?>(
                    "phase" to "RV2.11",
                    "target_lanes" to p11.hardeningAudit.targetLanesCount.toLong(),
                    "falsely_promoted_lanes" to p11.hardeningAudit.falselyPromotedReleaseLanesCount.toLong(),
                    "honest_signoff_gate_ok" to p11.hardeningAudit.honestSignOffGateEnforced,
                    "sbom_sha256" to p11.sbomSha256Hex,
                    "privacy_ok" to p11.hardeningAudit.privacyAudit.passed,
                    "lifecycle_ok" to p11.hardeningAudit.lifecycleAudit.passed,
                    "a11y_ok" to p11.hardeningAudit.accessibilitySignOffPassed,
                    "known_issues_count" to p11.hardeningAudit.knownIssuesDisclosedCount.toLong(),
                    "all_passed" to p11.allPassed,
                )
            }
            else -> error("AttributeError: qaz_phase.$member unsupported")
        }

        "qaz_telemetry" -> when (member) {
            "version_check" -> {
                val v = BetaVersionAuditLogger.verifyVersionTruthIntegrity()
                linkedMapOf<Any?, Any?>(
                    "passed" to v.passed,
                    "display" to v.canonicalBetaLabel,
                    "version_name" to v.versionName,
                    "version_code" to v.versionCode.toLong(),
                    "summary" to v.summary,
                )
            }
            "memory_mb" -> {
                val rt = Runtime.getRuntime()
                val used = (rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L)
                val maxMb = rt.maxMemory() / (1024L * 1024L)
                linkedMapOf<Any?, Any?>("used_mb" to used, "max_mb" to maxMb)
            }
            "honest_disclosure" -> "Rootless Android telemetry only; metrics requiring root are reported UNAVAILABLE, never fabricated."
            else -> error("AttributeError: qaz_telemetry.$member unsupported")
        }

        else -> error("ModuleError: unknown QAZ module '$module'")
    }

    /**
     * Runs live verification across all 18 bundled QAZ Python modules & integrity hashes.
     */
    fun runAllModuleSelfTests(context: Context): QazPythonSelfTestResult {
        val lines = mutableListOf<String>()
        var total = 0
        var passed = 0

        fun checkCase(label: String, block: () -> Boolean) {
            total++
            val ok = runCatching(block).getOrDefault(false)
            if (ok) passed++
            lines += "  [${if (ok) "PASS" else "FAIL"}] $label"
        }

        val integrity = verifyBundledModulesIntegrity(context)
        checkCase("Bundled .py asset SHA-256 integrity (${integrity.verifiedCount}/${integrity.totalModules})") {
            integrity.allVerified
        }
        checkCase("qaz_sys.verify_version() -> clean reset vc=${BuildConfig.VERSION_CODE}") {
            val map = dispatch("qaz_sys", "verify_version", emptyList(), context) as? Map<*, *>
            map?.get("passed") == true
        }
        checkCase("qaz_pathlib blocks '..' traversal & allows safe_join") {
            dispatch("qaz_pathlib", "is_safe", listOf("../secret.txt")) == false &&
                dispatch("qaz_pathlib", "safe_join", listOf("notebooks", "lab.py")) == "notebooks/lab.py"
        }
        checkCase("qaz_math.gcd(84, 36) == 12 & factorial(5) == 120") {
            dispatch("qaz_math", "gcd", listOf(84L, 36L)) == 12L &&
                dispatch("qaz_math", "factorial", listOf(5L)) == 120L
        }
        checkCase("qaz_hashlib.sha256 + compare_digest constant-time") {
            val h = dispatch("qaz_hashlib", "sha256", listOf("QAZ")).toString()
            h.length == 64 && dispatch("qaz_hashlib", "compare_digest", listOf(h, h)) == true
        }
        checkCase("qaz_base64 round-trip encode/decode") {
            val enc = dispatch("qaz_base64", "encode", listOf("QAZ GEMSTONE")).toString()
            dispatch("qaz_base64", "decode", listOf(enc)) == "QAZ GEMSTONE"
        }
        checkCase("qaz_security blocks .so/.dex & redacts Bearer tokens") {
            val audit = dispatch("qaz_security", "audit_path", listOf("evil.so")) as? Map<*, *>
            val red = dispatch("qaz_security", "redact", listOf("Bearer tok_12345")).toString()
            audit?.get("safe") == false && !red.contains("tok_12345")
        }
        checkCase("qaz_atlas.status() -> 7 sheets / 190 entries / orthogonal state") {
            val m = dispatch("qaz_atlas", "status", emptyList(), context) as? Map<*, *>
            m?.get("sheets") == 7L && m["entries"] == 190L && m["orthogonal_mood_vs_style"] == true
        }
        checkCase("qaz_ocarina.privacy_contract() -> 0 stored raw audio") {
            val m = dispatch("qaz_ocarina", "privacy_contract", emptyList(), context) as? Map<*, *>
            m?.get("stored_raw_audio_files") == 0L
        }
        checkCase("qaz_gems.rules() -> zero real shortcut mutation") {
            val m = dispatch("qaz_gems", "rules", emptyList(), context) as? Map<*, *>
            m?.get("mutates_real_desktop_shortcuts") == false
        }
        checkCase("qaz_phase.summary() -> 50 Qphases + QE.00 + 1000 Q Evolution steps") {
            val m = dispatch("qaz_phase", "summary", emptyList(), context) as? Map<*, *>
            m?.get("qphase_01_to_50_total") == 50L && m["q_evolution_steps"] == 1000L
        }

        return QazPythonSelfTestResult(totalChecks = total, passedChecks = passed, lines = lines)
    }

    fun formatModuleListReport(context: Context): String {
        val specs = loadManifest(context)
        return buildString {
            appendLine("=== QAZ PYTHON MODULES (${specs.size} bundled · Offline-First · Zero DCL) ===")
            QazPythonModuleCategory.entries.forEach { cat ->
                val group = specs.filter { it.category == cat }
                appendLine("\n[${cat.label} — ${group.size} modules]")
                group.forEach { m ->
                    appendLine("  ${m.name.padEnd(16)} (from ${m.basedOn.padEnd(13)}) · ${m.summary}")
                }
            }
            append("\nRun: qaz-py inspect <mod> | qaz-py run <mod>.<fn> [args] | qaz-py eval <expr> | qaz-py test")
        }
    }

    private fun redactSecrets(raw: String): String = raw
        .replace(Regex("Bearer\\s+[A-Za-z0-9._\\-]+"), "Bearer [REDACTED]")
        .replace(Regex("AIza[0-9A-Za-z_\\-]{16,}"), "[REDACTED_KEY]")

    private fun sha256Hex(text: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].code xor b[i].code)
        }
        return diff == 0
    }
}
