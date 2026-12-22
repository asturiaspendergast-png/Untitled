package com.example.qaz.engines

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class QazHardwareCapabilityProfile(
    val manufacturer: String,
    val model: String,
    val sdkInt: Int,
    val releaseVersion: String,
    val supportedAbis: List<String>,
    val cpuCores: Int,
    val jvmHeapMaxMb: Long,
    val jvmHeapUsedMb: Long,
    val availableSensors: List<String>,
    val rootRestrictedTelemetry: Map<String, String>,
    val generatedEpochMs: Long,
)

data class QazHardwareExportResult(
    val profile: QazHardwareCapabilityProfile,
    val jsonFile: File,
    val markdownFile: File,
)

/**
 * Qphase 38: Hardware, ABI & Sensor Capability Profile Exporter.
 *
 * Collects strictly honest, rootless Android hardware, ABI, JVM memory, and sensor inventory,
 * explicitly labeling kernel/root-restricted metrics as "Unavailable (Rootless Android Sandbox)"
 * and exporting structured JSON + Markdown reports to Tier 3 `reports/`.
 */
object QazHardwareCapabilityProfileExporter {

    private const val REPORTS_SUBDIR = "reports"
    const val ROOTLESS_UNAVAILABLE_LABEL = "Unavailable (Rootless Android Sandbox)"

    fun collectProfile(context: Context): QazHardwareCapabilityProfile {
        val runtime = Runtime.getRuntime()
        val maxMb = (runtime.maxMemory() / (1024L * 1024L)).coerceAtLeast(1L)
        val usedMb = ((runtime.totalMemory() - runtime.freeMemory()) / (1024L * 1024L)).coerceAtLeast(0L)

        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensors = runCatching {
            sensorManager?.getSensorList(Sensor.TYPE_ALL)
                .orEmpty()
                .map { s -> "${s.name} (type=${s.type})" }
                .distinct()
                .sorted()
        }.getOrDefault(emptyList())

        val restricted = linkedMapOf(
            "gpuJunctionTempC" to ROOTLESS_UNAVAILABLE_LABEL,
            "kernelVoltageRail" to ROOTLESS_UNAVAILABLE_LABEL,
            "selinuxPolicyRaw" to ROOTLESS_UNAVAILABLE_LABEL,
        )

        return QazHardwareCapabilityProfile(
            manufacturer = Build.MANUFACTURER.orEmpty().ifBlank { "Unknown" },
            model = Build.MODEL.orEmpty().ifBlank { "Unknown" },
            sdkInt = Build.VERSION.SDK_INT,
            releaseVersion = Build.VERSION.RELEASE.orEmpty().ifBlank { "Unknown" },
            supportedAbis = Build.SUPPORTED_ABIS?.toList().orEmpty().ifEmpty { listOf("unknown") },
            cpuCores = runtime.availableProcessors().coerceAtLeast(1),
            jvmHeapMaxMb = maxMb,
            jvmHeapUsedMb = usedMb,
            availableSensors = sensors,
            rootRestrictedTelemetry = restricted,
            generatedEpochMs = System.currentTimeMillis(),
        )
    }

    fun exportProfile(context: Context): QazHardwareExportResult {
        val profile = collectProfile(context)
        val reportsDir = File(
            QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW),
            REPORTS_SUBDIR,
        ).apply { mkdirs() }

        val jsonObj = JSONObject()
            .put("schema", "qaz.hwprofile.v1")
            .put("generatedEpochMs", profile.generatedEpochMs)
            .put("manufacturer", profile.manufacturer)
            .put("model", profile.model)
            .put("sdkInt", profile.sdkInt)
            .put("releaseVersion", profile.releaseVersion)
            .put("supportedAbis", JSONArray(profile.supportedAbis))
            .put("cpuCores", profile.cpuCores)
            .put("jvmHeapMaxMb", profile.jvmHeapMaxMb)
            .put("jvmHeapUsedMb", profile.jvmHeapUsedMb)
            .put("availableSensorCount", profile.availableSensors.size)
            .put("availableSensors", JSONArray(profile.availableSensors))
            .put(
                "rootRestrictedTelemetry",
                JSONObject().apply {
                    profile.rootRestrictedTelemetry.forEach { (k, v) -> put(k, v) }
                }
            )

        val jsonFile = File(reportsDir, "hardware_profile.json")
        jsonFile.writeText(jsonObj.toString(2), Charsets.UTF_8)

        val md = buildString {
            appendLine("# QAZ Hardware, ABI & Sensor Capability Profile")
            appendLine()
            appendLine("- **Device:** ${profile.manufacturer} ${profile.model}")
            appendLine("- **Android SDK:** API ${profile.sdkInt} (Android ${profile.releaseVersion})")
            appendLine("- **Supported ABIs:** ${profile.supportedAbis.joinToString(", ")}")
            appendLine("- **CPU Cores:** ${profile.cpuCores}")
            appendLine("- **JVM Heap:** ${profile.jvmHeapUsedMb} MB used / ${profile.jvmHeapMaxMb} MB max")
            appendLine("- **Detected Sensors:** ${profile.availableSensors.size}")
            if (profile.availableSensors.isNotEmpty()) {
                profile.availableSensors.take(20).forEach { s -> appendLine("  - $s") }
            }
            appendLine()
            appendLine("## Root-Restricted Telemetry (Honest Reporting)")
            profile.rootRestrictedTelemetry.forEach { (k, v) ->
                appendLine("- `$k`: $v")
            }
        }
        val mdFile = File(reportsDir, "hardware_profile.md")
        mdFile.writeText(md, Charsets.UTF_8)

        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "hwprofile_export",
            summary = "Exported honest HW profile (${profile.supportedAbis.firstOrNull()}, ${profile.cpuCores} cores, ${profile.availableSensors.size} sensors) -> L3/reports/",
            outcome = "OK",
        )
        return QazHardwareExportResult(
            profile = profile,
            jsonFile = jsonFile,
            markdownFile = mdFile,
        )
    }

    fun formatCliReport(profile: QazHardwareCapabilityProfile, exportedPath: String? = null): String = buildString {
        appendLine("=== QAZ HARDWARE, ABI & SENSOR CAPABILITY PROFILE (Qphase 38) ===")
        appendLine("Device  : ${profile.manufacturer} ${profile.model} · Android ${profile.releaseVersion} (API ${profile.sdkInt})")
        appendLine("Compute : ABIs=[${profile.supportedAbis.joinToString(", ")}] · Cores=${profile.cpuCores} · JVM=${profile.jvmHeapUsedMb}/${profile.jvmHeapMaxMb} MB")
        appendLine("Sensors : ${profile.availableSensors.size} reported by SensorManager")
        profile.rootRestrictedTelemetry.forEach { (k, v) ->
            appendLine("  [HONEST] $k = $v")
        }
        if (exportedPath != null) {
            appendLine("Export  : $exportedPath")
        }
        append("Usage: qaz-hwprofile [status|export]")
    }
}
