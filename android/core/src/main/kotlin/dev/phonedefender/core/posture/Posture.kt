package dev.phonedefender.core.posture

import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class CheckId { SCREEN_LOCK, ANDROID_VERSION, SECURITY_PATCH, DEVELOPER_OPTIONS, USB_DEBUGGING,
    INSTALL_CAPABILITY, ACCESSIBILITY, DEVICE_ADMIN, USER_CA, VPN, PROXY, WIFI_SECURITY, INSTALL_SOURCE, PERMISSION_COMBINATIONS }
enum class CheckStatus { PASS, REVIEW, OBSERVED, UNKNOWN }
enum class PostureSeverity { INFO, LOW, MEDIUM, HIGH }
enum class SettingsTarget { SECURITY, UPDATE, DEVELOPER, UNKNOWN_APPS, ACCESSIBILITY, ADMINS, VPN, NETWORK, WIFI, APPS }
enum class WifiSecurity { OPEN, WEP, WPA_PERSONAL, WPA3_PERSONAL, ENTERPRISE, ENHANCED_OPEN, OTHER }
enum class InstallOrigin { RECOGNIZED_STORE, OTHER_OR_UNKNOWN, UNAVAILABLE }
enum class InventoryLimit { APP_LIMIT, PACKAGE_METADATA, PERMISSION_LIMIT, PERMISSION_METADATA }

data class AppPosture(val packageName: String, val label: String, val system: Boolean,
    val origin: InstallOrigin, val requestsInstall: Boolean, val smsGranted: Boolean, val requestsOverlay: Boolean) {
    override fun toString() = "AppPosture(details=<private>)"
}

data class DeviceState(
    val todayUtc: String,
    val secureLock: Boolean? = null, val sdk: Int? = null, val securityPatch: String? = null,
    val developerOptions: Boolean? = null, val usbDebugging: Boolean? = null,
    val apps: List<AppPosture>? = null, val appsComplete: Boolean = false,
    val accessibilityPackages: Set<String>? = null, val adminPackages: Set<String>? = null,
    val userCaCount: Int? = null, val vpn: Boolean? = null, val proxy: Boolean? = null,
    val wifiSecurity: WifiSecurity? = null, val inventoryLimits: Set<InventoryLimit> = emptySet()
) {
    override fun toString() = "DeviceState(details=<private>)"
}

data class PostureResult(val id: CheckId, val title: String, val status: CheckStatus,
    val severity: PostureSeverity, val explanation: String, val settings: SettingsTarget,
    val details: List<String> = emptyList()) {
    override fun toString() = "PostureResult(id=$id, status=$status)"
}

interface PostureCheck { val id: CheckId; fun evaluate(state: DeviceState): PostureResult }

/** Plain UI text only, bounded code points; never promote app labels into instructions. */
fun cleanPostureLabel(raw: String): String {
    val points = raw.codePoints().filter {
        !Character.isISOControl(it) && Character.getType(it) != Character.FORMAT.toInt() && it !in 0xD800..0xDFFF
    }.limit(80).toArray()
    return String(points, 0, points.size)
}

object PostureAuditor {
    val checks: List<PostureCheck> = CheckId.entries.map { checkId -> object : PostureCheck {
        override val id = checkId
        override fun evaluate(state: DeviceState) = evaluateCheck(checkId, state)
    } }
    fun evaluate(state: DeviceState): List<PostureResult> = checks.map { it.evaluate(state) }

    private fun evaluateCheck(id: CheckId, s: DeviceState): PostureResult {
        val target = when (id) {
            CheckId.ANDROID_VERSION, CheckId.SECURITY_PATCH -> SettingsTarget.UPDATE
            CheckId.DEVELOPER_OPTIONS, CheckId.USB_DEBUGGING -> SettingsTarget.DEVELOPER
            CheckId.INSTALL_CAPABILITY -> SettingsTarget.UNKNOWN_APPS
            CheckId.ACCESSIBILITY -> SettingsTarget.ACCESSIBILITY
            CheckId.DEVICE_ADMIN -> SettingsTarget.ADMINS
            CheckId.VPN -> SettingsTarget.VPN
            CheckId.PROXY -> SettingsTarget.NETWORK
            CheckId.WIFI_SECURITY -> SettingsTarget.WIFI
            CheckId.INSTALL_SOURCE, CheckId.PERMISSION_COMBINATIONS -> SettingsTarget.APPS
            else -> SettingsTarget.SECURITY
        }
        val title = when (id) {
            CheckId.SCREEN_LOCK -> "Screen lock"
            CheckId.ANDROID_VERSION -> "Android version"
            CheckId.SECURITY_PATCH -> "Security patch age"
            CheckId.DEVELOPER_OPTIONS -> "Developer options"
            CheckId.USB_DEBUGGING -> "USB debugging"
            CheckId.INSTALL_CAPABILITY -> "Unknown-app installation review"
            CheckId.ACCESSIBILITY -> "Enabled accessibility services"
            CheckId.DEVICE_ADMIN -> "Active device administrators"
            CheckId.USER_CA -> "User-added certificate review"
            CheckId.VPN -> "VPN observation"
            CheckId.PROXY -> "Proxy configuration"
            CheckId.WIFI_SECURITY -> "Current Wi-Fi security"
            CheckId.INSTALL_SOURCE -> "App installation sources"
            CheckId.PERMISSION_COMBINATIONS -> "Permission combinations"
        }
        fun result(status: CheckStatus, text: String, severity: PostureSeverity = PostureSeverity.INFO,
                   details: List<String> = emptyList()) = PostureResult(id, title, status, severity, text, target, details.take(8).map(::cleanPostureLabel))
        fun unknown(text: String = "Android did not expose enough information for this check. This is not a clean result.") = result(CheckStatus.UNKNOWN, text)
        fun flag(value: Boolean?, text: String, severity: PostureSeverity = PostureSeverity.LOW): PostureResult =
            if (value == null) unknown() else if (value) result(CheckStatus.REVIEW, text, severity)
            else result(CheckStatus.PASS, "Not enabled in the observed profile.")
        fun packageDetails(packages: Set<String>): List<String> = packages.take(8).map { pkg ->
            s.apps?.firstOrNull { it.packageName == pkg }?.label ?: pkg
        }
        fun apps(select: (AppPosture) -> Boolean, explanation: String): PostureResult {
            val observed = s.apps ?: return unknown("Installed-app metadata is unavailable.")
            val selected = observed.take(1024).filter(select)
            val partial = !s.appsComplete || observed.size > 1024
            val coverage = if (s.inventoryLimits.isEmpty()) "Inventory is partial." else
                "Inventory is partial: ${s.inventoryLimits.joinToString { it.name.lowercase().replace('_', ' ') }}."
            if (selected.isNotEmpty()) return result(CheckStatus.REVIEW,
                "${selected.size} visible app(s). $explanation" + if (partial) " $coverage" else "",
                if (id == CheckId.PERMISSION_COMBINATIONS) PostureSeverity.MEDIUM else PostureSeverity.INFO,
                selected.map { it.label })
            return if (partial) unknown("No matching visible apps. $coverage Absence is not established.")
                else result(CheckStatus.PASS, "No matching capability was observed in the current profile. This is not a malware scan.")
        }
        return when (id) {
            CheckId.SCREEN_LOCK -> when (s.secureLock) {
                null -> unknown()
                false -> result(CheckStatus.REVIEW, "No PIN, pattern or password is configured for this profile. Set a secure screen lock.", PostureSeverity.HIGH)
                true -> result(CheckStatus.PASS, "A secure screen lock is configured; this does not assess its strength.")
            }
            CheckId.ANDROID_VERSION -> s.sdk?.takeIf { it in 1..100 }?.let {
                result(CheckStatus.OBSERVED, "Android API level $it. Vendor support lifetime cannot be inferred from this number alone.")
            } ?: unknown()
            CheckId.SECURITY_PATCH -> {
                val patch = runCatching { s.securityPatch?.takeIf { it.length == 10 }?.let { LocalDate.parse(it) } }.getOrNull()
                val today = runCatching { s.todayUtc.takeIf { it.length == 10 }?.let { LocalDate.parse(it) } }.getOrNull()
                if (patch == null || today == null || patch > today) unknown("Patch date is unavailable, invalid or later than the device date; verify its clock.")
                else {
                    val age = ChronoUnit.DAYS.between(patch, today)
                    result(if (age > 180) CheckStatus.REVIEW else CheckStatus.PASS,
                        "Reported patch $patch is $age days old using the device UTC date. The 180-day review threshold is a heuristic, not proof of compromise or vendor support.",
                        if (age > 180) PostureSeverity.MEDIUM else PostureSeverity.INFO)
                }
            }
            CheckId.DEVELOPER_OPTIONS -> flag(s.developerOptions, "Developer options are enabled. This is expected during development; review when finished.", PostureSeverity.INFO)
            CheckId.USB_DEBUGGING -> flag(s.usbDebugging, "USB debugging is enabled. It is expected for this project; review trusted computers when development is finished.")
            CheckId.INSTALL_CAPABILITY -> apps({ it.requestsInstall }, "These apps request installation capability; another app's actual allow-from-this-source grant is not readable here. Review the settings list.")
            CheckId.ACCESSIBILITY, CheckId.DEVICE_ADMIN -> {
                val packages = if (id == CheckId.ACCESSIBILITY) s.accessibilityPackages else s.adminPackages
                if (packages == null) unknown()
                else if (packages.isEmpty()) result(CheckStatus.PASS, "No enabled entries were exposed for the current profile.")
                else result(CheckStatus.REVIEW, "${packages.size} enabled entry/entries. Powerful access can be legitimate; review whether you recognize each one.", PostureSeverity.MEDIUM, packageDetails(packages))
            }
            CheckId.USER_CA -> s.userCaCount?.takeIf { it >= 0 }?.let {
                result(if (it > 0) CheckStatus.REVIEW else CheckStatus.OBSERVED,
                    "$it user-prefixed certificate-store aliases visible. Provider/profile visibility can be partial; this is not a complete trust audit. Managed certificates may be legitimate.",
                    if (it > 0) PostureSeverity.MEDIUM else PostureSeverity.INFO)
            } ?: unknown("Certificate-store metadata could not be read.")
            CheckId.VPN -> s.vpn?.let {
                result(CheckStatus.OBSERVED, if (it) "A VPN is visible in this profile. Its presence does not establish trust or protection." else "No VPN was observed. A VPN is not required for every safe connection.")
            } ?: unknown()
            CheckId.PROXY -> flag(s.proxy, "A proxy is configured for this app's default network. This may be intentional; review its owner.")
            CheckId.WIFI_SECURITY -> when (s.wifiSecurity) {
                null, WifiSecurity.OTHER -> unknown("Wi-Fi security is unavailable, redacted, unsupported or not on the visible default network. No location permission is requested for this check.")
                WifiSecurity.OPEN, WifiSecurity.WEP -> result(CheckStatus.REVIEW, "The visible Wi-Fi connection reports open or legacy WEP security. Prefer a trusted network; application encryption still matters.", PostureSeverity.MEDIUM)
                else -> result(CheckStatus.OBSERVED, "The visible Wi-Fi connection reports ${s.wifiSecurity}. This does not authenticate the access point or prove the network safe.")
            }
            CheckId.INSTALL_SOURCE -> apps({ !it.system && it.origin != InstallOrigin.RECOGNIZED_STORE },
                "Installer attribution is other, absent or unreadable. Sideloading and developer builds can be legitimate; installer identity is not a malware verdict.")
            CheckId.PERMISSION_COMBINATIONS -> if (s.accessibilityPackages == null) unknown("Enabled accessibility services are unavailable; combinations cannot be assessed.")
                else if (s.accessibilityPackages.isEmpty()) result(CheckStatus.PASS, "No enabled accessibility services were exposed in this profile, so this accessibility combination was not observed.")
                else apps({ it.packageName in s.accessibilityPackages && (it.smsGranted || it.requestsOverlay) },
                    "Enabled accessibility is combined with granted SMS access or a requested overlay capability. Overlay grant state is not established. Review purpose, not just permission count.")
        }
    }
}
