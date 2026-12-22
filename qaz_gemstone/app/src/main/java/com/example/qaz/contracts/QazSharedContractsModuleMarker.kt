package com.example.qaz.contracts

/**
 * Remaster v2.0 Phase 1 (`RV2.01`) Extraction Marker.
 *
 * All platform-neutral QAZ contracts (`QazPlatformNeutralContracts`, `QazContractSerializationSuite`,
 * `QazQ6ToQ8CrossPlatformSurfaceContracts`, `QazQ9TerminalWorkbenchContracts`, and
 * `QazCrossPlatformHostAdapters`) have been extracted into the genuine Kotlin Multiplatform
 * `:shared-contracts` module (`shared-contracts/src/commonMain` & `jvmMain`) and are consumed
 * directly by both Android (`:app`) and the JVM Desktop vertical slice (`:desktop-app`).
 *
 * This marker retains zero `android.*` / `androidx.*` imports to uphold Q3.014 / Q4.007 purity checks.
 */
object QazSharedContractsModuleMarker {
    const val MODULE_PATH: String = ":shared-contracts"
    const val EXTRACTION_PHASE: String = "RV2.01"
    val CONTRACT_API_VERSION: String = QazContractVersionPolicy.CONTRACT_API_VERSION
}
