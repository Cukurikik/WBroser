package com.example.securityhardening.domain

import java.util.UUID

enum class SecurityProfilePreset(val label: String) {
    STANDARD("Standar Seimbang"),
    HARDENED_SAFE("Mode Aman Diperkeras"),
    LOCKDOWN("Lockdown Maksimal")
}

enum class ProcessIntegrityLevel(val label: String) {
    UNTRUSTED("Untrusted Sandbox"),
    LOW("Low Integrity"),
    ISOLATED_RENDERER("Isolated Renderer"),
    BROKER("Broker UI")
}

data class ProcessWatchdogStatus(
    val tabId: String,
    val title: String,
    val processType: String,
    val integrityLevel: ProcessIntegrityLevel,
    val estimatedRamMb: Int,
    val violationCount: Int = 0
)

data class DownloadOriginAudit(
    val id: String = UUID.randomUUID().toString(),
    val filename: String,
    val originUrl: String,
    val referrerUrl: String,
    val hadDoubleExtension: Boolean = false,
    val hadRtloStripped: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

data class CertBypassAuditEntry(
    val id: String = UUID.randomUUID().toString(),
    val host: String,
    val reason: String,
    val grantedAt: Long = System.currentTimeMillis(),
    val expiresAt: Long = System.currentTimeMillis() + 24L * 3600_000L
)

data class SandboxSecurityEvent(
    val id: String = UUID.randomUUID().toString(),
    val category: String,
    val host: String,
    val detail: String,
    val severity: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class SecuritySelfTestResult(
    val checkName: String,
    val passed: Boolean,
    val detail: String
)

data class PolicyDiffItem(
    val settingName: String,
    val factoryValue: String,
    val currentValue: String
)

data class SecurityHardeningSettings(
    val activePreset: SecurityProfilePreset = SecurityProfilePreset.STANDARD,
    // Binary, Process & Hardware Mitigations
    val cfiEnabled: Boolean = true,
    val aslrActive: Boolean = true,
    val depNxEnabled: Boolean = true,
    val pacArm64Enabled: Boolean = true,
    val mteMemoryTagging: Boolean = true,
    val siteIsolationStrict: Boolean = true,
    val spectreTimerJitter: Boolean = true,
    val crossOriginIsolationCoopCoep: Boolean = true,
    val seccompBpfFilter: Boolean = true,
    val appContainerSeatbeltSandbox: Boolean = true,
    val networkServiceSandbox: Boolean = true,
    val mediaDecoderSandbox: Boolean = true,
    val imageDecoderIsolation: Boolean = true,
    val pdfViewerIsolation: Boolean = true,
    val utilityProcessWatchdog: Boolean = true,
    val hardwareStackProtection: Boolean = true,
    val arbitraryCodeGuard: Boolean = true,
    val blockChildProcessSpawning: Boolean = true,
    val blockDynamicLibraryInjection: Boolean = true,
    val safeFontParserSandbox: Boolean = true,
    val compilerStackCanaries: Boolean = true,
    val heapPartitioningEnabled: Boolean = true,
    val miraclePtrProtection: Boolean = true,
    val ipcChannelEncryption: Boolean = true,
    val gpuCrashAutoSoftwareFallback: Boolean = true,
    // CSP, Headers, DOM & Script Hardening
    val strictMimeNosniff: Boolean = true,
    val enforceXFrameOptions: Boolean = true,
    val enforceFrameAncestorsCsp: Boolean = true,
    val enforceFormActionCsp: Boolean = true,
    val baseUriHijackGuard: Boolean = true,
    val blockLegacyObjectEmbed: Boolean = true,
    val scriptNonceHashVerify: Boolean = true,
    val trustedTypesSinkAudit: Boolean = true,
    val domClobberingMitigation: Boolean = true,
    val prototypePollutionGuard: Boolean = true,
    val disableGlobalEval: Boolean = false,
    val wasmUntrustedDisable: Boolean = false,
    val wasmTrustedDomains: List<String> = listOf("figma.com", "photopea.com"),
    val webglSecurityContextReset: Boolean = true,
    val autoNoopenerTargetBlank: Boolean = true,
    // Phishing, IDN, Anti-Spoofing & Navigation Hardening
    val reverseTabnabbingAlert: Boolean = true,
    val idnHomographVisualWarn: Boolean = true,
    val brandImpersonationCheck: Boolean = true,
    val suspiciousTldWarning: Boolean = true,
    val urlShortenerExpander: Boolean = true,
    val pastedUrlPhishingCheck: Boolean = true,
    val dragAndDropNavLock: Boolean = true,
    val fullscreenExitInstructionBanner: Boolean = true,
    val fakeAddressBarSpoofGuard: Boolean = true,
    val permissionPromptAntiClickjack: Boolean = true,
    val permissionPromptFocusLock: Boolean = true,
    val antiAlertConfirmLoopBlock: Boolean = true,
    val historyApiSpamTrapGuard: Boolean = true,
    val beforeUnloadAbuseBlock: Boolean = true,
    // Downloads, Archives, Clipboard & Credentials
    val downloadOriginTagging: Boolean = true,
    val doubleExtensionWarning: Boolean = true,
    val rtloFilenameFilter: Boolean = true,
    val archiveZipSlipProtection: Boolean = true,
    val archiveZipBombDetection: Boolean = true,
    val svgScriptableWarning: Boolean = true,
    val clipboardImageSanitizer: Boolean = true,
    val clipboardBombProtection: Boolean = true,
    val autofillDomainStrictMatch: Boolean = true,
    val subdomainPasswordFillWarn: Boolean = true,
    val passwordInputPasteUnblock: Boolean = true,
    val driveByDownloadBlocker: Boolean = true,
    val multipleDownloadsLimitPrompt: Boolean = true,
    val encryptedArchiveScanWarn: Boolean = true,
    val preventSilentFileExecution: Boolean = true,
    // Network, Certificates, Extensions & Policy Integrity
    val masterKeyMemoryEncryption: Boolean = true,
    val zeroKnowledgeExtStorage: Boolean = true,
    val signedExtensionVerify: Boolean = true,
    val extensionIntegritySelfCheck: Boolean = true,
    val disableExtensionsOnLoginPages: Boolean = true,
    val localhostPortScanBlocker: Boolean = true,
    val wsMixedContentBlock: Boolean = true,
    val sriFailureIndicator: Boolean = true,
    val crlSetLocalCheck: Boolean = true,
    val weakSignatureBlockSha1Md5: Boolean = true,
    val shortRsaKeyReject2048: Boolean = true,
    val dnsSinkholeHosts: List<String> = listOf("malware-test.invalid", "telemetry-trap.invalid", "coinhive.com"),
    val maliciousRedirectChainInterrupt: Boolean = true,
    val readOnlyPolicyLock: Boolean = false,
    val rogueProxyChangeDetect: Boolean = true,
    val rogueHomepageSearchGuard: Boolean = true,
    val enterpriseRootCaTrust: Boolean = false,
    val tempCertBypass24hExpiry: Boolean = true,
    val safeUriSchemeConfirm: Boolean = true,
    val externalProtocolWhitelist: List<String> = listOf("mailto", "tel"),
    val telemetryLogRedaction: Boolean = true
)

data class SecurityHardeningUiState(
    val settings: SecurityHardeningSettings = SecurityHardeningSettings(),
    val deviceArchSummary: String = "",
    val processStatuses: List<ProcessWatchdogStatus> = emptyList(),
    val gpuCrashCount: Int = 0,
    val gpuSoftwareFallbackActive: Boolean = false,
    val downloadAudits: List<DownloadOriginAudit> = emptyList(),
    val certBypassLogs: List<CertBypassAuditEntry> = emptyList(),
    val securityEvents: List<SandboxSecurityEvent> = emptyList(),
    val selfTests: List<SecuritySelfTestResult> = emptyList(),
    val policyDiffs: List<PolicyDiffItem> = emptyList(),
    val sriFailureActiveOnPage: Boolean = false,
    val lastExpandedShortUrl: String? = null,
    val settingsTamperDetected: Boolean = false,
    val statusBanner: String? = null
)
