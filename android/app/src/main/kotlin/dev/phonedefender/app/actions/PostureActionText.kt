package dev.phonedefender.app.actions

import dev.phonedefender.core.posture.*

object PostureActionText {
    fun title(id: CheckId): String = when (id) {
        CheckId.SCREEN_LOCK -> "Screen lock"
        CheckId.ANDROID_VERSION -> "Android version"
        CheckId.SECURITY_PATCH -> "Security updates"
        CheckId.DEVELOPER_OPTIONS -> "Development settings"
        CheckId.USB_DEBUGGING -> "Computer debugging access"
        CheckId.INSTALL_CAPABILITY -> "App installation access"
        CheckId.ACCESSIBILITY -> "Accessibility access"
        CheckId.DEVICE_ADMIN -> "Device management access"
        CheckId.USER_CA -> "Added security certificates"
        CheckId.VPN -> "VPN connection"
        CheckId.PROXY -> "Network proxy"
        CheckId.WIFI_SECURITY -> "Wi-Fi security"
        CheckId.INSTALL_SOURCE -> "Where apps came from"
        CheckId.PERMISSION_COMBINATIONS -> "Powerful app permissions"
    }
    fun what(result: PostureResult): String = title(result.id) + when (result.status) {
        CheckStatus.REVIEW -> " needs review"
        CheckStatus.UNKNOWN -> " could not be checked"
        CheckStatus.PASS -> ": no review item found"
        CheckStatus.OBSERVED -> ": information available"
    }
    fun why(id: CheckId): String = when (id) {
        CheckId.SCREEN_LOCK -> "A screen lock helps prevent casual access to your phone."
        CheckId.ANDROID_VERSION, CheckId.SECURITY_PATCH -> "Updates can fix known security weaknesses; availability depends on your phone maker."
        CheckId.DEVELOPER_OPTIONS, CheckId.USB_DEBUGGING -> "Extra access can be expected during development. Only approve computers you trust."
        CheckId.INSTALL_CAPABILITY, CheckId.INSTALL_SOURCE -> "Review where apps come from. An unfamiliar source alone does not prove an app is harmful."
        CheckId.ACCESSIBILITY, CheckId.DEVICE_ADMIN, CheckId.PERMISSION_COMBINATIONS -> "Some app capabilities give powerful access. Legitimate apps may need them, so review before changing anything."
        CheckId.USER_CA -> "Added certificates can affect which connections your phone trusts."
        CheckId.VPN, CheckId.PROXY -> "Only use networking configurations you recognize; work or security apps may need them."
        CheckId.WIFI_SECURITY -> "Check the network and its security with its owner before trusting it."
    }
    fun steps(id: CheckId): List<String> = when (id) {
        CheckId.USB_DEBUGGING, CheckId.DEVELOPER_OPTIONS -> listOf(
            "Development access is expected while working on this project.",
            "Find Developer options and review computer access. Screen names vary by phone.",
            "Keep debugging on for these tests; turn it off only when development is finished.")
        CheckId.SCREEN_LOCK -> listOf("Find the screen lock options.", "Review or set a PIN, pattern or password yourself.", "Return here to check the observed state again.")
        CheckId.ANDROID_VERSION, CheckId.SECURITY_PATCH -> listOf("Find Software update or System update.", "Review available updates; this app will not install anything.", "Return here to check the reported version or patch date.")
        CheckId.WIFI_SECURITY -> listOf("Find your Wi-Fi settings.", "Check the intended network with its owner; choose another trusted connection if needed.", "Return here; Android may not expose enough information to verify its security.")
        CheckId.USER_CA -> listOf("Find security certificates or credentials.", "Review added certificates before removing anything; a work network may need them.", "Return here; this app may be unable to verify this setting.")
        else -> listOf("Find ${title(id).lowercase()} in Settings; names vary by phone.",
            "Review access or configuration you do not recognize. Keep settings required by trusted apps or work.",
            "Return here for a fresh read-only check.")
    }
}
